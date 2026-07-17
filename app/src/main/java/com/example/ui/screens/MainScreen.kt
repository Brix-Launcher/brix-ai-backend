package com.example.ui.screens

import com.example.BuildConfig

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.*
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.ChatViewModel
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun MainScreen(viewModel: ChatViewModel) {
    val themeMode by viewModel.themeMode.collectAsState()
    val fontSizeMode by viewModel.fontSize.collectAsState()
    val launchState by viewModel.launchState.collectAsState()

    var activeOverlay by remember { mutableStateOf<ActiveScreen>(ActiveScreen.Chat) }

    ThemeWrapper(isDark = themeMode == "Dark") {
        Crossfade(targetState = launchState, label = "AppLaunchTransition") { state ->
            when (state) {
                is ChatViewModel.AppLaunchState.Splash -> {
                    SplashScreen()
                }
                is ChatViewModel.AppLaunchState.Onboarding -> {
                    OnboardingScreen(onFinished = { viewModel.completeOnboarding() })
                }
                is ChatViewModel.AppLaunchState.GuestChoice -> {
                    GuestChoiceScreen(viewModel = viewModel)
                }
                is ChatViewModel.AppLaunchState.MainApp -> {
                    MainWorkspace(
                        viewModel = viewModel,
                        fontSizeMode = fontSizeMode,
                        activeOverlay = activeOverlay,
                        onOverlayChange = { activeOverlay = it }
                    )
                }
            }
        }
    }
}

