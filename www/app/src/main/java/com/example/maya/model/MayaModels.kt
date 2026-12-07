package com.example.maya.model

import java.util.UUID

enum class OrbState {
    STANDBY,
    LISTENING,
    PROCESSING,
    SPEAKING
}

enum class MessageSender {
    USER,
    ASSISTANT
}

enum class AvatarDisplayMode {
    DEFAULT_MAYA,
    CUSTOM_PHOTO,
    DARK_CORE_ONLY
}

data class SpeedDialContact(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val aliases: String = "",
    val phoneNumber: String
)

data class AppShortcut(
    val id: String = UUID.randomUUID().toString(),
    val triggerName: String,
    val packageName: String
)

data class MayaSettings(
    val assistantName: String = "माया",
    val assistantDisplayTitle: String = "MAYA",
    val wakeWord: String = "हे माया",
    val userHonorific: String = "अक्षय बॉस",
    val avatarMode: AvatarDisplayMode = AvatarDisplayMode.DEFAULT_MAYA,
    val avatarPath: String? = null,
    val geminiApiKey: String = "",
    val voicePitch: Float = 1.12f,
    val voiceRate: Float = 0.96f,
    val contacts: List<SpeedDialContact> = defaultContacts(),
    val appShortcuts: List<AppShortcut> = defaultAppShortcuts()
) {
    companion object {
        fun defaultContacts(): List<SpeedDialContact> = listOf(
            SpeedDialContact(
                id = "contact_papa",
                name = "पापा जी",
                aliases = "papa,dad,father,pitaji,papa ji",
                phoneNumber = "+919876543210"
            ),
            SpeedDialContact(
                id = "contact_mummy",
                name = "मम्मी जी",
                aliases = "mummy,mom,maa,mother,mummy ji",
                phoneNumber = "+919876543211"
            ),
            SpeedDialContact(
                id = "contact_home",
                name = "घर",
                aliases = "home,ghar,family",
                phoneNumber = "+919876543212"
            )
        )

        fun defaultAppShortcuts(): List<AppShortcut> = listOf(
            AppShortcut(
                id = "app_whatsapp",
                triggerName = "WhatsApp",
                packageName = "com.whatsapp"
            ),
            AppShortcut(
                id = "app_instagram",
                triggerName = "Instagram",
                packageName = "com.instagram.android"
            ),
            AppShortcut(
                id = "app_youtube",
                triggerName = "YouTube",
                packageName = "com.google.android.youtube"
            ),
            AppShortcut(
                id = "app_chrome",
                triggerName = "Chrome",
                packageName = "com.android.chrome"
            ),
            AppShortcut(
                id = "app_maps",
                triggerName = "Maps",
                packageName = "com.google.android.apps.maps"
            )
        )
    }
}

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val sender: MessageSender,
    val text: String,
    val timestamp: String,
    val actionBadge: String? = null
)

sealed interface MayaAction {
    data object None : MayaAction
    data class MakeCall(val contactName: String, val phoneNumber: String) : MayaAction
    data class OpenApp(val appName: String, val packageName: String) : MayaAction
    data class ToggleFlashlight(val turnOn: Boolean) : MayaAction
    data class ToggleOverlay(val enable: Boolean) : MayaAction
    data object OpenSettings : MayaAction
}

data class CommandResult(
    val spokenReply: String,
    val displayReply: String,
    val action: MayaAction = MayaAction.None,
    val actionBadge: String? = null,
    val requiresOnlineAi: Boolean = false
)
