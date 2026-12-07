package com.example.maya.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.maya.bridge.MayaWebBridge
import com.example.maya.export.AndroidProjectZipExporter
import com.example.maya.model.ChatMessage
import com.example.maya.model.MessageSender
import com.example.maya.model.OrbState
import com.example.maya.ui.components.CyberHudBackground
import com.example.maya.ui.components.CyberOrbVisualizer
import com.example.maya.ui.components.HudGlassPanel
import com.example.maya.ui.components.MayaSettingsOverlay
import com.example.maya.ui.components.MayaTopHeader
import com.example.maya.ui.components.WebHudPreviewPane
import com.example.ui.theme.AmberDim
import com.example.ui.theme.AmberPulse
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.CyanBorder
import com.example.ui.theme.CyanSubtle
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassElevated
import com.example.ui.theme.HudTextMuted
import com.example.ui.theme.HudTextPrimary
import com.example.ui.theme.HudTextSecondary
import com.example.ui.theme.NeuralEmerald
import com.example.ui.theme.PanelDark
import com.example.ui.theme.VoidBlack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun MayaHomeScreen(
    viewModel: MayaViewModel,
    autoListenOnStart: Boolean = false
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val zipExporter = remember(context) { AndroidProjectZipExporter(context) }

    var inputText by remember { mutableStateOf("") }
    var pendingListenAfterPermission by remember { mutableStateOf(false) }

    // Refresh overlay permission whenever user returns from system settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshOverlayPermission()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Runtime permissions launcher (Mic, Call, Camera, Notifications)
    val permissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val micGranted = grants[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (pendingListenAfterPermission) {
            pendingListenAfterPermission = false
            if (micGranted) {
                viewModel.toggleListening()
            } else {
                viewModel.showBanner("वॉइस कमांड के लिए माइक परमिशन ज़रूरी है (आप नीचे टाइप भी कर सकते हैं)।")
            }
        }
    }

    fun triggerVoiceWithPermissionCheck() {
        val hasMic = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasMic) {
            viewModel.toggleListening()
        } else {
            pendingListenAfterPermission = true
            val toRequest = buildList {
                add(Manifest.permission.RECORD_AUDIO)
                add(Manifest.permission.CALL_PHONE)
                add(Manifest.permission.CAMERA)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    add(Manifest.permission.POST_NOTIFICATIONS)
                }
            }.toTypedArray()
            permissionsLauncher.launch(toRequest)
        }
    }

    LaunchedEffect(autoListenOnStart) {
        if (autoListenOnStart) {
            triggerVoiceWithPermissionCheck()
        }
    }

    // Zero-permission Android Photo Picker for custom circular orb avatar
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.onAvatarImagePicked(uri)
        }
    }

    // 1-Click Save Full Android + GitHub Actions Project (.ZIP) via SAF
    val createZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    try {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            zipExporter.writeZipToStream(out)
                        }
                        true
                    } catch (_: Exception) {
                        false
                    }
                }
                if (ok) {
                    viewModel.showBanner("📦 Maya-AI-Android-Project.zip सफलतापूर्वक सेव हो गया!")
                } else {
                    viewModel.showBanner("ZIP सेव करने में समस्या आई। कृपया Share विकल्प आज़माएँ।")
                }
            }
        }
    }

    fun shareExportedZip() {
        scope.launch {
            try {
                val file = withContext(Dispatchers.IO) { zipExporter.exportToCacheFile() }
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/zip"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, "Maya AI - Full Android Studio + GitHub Actions Project")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Share Maya AI Android Project (.ZIP)"))
            } catch (e: Exception) {
                viewModel.showBanner("Share त्रुटि: ${e.localizedMessage ?: "अज्ञात"}")
            }
        }
    }

    val webBridge = remember(viewModel) {
        MayaWebBridge(
            settingsRepo = viewModel.settingsRepo,
            actionExecutor = viewModel.actionExecutor,
            onRequestZipDownload = {
                createZipLauncher.launch("Maya-AI-Android-Project.zip")
            },
            onToast = { msg -> viewModel.showBanner(msg) }
        )
    }

    val listState = rememberLazyListState()
    LaunchedEffect(uiState.messages.size) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.lastIndex)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        CyberHudBackground()

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 860.dp)
            ) {
                // Top Header Bar
                MayaTopHeader(
                    displayTitle = uiState.settings.assistantDisplayTitle,
                    orbState = uiState.orbState,
                    isOverlayActive = uiState.isOverlayActive,
                    isWebHudMode = uiState.isWebHudMode,
                    onToggleOverlay = { viewModel.toggleOverlayBubble() },
                    onToggleWebHud = { viewModel.toggleWebHudMode() },
                    onOpenSettings = { viewModel.setSettingsOpen(true) }
                )

                // Live Feedback Banner
                AnimatedVisibility(
                    visible = !uiState.statusBanner.isNullOrBlank(),
                    enter = slideInVertically() + fadeIn(),
                    exit = slideOutVertically() + fadeOut()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(GlassElevated)
                            .border(1.dp, ElectricCyan.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = uiState.statusBanner.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = ElectricCyan,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { viewModel.dismissBanner() },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Dismiss notification",
                                tint = HudTextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                if (uiState.isWebHudMode) {
                    // Live Interactive Web Preview Mode (assets/index.html wired to native AndroidBridge)
                    HudGlassPanel(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        WebHudPreviewPane(bridge = webBridge)
                    }
                } else {
                    // Native Jetpack Compose Cyber-HUD Mode
                    CyberOrbVisualizer(
                        orbState = uiState.orbState,
                        avatarMode = uiState.settings.avatarMode,
                        avatarPath = uiState.settings.avatarPath,
                        micAmplitude = uiState.micAmplitude,
                        wakeWord = uiState.settings.wakeWord,
                        liveTranscript = uiState.liveTranscript,
                        onOrbClick = { triggerVoiceWithPermissionCheck() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                    )

                    // Neural Comms Log Panel
                    HudGlassPanel(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(VoidBlack.copy(alpha = 0.52f))
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .width(3.dp)
                                            .height(14.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(ElectricCyan)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "COMMS LOG // OFFLINE-FIRST ROUTER",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = HudTextSecondary
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .border(1.dp, CyanBorder.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                                        .clickable { viewModel.clearChatLog() }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                        .testTag("clear_log_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteSweep,
                                        contentDescription = null,
                                        tint = HudTextSecondary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.action_clear_log),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = HudTextSecondary
                                    )
                                }
                            }

                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("comms_log_list")
                            ) {
                                items(uiState.messages, key = { it.id }) { msg ->
                                    CommsMessageBubble(
                                        message = msg,
                                        assistantName = uiState.settings.assistantName,
                                        bossName = uiState.settings.userHonorific
                                    )
                                }
                            }
                        }
                    }

                    // Dynamic Quick Voice Command Chips
                    val topContactName = uiState.settings.contacts.firstOrNull()?.name ?: "पापा जी"
                    val topApp1 = uiState.settings.appShortcuts.getOrNull(0)?.triggerName ?: "WhatsApp"
                    val topApp2 = uiState.settings.appShortcuts.getOrNull(2)?.triggerName ?: "YouTube"
                    val quickCommands = listOf(
                        "📞 $topContactName को कॉल" to "$topContactName को कॉल लगाओ",
                        "💬 $topApp1 खोलो" to "$topApp1 खोलो",
                        "▶️ $topApp2 खोलो" to "$topApp2 खोलो",
                        "🔦 टॉर्च जलाओ" to "टॉर्च जलाओ",
                        "🕒 टाइम बताओ" to "टाइम क्या हुआ है?",
                        "🫧 ओवरले चालू" to "ओवरले चालू करो"
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        quickCommands.forEachIndexed { idx, (label, command) ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(PanelDark.copy(alpha = 0.92f))
                                    .border(1.dp, CyanBorder, RoundedCornerShape(99.dp))
                                    .clickable { viewModel.submitCommand(command) }
                                    .padding(horizontal = 13.dp, vertical = 8.dp)
                                    .testTag("quick_chip_$idx")
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ElectricCyan
                                )
                            }
                        }
                    }

                    // Bottom Command Bar (Mic + Text Input + Send)
                    HudGlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp)
                        ) {
                            val isListening = uiState.orbState == OrbState.LISTENING
                            IconButton(
                                onClick = { triggerVoiceWithPermissionCheck() },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isListening) AmberDim else CyanSubtle)
                                    .border(
                                        1.dp,
                                        if (isListening) AmberPulse else CyanBorder,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .testTag("mic_listen_button")
                            ) {
                                Icon(
                                    imageVector = if (isListening) Icons.Default.MicOff else Icons.Default.Mic,
                                    contentDescription = stringResource(R.string.cd_mic_button),
                                    tint = if (isListening) AmberPulse else ElectricCyan
                                )
                            }

                            Box(
                                contentAlignment = Alignment.CenterStart,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(VoidBlack.copy(alpha = 0.78f))
                                    .border(1.dp, CyanBorder.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 14.dp)
                            ) {
                                if (inputText.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.hint_command_input),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = HudTextMuted
                                    )
                                }
                                BasicTextField(
                                    value = inputText,
                                    onValueChange = { inputText = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = HudTextPrimary),
                                    cursorBrush = SolidColor(ElectricCyan),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                    keyboardActions = KeyboardActions(
                                        onSend = {
                                            if (inputText.isNotBlank()) {
                                                viewModel.submitCommand(inputText)
                                                inputText = ""
                                            }
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("command_text_input")
                                )
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                ElectricCyan.copy(alpha = 0.28f),
                                                CobaltBlue.copy(alpha = 0.52f)
                                            )
                                        )
                                    )
                                    .border(1.dp, ElectricCyan.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                                    .clickable {
                                        if (inputText.isNotBlank()) {
                                            viewModel.submitCommand(inputText)
                                            inputText = ""
                                        }
                                    }
                                    .padding(horizontal = 14.dp)
                                    .testTag("send_command_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = stringResource(R.string.cd_send_button),
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Full Dynamic Settings Modal Sheet
        AnimatedVisibility(
            visible = uiState.isSettingsOpen,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            MayaSettingsOverlay(
                settings = uiState.settings,
                isOverlayActive = uiState.isOverlayActive,
                canDrawOverlays = uiState.canDrawOverlays,
                onClose = { viewModel.setSettingsOpen(false) },
                onSaveCoreSettings = { name, wake, boss, key, pitch, rate ->
                    viewModel.saveCoreSettings(name, wake, boss, key, pitch, rate)
                },
                onPickPhoto = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onResetDefaultMayaAvatar = { viewModel.resetToDefaultMayaAvatar() },
                onEnableDarkCyberMode = { viewModel.enableDarkCyberCoreMode() },
                onToggleOverlay = { viewModel.toggleOverlayBubble() },
                onOpenOverlayPermission = { viewModel.openOverlayPermissionSettings() },
                onOpenDefaultAssistantSettings = { viewModel.openDefaultAssistantSettings() },
                onUpsertContact = { viewModel.upsertContact(it) },
                onDeleteContact = { viewModel.deleteContact(it) },
                onUpsertAppShortcut = { viewModel.upsertAppShortcut(it) },
                onDeleteAppShortcut = { viewModel.deleteAppShortcut(it) },
                onDownloadZip = {
                    createZipLauncher.launch("Maya-AI-Android-Project.zip")
                },
                onShareZip = { shareExportedZip() }
            )
        }
    }
}