@Composable
fun MainWorkspace(
    viewModel: ChatViewModel,
    fontSizeMode: String,
    activeOverlay: ActiveScreen,
    onOverlayChange: (ActiveScreen) -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(MainBackground)) {
        val width = maxWidth
        val isDesktop = width > 768.dp

        var isDrawerOpen by remember { mutableStateOf(false) }

        val backgroundScale by animateFloatAsState(
            targetValue = if (isDrawerOpen && !isDesktop) 0.95f else 1f,
            animationSpec = tween(durationMillis = 300, easing = EaseOutCubic),
            label = "BackgroundScale"
        )
        val backgroundAlpha by animateFloatAsState(
            targetValue = if (isDrawerOpen && !isDesktop) 0.5f else 1f,
            animationSpec = tween(durationMillis = 300, easing = EaseOutCubic),
            label = "BackgroundAlpha"
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = backgroundScale,
                    scaleY = backgroundScale,
                    alpha = backgroundAlpha
                )
        ) {
            // DESKTOP PERMANENT SIDEBAR
            if (isDesktop) {
                SidebarDrawerContent(
                    viewModel = viewModel,
                    onClose = {},
                    onNavigateToSettings = { onOverlayChange(ActiveScreen.Settings) },
                    onNavigateToAdmin = { onOverlayChange(ActiveScreen.Admin) },
                    onNavigateToLibrary = { onOverlayChange(ActiveScreen.Library) },
                    onNavigateToAuth = { onOverlayChange(ActiveScreen.Auth) }
                )
            }

            // MAIN CHAT AREA
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                ChatView(
                    viewModel = viewModel,
                    isDesktop = isDesktop,
                    fontSizeMode = fontSizeMode,
                    onOpenDrawer = { isDrawerOpen = true },
                    onNavigateToAuth = { onOverlayChange(ActiveScreen.Auth) }
                )
            }
        }

        // MOBILE COLLAPSIBLE DRAWER OVERLAY
        if (!isDesktop) {
            BackHandler(enabled = isDrawerOpen) {
                isDrawerOpen = false
            }

            // Scrim fade in/out
            AnimatedVisibility(
                visible = isDrawerOpen,
                enter = fadeIn(animationSpec = tween(durationMillis = 200)),
                exit = fadeOut(animationSpec = tween(durationMillis = 200))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.6f))
                        .clickable { isDrawerOpen = false }
                )
            }

            // Drawer slide & fade content
            AnimatedVisibility(
                visible = isDrawerOpen,
                enter = slideInHorizontally(
                    initialOffsetX = { -it },
                    animationSpec = tween(durationMillis = 300, easing = EaseOutCubic)
                ) + fadeIn(animationSpec = tween(durationMillis = 250)),
                exit = slideOutHorizontally(
                    targetOffsetX = { -it },
                    animationSpec = tween(durationMillis = 250, easing = EaseOutCubic)
                ) + fadeOut(animationSpec = tween(durationMillis = 200)),
                modifier = Modifier
                    .fillMaxHeight()
                    .align(Alignment.CenterStart)
            ) {
                SidebarDrawerContent(
                    viewModel = viewModel,
                    onClose = { isDrawerOpen = false },
                    onNavigateToSettings = {
                        onOverlayChange(ActiveScreen.Settings)
                        isDrawerOpen = false
                    },
                    onNavigateToAdmin = {
                        onOverlayChange(ActiveScreen.Admin)
                        isDrawerOpen = false
                    },
                    onNavigateToLibrary = {
                        onOverlayChange(ActiveScreen.Library)
                        isDrawerOpen = false
                    },
                    onNavigateToAuth = {
                        onOverlayChange(ActiveScreen.Auth)
                        isDrawerOpen = false
                    }
                )
            }
        }

        // SMOOTH SLIDE-IN OVERLAYS FOR SECONDARY SCREENS
        AnimatedVisibility(
            visible = activeOverlay == ActiveScreen.Settings,
            enter = slideInHorizontally(initialOffsetX = { it }, animationSpec = spring(stiffness = 500f)),
            exit = slideOutHorizontally(targetOffsetX = { it }, animationSpec = spring(stiffness = 500f)),
            modifier = Modifier.fillMaxSize()
        ) {
            SettingsScreen(viewModel, onClose = { onOverlayChange(ActiveScreen.Chat) })
        }

        AnimatedVisibility(
            visible = activeOverlay == ActiveScreen.Admin,
            enter = slideInHorizontally(initialOffsetX = { it }, animationSpec = spring(stiffness = 500f)),
            exit = slideOutHorizontally(targetOffsetX = { it }, animationSpec = spring(stiffness = 500f)),
            modifier = Modifier.fillMaxSize()
        ) {
            AdminScreen(viewModel, onClose = { onOverlayChange(ActiveScreen.Chat) })
        }

        AnimatedVisibility(
            visible = activeOverlay == ActiveScreen.Library,
            enter = slideInHorizontally(initialOffsetX = { it }, animationSpec = spring(stiffness = 500f)),
            exit = slideOutHorizontally(targetOffsetX = { it }, animationSpec = spring(stiffness = 500f)),
            modifier = Modifier.fillMaxSize()
        ) {
            LibraryScreen(viewModel, onClose = { onOverlayChange(ActiveScreen.Chat) })
        }

        AnimatedVisibility(
            visible = activeOverlay == ActiveScreen.Auth,
            enter = slideInHorizontally(initialOffsetX = { it }, animationSpec = spring(stiffness = 500f)),
            exit = slideOutHorizontally(targetOffsetX = { it }, animationSpec = spring(stiffness = 500f)),
            modifier = Modifier.fillMaxSize()
        ) {
            AuthScreen(viewModel, onClose = { onOverlayChange(ActiveScreen.Chat) })
        }

        // Memory notification banner / Save Memory popup alert
        val memoryAlertText by viewModel.showMemoryAlert.collectAsState()
        AnimatedVisibility(
            visible = memoryAlertText != null,
            enter = fadeIn() + slideInVertically(initialOffsetY = { -it }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { -it }),
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 24.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = SuccessColor),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.widthIn(max = 400.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.CheckCircle, "Success", tint = PrimaryButtonText)
                    Text(memoryAlertText ?: "", color = PrimaryButtonText, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(modifier = Modifier.weight(1f))
                    IconButton(onClick = { viewModel.dismissMemoryAlert() }, modifier = Modifier.size(20.dp)) {
                        Icon(Icons.Default.Close, "Dismiss", tint = PrimaryButtonText, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun ThemeWrapper(
    isDark: Boolean,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (isDark) {
            darkColorScheme(
                background = MainBackground,
                surface = SecondaryBackground,
                primary = PrimaryButton,
                onPrimary = PrimaryButtonText,
                onBackground = PrimaryText,
                onSurface = SecondaryText
            )
        } else {
            lightColorScheme(
                background = Color(0xFFF9F9F9),
                surface = Color(0xFFEEEEEE),
                primary = Color(0xFF111111),
                onPrimary = Color.White,
                onBackground = Color(0xFF111111),
                onSurface = Color(0xFF444444)
            )
        },
        content = content
    )
}

@Composable
fun TwoLineMenuIcon(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.size(18.dp),
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.Start
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(PrimaryText))
        Box(modifier = Modifier.fillMaxWidth(0.7f).height(2.dp).background(PrimaryText))
    }
}

