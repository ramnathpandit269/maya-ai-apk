package com.example.maya.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Assistant
import androidx.compose.material.icons.filled.BubbleChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.maya.model.AppShortcut
import com.example.maya.model.AvatarDisplayMode
import com.example.maya.model.MayaSettings
import com.example.maya.model.SpeedDialContact
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.CrimsonDim
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.CyanBorder
import com.example.ui.theme.CyanSubtle
import com.example.ui.theme.DangerDim
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldDim
import com.example.ui.theme.GlassElevated
import com.example.ui.theme.HudTextMuted
import com.example.ui.theme.HudTextPrimary
import com.example.ui.theme.HudTextSecondary
import com.example.ui.theme.NeuralEmerald
import com.example.ui.theme.PanelDark
import com.example.ui.theme.VoidBlack
import java.io.File
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MayaSettingsOverlay(
    settings: MayaSettings,
    isOverlayActive: Boolean,
    canDrawOverlays: Boolean,
    onClose: () -> Unit,
    onSaveCoreSettings: (
        assistantName: String,
        wakeWord: String,
        userHonorific: String,
        geminiApiKey: String,
        pitch: Float,
        rate: Float
    ) -> Unit,
    onPickPhoto: () -> Unit,
    onResetDefaultMayaAvatar: () -> Unit,
    onEnableDarkCyberMode: () -> Unit,
    onToggleOverlay: () -> Unit,
    onOpenOverlayPermission: () -> Unit,
    onOpenDefaultAssistantSettings: () -> Unit,
    onUpsertContact: (SpeedDialContact) -> Unit,
    onDeleteContact: (String) -> Unit,
    onUpsertAppShortcut: (AppShortcut) -> Unit,
    onDeleteAppShortcut: (String) -> Unit,
    onDownloadZip: () -> Unit,
    onShareZip: () -> Unit
) {
    BackHandler(onBack = onClose)

    var assistantName by remember(settings.assistantName) { mutableStateOf(settings.assistantName) }
    var wakeWord by remember(settings.wakeWord) { mutableStateOf(settings.wakeWord) }
    var userHonorific by remember(settings.userHonorific) { mutableStateOf(settings.userHonorific) }
    var geminiApiKey by remember(settings.geminiApiKey) { mutableStateOf(settings.geminiApiKey) }
    var showApiKey by remember { mutableStateOf(false) }
    var voicePitch by remember(settings.voicePitch) { mutableFloatStateOf(settings.voicePitch) }
    var voiceRate by remember(settings.voiceRate) { mutableFloatStateOf(settings.voiceRate) }

    // Contact editor state
    var editingContactId by remember { mutableStateOf<String?>(null) }
    var contactName by remember { mutableStateOf("") }
    var contactAliases by remember { mutableStateOf("") }
    var contactPhone by remember { mutableStateOf("") }

    // App shortcut editor state
    var editingAppId by remember { mutableStateOf<String?>(null) }
    var appTrigger by remember { mutableStateOf("") }
    var appPackage by remember { mutableStateOf("") }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ElectricCyan,
        unfocusedBorderColor = CyanBorder,
        focusedTextColor = HudTextPrimary,
        unfocusedTextColor = HudTextPrimary,
        focusedLabelColor = ElectricCyan,
        unfocusedLabelColor = HudTextSecondary,
        cursorColor = ElectricCyan,
        focusedContainerColor = VoidBlack.copy(alpha = 0.8f),
        unfocusedContainerColor = VoidBlack.copy(alpha = 0.65f)
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack.copy(alpha = 0.88f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(12.dp)
    ) {
        Surface(
            color = PanelDark,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .border(1.dp, CyanBorder, RoundedCornerShape(20.dp))
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(GlassElevated)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = "⚙️ CFG // MAYA SETTINGS",
                        style = MaterialTheme.typography.titleMedium,
                        color = ElectricCyan
                    )
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("close_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.cd_close_settings),
                            tint = HudTextPrimary
                        )
                    }
                }

                // Scrollable Body
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    // 1. Dynamic Assistant Name & Wake Word
                    SettingsSectionCard(title = "1. DYNAMIC NAME & WAKE WORD", icon = Icons.Default.Person) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                Triple("माया", "हे माया", "Maya"),
                                Triple("Jarvis", "Hey Jarvis", "Jarvis"),
                                Triple("Ultron", "Hey Ultron", "Ultron")
                            ).forEach { (presetName, presetWake, label) ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(CyanSubtle)
                                        .border(1.dp, CyanBorder, RoundedCornerShape(99.dp))
                                        .clickable {
                                            assistantName = presetName
                                            wakeWord = presetWake
                                        }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ElectricCyan
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = assistantName,
                            onValueChange = { assistantName = it },
                            label = { Text("Assistant Name (माया / Jarvis / Ultron)") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("assistant_name_input")
                        )

                        OutlinedTextField(
                            value = wakeWord,
                            onValueChange = { wakeWord = it },
                            label = { Text("Wake Phrase (हे माया / Hey Maya)") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wake_word_input")
                        )

                        OutlinedTextField(
                            value = userHonorific,
                            onValueChange = { userHonorific = it },
                            label = { Text("Respectful User Name (अक्षय बॉस)") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(
                            text = "Hindi Female Voice Pitch: ${"%.2f".format(voicePitch)} • Rate: ${"%.2f".format(voiceRate)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = HudTextSecondary
                        )
                        Slider(
                            value = voicePitch,
                            onValueChange = { voicePitch = it },
                            valueRange = 0.85f..1.35f,
                            colors = SliderDefaults.colors(
                                thumbColor = ElectricCyan,
                                activeTrackColor = ElectricCyan
                            )
                        )
                        Slider(
                            value = voiceRate,
                            onValueChange = { voiceRate = it },
                            valueRange = 0.75f..1.25f,
                            colors = SliderDefaults.colors(
                                thumbColor = NeuralEmerald,
                                activeTrackColor = NeuralEmerald
                            )
                        )
                    }

                    // 2. Orb Avatar / सर्कल फोटो सेटिंग (3 Modes)
                    SettingsSectionCard(
                        title = "2. ORB AVATAR / सर्कल फोटो सेटिंग",
                        icon = Icons.Default.Image
                    ) {
                        val hasCustomPhoto =
                            !settings.avatarPath.isNullOrBlank() && File(settings.avatarPath).exists()
                        val modeLabel = when (settings.avatarMode) {
                            AvatarDisplayMode.DEFAULT_MAYA -> "डिफ़ॉल्ट क्रिमसन माया अवतार सक्रिय"
                            AvatarDisplayMode.CUSTOM_PHOTO -> "कस्टम गैलरी फोटो सक्रिय"
                            AvatarDisplayMode.DARK_CORE_ONLY -> "डार्क साइबर एनर्जी कोर सक्रिय"
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(VoidBlack)
                                    .border(
                                        2.dp,
                                        if (settings.avatarMode == AvatarDisplayMode.DARK_CORE_ONLY) ElectricCyan else CrimsonGlow,
                                        CircleShape
                                    )
                            ) {
                                when (settings.avatarMode) {
                                    AvatarDisplayMode.DEFAULT_MAYA -> {
                                        Image(
                                            painter = painterResource(id = R.drawable.maya_default_avatar),
                                            contentDescription = stringResource(R.string.cd_avatar_image),
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    AvatarDisplayMode.CUSTOM_PHOTO -> {
                                        if (hasCustomPhoto && settings.avatarPath != null) {
                                            AsyncImage(
                                                model = File(settings.avatarPath),
                                                contentDescription = stringResource(R.string.cd_avatar_image),
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Image(
                                                painter = painterResource(id = R.drawable.maya_default_avatar),
                                                contentDescription = stringResource(R.string.cd_avatar_image),
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                    AvatarDisplayMode.DARK_CORE_ONLY -> {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(CrimsonDim)
                                                .border(1.8.dp, ElectricCyan, CircleShape)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(CrimsonGlow)
                                            )
                                        }
                                    }
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = modeLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = HudTextPrimary
                                )
                                Text(
                                    text = "कस्टम फोटो अपलोड करें, डिफ़ॉल्ट माया वापस लाएं, या डार्क साइबर कोर चुनें।",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = HudTextSecondary
                                )
                            }
                        }

                        Button(
                            onClick = onPickPhoto,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CobaltBlue,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pick_avatar_photo_button")
                        ) {
                            Text("🖼️ नई फोटो चुनें (Upload Custom Photo)")
                        }

                        Button(
                            onClick = onResetDefaultMayaAvatar,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CrimsonDim,
                                contentColor = HudTextPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    1.dp,
                                    if (settings.avatarMode == AvatarDisplayMode.DEFAULT_MAYA) CrimsonGlow else CyanBorder,
                                    RoundedCornerShape(24.dp)
                                )
                                .testTag("reset_default_maya_avatar_button")
                        ) {
                            Text("🔄 डिफ़ॉल्ट माया अवतार वापस लाएं (Reset to Default Maya Image)")
                        }

                        OutlinedButton(
                            onClick = onEnableDarkCyberMode,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = if (settings.avatarMode == AvatarDisplayMode.DARK_CORE_ONLY) ElectricCyan else HudTextPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dark_cyber_core_mode_button")
                        ) {
                            Text("🌑 डार्क साइबर मोड (Hide Photo / Dark Core Only)")
                        }
                    }

                    // 3. Floating Overlay Circle & Default Digital Assistant
                    SettingsSectionCard(title = "3. FLOATING OVERLAY & ASSISTANT", icon = Icons.Default.BubbleChart) {
                        Text(
                            text = if (canDrawOverlays) {
                                "Overlay Permission: GRANTED • Floats over Instagram, YouTube & Home"
                            } else {
                                "Overlay Permission: NOT GRANTED • Tap below to allow"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (canDrawOverlays) NeuralEmerald else HudTextSecondary
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = onToggleOverlay,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isOverlayActive) DangerRed else NeuralEmerald,
                                    contentColor = VoidBlack
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_toggle_overlay_button")
                            ) {
                                Text(if (isOverlayActive) "Stop Overlay" else "Start Overlay")
                            }
                            OutlinedButton(
                                onClick = onOpenOverlayPermission,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Overlay Perm", color = ElectricCyan)
                            }
                        }

                        OutlinedButton(
                            onClick = onOpenDefaultAssistantSettings,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("default_assistant_settings_button")
                        ) {
                            Icon(Icons.Default.Assistant, contentDescription = null, tint = ElectricCyan)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Set Maya as Default Digital Assistant", color = ElectricCyan)
                        }
                    }

                    // 4. Custom Speed-Dial Contacts Manager
                    SettingsSectionCard(title = "4. SPEED-DIAL CONTACTS (OFFLINE CALL)", icon = Icons.Default.Phone) {
                        settings.contacts.forEach { contact ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(VoidBlack.copy(alpha = 0.72f))
                                    .border(1.dp, CyanBorder.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(contact.name, style = MaterialTheme.typography.titleSmall, color = HudTextPrimary)
                                    Text(
                                        text = "${contact.phoneNumber}${if (contact.aliases.isNotBlank()) " • ${contact.aliases}" else ""}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = HudTextSecondary
                                    )
                                }
                                IconButton(onClick = {
                                    editingContactId = contact.id
                                    contactName = contact.name
                                    contactAliases = contact.aliases
                                    contactPhone = contact.phoneNumber
                                }) {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = stringResource(R.string.cd_edit_item),
                                        tint = ElectricCyan
                                    )
                                }
                                IconButton(onClick = { onDeleteContact(contact.id) }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = stringResource(R.string.cd_delete_item),
                                        tint = DangerRed
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = contactName,
                            onValueChange = { contactName = it },
                            label = { Text("Contact Name (e.g. पापा जी)") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("contact_name_input")
                        )
                        OutlinedTextField(
                            value = contactPhone,
                            onValueChange = { contactPhone = it },
                            label = { Text("Phone Number (e.g. +919876543210)") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("contact_phone_input")
                        )
                        OutlinedTextField(
                            value = contactAliases,
                            onValueChange = { contactAliases = it },
                            label = { Text("Voice Aliases (optional, e.g. papa,dad)") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                if (contactName.isNotBlank() && contactPhone.isNotBlank()) {
                                    onUpsertContact(
                                        SpeedDialContact(
                                            id = editingContactId ?: UUID.randomUUID().toString(),
                                            name = contactName.trim(),
                                            aliases = contactAliases.trim(),
                                            phoneNumber = contactPhone.trim()
                                        )
                                    )
                                    editingContactId = null
                                    contactName = ""
                                    contactAliases = ""
                                    contactPhone = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyanSubtle,
                                contentColor = ElectricCyan
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_contact_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (editingContactId != null) "Update Contact" else "Add Speed-Dial Contact")
                        }
                    }

                    // 5. Custom App Shortcuts Manager
                    SettingsSectionCard(title = "5. APP SHORTCUTS (OFFLINE LAUNCHER)", icon = Icons.Default.Apps) {
                        settings.appShortcuts.forEach { shortcut ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(VoidBlack.copy(alpha = 0.72f))
                                    .border(1.dp, CyanBorder.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(shortcut.triggerName, style = MaterialTheme.typography.titleSmall, color = HudTextPrimary)
                                    Text(shortcut.packageName, style = MaterialTheme.typography.bodySmall, color = HudTextSecondary)
                                }
                                IconButton(onClick = {
                                    editingAppId = shortcut.id
                                    appTrigger = shortcut.triggerName
                                    appPackage = shortcut.packageName
                                }) {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = stringResource(R.string.cd_edit_item),
                                        tint = ElectricCyan
                                    )
                                }
                                IconButton(onClick = { onDeleteAppShortcut(shortcut.id) }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = stringResource(R.string.cd_delete_item),
                                        tint = DangerRed
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = appTrigger,
                            onValueChange = { appTrigger = it },
                            label = { Text("Voice Trigger Name (e.g. WhatsApp)") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("app_trigger_input")
                        )
                        OutlinedTextField(
                            value = appPackage,
                            onValueChange = { appPackage = it },
                            label = { Text("Android Package (e.g. com.whatsapp)") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("app_package_input")
                        )
                        Button(
                            onClick = {
                                if (appTrigger.isNotBlank() && appPackage.isNotBlank()) {
                                    onUpsertAppShortcut(
                                        AppShortcut(
                                            id = editingAppId ?: UUID.randomUUID().toString(),
                                            triggerName = appTrigger.trim(),
                                            packageName = appPackage.trim()
                                        )
                                    )
                                    editingAppId = null
                                    appTrigger = ""
                                    appPackage = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyanSubtle,
                                contentColor = ElectricCyan
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_app_shortcut_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (editingAppId != null) "Update App Shortcut" else "Add App Shortcut")
                        }
                    }

                    // 6. Optional Gemini API Key Field
                    SettingsSectionCard(title = "6. OPTIONAL GEMINI API KEY (ONLINE Q&A)", icon = Icons.Default.Key) {
                        Text(
                            text = "100% Optional — Offline commands (calls, apps, torch, clock, overlay) work completely without internet or any API key.",
                            style = MaterialTheme.typography.bodySmall,
                            color = HudTextSecondary
                        )
                        OutlinedTextField(
                            value = geminiApiKey,
                            onValueChange = { geminiApiKey = it },
                            label = { Text("Gemini API Key (Optional)") },
                            singleLine = true,
                            visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showApiKey = !showApiKey }) {
                                    Icon(
                                        imageVector = if (showApiKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = stringResource(R.string.cd_toggle_api_key),
                                        tint = ElectricCyan
                                    )
                                }
                            },
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("gemini_api_key_input")
                        )
                    }

                    // 7. 1-Click Full Native Android + GitHub Actions .ZIP Export
                    SettingsSectionCard(title = "7. ANDROID STUDIO + GITHUB ACTIONS EXPORT", icon = Icons.Default.Archive) {
                        Text(
                            text = "Includes .github/workflows/build.yml (JDK 17 + SDK 34 -> Maya-AI-debug.apk), Gradle files, Manifest, MainActivity.kt, OverlayService.kt, MayaAssistService.kt, assist_service.xml & live index.html.",
                            style = MaterialTheme.typography.bodySmall,
                            color = HudTextSecondary
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = onDownloadZip,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeuralEmerald,
                                    contentColor = VoidBlack
                                ),
                                modifier = Modifier
                                    .weight(1.4f)
                                    .testTag("download_project_zip_button")
                            ) {
                                Text("📦 Save Full Project (.ZIP)")
                            }
                            OutlinedButton(
                                onClick = onShareZip,
                                modifier = Modifier
                                    .weight(0.9f)
                                    .testTag("share_project_zip_button")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Share", color = ElectricCyan)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                }

                // Bottom Save Bar
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(GlassElevated)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Button(
                        onClick = {
                            onSaveCoreSettings(
                                assistantName,
                                wakeWord,
                                userHonorific,
                                geminiApiKey,
                                voicePitch,
                                voiceRate
                            )
                            onClose()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = VoidBlack
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_settings_button")
                    ) {
                        Text("Save & Sync Maya Settings", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(GlassElevated.copy(alpha = 0.72f))
            .border(1.dp, CyanBorder.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = ElectricCyan
            )
        }
        content()
    }
}
