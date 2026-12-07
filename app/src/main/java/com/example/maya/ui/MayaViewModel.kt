package com.example.maya.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.maya.data.MayaSettingsRepository
import com.example.maya.engine.MayaOnlineAiClient
import com.example.maya.engine.MayaVoiceEngine
import com.example.maya.engine.NativeActionExecutor
import com.example.maya.engine.OfflineCommandRouter
import com.example.maya.model.AppShortcut
import com.example.maya.model.ChatMessage
import com.example.maya.model.MayaAction
import com.example.maya.model.MayaSettings
import com.example.maya.model.MessageSender
import com.example.maya.model.OrbState
import com.example.maya.model.SpeedDialContact
import com.example.maya.service.OverlayService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class MayaUiState(
    val settings: MayaSettings = MayaSettings(),
    val orbState: OrbState = OrbState.STANDBY,
    val micAmplitude: Float = 0f,
    val liveTranscript: String = "",
    val messages: List<ChatMessage> = emptyList(),
    val isOverlayActive: Boolean = false,
    val canDrawOverlays: Boolean = false,
    val isWebHudMode: Boolean = false,
    val isSettingsOpen: Boolean = false,
    val statusBanner: String? = null
)

class MayaViewModel(application: Application) : AndroidViewModel(application) {

    val settingsRepo = MayaSettingsRepository.getInstance(application)
    val actionExecutor = NativeActionExecutor(application)
    private val voiceEngine = MayaVoiceEngine(application)
    private val offlineRouter = OfflineCommandRouter()
    private val onlineAiClient = MayaOnlineAiClient()

