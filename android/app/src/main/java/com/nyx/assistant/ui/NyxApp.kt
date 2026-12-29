package com.nyx.assistant.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.nyx.assistant.core.AndroidAssistantRuntimeFactory
import com.nyx.assistant.core.model.AssistantPhase
import com.nyx.assistant.core.model.AssistantUiState
import com.nyx.assistant.ui.theme.NyxColors
import com.nyx.assistant.ui.theme.NyxTheme

private enum class NyxTab(val label: String, val glyph: String) {
    HOME("Home", "⌂"),
    CHAT("Chat", "◌"),
    SETTINGS("Settings", "⚙")
}

private data class ChatLine(val text: String, val fromUser: Boolean)

@Composable
fun NyxApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val controller = remember {
        AndroidAssistantRuntimeFactory(context.applicationContext).create(scope)
    }
    DisposableEffect(controller) {
        onDispose { controller.release() }
    }

    val assistantState by controller.state.collectAsState()
    val connectivityManager = remember {
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    }
    val isOnline by connectivityManager.observeInternetAvailability()
        .collectAsState(initial = false)

    var selectedTab by remember { mutableStateOf(NyxTab.HOME) }
    val chatLines = remember { mutableStateListOf<ChatLine>() }
    var micGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    var showPermissionRationale by remember { mutableStateOf(false) }
    var showPermissionDenied by remember { mutableStateOf(false) }

    val microphonePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        micGranted = granted
        if (granted) {
            showPermissionRationale = false
            showPermissionDenied = false
            controller.startListening()
        } else {
            showPermissionDenied = true
        }
    }

    fun requestMicrophonePermission() {
        if (micGranted) {
            controller.startListening()
            return
        }
        val activity = context as? Activity
        if (activity != null && ActivityCompat.shouldShowRequestPermissionRationale(
                activity,
                Manifest.permission.RECORD_AUDIO
            )
        ) {
            showPermissionRationale = true
        } else {
            microphonePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun handleVoiceButton() {
        when (assistantState.phase) {
            AssistantPhase.LISTENING -> controller.stopListening()
            AssistantPhase.SPEAKING -> controller.stopSpeaking()
            else -> requestMicrophonePermission()
        }
    }

    LaunchedEffect(assistantState.response, assistantState.phase) {
        val response = assistantState.response.trim()
        if (assistantState.phase == AssistantPhase.SPEAKING && response.isNotEmpty()) {
            if (chatLines.lastOrNull()?.let { !it.fromUser && it.text == response } != true) {
                chatLines.add(ChatLine(response, fromUser = false))
            }
        }
    }

    NyxTheme {
        Scaffold(
            containerColor = NyxColors.Background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                NavigationBar(containerColor = NyxColors.Surface, tonalElevation = 0.dp) {
                    NyxTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            icon = {
                                Text(
                                    text = tab.glyph,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = if (selectedTab == tab) NyxColors.Cyan else NyxColors.TextSecondary
                                )
                            },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(NyxColors.Background)
            ) {
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        (fadeIn(tween(260, easing = FastOutSlowInEasing)) +
                            slideInVertically(
                                animationSpec = tween(300, easing = FastOutSlowInEasing),
                                initialOffsetY = { it / 28 }
                            )) togetherWith
                            fadeOut(tween(150)) using SizeTransform(clip = false)
                    },
                    label = "nyx-tab-transition"
                ) { tab ->
                    when (tab) {
                        NyxTab.HOME -> HomeScreen(
                            state = assistantState,
                            isOnline = isOnline,
                            onVoiceClick = ::handleVoiceButton,
                            onSendCommand = controller::submitText,
                            onConfirm = controller::confirmPendingAction,
                            onCancel = controller::cancelPendingAction
                        )
                        NyxTab.CHAT -> ChatScreen(
                            state = assistantState,
                            isOnline = isOnline,
                            lines = chatLines,
                            onSendLocalCommand = { text ->
                                chatLines.add(ChatLine(text, fromUser = true))
                                controller.submitText(text)
                            }
                        )
                        NyxTab.SETTINGS -> SettingsScreen(
                            isOnline = isOnline,
                            microphoneGranted = micGranted,
                            onRequestMicrophone = ::requestMicrophonePermission,
                            onOpenAppSettings = {
                                val intent = Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", context.packageName, null)
                                )
                                context.startActivity(intent)
                            }
                        )
                    }
                }
            }
        }

        if (showPermissionRationale) {
            AlertDialog(
                onDismissRequest = { showPermissionRationale = false },
                title = { Text("Microphone access") },
                text = {
                    Text("NYX uses your microphone only when you start voice input. Typed local commands remain available without microphone access.")
                },
                confirmButton = {
                    TextButton(onClick = {
                        showPermissionRationale = false
                        microphonePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }) { Text("Continue") }
                },
                dismissButton = {
                    TextButton(onClick = { showPermissionRationale = false }) { Text("Not now") }
                },
                containerColor = NyxColors.SurfaceElevated
            )
        }

        if (showPermissionDenied) {
            AlertDialog(
                onDismissRequest = { showPermissionDenied = false },
                title = { Text("Microphone permission not granted") },
                text = {
                    Text("Voice input is unavailable until microphone access is allowed. Typed local commands remain available.")
                },
                confirmButton = {
                    TextButton(onClick = {
                        showPermissionDenied = false
                        val intent = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null)
                        )
                        context.startActivity(intent)
                    }) { Text("Open settings") }
                },
                dismissButton = {
                    TextButton(onClick = { showPermissionDenied = false }) { Text("Close") }
                },
                containerColor = NyxColors.SurfaceElevated
            )
        }
    }
}