@Composable
fun ChatView(
    viewModel: ChatViewModel,
    isDesktop: Boolean,
    fontSizeMode: String,
    onOpenDrawer: () -> Unit,
    onNavigateToAuth: () -> Unit
) {
    val activeChat by viewModel.currentConversation.collectAsState()
    val messages by viewModel.messages.collectAsState()
    val activeThread by viewModel.activeThread.collectAsState()
    val isGenerating by viewModel.isGenerating.collectAsState()
    val selectedProject by viewModel.selectedProject.collectAsState()
    val temporaryChatMode by viewModel.temporaryChatMode.collectAsState()
    val generatedImageResult by viewModel.generatedImageResult.collectAsState()

    val context = LocalContext.current
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    // Auto-scroll only when the user is already close to the newest message.
    // This prevents forced jumps while the user is reading older messages.
    val isNearBottom by remember {
        derivedStateOf {
            if (activeThread.isEmpty()) {
                true
            } else {
                val lastVisibleIndex =
                    listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                lastVisibleIndex >= activeThread.lastIndex - 2
            }
        }
    }

    LaunchedEffect(activeThread.size, isGenerating) {
        if (activeThread.isNotEmpty() && isNearBottom) {
            listState.animateScrollToItem(activeThread.lastIndex)
        }
    }

    // Do not apply IME padding to the whole screen.
    // The message list receives the resized height and only the composer handles
    // keyboard/navigation-bar bottom insets.
    Column(modifier = Modifier.fillMaxSize()) {
        // App Header
        Column(modifier = Modifier.background(SecondaryBackground).statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp), // tight professional padding
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!isDesktop) {
                        IconButton(
                            onClick = onOpenDrawer,
                            modifier = Modifier
                                .testTag("menu_button")
                                .size(48.dp)
                        ) {
                            TwoLineMenuIcon()
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            text = activeChat?.title ?: "Brix AI",
                            color = PrimaryText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Restart button
                IconButton(onClick = { viewModel.startNewChat() }) {
                    Icon(Icons.Default.EditNote, contentDescription = "New Chat", tint = SecondaryText)
                }
            }
            Divider(color = BrixBorderColor, thickness = 1.dp)
        }

        // Chat Canvas Body
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            if (activeThread.isEmpty()) {
                // CHAT HOME EMPTY STATE
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    // Visual branding
                    BrixLogo(size = 64.dp)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Brix AI Assistant",
                        color = PrimaryText,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Secure, private multi-turn AI assistant",
                        color = SecondaryText,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    // Suggested Prompts Grid
                    Text(
                        text = "SUGGESTED WORKFLOWS",
                        color = MutedText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth().padding(start = 12.dp, bottom = 8.dp)
                    )

                    val suggestions = listOf(
                        "Explain recursion in simple Hinglish with a JavaScript example." to Icons.Default.Psychology,
                        "Create a responsive login form in HTML and CSS." to Icons.Default.Code,
                        "Draft a professional email summarizing a security audit." to Icons.Default.Email,
                        "What is the core difference between local state and db synchronization?" to Icons.Default.Quiz
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        suggestions.forEach { (prompt, icon) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(SecondaryBackground)
                                    .border(1.dp, BrixBorderColor, RoundedCornerShape(8.dp))
                                    .clickable { viewModel.sendMessage(prompt) }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(ElevatedSurface),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(icon, contentDescription = null, tint = SecondaryText, modifier = Modifier.size(14.dp))
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = prompt,
                                    color = PrimaryText,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            } else {
                // CHAT MESSAGE LIST
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)
                ) {
                    items(activeThread) { msg ->
                        MessageBubble(
                            message = msg,
                            viewModel = viewModel,
                            allMessages = messages,
                            onEditTrigger = { msgId, content ->
                                viewModel.editMessage(msgId, content)
                            },
                            fontSizeMode = fontSizeMode
                        )
                    }

                    if (isGenerating && activeThread.lastOrNull()?.role == "user") {
                        item {
                            TypingIndicator()
                        }
                    }
                }

                // Floating Scroll to Bottom Action
                val showScrollButton by remember {
                    derivedStateOf {
                        activeThread.isNotEmpty() &&
                            (listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) <
                            activeThread.lastIndex - 1
                    }
                }
                if (showScrollButton) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(bottom = 8.dp)
                    ) {
                        IconButton(
                            onClick = { coroutineScope.launch { listState.animateScrollToItem(activeThread.size - 1) } },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(PrimaryButton)
                                .size(36.dp)
                        ) {
                            Icon(Icons.Default.ArrowDownward, "Scroll to Bottom", tint = PrimaryButtonText, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // --- Simulated Image Generation Result Banner ---
        if (generatedImageResult != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = SecondaryBackground),
                border = BorderStroke(1.dp, BrixBorderColor),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Generated Visual Artifact", color = PrimaryText, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { viewModel.clearImageResult() }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Default.Close, "Dismiss", tint = MutedText, modifier = Modifier.size(14.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    AsyncImage(
                        model = generatedImageResult,
                        contentDescription = "Generated Visual",
                        modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            Toast.makeText(context, "Image saved to device gallery", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryButton, contentColor = PrimaryButtonText),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Download, "Download Image")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Download Visual High-Res", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Composer: the only chat-level component that handles bottom system insets.
        // This keeps it directly above the keyboard without pushing the whole chat upward.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            PromptComposer(viewModel = viewModel)
        }
    }
}

