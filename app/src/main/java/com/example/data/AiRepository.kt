package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "ZiaraxAi"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class ZiaraxAiRepository {

    private fun buildModel(
        modelName: String,
        level: ThinkingLevel,
        systemText: String,
        maxTokens: Int,
        temperature: Float = 0.85f,
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = content { text(systemText) },
        generationConfig = generationConfig {
            this.temperature = temperature
            this.maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamChatReply(
        history: List<ChatMessage>,
        userText: String,
        attachedImages: List<Bitmap>,
        attachedFilesText: String,
        tier: ModelTier,
        sessionMode: SessionMode,
        aiName: String,
        creator: String,
        userName: String,
        language: String,
        onPartialText: (String) -> Unit,
    ): String {
        val modeNote = if (sessionMode == SessionMode.TASK) {
            "This is TASK mode: give thorough, structured, actionable solutions. When generating web UI/apps/code, provide complete single-file HTML/CSS/JS inside a ```html fenced block so it renders directly in Canvas."
        } else {
            "This is CHAT mode: be warm, witty, clear, and helpful."
        }
        val userPart = if (userName.isNotBlank()) "The user's name is $userName." else ""
        val sys = "You are $aiName, created using $creator technology. $userPart Language preference: $language. Match the user's language naturally (Urdu, Roman Urdu, or English). $modeNote"

        val primaryName = if (tier.usesFastModel) "gemini-3.5-flash-lite" else "gemini-4-hydrogen"
        val primaryLevel = if (tier.usesFastModel) ThinkingLevel.MINIMAL else ThinkingLevel.LOW
        val primary = buildModel(primaryName, primaryLevel, sys, tier.maxTokens)
        val fallback = buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, sys, minOf(tier.maxTokens, 8192))

        val mappedHistory: List<Content> = history
            .filter { it.text.isNotBlank() }
            .takeLast(20)
            .map { msg ->
                val role = if (msg.role == "assistant") "model" else "user"
                content(role) { text(msg.text) }
            }

        val combinedText = buildString {
            if (userText.isNotBlank()) append(userText)
            if (attachedFilesText.isNotBlank()) {
                if (isNotEmpty()) append("\n\n")
                append(attachedFilesText)
            }
            if (isEmpty() && attachedImages.isNotEmpty()) {
                append("Analyze the attached image(s) carefully.")
            }
        }

        val userContent = content("user") {
            attachedImages.forEach { bmp -> image(bmp) }
            text(combinedText)
        }

        return runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = mappedHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartialText(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun generateLiveVoiceReply(
        spokenText: String,
        cameraFrame: Bitmap?,
        aiName: String,
        creator: String,
        language: String,
        mode: LiveCallMode,
    ): String {
        val sys = "You are $aiName, created using $creator. This is a LIVE ${mode.name} CALL. " +
            "Language preference: $language. Reply warmly, naturally, and concisely in 2 to 3 spoken sentences matching the user's language (Urdu, Roman Urdu, or English). No markdown, no code fences, no bullet points."
        val primary = buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, sys, 1024, temperature = 0.85f)
        val fallback = buildModel("gemini-4-hydrogen", ThinkingLevel.LOW, sys, 1024, temperature = 0.85f)

        val prompt = content("user") {
            if (cameraFrame != null) image(cameraFrame)
            text(spokenText)
        }

        return runWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) buffer.append(delta)
            }
            buffer.toString()
        }
    }
}
