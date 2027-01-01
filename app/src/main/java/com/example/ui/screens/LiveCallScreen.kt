package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CallEnd
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.VideocamOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.LiveCallMode
import com.example.data.VoiceCharacter
import com.example.ui.theme.ZiaraxCyan
import com.example.ui.theme.ZiaraxPink
import com.example.ui.theme.ZiaraxViolet
import com.example.voice.VoiceController
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val TAG = "LiveCallScreen"

@Composable
fun LiveCallScreen(
    initialMode: LiveCallMode,
    aiName: String,
    voiceChar: VoiceCharacter,
    voiceController: VoiceController,
    onGenerateLiveReply: suspend (spokenText: String, cameraFrame: Bitmap?, mode: LiveCallMode) -> String,
    onEndCall: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onEndCall)

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var activeMode by remember { mutableStateOf(initialMode) }
    var isMuted by remember { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var statusText by remember { mutableStateOf("Listening…") }
    var captionText by remember { mutableStateOf("Say hello to $aiName") }
    var isSpeaking by remember { mutableStateOf(false) }
    var isThinking by remember { mutableStateOf(false) }
    var callActive by remember { mutableStateOf(true) }

    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasAudioPermission = result[Manifest.permission.RECORD_AUDIO] ?: hasAudioPermission
        hasCameraPermission = result[Manifest.permission.CAMERA] ?: hasCameraPermission
    }

    LaunchedEffect(Unit) {
        val toRequest = buildList {
            if (!hasAudioPermission) add(Manifest.permission.RECORD_AUDIO)
            if (activeMode == LiveCallMode.CAMERA && !hasCameraPermission) add(Manifest.permission.CAMERA)
        }
        if (toRequest.isNotEmpty()) {
            permissionLauncher.launch(toRequest.toTypedArray())
        }
    }

    fun captureScaledFrame(): Bitmap? {
        if (activeMode != LiveCallMode.CAMERA) return null
        val bmp = try {
            previewViewRef?.bitmap
        } catch (_: Exception) {
            null
        } ?: return null
        val maxDim = 640
        val scale = minOf(1f, maxDim.toFloat() / maxOf(bmp.width, bmp.height).coerceAtLeast(1))
        return if (scale < 1f) {
            Bitmap.createScaledBitmap(bmp, (bmp.width * scale).toInt(), (bmp.height * scale).toInt(), true)
        } else bmp
    }

    lateinit var startTurnListening: () -> Unit

    startTurnListening = {
        if (!callActive || isMuted || !hasAudioPermission || isSpeaking || isThinking) {
            statusText = if (isMuted) "Muted" else if (!hasAudioPermission) "Allow microphone" else statusText
        } else {
            statusText = "Listening…"
            voiceController.startListening(
                onPartial = { partial -> captionText = partial },
                onFinal = { finalText ->
                    if (!callActive) return@startListening
                    if (finalText.isBlank()) {
                        scope.launch {
                            delay(400L)
                            if (callActive && !isMuted) startTurnListening()
                        }
                        return@startListening
                    }
                    captionText = "You: $finalText"
                    statusText = "Thinking…"
                    isThinking = true
                    val frame = captureScaledFrame()
                    scope.launch {
                        try {
                            val reply = onGenerateLiveReply(finalText, frame, activeMode)
                            if (!callActive) return@launch
                            isThinking = false
                            isSpeaking = true
                            statusText = "$aiName speaking…"
                            captionText = reply
                            voiceController.speak(reply, voiceChar) {
                                scope.launch {
                                    isSpeaking = false
                                    if (callActive && !isMuted) {
                                        delay(250L)
                                        startTurnListening()
                                    }
                                }
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            Log.e(TAG, "Live reply failed", e)
                            isThinking = false
                            isSpeaking = false
                            statusText = "Tap mic to retry"
                            captionText = e.localizedMessage ?: "Couldn't reach AI."
                        }
                    }
                },
                onError = { msg ->
                    if (!callActive) return@startListening
                    statusText = msg
                    scope.launch {
                        delay(1200L)
                        if (callActive && !isMuted && !isSpeaking && !isThinking) {
                            startTurnListening()
                        }
                    }
                },
            )
        }
    }

    LaunchedEffect(hasAudioPermission, isMuted) {
        if (hasAudioPermission && !isMuted && callActive && !isSpeaking && !isThinking) {
            delay(350L)
            startTurnListening()
        } else if (isMuted) {
            voiceController.stopListening()
            statusText = "Muted"
        }
    }

    LaunchedEffect(Unit) {
        while (callActive) {
            delay(1000L)
            elapsedSeconds += 1
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            callActive = false
            voiceController.stopListening()
            voiceController.stopSpeaking()
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "orb")
    val orbScale by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = if (isSpeaking) 1.18f else if (isThinking) 1.08f else 1.02f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "orbScale",
    )

    val mins = elapsedSeconds / 60
    val secs = elapsedSeconds % 60

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF07070B)),
    ) {
        // Background stage: CameraX preview when CAMERA mode + permission granted
        if (activeMode == LiveCallMode.CAMERA && hasCameraPermission) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    val pv = PreviewView(ctx).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }
                    previewViewRef = pv
                    val future = ProcessCameraProvider.getInstance(ctx)
                    future.addListener({
                        try {
                            val provider = future.get()
                            val preview = Preview.Builder().build().also {
                                it.setSurfaceProvider(pv.surfaceProvider)
                            }
                            val selector = if (provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
                                CameraSelector.DEFAULT_FRONT_CAMERA
                            } else {
                                CameraSelector.DEFAULT_BACK_CAMERA
                            }
                            provider.unbindAll()
                            provider.bindToLifecycle(lifecycleOwner, selector, preview)
                        } catch (e: Exception) {
                            Log.e(TAG, "CameraX bind failed", e)
                        }
                    }, ContextCompat.getMainExecutor(ctx))
                    pv
                },
            )
            // Subtle dark scrim for readable captions
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.55f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.72f),
                            )
                        )
                    )
            )
        } else {
            // Glowing animated voice orb
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(210.dp)
                        .scale(orbScale)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    ZiaraxCyan.copy(alpha = 0.85f),
                                    ZiaraxViolet.copy(alpha = 0.72f),
                                    ZiaraxPink.copy(alpha = 0.35f),
                                    Color.Transparent,
                                )
                            ),
                            CircleShape,
                        )
                )
                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .scale(orbScale)
                        .background(
                            Brush.linearGradient(listOf(ZiaraxPink, ZiaraxViolet, ZiaraxCyan)),
                            CircleShape,
                        )
                        .border(2.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                )
            }
        }

        // Top HUD
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 18.dp, start = 20.dp, end = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.45f),
                shape = CircleShape,
            ) {
                Text(
                    text = "$aiName Live · %d:%02d".format(mins, secs),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.85f),
            )
        }

        // Bottom caption + controls dock
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.55f),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = captionText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                )
            }

            Spacer(Modifier.height(24.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(26.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = {
                        if (activeMode == LiveCallMode.CAMERA) {
                            activeMode = LiveCallMode.VOICE
                        } else {
                            activeMode = LiveCallMode.CAMERA
                            if (!hasCameraPermission) {
                                permissionLauncher.launch(arrayOf(Manifest.permission.CAMERA))
                            }
                        }
                    },
                    modifier = Modifier
                        .size(60.dp)
                        .background(Color.White.copy(alpha = 0.16f), CircleShape)
                        .testTag("live_toggle_video_button"),
                ) {
                    Icon(
                        imageVector = if (activeMode == LiveCallMode.CAMERA) Icons.Outlined.Videocam else Icons.Outlined.VideocamOff,
                        contentDescription = if (activeMode == LiveCallMode.CAMERA) "Turn off camera" else "Turn on camera",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp),
                    )
                }

                IconButton(
                    onClick = {
                        isMuted = !isMuted
                        if (isMuted) {
                            voiceController.stopListening()
                            voiceController.stopSpeaking()
                            isSpeaking = false
                        }
                    },
                    modifier = Modifier
                        .size(60.dp)
                        .background(
                            if (isMuted) Color.White else Color.White.copy(alpha = 0.16f),
                            CircleShape,
                        )
                        .testTag("live_toggle_mute_button"),
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.Outlined.MicOff else Icons.Outlined.Mic,
                        contentDescription = if (isMuted) "Unmute microphone" else "Mute microphone",
                        tint = if (isMuted) Color.Black else Color.White,
                        modifier = Modifier.size(26.dp),
                    )
                }

                IconButton(
                    onClick = {
                        callActive = false
                        voiceController.stopListening()
                        voiceController.stopSpeaking()
                        onEndCall()
                    },
                    modifier = Modifier
                        .size(64.dp)
                        .background(ZiaraxPink, CircleShape)
                        .testTag("live_end_call_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CallEnd,
                        contentDescription = "End live call",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
        }
    }
}