// --- Overlay Screen: Settings ---
private val ALL_LANGUAGES = listOf(
    "English", "Hindi", "Hinglish", "Spanish", "French", "German", "Chinese", 
    "Japanese", "Korean", "Arabic", "Russian", "Portuguese", "Italian", "Turkish", 
    "Dutch", "Polish", "Swedish", "Norwegian", "Danish", "Finnish", "Bengali", 
    "Telugu", "Marathi", "Tamil", "Gujarati", "Urdu", "Kannada", "Malayalam", 
    "Odia", "Punjabi", "Indonesian", "Vietnamese", "Thai", "Greek", "Hebrew"
)

@Composable
fun SettingsScreen(viewModel: ChatViewModel, onClose: () -> Unit) {
    val personality by viewModel.selectedPersonality.collectAsState()
    val language by viewModel.preferredLanguage.collectAsState()
    val fontSizeMode by viewModel.fontSize.collectAsState() // Corrected: uses viewModel.fontSize
    val themeMode by viewModel.themeMode.collectAsState()
    val enterToSend by viewModel.enterToSend.collectAsState()
    val memoryEnabled by viewModel.memoryEnabled.collectAsState()
    val ttsSpeed by viewModel.ttsSpeed.collectAsState()

    val providersStatus by viewModel.providersStatus.collectAsState()
    val connectionTestResult by viewModel.connectionTestResult.collectAsState()
    val isTestingConnection by viewModel.isTestingConnection.collectAsState()

    var showClearChatsDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var languageSearchQuery by remember { mutableStateOf("") }
    
    val filteredLanguages = remember(languageSearchQuery) {
        ALL_LANGUAGES.filter { it.contains(languageSearchQuery, ignoreCase = true) }
    }

    var devTapCount by remember { mutableStateOf(0) }
    val isDeveloperMode = devTapCount >= 7
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MainBackground)
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // Title Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PrimaryText)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isDeveloperMode) "Settings [Dev Mode]" else "Settings",
                    color = PrimaryText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable {
                        devTapCount++
                        if (devTapCount == 7) {
                            Toast.makeText(context, "Developer Mode Unlocked!", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // --- SECTION: GENERAL OPTIONS ---
        Text("GENERAL PREFERENCES", color = MutedText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))

        Card(colors = CardDefaults.cardColors(containerColor = SecondaryBackground), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Theme Selection
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Dark Mode Canvas", color = PrimaryText, fontSize = 14.sp)
                    Switch(
                        checked = themeMode == "Dark",
                        onCheckedChange = { viewModel.updateTheme(if (it) "Dark" else "Light") },
                        colors = SwitchDefaults.colors(checkedThumbColor = PrimaryText, checkedTrackColor = ElevatedSurface)
                    )
                }

                Divider(color = BrixBorderColor)

                // Language Pairing
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Response Language", color = PrimaryText, fontSize = 14.sp)
                        Text(
                            text = language,
                            color = PrimaryText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(ElevatedSurface)
                                .clickable { showLanguageDialog = true }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Auto Detect", "Same as User", "English").forEach { lang ->
                            val sel = language == lang
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (sel) PrimaryButton else ElevatedSurface)
                                    .clickable { viewModel.updateLanguage(lang) }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = lang,
                                    color = if (sel) PrimaryButtonText else SecondaryText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(ElevatedSurface)
                                .clickable { showLanguageDialog = true }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "More...",
                                color = SecondaryText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Divider(color = BrixBorderColor)

                // Font Sizing
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Text Scale", color = PrimaryText, fontSize = 14.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("Small", "Medium", "Large").forEach { sz ->
                            val sel = fontSizeMode == sz
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (sel) PrimaryButton else ElevatedSurface)
                                    .clickable { viewModel.updateFontSize(sz) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(sz, color = if (sel) PrimaryButtonText else SecondaryText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // --- SECTION: AI PERSONALIZATION ---
        Text("AI PERSONALIZATION", color = MutedText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))

        Card(colors = CardDefaults.cardColors(containerColor = SecondaryBackground), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Personality Toggle
                Text("Assistant Persona Type", color = SecondaryText, fontSize = 12.sp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Balanced", "Professional", "Friendly", "Concise", "Creative", "Technical").forEach { p ->
                        val sel = personality == p
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (sel) PrimaryButton else ElevatedSurface)
                                .clickable { viewModel.updatePersonality(p) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(p, color = if (sel) PrimaryButtonText else SecondaryText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Divider(color = BrixBorderColor)

                // Memory toggle
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("Long-Term Saved Memory", color = PrimaryText, fontSize = 14.sp)
                        Text("Allow AI to recall personal context preferences", color = MutedText, fontSize = 10.sp)
                    }
                    Switch(
                        checked = memoryEnabled,
                        onCheckedChange = { viewModel.updateMemoryEnabled(it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = PrimaryText)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // --- SECTION: VOICE MODE CONTROLS ---
        Text("AUDIO & VOICE MODE", color = MutedText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))

        Card(colors = CardDefaults.cardColors(containerColor = SecondaryBackground), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Text-To-Speech Playback Speed", color = SecondaryText, fontSize = 13.sp)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Slider(
                        value = ttsSpeed,
                        onValueChange = { viewModel.updateTtsSpeed(it) },
                        valueRange = 0.5f..2.0f,
                        colors = SliderDefaults.colors(thumbColor = PrimaryText, activeTrackColor = PrimaryText),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = String.format(Locale.US, "%.1fx", ttsSpeed),
                        color = PrimaryText,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (isDeveloperMode) {
            Spacer(modifier = Modifier.height(20.dp))

            // --- SECTION: CONNECTION STATUS & DIAGNOSTICS ---
            Text("CONNECTION STATUS & DIAGNOSTICS", color = MutedText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))

            Card(colors = CardDefaults.cardColors(containerColor = SecondaryBackground), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val isBackendOk = providersStatus?.backendConnected == true
                    val primaryStatus = providersStatus?.primary
                    val fallbackStatus = providersStatus?.fallback
                    val isServiceConnected = isBackendOk && (primaryStatus?.statusText == "Connected" || fallbackStatus?.statusText == "Connected")

                    // AI Service status for normal users
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("AI Service", color = PrimaryText, fontSize = 13.sp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(if (isServiceConnected) SuccessColor else ErrorColor))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isServiceConnected) "Connected" else "Temporarily unavailable",
                                color = if (isServiceConnected) SuccessColor else ErrorColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Hide technical details under debug / admin / developer view
                    if (isDeveloperMode) {
                        val isDnsError = providersStatus?.dnsError == true
                        val isLocalHostError = providersStatus?.localHostError == true

                        Divider(color = BrixBorderColor)

                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Backend Connection (Debug)", color = PrimaryText, fontSize = 13.sp)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(if (isBackendOk) SuccessColor else ErrorColor))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isBackendOk) "Connected" else "Unreachable", color = if (isBackendOk) SuccessColor else ErrorColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (isLocalHostError) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "The backend is running locally and cannot be reached from this Android device. Deploy the backend and use its public HTTPS URL.",
                                    color = ErrorColor,
                                    fontSize = 11.sp,
                                    lineHeight = 14.sp
                                )
                            } else if (isDnsError) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Brix AI backend address could not be reached. The server URL or DNS configuration is invalid.",
                                    color = ErrorColor,
                                    fontSize = 11.sp,
                                    lineHeight = 14.sp
                                )
                            }
                        }

                        Divider(color = BrixBorderColor)

                        val primaryColor = when {
                            primaryStatus?.statusText == "Connected" -> SuccessColor
                            primaryStatus?.statusText?.contains("Not checked") == true -> MutedText
                            else -> ErrorColor
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Cerebras Provider", color = PrimaryText, fontSize = 13.sp)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(primaryColor))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(primaryStatus?.statusText ?: "Checking status...", color = primaryColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Divider(color = BrixBorderColor)

                        val fallbackColor = when {
                            fallbackStatus?.statusText == "Connected" -> SuccessColor
                            fallbackStatus?.statusText?.contains("Not checked") == true -> MutedText
                            else -> ErrorColor
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Groq Provider", color = PrimaryText, fontSize = 13.sp)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(fallbackColor))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(fallbackStatus?.statusText ?: "Checking status...", color = fallbackColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Divider(color = BrixBorderColor)

                    // Test Connection Button
                    Button(
                        onClick = { viewModel.testConnection() },
                        enabled = !isTestingConnection,
                        colors = ButtonDefaults.buttonColors(containerColor = ElevatedSurface, contentColor = PrimaryText),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.fillMaxWidth().height(36.dp)
                    ) {
                        if (isTestingConnection) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = PrimaryText, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Testing Connection...", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Default.Refresh, "Test", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Test AI Connection", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    connectionTestResult?.let { result ->
                        Spacer(modifier = Modifier.height(8.dp))

                        var expanded by remember { mutableStateOf(false) }
                        val isSuccess = result.startsWith("Success")
                        val displayColor = if (isSuccess) SuccessColor else ErrorColor

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(ElevatedSurface.copy(alpha = 0.5f))
                                .border(1.dp, BrixBorderColor, RoundedCornerShape(6.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = if (isSuccess) "Connection Succeeded" else "Connection Failed",
                                color = displayColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))

                            // Show concise error message
                            val conciseMessage = if (isSuccess) {
                                "Brix AI is connected and ready."
                            } else if (result.contains("Failed:")) {
                                result.substringAfter("Failed:").trim()
                            } else {
                                result
                            }
                            Text(
                                text = conciseMessage,
                                color = PrimaryText,
                                fontSize = 12.sp
                            )

                            // Collapsible Diagnostics for Debug builds
                            if (isDeveloperMode) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { expanded = !expanded }
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Developer Diagnostics",
                                        color = SecondaryText,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Icon(
                                        imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                        contentDescription = "Toggle Diagnostics",
                                        tint = SecondaryText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                if (expanded) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Full Output:\n$result",
                                        color = SecondaryText,
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(Color.Black.copy(alpha = 0.3f))
                                            .padding(8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // --- SECTION: RISK & DESTRUCTION ---
        Text("DATA CONTROLS & SECURITY", color = ErrorColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = { showClearChatsDialog = true },
            colors = ButtonDefaults.buttonColors(containerColor = ErrorColor, contentColor = PrimaryText),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth().height(44.dp)
        ) {
            Icon(Icons.Default.DeleteForever, "Clear Data")
            Spacer(modifier = Modifier.width(8.dp))
            Text("Clear All Chats & History", fontWeight = FontWeight.Bold)
        }

        if (showClearChatsDialog) {
            AlertDialog(
                onDismissRequest = { showClearChatsDialog = false },
                containerColor = ElevatedSurface,
                title = { Text("Are you absolutely sure?", color = ErrorColor, fontWeight = FontWeight.Black) },
                text = { Text("This will irreversibly delete all conversations, messages, and associated local attachments.", color = SecondaryText) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.clearAllConversations()
                            showClearChatsDialog = false
                            onClose()
                        }
                    ) {
                        Text("Delete Everything", color = ErrorColor, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showClearChatsDialog = false }) {
                        Text("Cancel", color = SecondaryText)
                    }
                }
            )
        }

        if (showLanguageDialog) {
            Dialog(
                onDismissRequest = { 
                    showLanguageDialog = false 
                    languageSearchQuery = ""
                },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.6f))
                        .clickable { 
                            showLanguageDialog = false 
                            languageSearchQuery = ""
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth(0.9f)
                            .fillMaxHeight(0.8f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MainBackground)
                            .border(1.dp, BrixBorderColor, RoundedCornerShape(12.dp))
                            .padding(16.dp)
                            .clickable(enabled = false) {}
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Select Language", color = PrimaryText, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            IconButton(
                                onClick = { 
                                    showLanguageDialog = false 
                                    languageSearchQuery = ""
                                },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = SecondaryText, modifier = Modifier.size(16.dp))
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        // Search bar
                        OutlinedTextField(
                            value = languageSearchQuery,
                            onValueChange = { languageSearchQuery = it },
                            placeholder = { Text("Search languages...", color = MutedText, fontSize = 13.sp) },
                            singleLine = true,
                            textStyle = TextStyle(color = PrimaryText, fontSize = 14.sp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = PrimaryText,
                                unfocusedTextColor = PrimaryText,
                                focusedBorderColor = PrimaryText,
                                unfocusedBorderColor = BrixBorderColor
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(filteredLanguages) { lang ->
                                val sel = language == lang
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (sel) PrimaryButton else Color.Transparent)
                                        .clickable {
                                            viewModel.updateLanguage(lang)
                                            showLanguageDialog = false
                                            languageSearchQuery = ""
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = lang,
                                        color = if (sel) PrimaryButtonText else PrimaryText,
                                        fontSize = 14.sp,
                                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal
                                    )
                                    if (sel) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected",
                                            tint = PrimaryButtonText,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                            if (filteredLanguages.isEmpty()) {
                                item {
                                    Box(
                                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("No matching languages found.", color = SecondaryText, fontSize = 13.sp)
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

// --- Overlay Screen: Library ---
@Composable
fun LibraryScreen(viewModel: ChatViewModel, onClose: () -> Unit) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf("Files") } // Files, Images, Artifacts

    val mockFiles = listOf(
        Triple("annual_report_2026.pdf", "PDF • 4.2 MB", "July 12, 2026"),
        Triple("system_audit_logs.txt", "TXT • 120 KB", "July 15, 2026"),
        Triple("schema_design.json", "JSON • 12 KB", "July 10, 2026")
    )

    val mockArtifacts = listOf(
        "login_form_css.html" to "Created in chat: 'Login Form Design'",
        "recursion_explanation.md" to "Created in chat: 'Recursion basics'"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MainBackground)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PrimaryText)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text("Brix Asset Library", color = PrimaryText, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Tabs
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("Files", "Images", "Artifacts").forEach { t ->
                val isSel = activeTab == t
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isSel) PrimaryButton else SecondaryBackground)
                        .clickable { activeTab = t }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(t, color = if (isSel) PrimaryButtonText else SecondaryText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // List Content
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (activeTab == "Files") {
                items(mockFiles) { (name, meta, date) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(SecondaryBackground)
                            .border(1.dp, BrixBorderColor, RoundedCornerShape(8.dp))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.InsertDriveFile, "File", tint = SecondaryText)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(name, color = PrimaryText, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text(meta, color = MutedText, fontSize = 11.sp)
                            }
                        }
                        IconButton(onClick = { Toast.makeText(context, "Asset downloaded successfully", Toast.LENGTH_SHORT).show() }) {
                            Icon(Icons.Default.Download, "Download", tint = SecondaryText)
                        }
                    }
                }
            } else if (activeTab == "Images") {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(top = 40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.PhotoLibrary, "Images", tint = MutedText, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("No generated images found", color = SecondaryText, fontSize = 13.sp)
                        Text("Use Prompt Composer Image mode to create assets", color = MutedText, fontSize = 11.sp)
                    }
                }
            } else {
                items(mockArtifacts) { (title, subtitle) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(SecondaryBackground)
                            .border(1.dp, BrixBorderColor, RoundedCornerShape(8.dp))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Article, "Artifact", tint = SuccessColor)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(title, color = PrimaryText, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text(subtitle, color = MutedText, fontSize = 11.sp)
                            }
                        }
                        IconButton(onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = ClipData.newPlainText("Brix Artifact", title)
                            clipboard.setPrimaryClip(clip)
                            Toast.makeText(context, "Artifact copied to clipboard", Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(Icons.Default.ContentCopy, "Copy", tint = SecondaryText)
                        }
                    }
                }
            }
        }
    }
}

// --- Overlay Screen: Admin Panel ---
@Composable
fun AdminScreen(viewModel: ChatViewModel, onClose: () -> Unit) {
    val providersStatus by viewModel.providersStatus.collectAsState()
    val maintenanceMode by viewModel.adminMaintenanceMode.collectAsState()
    val emergencyDisable by viewModel.adminEmergencyDisable.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MainBackground)
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PrimaryText)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text("Admin Control Center", color = PrimaryText, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(16.dp))

        // --- STAGE STATUS METRICS ---
        Text("STAGE METRICS & ANALYTICS", color = MutedText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(SecondaryBackground)
                    .border(1.dp, BrixBorderColor, RoundedCornerShape(8.dp))
                    .padding(12.dp)
            ) {
                Column {
                    Text("Total Users", color = SecondaryText, fontSize = 10.sp)
                    Text("1,240", color = PrimaryText, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(SecondaryBackground)
                    .border(1.dp, BrixBorderColor, RoundedCornerShape(8.dp))
                    .padding(12.dp)
            ) {
                Column {
                    Text("Active Conversations", color = SecondaryText, fontSize = 10.sp)
                    Text("184", color = SuccessColor, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // --- PROVIDER METADATA STATUS ---
        Text("AI INTEGRATION ROBUSTNESS", color = MutedText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))

        Card(colors = CardDefaults.cardColors(containerColor = SecondaryBackground), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Primary: Cerebras
                val primaryStatus = providersStatus?.primary
                val primaryColor = when {
                    primaryStatus?.statusText == "Connected" -> SuccessColor
                    primaryStatus?.statusText?.contains("Not checked") == true -> MutedText
                    primaryStatus?.statusText?.contains("Checking") == true -> MutedText
                    else -> ErrorColor
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(primaryColor))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Primary: Cerebras", color = PrimaryText, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = primaryStatus?.statusText ?: "Checking status...",
                        color = primaryColor,
                        fontSize = 11.sp
                    )
                }

                Divider(color = BrixBorderColor)

                // Fallback: Groq
                val fallbackStatus = providersStatus?.fallback
                val fallbackColor = when {
                    fallbackStatus?.statusText == "Connected" -> SuccessColor
                    fallbackStatus?.statusText?.contains("Not checked") == true -> MutedText
                    fallbackStatus?.statusText?.contains("Checking") == true -> MutedText
                    else -> ErrorColor
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(fallbackColor))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Fallback: Groq", color = PrimaryText, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = fallbackStatus?.statusText ?: "Checking status...",
                        color = fallbackColor,
                        fontSize = 11.sp
                    )
                }

                Divider(color = BrixBorderColor)

                // Native API Fallback: Gemini
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(if (providersStatus?.gemini?.reachable == true) SuccessColor else ErrorColor))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Fail-Safe Fallback: Gemini", color = PrimaryText, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = providersStatus?.gemini?.statusText ?: "Checking status...",
                        color = if (providersStatus?.gemini?.reachable == true) SuccessColor else ErrorColor,
                        fontSize = 11.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // --- OVERRIDE SWITCHES ---
        Text("EMERGENCY SYSTEM SWITCHES", color = ErrorColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))

        Card(colors = CardDefaults.cardColors(containerColor = SecondaryBackground), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Emergency switch
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Emergency AI Kill-Switch", color = PrimaryText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text("Block all outgoing request loops instantly", color = MutedText, fontSize = 10.sp)
                    }
                    Switch(
                        checked = emergencyDisable,
                        onCheckedChange = { viewModel.toggleEmergencyDisable(it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = ErrorColor)
                    )
                }

                Divider(color = BrixBorderColor)

                // Maintenance mode
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Global Maintenance Mode", color = PrimaryText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text("Enforce mock offline sync overlay", color = MutedText, fontSize = 10.sp)
                    }
                    Switch(
                        checked = maintenanceMode,
                        onCheckedChange = { viewModel.toggleMaintenanceMode(it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = WarningColor)
                    )
                }
            }
        }
    }
}

