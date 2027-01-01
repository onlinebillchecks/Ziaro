package com.example.data

import android.net.Uri
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ZiaraxThemeMode(val id: String, val label: String) {
    LIGHT("light", "White"),
    DARK("dark", "Black"),
    GOLD("gold", "Gold");

    fun next(): ZiaraxThemeMode = when (this) {
        LIGHT -> DARK
        DARK -> GOLD
        GOLD -> LIGHT
    }

    companion object {
        fun fromId(raw: String?): ZiaraxThemeMode =
            entries.firstOrNull { it.id == raw } ?: LIGHT
    }
}

enum class SessionMode(val id: String, val label: String) {
    CHAT("chat", "Chat"),
    TASK("task", "Task");

    companion object {
        fun fromId(raw: String?): SessionMode =
            entries.firstOrNull { it.id == raw } ?: CHAT
    }
}

enum class AppTab(val route: String) {
    CHAT("chat"),
    LIBRARY("library"),
    CUSTOMIZE("customize"),
    PROFILE("profile"),
}

data class ModelTier(
    val id: String,
    val label: String,
    val description: String,
    val usesFastModel: Boolean,
    val maxTokens: Int,
)

val MODEL_TIERS = listOf(
    ModelTier("lite", "1.0 Lite", "Instant everyday answers", usesFastModel = true, maxTokens = 4096),
    ModelTier("medium", "2.0 Medium", "Urdu & daily chat", usesFastModel = true, maxTokens = 8192),
    ModelTier("high", "2.5 High", "Creative writing & humor", usesFastModel = false, maxTokens = 16384),
    ModelTier("pro", "3.0 Pro", "Deep tasks & apps", usesFastModel = false, maxTokens = 32768),
    ModelTier("ultra", "3.5 Ultra", "Full reasoning + Canvas code", usesFastModel = false, maxTokens = 32768),
)

data class VoiceCharacter(
    val id: String,
    val name: String,
    val rate: Float,
    val pitch: Float,
    val sample: String,
    val tagline: String,
)

val VOICE_CHARACTERS = listOf(
    VoiceCharacter("ziaro", "Ziaro", 0.98f, 1.0f, "Hello, I am Ziarax! Ready to build something amazing.", "Balanced"),
    VoiceCharacter("aria", "Aria", 0.96f, 1.12f, "Hi there, I am Aria. Let's create together.", "Warm & bright"),
    VoiceCharacter("leo", "Leo", 0.94f, 0.86f, "Hey, I am Leo. Tell me what we are solving today.", "Deep & calm"),
    VoiceCharacter("nova", "Nova", 1.05f, 1.08f, "Assalam o Alaikum, main Nova hoon! Boliye kya baat karni hai?", "Lively"),
    VoiceCharacter("sage", "Sage", 0.88f, 0.94f, "Welcome, I am Sage. Let's think it through clearly.", "Thoughtful"),
)

val LANGUAGE_OPTIONS = listOf(
    "Auto (match my language)",
    "Urdu (اردو)",
    "Roman Urdu",
    "English",
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Ziarax User",
    val handle: String = "@ziarax",
    val bio: String = "Building awesome apps & ideas with Ziarax AI.",
    val vibe: String = "Today's vibe...",
    val theme: String = "light",
    val modelMode: String = "ultra",
    val voiceCharId: String = "ziaro",
    val ttsEnabled: Boolean = true,
    val autoCanvas: Boolean = true,
    val aiName: String = "Ziarax",
    val creator: String = "Google",
    val userName: String = "",
    val language: String = "Auto (match my language)",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChatSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "New chat",
    val sessionMode: String = "chat",
    val messageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user",
    val text: String = "",
    val steps: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class QaRule(
    @DocumentId val id: String = "",
    val userId: String = "",
    val trigger: String = "",
    val answer: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LibraryPrompt(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val promptText: String = "",
    val category: String = "General",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class AttachmentItem(
    val id: String,
    val name: String,
    val kind: AttachmentKind,
    val uri: Uri? = null,
    val textContent: String? = null,
)

enum class AttachmentKind { IMAGE, FILE }

enum class LiveCallMode { VOICE, CAMERA, SCREEN }

data class CanvasState(
    val isOpen: Boolean = false,
    val title: String = "Canvas",
    val language: String = "html",
    val code: String = "",
    val showPreview: Boolean = false,
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
