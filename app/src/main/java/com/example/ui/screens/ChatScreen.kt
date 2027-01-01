package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AttachmentItem
import com.example.data.AttachmentKind
import com.example.data.ChatMessage
import com.example.data.LiveCallMode
import com.example.data.SessionMode
import com.example.ui.MainViewModel
import com.example.ui.components.MarkdownMessageText
import com.example.ui.components.StoryActionRow
import com.example.ui.theme.ZiaraxTheme
import com.example.voice.VoiceController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader

private val SUGGESTIONS = listOf(
    "Build a neon calculator in Canvas",
    "Explain quantum computing simply",
    "Write a catchy Roman Urdu poem",
    "Design a daily workout plan",
)

@Composable
fun ChatScreen(
    messages: List<ChatMessage>,
    composerText: String,
    attachments: List<AttachmentItem>,
    sessionMode: SessionMode,
    isGenerating: Boolean,
    streamingText: String?,
    streamingSteps: List<String>,
    aiName: String,
    voiceController: VoiceController,
    onComposerChange: (String) -> Unit,
    onAddAttachment: (AttachmentItem) -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onSend: (String?) -> Unit,
    onStop: () -> Unit,
    onOpenCanvas: (code: String, language: String) -> Unit,
    onOpenEmptyCanvas: () -> Unit,
    onOpenLiveCall: (LiveCallMode) -> Unit,
    onOpenAccount: () -> Unit,
    onCopyText: (String) -> Unit,
    onSpeakText: (String) -> Unit,
    onShareText: (String) -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = ZiaraxTheme.palette
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var isDictating by remember { mutableStateOf(false) }
    var dictationSeconds by remember { mutableIntStateOf(0) }

    val startDictation = {
        isDictating = true
        dictationSeconds = 0
        voiceController.startListening(
            onPartial = { partial -> onComposerChange(partial) },
            onFinal = { finalText ->
                isDictating = false
                if (finalText.isNotBlank()) onComposerChange(finalText)
            },
            onError = { err ->
                isDictating = false
                onToast(err)
            },
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startDictation()
        else onToast("Microphone permission is needed for voice input.")
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onAddAttachment(
                AttachmentItem(
                    id = MainViewModel.newId(),
                    name = queryDisplayName(context, uri) ?: "Image",
                    kind = AttachmentKind.IMAGE,
                    uri = uri,
                )
            )
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val fileName = queryDisplayName(context, uri) ?: "Document"
                val content = withContext(Dispatchers.IO) {
                    readTextSnippet(context, uri)
                }
                onAddAttachment(
                    AttachmentItem(
                        id = MainViewModel.newId(),
                        name = fileName,
                        kind = AttachmentKind.FILE,
                        uri = uri,
                        textContent = content,
                    )
                )
            }
        }
    }

    LaunchedEffect(isDictating) {
        if (isDictating) {
            while (isDictating) {
                delay(1000L)
                dictationSeconds += 1
            }
        }
    }

    LaunchedEffect(messages.size, streamingText?.length) {
        val totalItems = messages.size + if (isGenerating) 1 else 0
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bgMain),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 780.dp),
        ) {
            if (messages.isEmpty() && !isGenerating) {
                WelcomeHero(
                    aiName = aiName,
                    onLiveVideo = { onOpenLiveCall(LiveCallMode.CAMERA) },
                    onCanvas = onOpenEmptyCanvas,
                    onVoiceCall = { onOpenLiveCall(LiveCallMode.VOICE) },
                    onAccount = onOpenAccount,
                    onSuggestionClick = { suggestion ->
                        onComposerChange(suggestion)
                        onSend(suggestion)
                    },
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    items(messages, key = { it.id }) { msg ->
                        if (msg.role == "user") {
                            UserMessageBubble(text = msg.text)
                        } else {
                            AssistantMessageBubble(
                                text = msg.text,
                                steps = msg.steps,
                                isStreaming = false,
                                onCopy = { onCopyText(msg.text) },
                                onCopyCode = onCopyText,
                                onSpeak = { onSpeakText(msg.text) },
                                onShare = { onShareText(msg.text) },
                                onOpenCanvas = onOpenCanvas,
                            )
                        }
                    }

                    if (isGenerating) {
                        item(key = "streaming_assistant") {
                            AssistantMessageBubble(
                                text = streamingText.orEmpty(),
                                steps = streamingSteps,
                                isStreaming = true,
                                onCopy = {},
                                onCopyCode = onCopyText,
                                onSpeak = {},
                                onShare = {},
                                onOpenCanvas = onOpenCanvas,
                            )
                        }
                    }

                    item(key = "ai_disclaimer") {
                        Text(
                            text = "$aiName can make mistakes. Verify important details.",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 8.dp),
                        )
                    }
                }
            }
        }

        // Composer dock
        Surface(
            color = palette.bgMain,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 780.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Attachments preview row
                AnimatedVisibility(visible = attachments.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        attachments.forEach { item ->
                            AttachmentChip(
                                item = item,
                                onRemove = { onRemoveAttachment(item.id) },
                            )
                        }
                    }
                }

                // Voice dictation bar
                AnimatedVisibility(visible = isDictating) {
                    DictationBar(
                        seconds = dictationSeconds,
                        onStop = {
                            voiceController.stopListening()
                            isDictating = false
                        },
                    )
                }

                // Main input pill
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = palette.bgComposer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, palette.border, RoundedCornerShape(24.dp)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 4.dp),
                    ) {
                        BasicTextField(
                            value = composerText,
                            onValueChange = onComposerChange,
                            textStyle = TextStyle(
                                fontSize = 15.sp,
                                lineHeight = 22.sp,
                                color = palette.textPrimary,
                            ),
                            cursorBrush = SolidColor(palette.accent),
                            maxLines = 5,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 8.dp, bottom = 6.dp)
                                .testTag("chat_composer_input"),
                            decorationBox = { inner ->
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    if (composerText.isEmpty()) {
                                        Text(
                                            text = if (sessionMode == SessionMode.TASK) {
                                                "Describe a task or app to build…"
                                            } else {
                                                "Ask $aiName anything…"
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = palette.textMuted,
                                        )
                                    }
                                    inner()
                                }
                            },
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.testTag("attach_image_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Image,
                                    contentDescription = "Attach photo",
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            IconButton(
                                onClick = {
                                    filePickerLauncher.launch(
                                        arrayOf("text/*", "application/json", "application/javascript", "*/*")
                                    )
                                },
                                modifier = Modifier.testTag("attach_file_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AttachFile,
                                    contentDescription = "Attach file",
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            IconButton(
                                onClick = { onOpenLiveCall(LiveCallMode.CAMERA) },
                                modifier = Modifier.testTag("composer_live_video_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Videocam,
                                    contentDescription = "Start live video call",
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                            IconButton(
                                onClick = onOpenEmptyCanvas,
                                modifier = Modifier.testTag("composer_canvas_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Code,
                                    contentDescription = "Open Canvas",
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }

                            Spacer(Modifier.weight(1f))

                            IconButton(
                                onClick = {
                                    if (isDictating) {
                                        voiceController.stopListening()
                                        isDictating = false
                                    } else {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context, Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) startDictation()
                                        else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                },
                                modifier = Modifier.testTag("composer_mic_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Mic,
                                    contentDescription = "Voice dictation",
                                    tint = if (isDictating) palette.accent else palette.textSecondary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }

                            if (isGenerating) {
                                IconButton(
                                    onClick = onStop,
                                    modifier = Modifier.testTag("composer_stop_button"),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .background(palette.textPrimary, CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Stop,
                                            contentDescription = "Stop generating",
                                            tint = palette.bgMain,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            } else if (composerText.isBlank() && attachments.isEmpty()) {
                                IconButton(
                                    onClick = { onOpenLiveCall(LiveCallMode.VOICE) },
                                    modifier = Modifier.testTag("composer_live_voice_button"),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .background(palette.accent, CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.GraphicEq,
                                            contentDescription = "Start live voice call",
                                            tint = Color.White,
                                            modifier = Modifier.size(19.dp),
                                        )
                                    }
                                }
                            } else {
                                IconButton(
                                    onClick = { onSend(null) },
                                    modifier = Modifier.testTag("composer_send_button"),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .background(palette.accent, CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Send,
                                            contentDescription = "Send message",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeHero(
    aiName: String,
    onLiveVideo: () -> Unit,
    onCanvas: () -> Unit,
    onVoiceCall: () -> Unit,
    onAccount: () -> Unit,
    onSuggestionClick: (String) -> Unit,
) {
    val palette = ZiaraxTheme.palette
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        StoryActionRow(
            onLiveVideo = onLiveVideo,
            onCanvas = onCanvas,
            onVoiceCall = onVoiceCall,
            onAccount = onAccount,
        )

        Spacer(Modifier.height(24.dp))

        Text(
            text = "Ask $aiName anything",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Chat, build interactive apps in Canvas, or start a live voice & video call.",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(22.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SUGGESTIONS.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    pair.forEach { text ->
                        Surface(
                            onClick = { onSuggestionClick(text) },
                            shape = RoundedCornerShape(16.dp),
                            color = palette.bgSurface,
                            modifier = Modifier
                                .weight(1f)
                                .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                                .testTag("suggestion_chip"),
                        ) {
                            Text(
                                text = text,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = palette.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UserMessageBubble(text: String) {
    val palette = ZiaraxTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
    ) {
        Surface(
            color = palette.userBubble,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 6.dp),
            modifier = Modifier.widthIn(max = 320.dp),
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                color = palette.textUserBubble,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
            )
        }
    }
}

@Composable
private fun AssistantMessageBubble(
    text: String,
    steps: List<String>,
    isStreaming: Boolean,
    onCopy: () -> Unit,
    onCopyCode: (String) -> Unit,
    onSpeak: () -> Unit,
    onShare: () -> Unit,
    onOpenCanvas: (code: String, language: String) -> Unit,
) {
    val palette = ZiaraxTheme.palette
    var stepsExpanded by remember { mutableStateOf(isStreaming) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Image(
            painter = painterResource(R.drawable.ziarax_logo),
            contentDescription = "Ziarax avatar",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .border(1.dp, palette.border, CircleShape),
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (steps.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.bgThink,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                        .clickable { stepsExpanded = !stepsExpanded },
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (isStreaming) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = palette.accent,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Text(
                                text = if (isStreaming) steps.last() else "Completed · ${steps.size} steps",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textSecondary,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                imageVector = if (stepsExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = if (stepsExpanded) "Collapse steps" else "Expand steps",
                                tint = palette.textMuted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        AnimatedVisibility(visible = stepsExpanded) {
                            Column(
                                modifier = Modifier.padding(top = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                steps.forEach { step ->
                                    Text(
                                        text = "• $step",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textMuted,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (text.isNotBlank()) {
                MarkdownMessageText(
                    markdown = text,
                    onCopyCode = onCopyCode,
                    onOpenCanvas = onOpenCanvas,
                )
            } else if (isStreaming) {
                Text(
                    text = "Thinking…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textMuted,
                )
            }

            if (!isStreaming && text.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier.testTag("message_copy_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = "Copy reply",
                            tint = palette.textMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(
                        onClick = onSpeak,
                        modifier = Modifier.testTag("message_speak_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.VolumeUp,
                            contentDescription = "Speak reply",
                            tint = palette.textMuted,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    IconButton(
                        onClick = onShare,
                        modifier = Modifier.testTag("message_share_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = "Share reply",
                            tint = palette.textMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AttachmentChip(
    item: AttachmentItem,
    onRemove: () -> Unit,
) {
    val palette = ZiaraxTheme.palette
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.bgSurface,
        modifier = Modifier.border(1.dp, palette.border, RoundedCornerShape(12.dp)),
    ) {
        Row(
            modifier = Modifier.padding(start = 6.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (item.kind == AttachmentKind.IMAGE && item.uri != null) {
                AsyncImage(
                    model = item.uri,
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp)),
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.Description,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(20.dp),
                )
            }
            Text(
                text = item.name,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 120.dp),
            )
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Remove attachment",
                    tint = palette.textMuted,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun DictationBar(
    seconds: Int,
    onStop: () -> Unit,
) {
    val palette = ZiaraxTheme.palette
    val transition = rememberInfiniteTransition(label = "wave")
    val pulse by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),
        label = "pulse",
    )
    val mins = seconds / 60
    val secs = seconds % 60

    Surface(
        shape = CircleShape,
        color = palette.accentSoft,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, palette.accent.copy(alpha = 0.4f), CircleShape),
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf(10f, 18f, 14f, 20f, 12f).forEachIndexed { idx, base ->
                    val factor = if (idx % 2 == 0) pulse else (1.4f - pulse)
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height((base * factor).dp)
                            .background(palette.accent, CircleShape)
                    )
                }
            }
            Text(
                text = "Listening… %d:%02d".format(mins, secs),
                style = MaterialTheme.typography.labelMedium,
                color = palette.accentText,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onStop) {
                Icon(
                    imageVector = Icons.Outlined.Stop,
                    contentDescription = "Stop listening",
                    tint = palette.accentText,
                )
            }
        }
    }
}

private fun queryDisplayName(context: android.content.Context, uri: Uri): String? {
    return try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    } catch (_: Exception) {
        null
    }
}

private fun readTextSnippet(context: android.content.Context, uri: Uri): String? {
    return try {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BufferedReader(InputStreamReader(stream)).use { reader ->
                val buf = CharArray(12000)
                val read = reader.read(buf)
                if (read > 0) String(buf, 0, read) else null
            }
        }
    } catch (_: Exception) {
        null
    }
}