@Composable
private fun HomeScreen(
    state: AssistantUiState,
    isOnline: Boolean,
    onVoiceClick: () -> Unit,
    onSendCommand: (String) -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    var command by remember { mutableStateOf("") }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 22.dp, top = 24.dp, end = 22.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item { Header(isOnline = isOnline) }
        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Spacer(Modifier.height(12.dp))
                VoiceOrb(phase = state.phase, onClick = onVoiceClick)
                Spacer(Modifier.height(18.dp))
                Text(phaseTitle(state.phase, isOnline), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Text(
                    phaseDescription(state.phase, isOnline),
                    color = NyxColors.TextSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    when (state.phase) {
                        AssistantPhase.LISTENING -> "TAP TO FINISH"
                        AssistantPhase.SPEAKING -> "TAP TO STOP"
                        else -> "TAP TO SPEAK"
                    },
                    color = NyxColors.Cyan,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        item {
            if (state.transcript.isNotBlank() || state.response.isNotBlank() || state.errorMessage != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = NyxColors.Surface),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("LATEST ACTIVITY", color = NyxColors.Cyan, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        if (state.transcript.isNotBlank()) {
                            Text("You", color = NyxColors.TextSecondary, style = MaterialTheme.typography.labelSmall)
                            Text(state.transcript, style = MaterialTheme.typography.bodyLarge)
                        }
                        if (state.response.isNotBlank()) {
                            Text("NYX", color = NyxColors.Cyan, style = MaterialTheme.typography.labelSmall)
                            Text(state.response, style = MaterialTheme.typography.bodyLarge)
                        }
                        state.errorMessage?.let { Text(it, color = NyxColors.Error, style = MaterialTheme.typography.bodyMedium) }
                    }
                }
            }
        }
        item {
            if (state.pendingConfirmationToken != null) {
                Card(colors = CardDefaults.cardColors(containerColor = NyxColors.SurfaceElevated), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("CONFIRM ACTION", color = NyxColors.Warning, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text(state.response, style = MaterialTheme.typography.bodyLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = onConfirm) { Text("Confirm") }
                            OutlinedButton(onClick = onCancel) { Text("Cancel") }
                        }
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeading("QUICK COMMANDS", "Run supported on-device actions")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickCommand("Help") { onSendCommand("help") }
                    QuickCommand("Time") { onSendCommand("what time is it") }
                    QuickCommand("Battery") { onSendCommand("battery") }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeading("TYPE TO NYX", "Local commands work without cloud AI")
                OutlinedTextField(
                    value = command,
                    onValueChange = { command = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Ask or enter a command…") },
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true
                )
                Button(
                    onClick = {
                        val value = command.trim()
                        if (value.isNotEmpty()) {
                            onSendCommand(value)
                            command = ""
                        }
                    },
                    enabled = command.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Send command") }
            }
        }
    }
}

@Composable
private fun ChatScreen(
    state: AssistantUiState,
    isOnline: Boolean,
    lines: List<ChatLine>,
    onSendLocalCommand: (String) -> Unit
) {
    var input by remember { mutableStateOf("") }
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp).padding(top = 24.dp, bottom = 12.dp)
    ) {
        Header(isOnline = isOnline, compact = true)
        Spacer(Modifier.height(22.dp))
        Text("Conversation", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Text("Local assistant commands", color = NyxColors.TextSecondary)
        Spacer(Modifier.height(16.dp))
        Card(colors = CardDefaults.cardColors(containerColor = NyxColors.SurfaceElevated), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("CLOUD AI NOT CONFIGURED", color = NyxColors.Warning, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                Text(
                    if (isOnline) {
                        "NYX has no default AI provider. Cloud conversations will be available after provider setup and account integration are implemented."
                    } else {
                        "You're offline. Local commands remain available. Cloud conversations also require a configured provider."
                    },
                    color = NyxColors.TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        if (lines.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("✳", color = NyxColors.Cyan, style = MaterialTheme.typography.displaySmall)
                    Text("Start with a local command", fontWeight = FontWeight.SemiBold)
                    Text("Try “help”, “time”, or “battery”.", color = NyxColors.TextSecondary)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(lines) { line -> MessageBubble(line) }
                if (state.phase == AssistantPhase.PROCESSING) {
                    item { Text("NYX is processing…", color = NyxColors.Cyan, style = MaterialTheme.typography.labelMedium) }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Message NYX") },
                shape = RoundedCornerShape(18.dp),
                singleLine = true
            )
            Button(
                onClick = {
                    val message = input.trim()
                    if (message.isNotEmpty()) {
                        onSendLocalCommand(message)
                        input = ""
                    }
                },
                enabled = input.isNotBlank(),
                modifier = Modifier.height(54.dp),
                contentPadding = PaddingValues(horizontal = 16.dp)
            ) { Text("Send") }
        }
    }
}

@Composable
private fun SettingsScreen(
    isOnline: Boolean,
    microphoneGranted: Boolean,
    onRequestMicrophone: () -> Unit,
    onOpenAppSettings: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { Header(isOnline = isOnline) }
        item {
            Text("Settings", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
            Text("Make NYX work the way you prefer.", color = NyxColors.TextSecondary)
        }
        item {
            SettingsCard("Voice input", if (microphoneGranted) "Microphone permission is enabled." else "Allow microphone access to use voice input.") {
                OutlinedButton(onClick = if (microphoneGranted) onOpenAppSettings else onRequestMicrophone) {
                    Text(if (microphoneGranted) "App permissions" else "Enable microphone")
                }
            }
        }
        item {
            SettingsCard(
                "AI provider",
                "No provider is selected by default. Provider setup will appear when the secure account and provider configuration contract is ready."
            ) {
                Text("Not configured", color = NyxColors.Warning, style = MaterialTheme.typography.labelMedium)
            }
        }
        item {
            SettingsCard("Appearance", "Obsidian / Cyan · Dark theme") {
                Text("Current theme", color = NyxColors.Cyan, style = MaterialTheme.typography.labelMedium)
            }
        }
        item {
            SettingsCard(
                "Privacy",
                "Provider credentials are not requested or stored by this UI. Microphone access is requested only when you start voice input."
            ) {
                Text("Privacy-first controls", color = NyxColors.Success, style = MaterialTheme.typography.labelMedium)
            }
        }
        item {
            SettingsCard("About NYX", "Native Android assistant · Local commands and voice interaction") {
                Text("Version 0.1.0", color = NyxColors.TextSecondary, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun Header(isOnline: Boolean, compact: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier.size(if (compact) 34.dp else 40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(listOf(NyxColors.Cyan.copy(alpha = 0.22f), NyxColors.Violet.copy(alpha = 0.18f))))
                    .border(1.dp, NyxColors.Cyan.copy(alpha = 0.28f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) { Text("N", color = NyxColors.Cyan, fontWeight = FontWeight.Black) }
            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                Text("NYX", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text("PERSONAL AI", style = MaterialTheme.typography.labelSmall, color = NyxColors.TextSecondary, letterSpacing = 1.sp)
            }
        }
        StatusPill(isOnline)
    }
}

@Composable
private fun StatusPill(isOnline: Boolean) {
    val tint = if (isOnline) NyxColors.Success else NyxColors.Warning
    Surface(color = tint.copy(alpha = 0.10f), shape = CircleShape, border = BorderStroke(1.dp, tint.copy(alpha = 0.25f))) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val statusTransition = rememberInfiniteTransition(label = "status-pulse")
            val dotAlpha by statusTransition.animateFloat(
                initialValue = 0.55f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(1000), repeatMode = RepeatMode.Reverse),
                label = "status-dot-alpha"
            )
            Box(Modifier.size(6.dp).alpha(dotAlpha).background(tint, CircleShape))
            Text(if (isOnline) "ONLINE" else "OFFLINE", color = tint, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun VoiceOrb(phase: AssistantPhase, onClick: () -> Unit) {
    val transition = rememberInfiniteTransition(label = "nyx-orb")
    val pulse by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(tween(1900), repeatMode = RepeatMode.Reverse),
        label = "orb-pulse"
    )
    val active = phase == AssistantPhase.LISTENING || phase == AssistantPhase.SPEAKING ||
        phase == AssistantPhase.PROCESSING
    val accent = when (phase) {
        AssistantPhase.ERROR -> NyxColors.Error
        AssistantPhase.SPEAKING -> NyxColors.Violet
        else -> NyxColors.Cyan
    }
    val glow by transition.animateFloat(
        initialValue = 0.16f,
        targetValue = if (active) 0.34f else 0.20f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (active) 1050 else 2100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb-glow"
    )
    Box(
        modifier = Modifier.size(190.dp).scale(if (active) pulse else 1f)
            .clip(CircleShape)
            .background(Brush.radialGradient(listOf(accent.copy(alpha = glow), NyxColors.Violet.copy(alpha = 0.16f), NyxColors.Surface)))
            .border(1.dp, accent.copy(alpha = 0.55f), CircleShape)
            .padding(12.dp)
            .clip(CircleShape)
            .background(NyxColors.Background.copy(alpha = 0.68f))
            .border(1.dp, accent.copy(alpha = 0.20f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier.size(126.dp).clip(CircleShape)
                .background(NyxColors.SurfaceElevated)
                .border(1.dp, accent.copy(alpha = 0.48f), CircleShape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    when (phase) {
                        AssistantPhase.LISTENING -> "Ⅱ"
                        AssistantPhase.SPEAKING -> "♫"
                        AssistantPhase.PROCESSING -> "···"
                        AssistantPhase.ERROR -> "!"
                        AssistantPhase.IDLE -> "✳"
                    },
                    color = accent,
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Light
                )
                Text(
                    when (phase) {
                        AssistantPhase.LISTENING -> "LISTENING"
                        AssistantPhase.SPEAKING -> "SPEAKING"
                        AssistantPhase.PROCESSING -> "THINKING"
                        AssistantPhase.ERROR -> "RETRY"
                        AssistantPhase.IDLE -> "NYX"
                    },
                    color = NyxColors.TextSecondary,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
        }
    }
}

@Composable
private fun SectionHeading(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, color = NyxColors.Cyan, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Text(subtitle, color = NyxColors.TextSecondary, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun QuickCommand(label: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, NyxColors.Divider),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp)
    ) { Text(label, color = NyxColors.TextPrimary) }
}

@Composable
private fun MessageBubble(line: ChatLine) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = if (line.fromUser) Arrangement.End else Arrangement.Start) {
        Column(
            modifier = Modifier.fillMaxWidth(0.88f)
                .clip(
                    RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = if (line.fromUser) 18.dp else 5.dp,
                        bottomEnd = if (line.fromUser) 5.dp else 18.dp
                    )
                )
                .background(if (line.fromUser) NyxColors.SurfaceSoft else NyxColors.Surface)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(if (line.fromUser) "YOU" else "NYX · LOCAL", color = if (line.fromUser) NyxColors.Violet else NyxColors.Cyan, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            Text(line.text, style = MaterialTheme.typography.bodyMedium, color = NyxColors.TextPrimary)
        }
    }
}

@Composable
private fun SettingsCard(title: String, subtitle: String, content: @Composable () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = NyxColors.Surface)) {
        Column(modifier = Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = NyxColors.TextSecondary, style = MaterialTheme.typography.bodySmall)
            content()
        }
    }
}

private fun phaseTitle(phase: AssistantPhase, isOnline: Boolean): String = when (phase) {
    AssistantPhase.IDLE -> if (isOnline) "Ready when you are" else "Ready in local mode"
    AssistantPhase.LISTENING -> "I'm listening"
    AssistantPhase.PROCESSING -> "Working on it"
    AssistantPhase.SPEAKING -> "Speaking"
    AssistantPhase.ERROR -> "Something went wrong"
}

private fun phaseDescription(phase: AssistantPhase, isOnline: Boolean): String = when (phase) {
    AssistantPhase.IDLE -> if (isOnline) {
        "Tap the orb or type a command to get started."
    } else {
        "No connection detected. On-device commands are still available."
    }
    AssistantPhase.LISTENING -> "Speak naturally. Tap the orb when you're finished."
    AssistantPhase.PROCESSING -> "NYX is handling your request."
    AssistantPhase.SPEAKING -> "NYX is reading the response aloud."
    AssistantPhase.ERROR -> "Check the message below and try again."
}
