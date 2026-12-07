package com.example.maya.engine

import com.example.maya.model.CommandResult
import com.example.maya.model.MayaAction
import com.example.maya.model.MayaSettings
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class OfflineCommandRouter {

    fun route(rawInput: String, settings: MayaSettings): CommandResult {
        val boss = settings.userHonorific
        val assistant = settings.assistantName
        val cleaned = stripWakeWord(rawInput.trim(), settings)
        val lower = cleaned.lowercase(Locale.getDefault())

        if (cleaned.isBlank()) {
            val reply = "जी $boss... मैं सुन रही हूँ, बताइए क्या हुक्म है?"
            return CommandResult(
                spokenReply = reply,
                displayReply = reply,
                actionBadge = "WAKE READY"
            )
        }

        // 1. Speed-Dial Calling (Offline-First, Shopkeeper-Style Immediate Filler)
        val isCallIntent = CALL_KEYWORDS.any { lower.contains(it) }
        if (isCallIntent) {
            val matchedContact = settings.contacts.firstOrNull { contact ->
                val tokens = buildList {
                    add(contact.name.lowercase(Locale.getDefault()))
                    contact.aliases.split(",", " ", "/")
                        .map { it.trim().lowercase(Locale.getDefault()) }
                        .filter { it.length >= 2 }
                        .forEach { add(it) }
                }
                tokens.any { token -> token.isNotBlank() && lower.contains(token) }
            }

            if (matchedContact != null) {
                val reply =
                    "जी $boss, अभी ${matchedContact.name} का नंबर लगा रही हूँ... बस एक सेकंड रुकिए।"
                return CommandResult(
                    spokenReply = reply,
                    displayReply = "$reply\n📞 ${matchedContact.name} (${matchedContact.phoneNumber})",
                    action = MayaAction.MakeCall(matchedContact.name, matchedContact.phoneNumber),
                    actionBadge = "DIRECT CALL • OFFLINE"
                )
            }

            val rawDigits = Regex("""\+?\d[\d\s\-]{6,14}\d""").find(cleaned)?.value
                ?.replace(Regex("""[\s\-]"""), "")
            if (rawDigits != null) {
                val reply = "जी $boss, अभी $rawDigits पर कॉल लगा रही हूँ... बस एक सेकंड रुकिए।"
                return CommandResult(
                    spokenReply = reply,
                    displayReply = "$reply\n📞 $rawDigits",
                    action = MayaAction.MakeCall(rawDigits, rawDigits),
                    actionBadge = "DIRECT CALL • OFFLINE"
                )
            }

            val contactNames = settings.contacts.joinToString(", ") { it.name }
            val reply =
                "माफ़ कीजिए $boss, यह नाम आपकी स्पीड-डायल लिस्ट में नहीं मिला... अभी लिस्ट में $contactNames हैं। आप सेटिंग्स में नया नंबर जोड़ सकते हैं।"
            return CommandResult(
                spokenReply = reply,
                displayReply = reply,
                actionBadge = "CONTACT NOT FOUND"
            )
        }

        // 2. Flashlight / Torch Control (Offline Hardware)
        val isTorchIntent = TORCH_KEYWORDS.any { lower.contains(it) }
        if (isTorchIntent) {
            val turnOff = OFF_KEYWORDS.any { lower.contains(it) }
            val turnOn = !turnOff
            val reply = if (turnOn) {
                "जी $boss, अभी फ्लैशलाइट जला रही हूँ... एक सेकंड।"
            } else {
                "जी $boss, फ्लैशलाइट बंद कर रही हूँ।"
            }
            return CommandResult(
                spokenReply = reply,
                displayReply = reply,
                action = MayaAction.ToggleFlashlight(turnOn),
                actionBadge = if (turnOn) "TORCH ON • OFFLINE" else "TORCH OFF • OFFLINE"
            )
        }

        // 3. Floating Overlay Mode
        val isOverlayIntent = OVERLAY_KEYWORDS.any { lower.contains(it) }
        if (isOverlayIntent) {
            val turnOff = OFF_KEYWORDS.any { lower.contains(it) }
            val reply = if (!turnOff) {
                "जी $boss, फ्लोटिंग ओवरले बबल चालू कर रही हूँ... अब मैं किसी भी ऐप के ऊपर तैयार रहूँगी।"
            } else {
                "जी $boss, फ्लोटिंग ओवरले बंद कर रही हूँ।"
            }
            return CommandResult(
                spokenReply = reply,
                displayReply = reply,
                action = MayaAction.ToggleOverlay(!turnOff),
                actionBadge = if (!turnOff) "OVERLAY ON" else "OVERLAY OFF"
            )
        }

        // 4. App Shortcuts Launcher (Offline-First)
        val matchedApp = settings.appShortcuts.firstOrNull { app ->
            val triggerLower = app.triggerName.lowercase(Locale.getDefault())
            val hindiAlias = APP_HINDI_SYNONYMS[triggerLower].orEmpty()
            lower.contains(triggerLower) || hindiAlias.any { lower.contains(it) }
        }
        val isOpenIntent = OPEN_KEYWORDS.any { lower.contains(it) }
        if (matchedApp != null && (isOpenIntent || lower.trim() == matchedApp.triggerName.lowercase(Locale.getDefault()))) {
            val reply =
                "जी $boss, अभी ${matchedApp.triggerName} खोल रही हूँ... बस एक पल रुकिए।"
            return CommandResult(
                spokenReply = reply,
                displayReply = "$reply\n🚀 ${matchedApp.triggerName} (${matchedApp.packageName})",
                action = MayaAction.OpenApp(matchedApp.triggerName, matchedApp.packageName),
                actionBadge = "APP LAUNCH • OFFLINE"
            )
        }

        // 5. Settings Open Command
        if (SETTINGS_KEYWORDS.any { lower.contains(it) }) {
            val reply = "जी $boss, अभी सेटिंग्स पैनल खोल रही हूँ।"
            return CommandResult(
                spokenReply = reply,
                displayReply = reply,
                action = MayaAction.OpenSettings,
                actionBadge = "SETTINGS"
            )
        }

        // 6. Time & Date (100% Offline)
        if (TIME_KEYWORDS.any { lower.contains(it) }) {
            val cal = Calendar.getInstance()
            val hour = cal.get(Calendar.HOUR_OF_DAY)
            val timeStr = SimpleDateFormat("hh:mm a", Locale.ENGLISH).format(Date())
            val periodHindi = when (hour) {
                in 5..11 -> "सुबह के"
                in 12..16 -> "दोपहर के"
                in 17..20 -> "शाम के"
                else -> "रात के"
            }
            val reply = "जी $boss, अभी $periodHindi $timeStr बज रहे हैं।"
            return CommandResult(
                spokenReply = reply,
                displayReply = reply,
                actionBadge = "CLOCK • OFFLINE"
            )
        }

        if (DATE_KEYWORDS.any { lower.contains(it) }) {
            val dateStr = SimpleDateFormat("EEEE, dd MMMM yyyy", Locale("hi", "IN")).format(Date())
            val reply = "जी $boss, आज $dateStr है।"
            return CommandResult(
                spokenReply = reply,
                displayReply = reply,
                actionBadge = "CALENDAR • OFFLINE"
            )
        }

        // 7. Greetings / Identity / Help
        if (IDENTITY_KEYWORDS.any { lower.contains(it) }) {
            val reply =
                "मैं $assistant हूँ, $boss! आपकी पर्सनल ऑफ़लाइन-फ़र्स्ट AI असिस्टेंट... आप मुझसे कॉल लगवा सकते हैं, ऐप्स खुलवा सकते हैं, टॉर्च जला सकते हैं, या फ्लोटिंग ओवरले चालू कर सकते हैं।"
            return CommandResult(
                spokenReply = reply,
                displayReply = reply,
                actionBadge = "IDENTITY • OFFLINE"
            )
        }

        if (GREETING_KEYWORDS.any { lower == it || lower.startsWith("$it ") }) {
            val reply = "नमस्ते $boss! मैं $assistant हूँ... बताइए, आज क्या सेवा करूँ?"
            return CommandResult(
                spokenReply = reply,
                displayReply = reply,
                actionBadge = "ONLINE READY"
            )
        }

        if (THANKS_KEYWORDS.any { lower.contains(it) }) {
            val reply = "कोई बात नहीं $boss! आपकी सेवा में हमेशा हाज़िर हूँ।"
            return CommandResult(
                spokenReply = reply,
                displayReply = reply,
                actionBadge = "OFFLINE"
            )
        }

        // 8. General Online Q&A (Delegates to Optional Gemini API Key if configured)
        return CommandResult(
            spokenReply = "",
            displayReply = "",
            requiresOnlineAi = true
        )
    }

    private fun stripWakeWord(input: String, settings: MayaSettings): String {
        var text = input.trim()
        val wakeCandidates = listOf(
            settings.wakeWord,
            "हे ${settings.assistantName}",
            "hey ${settings.assistantName}",
            "ok ${settings.assistantName}",
            "ओके ${settings.assistantName}",
            "हे माया",
            "hey maya",
            "hi maya",
            "maya"
        ).filter { it.isNotBlank() }

        for (candidate in wakeCandidates) {
            if (text.lowercase(Locale.getDefault()).startsWith(candidate.lowercase(Locale.getDefault()))) {
                text = text.substring(candidate.length).trim(' ', ',', '.', '!', '?', '।')
                break
            }
        }
        return text
    }

    companion object {
        private val CALL_KEYWORDS = listOf(
            "कॉल", "call", "फोन", "phone", "डायल", "dial", "नंबर लगा", "लगाओ", "मिलाओ", "ring"
        )
        private val OPEN_KEYWORDS = listOf(
            "खोलो", "खोल दो", "खोल", "open", "चलाओ", "launch", "start", "शुरू करो", "ऑन करो"
        )
        private val TORCH_KEYWORDS = listOf(
            "टॉर्च", "torch", "flashlight", "फ्लैशलाइट", "फ्लैश", "बत्ती", "लाइट"
        )
        private val OFF_KEYWORDS = listOf(
            "बंद", "off", "बुझा", "close", "stop", "हटाओ", "disable"
        )
        private val OVERLAY_KEYWORDS = listOf(
            "ओवरले", "overlay", "floating", "फ्लोटिंग", "बबल", "bubble", "सर्कल"
        )
        private val SETTINGS_KEYWORDS = listOf(
            "सेटिंग", "setting", "settings", "कॉन्फ़िग"
        )
        private val TIME_KEYWORDS = listOf(
            "टाइम", "time", "समय", "कितने बजे", "क्या बजा", "clock"
        )
        private val DATE_KEYWORDS = listOf(
            "तारीख", "date", "आज कौन सा दिन", "आज क्या दिन", "today"
        )
        private val IDENTITY_KEYWORDS = listOf(
            "तुम कौन", "who are you", "तुम्हारा नाम", "your name", "परिचय", "help", "मदद", "क्या कर सकती"
        )
        private val GREETING_KEYWORDS = listOf(
            "नमस्ते", "नमस्कार", "हेलो", "हाय", "hello", "hi", "hey", "good morning", "good evening", "सुप्रभात"
        )
        private val THANKS_KEYWORDS = listOf(
            "शुक्रिया", "धन्यवाद", "thank", "thanks", "shukriya", "dhanyavad"
        )
        private val APP_HINDI_SYNONYMS = mapOf(
            "whatsapp" to listOf("व्हाट्सएप", "व्हाट्सऐप", "वाट्सएप", "वॉट्सऐप"),
            "instagram" to listOf("इंस्टाग्राम", "इंस्टा", "insta"),
            "youtube" to listOf("यूट्यूब", "यू ट्यूब"),
            "chrome" to listOf("क्रोम", "ब्राउज़र", "browser"),
            "maps" to listOf("मैप्स", "गूगल मैप", "नक्शा", "google maps"),
            "camera" to listOf("कैमरा", "फोटो")
        )
    }
}