    private val _uiState = MutableStateFlow(
        MayaUiState(
            settings = settingsRepo.settings.value,
            canDrawOverlays = actionExecutor.canDrawOverlays(),
            messages = listOf(buildWelcomeMessage(settingsRepo.settings.value))
        )
    )
    val uiState: StateFlow<MayaUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            settingsRepo.settings.collect { updated ->
                _uiState.update { it.copy(settings = updated) }
            }
        }
        viewModelScope.launch {
            OverlayService.isRunning.collect { running ->
                _uiState.update {
                    it.copy(
                        isOverlayActive = running,
                        canDrawOverlays = actionExecutor.canDrawOverlays()
                    )
                }
            }
        }
    }

    fun refreshOverlayPermission() {
        _uiState.update { it.copy(canDrawOverlays = actionExecutor.canDrawOverlays()) }
    }

    fun toggleListening() {
        val current = _uiState.value.orbState
        if (current == OrbState.LISTENING) {
            voiceEngine.stopListening()
            _uiState.update {
                it.copy(orbState = OrbState.STANDBY, micAmplitude = 0f, liveTranscript = "")
            }
            return
        }
        startVoiceListening()
    }

    fun startVoiceListening() {
        _uiState.update {
            it.copy(
                orbState = OrbState.LISTENING,
                liveTranscript = "सुन रही हूँ...",
                statusBanner = null
            )
        }
        voiceEngine.startListening(
            onReady = {
                _uiState.update {
                    it.copy(orbState = OrbState.LISTENING, liveTranscript = "बोलिए, सुन रही हूँ...")
                }
            },
            onRmsChanged = { rms ->
                _uiState.update { it.copy(micAmplitude = rms) }
            },
            onPartialResult = { partial ->
                _uiState.update { it.copy(liveTranscript = partial) }
            },
            onFinalResult = { spoken ->
                _uiState.update { it.copy(liveTranscript = "", micAmplitude = 0f) }
                submitCommand(spoken)
            },
            onError = { errMsg ->
                _uiState.update {
                    it.copy(
                        orbState = OrbState.STANDBY,
                        micAmplitude = 0f,
                        liveTranscript = "",
                        statusBanner = errMsg
                    )
                }
            }
        )
    }

    fun submitCommand(rawInput: String) {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return

        val settings = _uiState.value.settings
        appendMessage(MessageSender.USER, trimmed)
        _uiState.update { it.copy(orbState = OrbState.PROCESSING, statusBanner = null) }

        val offlineResult = offlineRouter.route(trimmed, settings)

        if (!offlineResult.requiresOnlineAi) {
            appendMessage(
                sender = MessageSender.ASSISTANT,
                text = offlineResult.displayReply,
                actionBadge = offlineResult.actionBadge
            )
            // Shopkeeper-Style Parallel Execution: Speak warmly FIRST, execute native action the exact ms speech finishes!
            voiceEngine.speak(
                text = offlineResult.spokenReply,
                pitch = settings.voicePitch,
                rate = settings.voiceRate,
                onStart = {
                    _uiState.update { it.copy(orbState = OrbState.SPEAKING) }
                },
                onComplete = {
                    _uiState.update { it.copy(orbState = OrbState.STANDBY) }
                    executePendingAction(offlineResult.action)
                }
            )
            return
        }

        // Optional Online Gemini Q&A (or graceful offline explanation if no key configured)
        viewModelScope.launch {
            val aiResult = onlineAiClient.askOnlineQuestion(trimmed, settings)
            aiResult.fold(
                onSuccess = { replyText ->
                    val badge = if (settings.geminiApiKey.isNotBlank()) "GEMINI ONLINE" else "OFFLINE MODE"
                    appendMessage(MessageSender.ASSISTANT, replyText, badge)
                    voiceEngine.speak(
                        text = replyText,
                        pitch = settings.voicePitch,
                        rate = settings.voiceRate,
                        onStart = { _uiState.update { it.copy(orbState = OrbState.SPEAKING) } },
                        onComplete = { _uiState.update { it.copy(orbState = OrbState.STANDBY) } }
                    )
                },
                onFailure = { error ->
                    val errText =
                        "माफ़ कीजिए ${settings.userHonorific}, ऑनलाइन जवाब नहीं मिल सका (${error.localizedMessage ?: "नेटवर्क त्रुटि"})। ऑफ़लाइन कमांड्स अभी भी चालू हैं।"
                    appendMessage(MessageSender.ASSISTANT, errText, "ONLINE ERROR")
                    voiceEngine.speak(
                        text = errText,
                        pitch = settings.voicePitch,
                        rate = settings.voiceRate,
                        onStart = { _uiState.update { it.copy(orbState = OrbState.SPEAKING) } },
                        onComplete = { _uiState.update { it.copy(orbState = OrbState.STANDBY) } }
                    )
                }
            )
        }
    }

    private fun executePendingAction(action: MayaAction) {
        when (action) {
            MayaAction.None -> Unit
            is MayaAction.MakeCall -> {
                val status = actionExecutor.makeCall(action.phoneNumber)
                showBanner(status)
            }
            is MayaAction.OpenApp -> {
                val status = actionExecutor.openApp(action.appName, action.packageName)
                showBanner(status)
            }
            is MayaAction.ToggleFlashlight -> {
                val status = actionExecutor.toggleFlashlight(action.turnOn)
                showBanner(status)
            }
            is MayaAction.ToggleOverlay -> {
                if (action.enable) {
                    val started = actionExecutor.startOverlay()
                    if (!started) {
                        showBanner("कृपया 'Display over other apps' परमिशन चालू करें, फिर ओवरले दबाएँ।")
                    }
                } else {
                    actionExecutor.stopOverlay()
                    showBanner("फ्लोटिंग ओवरले बंद हो गया।")
                }
                refreshOverlayPermission()
            }
            MayaAction.OpenSettings -> {
                setSettingsOpen(true)
            }
        }
    }

    fun toggleOverlayBubble() {
        if (_uiState.value.isOverlayActive) {
            actionExecutor.stopOverlay()
            showBanner("फ्लोटिंग ओवरले बंद हो गया।")
        } else {
            val started = actionExecutor.startOverlay()
            if (started) {
                showBanner("फ्लोटिंग ओवरले बबल चालू! अब किसी भी ऐप के ऊपर माया उपलब्ध है।")
            } else {
                showBanner("ओवरले परमिशन सेटिंग खोली गई है — अनुमति देकर वापस आएँ।")
            }
        }
        refreshOverlayPermission()
    }

    fun openOverlayPermissionSettings() {
        actionExecutor.openOverlayPermissionSettings()
    }

    fun openDefaultAssistantSettings() {
        actionExecutor.openDefaultAssistantSettings()
    }

    fun setSettingsOpen(open: Boolean) {
        _uiState.update { it.copy(isSettingsOpen = open) }
    }

    fun toggleWebHudMode() {
        _uiState.update { it.copy(isWebHudMode = !it.isWebHudMode) }
    }

    fun clearChatLog() {
        _uiState.update {
            it.copy(messages = listOf(buildWelcomeMessage(it.settings)))
        }
    }

    fun saveCoreSettings(
        assistantName: String,
        wakeWord: String,
        userHonorific: String,
        geminiApiKey: String,
        voicePitch: Float,
        voiceRate: Float
    ) {
        settingsRepo.updateSettings { current ->
            current.copy(
                assistantName = assistantName,
                wakeWord = wakeWord,
                userHonorific = userHonorific,
                geminiApiKey = geminiApiKey.trim(),
                voicePitch = voicePitch,
                voiceRate = voiceRate
            )
        }
        val updated = settingsRepo.settings.value
        val confirmation =
            "जी ${updated.userHonorific}, नई सेटिंग्स सेव हो गई हैं। अब मैं ${updated.assistantName} हूँ और वेक वर्ड '${updated.wakeWord}' सक्रिय है!"
        appendMessage(MessageSender.ASSISTANT, confirmation, "IDENTITY SYNCED")
        voiceEngine.speak(
            text = confirmation,
            pitch = updated.voicePitch,
            rate = updated.voiceRate,
            onStart = { _uiState.update { it.copy(orbState = OrbState.SPEAKING) } },
            onComplete = { _uiState.update { it.copy(orbState = OrbState.STANDBY) } }
        )
    }

    fun onAvatarImagePicked(uri: Uri) {
        val savedPath = settingsRepo.saveAvatarFromUri(uri)
        if (savedPath != null) {
            showBanner("🖼️ कस्टम अवतार फोटो ऑर्ब में सेट हो गई!")
        } else {
            showBanner("फोटो लोड नहीं हो सकी।")
        }
    }

    fun resetToDefaultMayaAvatar() {
        settingsRepo.resetToDefaultMayaAvatar()
        showBanner("🔄 डिफ़ॉल्ट क्रिमसन माया अवतार वापस सक्रिय हो गया!")
    }

    fun enableDarkCyberCoreMode() {
        settingsRepo.enableDarkCyberCoreMode()
        showBanner("🌑 डार्क साइबर मोड सक्रिय — प्योर क्रिमसन-सियान एनर्जी कोर।")
    }

    fun upsertContact(contact: SpeedDialContact) {
        settingsRepo.updateSettings { current ->
            val exists = current.contacts.any { it.id == contact.id }
            val next = if (exists) {
                current.contacts.map { if (it.id == contact.id) contact else it }
            } else {
                current.contacts + contact
            }
            current.copy(contacts = next)
        }
    }

    fun deleteContact(contactId: String) {
        settingsRepo.updateSettings { current ->
            current.copy(contacts = current.contacts.filterNot { it.id == contactId })
        }
    }

    fun upsertAppShortcut(shortcut: AppShortcut) {
        settingsRepo.updateSettings { current ->
            val exists = current.appShortcuts.any { it.id == shortcut.id }
            val next = if (exists) {
                current.appShortcuts.map { if (it.id == shortcut.id) shortcut else it }
            } else {
                current.appShortcuts + shortcut
            }
            current.copy(appShortcuts = next)
        }
    }

    fun deleteAppShortcut(shortcutId: String) {
        settingsRepo.updateSettings { current ->
            current.copy(appShortcuts = current.appShortcuts.filterNot { it.id == shortcutId })
        }
    }

    fun showBanner(message: String) {
        _uiState.update { it.copy(statusBanner = message) }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    private fun appendMessage(
        sender: MessageSender,
        text: String,
        actionBadge: String? = null
    ) {
        val time = SimpleDateFormat("hh:mm a", Locale.ENGLISH).format(Date())
        val msg = ChatMessage(
            sender = sender,
            text = text,
            timestamp = time,
            actionBadge = actionBadge
        )
        _uiState.update { it.copy(messages = it.messages + msg) }
    }

    private fun buildWelcomeMessage(settings: MayaSettings): ChatMessage {
        val time = SimpleDateFormat("hh:mm a", Locale.ENGLISH).format(Date())
        return ChatMessage(
            sender = MessageSender.ASSISTANT,
            text = "नमस्ते ${settings.userHonorific}! मैं ${settings.assistantName} हूँ — आपकी ऑफ़लाइन-फ़र्स्ट पर्सनल वॉइस असिस्टेंट। कॉल लगाने, ऐप्स खोलने, या टॉर्च चलाने के लिए ऑर्ब टैप करें या नीचे कमांड दें।",
            timestamp = time,
            actionBadge = "OFFLINE ENGINE READY"
        )
    }

    override fun onCleared() {
        super.onCleared()
        voiceEngine.release()
    }
}