@Composable
private fun CommsMessageBubble(
    message: ChatMessage,
    assistantName: String,
    bossName: String
) {
    val isUser = message.sender == MessageSender.USER
    Column(
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
        ) {
            Text(
                text = "${if (isUser) bossName else assistantName} • ${message.timestamp}",
                style = MaterialTheme.typography.labelSmall,
                color = HudTextMuted
            )
            if (!message.actionBadge.isNullOrBlank()) {
                Text(
                    text = message.actionBadge,
                    style = MaterialTheme.typography.labelSmall,
                    color = NeuralEmerald,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(NeuralEmerald.copy(alpha = 0.14f))
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                )
            }
        }

        val bubbleShape = RoundedCornerShape(
            topStart = 14.dp,
            topEnd = 14.dp,
            bottomStart = if (isUser) 14.dp else 4.dp,
            bottomEnd = if (isUser) 4.dp else 14.dp
        )
        Box(
            modifier = Modifier
                .widthIn(max = 320.dp)
                .clip(bubbleShape)
                .background(
                    if (isUser) {
                        Brush.linearGradient(
                            listOf(
                                CobaltBlue.copy(alpha = 0.42f),
                                ElectricCyan.copy(alpha = 0.16f)
                            )
                        )
                    } else {
                        Brush.linearGradient(
                            listOf(
                                GlassElevated.copy(alpha = 0.92f),
                                PanelDark.copy(alpha = 0.92f)
                            )
                        )
                    }
                )
                .border(
                    width = 1.dp,
                    color = if (isUser) CobaltBlue.copy(alpha = 0.65f) else CyanBorder,
                    shape = bubbleShape
                )
                .padding(horizontal = 13.dp, vertical = 10.dp)
        ) {
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyMedium,
                color = HudTextPrimary
            )
        }
    }
}
