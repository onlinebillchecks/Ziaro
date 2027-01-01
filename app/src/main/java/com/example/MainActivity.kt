package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOut
import com.example.core.configureAppCheck
import com.example.data.AppTab
import com.example.data.LiveCallMode
import com.example.data.MODEL_TIERS
import com.example.data.SessionMode
import com.example.data.ZiaraxAiRepository
import com.example.data.ZiaraxRepository
import com.example.data.ZiaraxThemeMode
import com.example.ui.MainViewModel
import com.example.ui.components.SettingsDialog
import com.example.ui.components.SwitchAccountSheet
import com.example.ui.components.ZiaraxAdBanner
import com.example.ui.components.ZiaraxDrawerContent
import com.example.ui.components.ZiaraxIntroOverlay
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CanvasPanel
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.CustomizeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.LiveCallScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.ZiaraxAppTheme
import com.example.ui.theme.ZiaraxCyan
import com.example.ui.theme.ZiaraxPink
import com.example.ui.theme.ZiaraxTheme
import com.example.voice.VoiceController
import com.google.android.gms.ads.MobileAds
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must run before any Firebase operation (Auth, Firestore, AI Logic)
        configureAppCheck(this, intent)
        MobileAds.initialize(this) {}
        enableEdgeToEdge()

        setContent {
            ZiaraxRootApp()
        }
    }
}

private fun authStateFlow() = callbackFlow<FirebaseUser?> {
    val auth = Firebase.auth
    val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser) }
    auth.addAuthStateListener(listener)
    trySend(auth.currentUser)
    awaitClose { auth.removeAuthStateListener(listener) }
}

@Composable
private fun ZiaraxRootApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val currentUser by remember { authStateFlow() }.collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
    var introVisible by remember { mutableStateOf(true) }
    var authLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { authError = null },
                onUnauthenticated = {},
                scope = scope,
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val user = currentUser
        if (user == null) {
            ZiaraxAppTheme(themeMode = ZiaraxThemeMode.LIGHT) {
                AuthScreen(
                    isLoading = authLoading,
                    errorMessage = authError,
                    onGoogleSignIn = {
                        authLoading = true
                        authError = null
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                authLoading = false
                                authError = null
                            },
                            onAuthError = { err ->
                                authLoading = false
                                authError = err
                            },
                            onAuthCancelled = {
                                authLoading = false
                            },
                            scope = scope,
                        )
                    },
                )
            }
        } else {
            key(user.uid) {
                ZiaraxAuthenticatedHost(
                    user = user,
                    credentialManager = credentialManager,
                    onReplayIntro = { introVisible = true },
                )
            }
        }

        ZiaraxIntroOverlay(
            visible = introVisible,
            onDismiss = { introVisible = false },
        )
    }
}

