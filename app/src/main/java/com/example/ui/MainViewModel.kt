package com.example.ui

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppTab
import com.example.data.AttachmentItem
import com.example.data.AttachmentKind
import com.example.data.CanvasState
import com.example.data.ChatMessage
import com.example.data.ChatSession
import com.example.data.LibraryPrompt
import com.example.data.LiveCallMode
import com.example.data.MODEL_TIERS
import com.example.data.ModelTier
import com.example.data.QaRule
import com.example.data.SessionMode
import com.example.data.UserProfile
import com.example.data.VOICE_CHARACTERS
import com.example.data.VoiceCharacter
import com.example.data.ZiaraxAiRepository
import com.example.data.ZiaraxRepository
import com.example.data.ZiaraxThemeMode
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID

private const val TAG = "MainViewModel"

private val CODE_FENCE_REGEX = Regex("```([a-zA-Z0-9_+-]*)\\s*\\n([\\s\\S]*?)(```|$)")

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repository: ZiaraxRepository,
    private val aiRepository: ZiaraxAiRepository,
    val currentUserId: String,
    private val initialDisplayName: String,
    private val initialEmail: String?,
) : ViewModel() {

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private val _activeTab = MutableStateFlow(AppTab.CHAT)
    val activeTab: StateFlow<AppTab> = _activeTab.asStateFlow()

    private val _sessionMode = MutableStateFlow(SessionMode.CHAT)
    val sessionMode: StateFlow<SessionMode> = _sessionMode.asStateFlow()

    private val _activeChatId = MutableStateFlow<String?>(null)
    val activeChatId: StateFlow<String?> = _activeChatId.asStateFlow()

    private val _composerText = MutableStateFlow("")
    val composerText: StateFlow<String> = _composerText.asStateFlow()

    private val _attachments = MutableStateFlow<List<AttachmentItem>>(emptyList())
    val attachments: StateFlow<List<AttachmentItem>> = _attachments.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _streamingAssistantText = MutableStateFlow<String?>(null)
    val streamingAssistantText: StateFlow<String?> = _streamingAssistantText.asStateFlow()

    private val _streamingSteps = MutableStateFlow<List<String>>(emptyList())
    val streamingSteps: StateFlow<List<String>> = _streamingSteps.asStateFlow()

    private val _canvasState = MutableStateFlow(CanvasState())
    val canvasState: StateFlow<CanvasState> = _canvasState.asStateFlow()

    private val _liveCallMode = MutableStateFlow<LiveCallMode?>(null)
    val liveCallMode: StateFlow<LiveCallMode?> = _liveCallMode.asStateFlow()

    private val _showIntro = MutableStateFlow(true)
    val showIntro: StateFlow<Boolean> = _showIntro.asStateFlow()

    private val _showSettingsDialog = MutableStateFlow(false)
    val showSettingsDialog: StateFlow<Boolean> = _showSettingsDialog.asStateFlow()

    private val _showSwitchAccountSheet = MutableStateFlow(false)
    val showSwitchAccountSheet: StateFlow<Boolean> = _showSwitchAccountSheet.asStateFlow()

    private val _errorBanner = MutableStateFlow<String?>(null)
    val errorBanner: StateFlow<String?> = _errorBanner.asStateFlow()

    private var generationJob: Job? = null

    val profile: StateFlow<UserProfile> = repository.observeProfile(currentUserId)
        .filterNotNull()
        .catch { error -> handleStreamError("profile", error) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UserProfile(
                userId = currentUserId,
                displayName = initialDisplayName.ifBlank { "Ziarax User" },
                handle = "@" + (initialEmail?.substringBefore("@")?.take(24) ?: "ziarax"),
            )
        )

    val chats: StateFlow<List<ChatSession>> = repository.observeChats(currentUserId)
        .catch { error -> handleStreamError("chats", error) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val messages: StateFlow<List<ChatMessage>> = _activeChatId
        .flatMapLatest { chatId ->
            if (chatId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeMessages(currentUserId, chatId)
                .catch { error ->
                    handleStreamError("messages", error)
                    emit(emptyList())
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val qaRules: StateFlow<List<QaRule>> = repository.observeQaRules(currentUserId)
        .catch { error -> handleStreamError("qa_rules", error) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val libraryPrompts: StateFlow<List<LibraryPrompt>> = repository.observeLibraryPrompts(currentUserId)
        .catch { error -> handleStreamError("library_prompts", error) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    init {
        viewModelScope.launch {
            val result = repository.ensureUserProfile(
                userId = currentUserId,
                displayName = initialDisplayName,
                email = initialEmail,
            )
            if (result.isFailure) {
                _errorBanner.value = result.exceptionOrNull()?.localizedMessage ?: "Failed to load account profile."
            }
        }
    }

    private fun handleStreamError(source: String, error: Throwable) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w(TAG, "Stream error on $source", root)
        _errorBanner.value = root.message ?: "Cloud sync error on $source."
    }

    fun dismissError() { _errorBanner.value = null }
    fun dismissIntro() { _showIntro.value = false }
    fun replayIntro() { _showIntro.value = true }
    fun toast(message: String) { _toastEvents.tryEmit(message) }

    fun selectTab(tab: AppTab) { _activeTab.value = tab }
    fun setSessionMode(mode: SessionMode) { _sessionMode.value = mode }
    fun setComposerText(text: String) { _composerText.value = text }
    fun openSettings() { _showSettingsDialog.value = true }
    fun closeSettings() { _showSettingsDialog.value = false }
    fun openSwitchAccount() { _showSwitchAccountSheet.value = true }
    fun closeSwitchAccount() { _showSwitchAccountSheet.value = false }
    fun openLiveCall(mode: LiveCallMode) { _liveCallMode.value = mode }
    fun closeLiveCall() { _liveCallMode.value = null }

    fun startNewChat() {
        stopGeneration()
        _activeChatId.value = null
        _streamingAssistantText.value = null
        _streamingSteps.value = emptyList()
        _activeTab.value = AppTab.CHAT
    }

    fun openChat(chatId: String) {
        stopGeneration()
        _activeChatId.value = chatId
        _streamingAssistantText.value = null
        _streamingSteps.value = emptyList()
        _activeTab.value = AppTab.CHAT
    }

    fun addAttachment(item: AttachmentItem) {
        _attachments.value = (_attachments.value + item).take(5)
    }

    fun removeAttachment(id: String) {
        _attachments.value = _attachments.value.filterNot { it.id == id }
    }

    fun openCanvas(code: String, language: String = "html", title: String? = null) {
        val cleanLang = language.ifBlank { "code" }.lowercase()
        _canvasState.value = CanvasState(
            isOpen = true,
            title = title ?: "Canvas · ${cleanLang.uppercase()}",
            language = cleanLang,
            code = code,
            showPreview = cleanLang == "html",
        )
    }

    fun toggleCanvas() {
        _canvasState.value = _canvasState.value.copy(isOpen = !_canvasState.value.isOpen)
    }

    fun closeCanvas() {
        _canvasState.value = _canvasState.value.copy(isOpen = false)
    }

    fun setCanvasCode(code: String) {
        _canvasState.value = _canvasState.value.copy(code = code)
    }

    fun setCanvasPreview(showPreview: Boolean) {
        _canvasState.value = _canvasState.value.copy(showPreview = showPreview)
    }

    // Profile / preference updates persisted to Firestore
    fun cycleTheme() {
        val current = ZiaraxThemeMode.fromId(profile.value.theme)
        setTheme(current.next())
    }

    fun setTheme(mode: ZiaraxThemeMode) {
        viewModelScope.launch {
            repository.updateProfileFields(currentUserId, mapOf("theme" to mode.id))
                .onFailure { toast("Could not update theme.") }
        }
    }

    fun setModelMode(tier: ModelTier) {
        viewModelScope.launch {
            repository.updateProfileFields(currentUserId, mapOf("modelMode" to tier.id))
                .onFailure { toast("Could not switch model.") }
        }
    }

    fun setVoiceCharacter(voice: VoiceCharacter) {
        viewModelScope.launch {
            repository.updateProfileFields(currentUserId, mapOf("voiceCharId" to voice.id))
                .onFailure { toast("Could not save voice.") }
        }
    }

    fun saveSettings(ttsEnabled: Boolean, autoCanvas: Boolean, voiceCharId: String) {
        viewModelScope.launch {
            repository.updateProfileFields(
                currentUserId,
                mapOf(
                    "ttsEnabled" to ttsEnabled,
                    "autoCanvas" to autoCanvas,
                    "voiceCharId" to voiceCharId,
                )
            ).onSuccess {
                toast("Settings saved!")
                _showSettingsDialog.value = false
            }.onFailure {
                toast(it.localizedMessage ?: "Failed to save settings.")
            }
        }
    }

    fun saveCustomDetails(
        aiName: String,
        creator: String,
        userName: String,
        language: String,
    ) {
        viewModelScope.launch {
            repository.updateProfileFields(
                currentUserId,
                mapOf(
                    "aiName" to aiName.trim().ifBlank { "Ziarax" }.take(40),
                    "creator" to creator.trim().ifBlank { "Google" }.take(60),
                    "userName" to userName.trim().take(60),
                    "language" to language.trim().ifBlank { "Auto (match my language)" }.take(40),
                )
            ).onSuccess { toast("Customization saved!") }
                .onFailure { toast("Failed to save customization.") }
        }
    }

    fun updateProfileInfo(displayName: String, handle: String, bio: String, vibe: String) {
        val safeHandle = handle.trim().let { if (it.startsWith("@")) it else "@$it" }.take(40)
        viewModelScope.launch {
            repository.updateProfileFields(
                currentUserId,
                mapOf(
                    "displayName" to displayName.trim().ifBlank { "Ziarax User" }.take(60),
                    "handle" to safeHandle.ifBlank { "@ziarax" },
                    "bio" to bio.trim().take(200),
                    "vibe" to vibe.trim().take(60),
                )
            ).onSuccess { toast("Profile updated!") }
                .onFailure { toast("Could not update profile.") }
        }
    }

    fun toggleQuickVibe() {
        val next = if (profile.value.vibe == "Today's vibe...") "Building cool AI!" else "Today's vibe..."
        viewModelScope.launch {
            repository.updateProfileFields(currentUserId, mapOf("vibe" to next))
        }
    }

    // Q&A Rules
    fun addQaRule(trigger: String, answer: String) {
        if (trigger.isBlank() || answer.isBlank()) return
        viewModelScope.launch {
            repository.addQaRule(currentUserId, trigger, answer)
                .onSuccess { toast("Rule added!") }
                .onFailure { toast(it.localizedMessage ?: "Could not add rule.") }
        }
    }

    fun deleteQaRule(ruleId: String) {
        viewModelScope.launch {
            repository.deleteQaRule(currentUserId, ruleId)
                .onFailure { toast("Could not delete rule.") }
        }
    }

    // Library Prompts
    fun addLibraryPrompt(title: String, text: String, category: String) {
        if (title.isBlank() || text.isBlank()) return
        viewModelScope.launch {
            repository.addLibraryPrompt(currentUserId, title, text, category)
                .onSuccess { toast("Prompt saved to Library!") }
                .onFailure { toast(it.localizedMessage ?: "Could not save prompt.") }
        }
    }

    fun deleteLibraryPrompt(promptId: String) {
        viewModelScope.launch {
            repository.deleteLibraryPrompt(currentUserId, promptId)
                .onFailure { toast("Could not delete prompt.") }
        }
    }

    fun usePrompt(text: String) {
        _composerText.value = text
        _activeTab.value = AppTab.CHAT
    }

    // Chat deletion
    fun deleteChat(chatId: String) {
        viewModelScope.launch {
            repository.deleteChat(currentUserId, chatId)
                .onSuccess {
                    if (_activeChatId.value == chatId) _activeChatId.value = null
                    toast("Chat deleted")
                }
                .onFailure { toast("Could not delete chat.") }
        }
    }

    fun clearAllHistory() {
        val ids = chats.value.map { it.id }
        viewModelScope.launch {
            repository.clearAllChats(currentUserId, ids)
                .onSuccess {
                    _activeChatId.value = null
                    _showSettingsDialog.value = false
                    toast("Chat history cleared")
                }
                .onFailure { toast("Could not clear history.") }
        }
    }

    fun stopGeneration() {
        generationJob?.cancel()
        generationJob = null
        _isGenerating.value = false
    }

    fun sendMessage(
        contentResolver: ContentResolver,
        overrideText: String? = null,
        onSpeakReply: ((String) -> Unit)? = null,
    ) {
        if (_isGenerating.value) return
        val rawText = (overrideText ?: _composerText.value).trim()
        val currentAttachments = _attachments.value
        if (rawText.isEmpty() && currentAttachments.isEmpty()) return

        _activeTab.value = AppTab.CHAT
        _composerText.value = ""
        _attachments.value = emptyList()

        val displayUserText = buildString {
            if (rawText.isNotEmpty()) append(rawText)
            if (currentAttachments.isNotEmpty()) {
                if (isNotEmpty()) append("\n")
                append(currentAttachments.joinToString(" ") { "[${it.kind.name}: ${it.name}]" })
            }
        }

        val currentProfile = profile.value
        val mode = _sessionMode.value
        val tier = MODEL_TIERS.firstOrNull { it.id == currentProfile.modelMode } ?: MODEL_TIERS.last()
        val matchedRule = qaRules.value.firstOrNull { rule ->
            rule.trigger.isNotBlank() && rawText.contains(rule.trigger, ignoreCase = true)
        }

        val historySnapshot = messages.value

        generationJob = viewModelScope.launch {
            _isGenerating.value = true
            _streamingAssistantText.value = ""
            val steps = mutableListOf("Mode: ${mode.label} · ${tier.label}")
            _streamingSteps.value = steps.toList()

            try {
                // Ensure chat document exists
                var chatId = _activeChatId.value
                val newTitle = rawText.ifBlank { currentAttachments.firstOrNull()?.name ?: "New chat" }.take(44)
                if (chatId.isNullOrBlank()) {
                    val created = repository.createChat(currentUserId, newTitle, mode)
                    chatId = created.getOrElse { throw it }
                    _activeChatId.value = chatId
                }

                // Persist user message
                repository.addMessage(currentUserId, chatId, "user", displayUserText)
                    .getOrElse { throw it }

                // Instant custom Q&A rule override
                if (matchedRule != null) {
                    steps.add("Matched custom Q&A rule")
                    _streamingSteps.value = steps.toList()
                    repository.addMessage(currentUserId, chatId, "assistant", matchedRule.answer, steps)
                    repository.updateChatMeta(currentUserId, chatId, (historySnapshot.size + 2).toLong())
                    _streamingAssistantText.value = null
                    _streamingSteps.value = emptyList()
                    if (currentProfile.ttsEnabled) onSpeakReply?.invoke(matchedRule.answer)
                    return@launch
                }

                steps.add("Preparing context & media…")
                _streamingSteps.value = steps.toList()

                val bitmaps = withContext(Dispatchers.IO) {
                    currentAttachments
                        .filter { it.kind == AttachmentKind.IMAGE && it.uri != null }
                        .mapNotNull { decodeScaledBitmap(contentResolver, it.uri!!) }
                }
                val filesText = currentAttachments
                    .filter { it.kind == AttachmentKind.FILE && !it.textContent.isNullOrBlank() }
                    .joinToString("\n\n") { "Attached file (${it.name}):\n```\n${it.textContent}\n```" }

                steps.add("Streaming Gemini response…")
                _streamingSteps.value = steps.toList()

                val reply = aiRepository.streamChatReply(
                    history = historySnapshot,
                    userText = rawText,
                    attachedImages = bitmaps,
                    attachedFilesText = filesText,
                    tier = tier,
                    sessionMode = mode,
                    aiName = currentProfile.aiName.ifBlank { "Ziarax" },
                    creator = currentProfile.creator.ifBlank { "Google" },
                    userName = currentProfile.userName,
                    language = currentProfile.language.ifBlank { "Auto (match my language)" },
                    onPartialText = { partial ->
                        _streamingAssistantText.value = partial
                        if (currentProfile.autoCanvas) {
                            val match = CODE_FENCE_REGEX.find(partial)
                            if (match != null) {
                                val lang = match.groupValues[1].lowercase().ifBlank { "html" }
                                val code = match.groupValues[2].removeSuffix("```")
                                if (lang in setOf("html", "js", "javascript", "css", "python", "kotlin") && code.length > 160) {
                                    _canvasState.value = CanvasState(
                                        isOpen = true,
                                        title = "Canvas · ${lang.uppercase()}",
                                        language = lang,
                                        code = code,
                                        showPreview = false,
                                    )
                                }
                            }
                        }
                    }
                )

                val finalReply = reply.ifBlank { "I didn't receive a response. Please try again." }
                steps.add("Done")
                repository.addMessage(currentUserId, chatId, "assistant", finalReply, steps)
                repository.updateChatMeta(
                    userId = currentUserId,
                    chatId = chatId,
                    messageCount = (historySnapshot.size + 2).toLong(),
                )
                if (currentProfile.ttsEnabled) onSpeakReply?.invoke(finalReply)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI generation timed out", e)
                _errorBanner.value = "Generation timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to send message", e)
                _errorBanner.value = e.localizedMessage ?: "Failed to generate reply."
            } finally {
                _streamingAssistantText.value = null
                _streamingSteps.value = emptyList()
                _isGenerating.value = false
                generationJob = null
            }
        }
    }

    suspend fun generateLiveReply(
        spokenText: String,
        cameraFrame: Bitmap?,
        mode: LiveCallMode,
    ): String {
        val p = profile.value
        return aiRepository.generateLiveVoiceReply(
            spokenText = spokenText,
            cameraFrame = cameraFrame,
            aiName = p.aiName.ifBlank { "Ziarax" },
            creator = p.creator.ifBlank { "Google" },
            language = p.language.ifBlank { "Auto (match my language)" },
            mode = mode,
        )
    }

    fun currentVoiceCharacter(): VoiceCharacter =
        VOICE_CHARACTERS.firstOrNull { it.id == profile.value.voiceCharId } ?: VOICE_CHARACTERS.first()

    fun currentModelTier(): ModelTier =
        MODEL_TIERS.firstOrNull { it.id == profile.value.modelMode } ?: MODEL_TIERS.last()

    private fun decodeScaledBitmap(resolver: ContentResolver, uri: Uri): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            val maxDim = 1280
            var sampleSize = 1
            while (bounds.outWidth / sampleSize > maxDim || bounds.outHeight / sampleSize > maxDim) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val raw = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                ?: return null
            // Re-compress lightly to guarantee payload stays well under 20MB
            val out = ByteArrayOutputStream()
            raw.compress(Bitmap.CompressFormat.JPEG, 82, out)
            val bytes = out.toByteArray()
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: raw
        } catch (e: Exception) {
            Log.e(TAG, "Bitmap decode failed for $uri", e)
            null
        }
    }

    companion object {
        fun newId(): String = UUID.randomUUID().toString()
    }
}