// --- Overlay Screen: Authentication / Profile ---
@Composable
fun AuthScreen(viewModel: ChatViewModel, onClose: () -> Unit) {
    val userProfile by viewModel.userProfile.collectAsState()
    val context = LocalContext.current

    var isSignUpMode by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MainBackground)
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PrimaryText)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text("Secure Access Manager", color = PrimaryText, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(24.dp))

        if (userProfile.isSignedIn) {
            // PROFILE SCREEN
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(ElevatedSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Person, "User Avatar", tint = PrimaryText, modifier = Modifier.size(40.dp))
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(userProfile.name, color = PrimaryText, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(userProfile.email, color = SecondaryText, fontSize = 13.sp)

                Spacer(modifier = Modifier.height(16.dp))

                Card(
                    colors = CardDefaults.cardColors(containerColor = SecondaryBackground),
                    border = BorderStroke(1.dp, BrixBorderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Current Subscription", color = SecondaryText, fontSize = 13.sp)
                            Text("Brix Pro Plan", color = SuccessColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("API Provider Router", color = SecondaryText, fontSize = 13.sp)
                            Text("Active [Fast Path]", color = PrimaryText, fontSize = 13.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        viewModel.signOutUser()
                        Toast.makeText(context, "Logged out successfully", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorColor, contentColor = PrimaryText),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    Icon(Icons.Default.Logout, "Logout")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign Out", fontWeight = FontWeight.Bold)
                }
            }
        } else {
            // AUTHENTICATION LOGIN / SIGNUP SCREEN
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isSignUpMode) "Create Brix AI Account" else "Sign In to Brix AI",
                    color = PrimaryText,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )

                if (isSignUpMode) {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("Display Name") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = PrimaryText, unfocusedTextColor = PrimaryText,
                            focusedBorderColor = BrixBorderColor, unfocusedBorderColor = BrixBorderColor
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email Address") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = PrimaryText, unfocusedTextColor = PrimaryText,
                        focusedBorderColor = BrixBorderColor, unfocusedBorderColor = BrixBorderColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = PrimaryText, unfocusedTextColor = PrimaryText,
                        focusedBorderColor = BrixBorderColor, unfocusedBorderColor = BrixBorderColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        if (email.isNotBlank() && password.isNotBlank()) {
                            if (isSignUpMode) {
                                viewModel.signUpUser(email, if (username.isBlank()) "New User" else username)
                            } else {
                                viewModel.signInUser(email, "Finix Developer")
                            }
                            Toast.makeText(context, "Access Authenticated", Toast.LENGTH_SHORT).show()
                            onClose()
                        } else {
                            Toast.makeText(context, "Please complete fields", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryButton, contentColor = PrimaryButtonText),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Text(if (isSignUpMode) "Register" else "Login", fontWeight = FontWeight.Bold)
                }

                // Social sign in simulation using Secure Lock icon instead of non-existent Google icon
                OutlinedButton(
                    onClick = {
                        viewModel.signInUser("you@gmail.com", "Finix Tester")
                        Toast.makeText(context, "Signed in via Google Services", Toast.LENGTH_SHORT).show()
                        onClose()
                    },
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryText),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Icon(Icons.Filled.Lock, "Lock Logo") // Fixed: uses standard material icon
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Continue with Google", fontWeight = FontWeight.SemiBold)
                }

                Spacer(modifier = Modifier.height(12.dp))

                TextButton(
                    onClick = { isSignUpMode = !isSignUpMode },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(
                        text = if (isSignUpMode) "Already have an account? Sign In" else "Don't have an account? Sign Up",
                        color = SecondaryText,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

enum class ActiveScreen {
    Chat, Settings, Admin, Library, Auth
}