@Composable
private fun ZiaraxAuthenticatedHost(
    user: FirebaseUser,
    credentialManager: CredentialManager,
    onReplayIntro: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val viewModel: MainViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY]
                    ?: throw IllegalStateException("Application missing from CreationExtras")
                val repository = ZiaraxRepository(app)
                val aiRepo = ZiaraxAiRepository()
                MainViewModel(
                    repository = repository,
                    aiRepository = aiRepo,
                    currentUserId = user.uid,
                    initialDisplayName = user.displayName ?: "Ziarax User",
                    initialEmail = user.email,
                )
            }
        }
    )

    val voiceController = remember(context) { VoiceController(context) }
    DisposableEffect(voiceController) {
        onDispose { voiceController.release() }
    }

    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val chats by viewModel.chats.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val qaRules by viewModel.qaRules.collectAsStateWithLifecycle()
    val libraryPrompts by viewModel.libraryPrompts.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val activeChatId by viewModel.activeChatId.collectAsStateWithLifecycle()
    val sessionMode by viewModel.sessionMode.collectAsStateWithLifecycle()
    val composerText by viewModel.composerText.collectAsStateWithLifecycle()
    val attachments by viewModel.attachments.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isGenerating.collectAsStateWithLifecycle()
    val streamingText by viewModel.streamingAssistantText.collectAsStateWithLifecycle()
    val streamingSteps by viewModel.streamingSteps.collectAsStateWithLifecycle()
    val canvasState by viewModel.canvasState.collectAsStateWithLifecycle()
    val liveCallMode by viewModel.liveCallMode.collectAsStateWithLifecycle()
    val showSettings by viewModel.showSettingsDialog.collectAsStateWithLifecycle()
    val showSwitchAccount by viewModel.showSwitchAccountSheet.collectAsStateWithLifecycle()
    val errorBanner by viewModel.errorBanner.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val themeMode = ZiaraxThemeMode.fromId(profile.theme)

    BackHandler(enabled = activeTab != AppTab.CHAT && !canvasState.isOpen && liveCallMode == null) {
        viewModel.selectTab(AppTab.CHAT)
    }

    val copyToClipboard: (String) -> Unit = { text ->
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("Ziarax", text))
        viewModel.toast("Copied to clipboard")
    }

    val shareText: (String) -> Unit = { text ->
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(sendIntent, "Share from Ziarax"))
    }

    ZiaraxAppTheme(themeMode = themeMode) {
        val palette = ZiaraxTheme.palette

        Box(modifier = Modifier.fillMaxSize()) {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ZiaraxDrawerContent(
                        chats = chats,
                        activeChatId = activeChatId,
                        onClose = { scope.launch { drawerState.close() } },
                        onNewChat = {
                            scope.launch { drawerState.close() }
                            viewModel.startNewChat()
                        },
                        onProfile = {
                            scope.launch { drawerState.close() }
                            viewModel.selectTab(AppTab.PROFILE)
                        },
                        onSwitchAccount = {
                            scope.launch { drawerState.close() }
                            viewModel.openSwitchAccount()
                        },
                        onCustomize = {
                            scope.launch { drawerState.close() }
                            viewModel.selectTab(AppTab.CUSTOMIZE)
                        },
                        onSettings = {
                            scope.launch { drawerState.close() }
                            viewModel.openSettings()
                        },
                        onReplayIntro = {
                            scope.launch { drawerState.close() }
                            onReplayIntro()
                        },
                        onOpenChat = { id ->
                            scope.launch { drawerState.close() }
                            viewModel.openChat(id)
                        },
                        onDeleteChat = { id -> viewModel.deleteChat(id) },
                    )
                },
            ) {
                Scaffold(
                    containerColor = palette.bgMain,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        ZiaraxTopBar(
                            aiName = profile.aiName.ifBlank { "Ziarax" },
                            currentModelLabel = viewModel.currentModelTier().label,
                            sessionMode = sessionMode,
                            themeMode = themeMode,
                            onNewChat = { viewModel.startNewChat() },
                            onSelectModel = { viewModel.setModelMode(it) },
                            onToggleSessionMode = { mode -> viewModel.setSessionMode(mode) },
                            onToggleCanvas = { viewModel.toggleCanvas() },
                            onCycleTheme = { viewModel.cycleTheme() },
                            onProfileClick = { viewModel.selectTab(AppTab.PROFILE) },
                            onMenuClick = { scope.launch { drawerState.open() } },
                        )
                    },
                    bottomBar = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(palette.bgCard)
                                .navigationBarsPadding(),
                        ) {
                            ZiaraxAdBanner()
                            HorizontalDivider(color = palette.border)
                            ZiaraxBottomNavBar(
                                activeTab = activeTab,
                                onSelectTab = { viewModel.selectTab(it) },
                                onLiveVideoClick = { viewModel.openLiveCall(LiveCallMode.CAMERA) },
                            )
                        }
                    },
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    ) {
                        AnimatedVisibility(visible = !errorBanner.isNullOrBlank()) {
                            Surface(
                                color = palette.accentSoft,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = errorBanner.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.accentText,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(onClick = { viewModel.dismissError() }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = "Dismiss error",
                                            tint = palette.accentText,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }

                        when (activeTab) {
                            AppTab.CHAT -> ChatScreen(
                                messages = messages,
                                composerText = composerText,
                                attachments = attachments,
                                sessionMode = sessionMode,
                                isGenerating = isGenerating,
                                streamingText = streamingText,
                                streamingSteps = streamingSteps,
                                aiName = profile.aiName.ifBlank { "Ziarax" },
                                voiceController = voiceController,
                                onComposerChange = viewModel::setComposerText,
                                onAddAttachment = viewModel::addAttachment,
                                onRemoveAttachment = viewModel::removeAttachment,
                                onSend = { overrideText ->
                                    viewModel.sendMessage(
                                        contentResolver = context.contentResolver,
                                        overrideText = overrideText,
                                        onSpeakReply = { reply ->
                                            voiceController.speak(reply, viewModel.currentVoiceCharacter())
                                        },
                                    )
                                },
                                onStop = viewModel::stopGeneration,
                                onOpenCanvas = { code, lang -> viewModel.openCanvas(code, lang) },
                                onOpenEmptyCanvas = { viewModel.openCanvas(canvasState.code, canvasState.language) },
                                onOpenLiveCall = viewModel::openLiveCall,
                                onOpenAccount = { viewModel.selectTab(AppTab.PROFILE) },
                                onCopyText = copyToClipboard,
                                onSpeakText = { text ->
                                    voiceController.speak(text, viewModel.currentVoiceCharacter())
                                },
                                onShareText = shareText,
                                onToast = viewModel::toast,
                            )

                            AppTab.LIBRARY -> LibraryScreen(
                                prompts = libraryPrompts,
                                onAddPrompt = viewModel::addLibraryPrompt,
                                onUsePrompt = viewModel::usePrompt,
                                onDeletePrompt = viewModel::deleteLibraryPrompt,
                            )

                            AppTab.CUSTOMIZE -> CustomizeScreen(
                                profile = profile,
                                qaRules = qaRules,
                                onSaveDetails = viewModel::saveCustomDetails,
                                onAddRule = viewModel::addQaRule,
                                onDeleteRule = viewModel::deleteQaRule,
                                onSelectVoice = viewModel::setVoiceCharacter,
                                onPreviewVoice = { vc -> voiceController.speak(vc.sample, vc) },
                                onSelectTheme = viewModel::setTheme,
                            )

                            AppTab.PROFILE -> ProfileScreen(
                                profile = profile,
                                email = user.email,
                                chats = chats,
                                savedCount = libraryPrompts.size,
                                rulesCount = qaRules.size,
                                onToggleQuickVibe = viewModel::toggleQuickVibe,
                                onUpdateProfile = viewModel::updateProfileInfo,
                                onShareProfile = {
                                    shareText("Check out ${profile.displayName} (${profile.handle}) on Ziarax AI!")
                                },
                                onSwitchAccount = viewModel::openSwitchAccount,
                                onOpenChat = viewModel::openChat,
                                onDeleteChat = viewModel::deleteChat,
                            )
                        }
                    }
                }
            }

            // Fullscreen Canvas overlay
            if (canvasState.isOpen) {
                CanvasPanel(
                    state = canvasState,
                    onCodeChange = viewModel::setCanvasCode,
                    onTogglePreview = viewModel::setCanvasPreview,
                    onCopy = { copyToClipboard(canvasState.code) },
                    onShare = { shareText(canvasState.code) },
                    onClose = viewModel::closeCanvas,
                )
            }

            // Fullscreen Live Voice / Video Call overlay
            val activeLiveMode = liveCallMode
            if (activeLiveMode != null) {
                LiveCallScreen(
                    initialMode = activeLiveMode,
                    aiName = profile.aiName.ifBlank { "Ziarax" },
                    voiceChar = viewModel.currentVoiceCharacter(),
                    voiceController = voiceController,
                    onGenerateLiveReply = viewModel::generateLiveReply,
                    onEndCall = viewModel::closeLiveCall,
                )
            }

            if (showSettings) {
                SettingsDialog(
                    profile = profile,
                    onDismiss = viewModel::closeSettings,
                    onSave = viewModel::saveSettings,
                    onClearHistory = viewModel::clearAllHistory,
                )
            }

            if (showSwitchAccount) {
                SwitchAccountSheet(
                    profile = profile,
                    email = user.email,
                    onDismiss = viewModel::closeSwitchAccount,
                    onSignOutAndSwitch = {
                        viewModel.closeSwitchAccount()
                        signOut(
                            credentialManager = credentialManager,
                            scope = scope,
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun ZiaraxTopBar(
    aiName: String,
    currentModelLabel: String,
    sessionMode: SessionMode,
    themeMode: ZiaraxThemeMode,
    onNewChat: () -> Unit,
    onSelectModel: (com.example.data.ModelTier) -> Unit,
    onToggleSessionMode: (SessionMode) -> Unit,
    onToggleCanvas: () -> Unit,
    onCycleTheme: () -> Unit,
    onProfileClick: () -> Unit,
    onMenuClick: () -> Unit,
) {
    val palette = ZiaraxTheme.palette
    var modelMenuOpen by remember { mutableStateOf(false) }

    Surface(
        color = palette.bgCard,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onNewChat,
                    modifier = Modifier.testTag("topbar_new_chat_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "New chat",
                        tint = palette.textPrimary,
                    )
                }

                Box {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { modelMenuOpen = true }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("topbar_model_picker"),
                    ) {
                        Column {
                            Text(
                                text = aiName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = currentModelLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted,
                            )
                        }
                        Icon(
                            imageVector = Icons.Outlined.KeyboardArrowDown,
                            contentDescription = "Select model",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    DropdownMenu(
                        expanded = modelMenuOpen,
                        onDismissRequest = { modelMenuOpen = false },
                        containerColor = palette.bgCard,
                    ) {
                        MODEL_TIERS.forEach { tier ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(
                                            text = tier.label,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.textPrimary,
                                        )
                                        Text(
                                            text = tier.description,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textMuted,
                                        )
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.AutoAwesome,
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                onClick = {
                                    modelMenuOpen = false
                                    onSelectModel(tier)
                                },
                            )
                        }
                    }
                }

                Spacer(Modifier.weight(1f))

                // Chat / Task pill toggle
                Surface(
                    shape = CircleShape,
                    color = palette.bgSurface,
                    modifier = Modifier
                        .border(1.dp, palette.border, CircleShape)
                        .testTag("topbar_mode_toggle"),
                ) {
                    Row(modifier = Modifier.padding(2.dp)) {
                        SessionMode.entries.forEach { mode ->
                            val selected = sessionMode == mode
                            Surface(
                                onClick = { onToggleSessionMode(mode) },
                                shape = CircleShape,
                                color = if (selected) palette.accentSoft else Color.Transparent,
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) palette.accentText else palette.textSecondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onToggleCanvas,
                    modifier = Modifier.testTag("topbar_canvas_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Code,
                        contentDescription = "Toggle Canvas",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }

                IconButton(
                    onClick = onCycleTheme,
                    modifier = Modifier.testTag("topbar_theme_button"),
                ) {
                    Icon(
                        imageVector = when (themeMode) {
                            ZiaraxThemeMode.LIGHT -> Icons.Outlined.LightMode
                            ZiaraxThemeMode.DARK -> Icons.Outlined.DarkMode
                            ZiaraxThemeMode.GOLD -> Icons.Outlined.Palette
                        },
                        contentDescription = "Cycle theme",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }

                IconButton(
                    onClick = onProfileClick,
                    modifier = Modifier.testTag("topbar_avatar_button"),
                ) {
                    Image(
                        painter = painterResource(R.drawable.ziarax_logo),
                        contentDescription = "Profile",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .border(1.dp, palette.border, CircleShape),
                    )
                }

                IconButton(
                    onClick = onMenuClick,
                    modifier = Modifier.testTag("topbar_menu_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Menu,
                        contentDescription = "Open menu",
                        tint = palette.textPrimary,
                    )
                }
            }
            HorizontalDivider(color = palette.border)
        }
    }
}

@Composable
private fun ZiaraxBottomNavBar(
    activeTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    onLiveVideoClick: () -> Unit,
) {
    val palette = ZiaraxTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BottomNavItem(
            icon = Icons.Outlined.Home,
            label = "Home",
            selected = activeTab == AppTab.CHAT,
            tag = "nav_home_button",
            onClick = { onSelectTab(AppTab.CHAT) },
        )
        BottomNavItem(
            icon = Icons.Outlined.Bookmarks,
            label = "Library",
            selected = activeTab == AppTab.LIBRARY,
            tag = "nav_library_button",
            onClick = { onSelectTab(AppTab.LIBRARY) },
        )

                // TikTok-inspired gradient Live Video create button (48dp touch target)
                Box(
                    modifier = Modifier
                        .width(56.dp)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onLiveVideoClick)
                        .testTag("nav_live_video_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .width(54.dp)
                            .height(34.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(Brush.horizontalGradient(listOf(ZiaraxCyan, ZiaraxPink))),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(44.dp)
                                .height(30.dp)
                                .background(palette.bgCard, RoundedCornerShape(9.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Start live video call",
                                tint = palette.textPrimary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }

        BottomNavItem(
            icon = Icons.Outlined.Tune,
            label = "Customize",
            selected = activeTab == AppTab.CUSTOMIZE,
            tag = "nav_customize_button",
            onClick = { onSelectTab(AppTab.CUSTOMIZE) },
        )
        BottomNavItem(
            icon = Icons.Outlined.PersonOutline,
            label = "Profile",
            selected = activeTab == AppTab.PROFILE,
            tag = "nav_profile_button",
            onClick = { onSelectTab(AppTab.PROFILE) },
        )
    }
}

@Composable
private fun BottomNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    val palette = ZiaraxTheme.palette
    val color = if (selected) palette.accent else palette.textMuted
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag(tag),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = color,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = color,
        )
    }
}
