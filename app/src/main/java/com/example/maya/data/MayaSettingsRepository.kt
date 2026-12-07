package com.example.maya.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.example.maya.model.AppShortcut
import com.example.maya.model.AvatarDisplayMode
import com.example.maya.model.MayaSettings
import com.example.maya.model.SpeedDialContact
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

class MayaSettingsRepository private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<MayaSettings> = _settings.asStateFlow()

    private fun loadSettings(): MayaSettings {
        val raw = prefs.getString(KEY_SETTINGS_JSON, null) ?: return MayaSettings()
        return try {
            fromJson(JSONObject(raw))
        } catch (_: Exception) {
            MayaSettings()
        }
    }

    fun updateSettings(transform: (MayaSettings) -> MayaSettings) {
        val updated = transform(_settings.value)
        saveSettings(updated)
    }

    fun saveSettings(newSettings: MayaSettings) {
        val normalized = newSettings.copy(
            assistantName = newSettings.assistantName.trim().ifBlank { "माया" },
            assistantDisplayTitle = deriveDisplayTitle(
                newSettings.assistantName.trim().ifBlank { "माया" }
            ),
            wakeWord = newSettings.wakeWord.trim().ifBlank { "हे माया" },
            userHonorific = newSettings.userHonorific.trim().ifBlank { "अक्षय बॉस" }
        )
        prefs.edit().putString(KEY_SETTINGS_JSON, toJson(normalized).toString()).apply()
        _settings.value = normalized
    }

    fun saveSettingsFromJson(jsonString: String) {
        try {
            val json = JSONObject(jsonString)
            val current = _settings.value
            val parsed = fromJson(json, fallbackAvatarPath = current.avatarPath)
            val avatarDataUrl = json.optString("avatarDataUrl", "")
            val webMode = json.optString("avatarMode", "").lowercase()
            val resolvedMode = when (webMode) {
                "dark", "dark_core_only" -> AvatarDisplayMode.DARK_CORE_ONLY
                "custom", "custom_photo" -> AvatarDisplayMode.CUSTOM_PHOTO
                "default", "default_maya" -> AvatarDisplayMode.DEFAULT_MAYA
                else -> parsed.avatarMode
            }
            val finalSettings = when {
                resolvedMode == AvatarDisplayMode.DARK_CORE_ONLY -> {
                    parsed.copy(avatarMode = AvatarDisplayMode.DARK_CORE_ONLY)
                }
                resolvedMode == AvatarDisplayMode.DEFAULT_MAYA -> {
                    parsed.copy(avatarMode = AvatarDisplayMode.DEFAULT_MAYA)
                }
                avatarDataUrl.startsWith("data:image") -> {
                    val savedPath = saveBase64Avatar(avatarDataUrl)
                    parsed.copy(
                        avatarMode = AvatarDisplayMode.CUSTOM_PHOTO,
                        avatarPath = savedPath ?: current.avatarPath
                    )
                }
                else -> parsed.copy(avatarMode = resolvedMode)
            }
            saveSettings(finalSettings)
        } catch (_: Exception) {
            // Keep existing valid settings if payload is malformed
        }
    }

    fun saveAvatarFromUri(uri: Uri): String? {
        return try {
            val inputStream = appContext.contentResolver.openInputStream(uri) ?: return null
            val original = inputStream.use { BitmapFactory.decodeStream(it) } ?: return null
            val scaled = scaleCenterCrop(original, 512)
            val avatarDir = File(appContext.filesDir, "avatars").apply { mkdirs() }
            // Use timestamped file so Coil/Compose detects image update cleanly
            avatarDir.listFiles()?.forEach { it.delete() }
            val outFile = File(avatarDir, "maya_avatar_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 90, fos)
            }
            if (scaled != original) scaled.recycle()
            original.recycle()
            updateSettings {
                it.copy(
                    avatarMode = AvatarDisplayMode.CUSTOM_PHOTO,
                    avatarPath = outFile.absolutePath
                )
            }
            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    private fun saveBase64Avatar(dataUrl: String): String? {
        return try {
            val commaIndex = dataUrl.indexOf(',')
            if (commaIndex < 0) return null
            val bytes = Base64.decode(dataUrl.substring(commaIndex + 1), Base64.DEFAULT)
            val original = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
            val scaled = scaleCenterCrop(original, 512)
            val avatarDir = File(appContext.filesDir, "avatars").apply { mkdirs() }
            avatarDir.listFiles()?.forEach { it.delete() }
            val outFile = File(avatarDir, "maya_avatar_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 90, fos)
            }
            if (scaled != original) scaled.recycle()
            original.recycle()
            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun resetToDefaultMayaAvatar() {
        updateSettings { it.copy(avatarMode = AvatarDisplayMode.DEFAULT_MAYA) }
    }

    fun enableDarkCyberCoreMode() {
        updateSettings { it.copy(avatarMode = AvatarDisplayMode.DARK_CORE_ONLY) }
    }

    fun removeAvatar() {
        deleteAvatarFile()
        updateSettings {
            it.copy(
                avatarMode = AvatarDisplayMode.DARK_CORE_ONLY,
                avatarPath = null
            )
        }
    }

    private fun deleteAvatarFile() {
        val avatarDir = File(appContext.filesDir, "avatars")
        avatarDir.listFiles()?.forEach { it.delete() }
    }

    fun exportForWebBridgeJson(): String {
        val current = _settings.value
        val obj = toJson(current)
        obj.put(
            "avatarMode",
            when (current.avatarMode) {
                AvatarDisplayMode.DEFAULT_MAYA -> "default"
                AvatarDisplayMode.CUSTOM_PHOTO -> "custom"
                AvatarDisplayMode.DARK_CORE_ONLY -> "dark"
            }
        )
        val avatarFile = current.avatarPath?.let { File(it) }
        if (avatarFile != null && avatarFile.exists()) {
            try {
                val bmp = BitmapFactory.decodeFile(avatarFile.absolutePath)
                if (bmp != null) {
                    val small = scaleCenterCrop(bmp, 320)
                    val baos = ByteArrayOutputStream()
                    small.compress(Bitmap.CompressFormat.JPEG, 82, baos)
                    val encoded = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                    obj.put("avatarDataUrl", "data:image/jpeg;base64,$encoded")
                    if (small != bmp) small.recycle()
                    bmp.recycle()
                }
            } catch (_: Exception) {
                // Ignore avatar encoding error
            }
        } else {
            obj.put("avatarDataUrl", "")
        }
        return obj.toString()
    }

    private fun scaleCenterCrop(source: Bitmap, targetSize: Int): Bitmap {
        val size = minOf(source.width, source.height)
        val x = (source.width - size) / 2
        val y = (source.height - size) / 2
        val squared = Bitmap.createBitmap(source, x, y, size, size)
        val scaled = Bitmap.createScaledBitmap(squared, targetSize, targetSize, true)
        if (squared != source && squared != scaled) squared.recycle()
        return scaled
    }

    private fun deriveDisplayTitle(name: String): String {
        return when (name.lowercase()) {
            "माया", "maya" -> "MAYA"
            "जार्विस", "jarvis" -> "JARVIS"
            "अल्ट्रॉन", "ultron" -> "ULTRON"
            else -> name.uppercase()
        }
    }

    private fun toJson(s: MayaSettings): JSONObject {
        val contactsArr = JSONArray()
        s.contacts.forEach { c ->
            contactsArr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("aliases", c.aliases)
                    put("phoneNumber", c.phoneNumber)
                }
            )
        }
        val appsArr = JSONArray()
        s.appShortcuts.forEach { a ->
            appsArr.put(
                JSONObject().apply {
                    put("id", a.id)
                    put("triggerName", a.triggerName)
                    put("packageName", a.packageName)
                }
            )
        }
        return JSONObject().apply {
            put("assistantName", s.assistantName)
            put("assistantDisplayTitle", s.assistantDisplayTitle)
            put("wakeWord", s.wakeWord)
            put("userHonorific", s.userHonorific)
            put("avatarMode", s.avatarMode.name)
            put("avatarPath", s.avatarPath ?: "")
            put("geminiApiKey", s.geminiApiKey)
            put("voicePitch", s.voicePitch.toDouble())
            put("voiceRate", s.voiceRate.toDouble())
            put("contacts", contactsArr)
            put("appShortcuts", appsArr)
        }
    }

    private fun fromJson(obj: JSONObject, fallbackAvatarPath: String? = null): MayaSettings {
        val contactsList = mutableListOf<SpeedDialContact>()
        val contactsArr = obj.optJSONArray("contacts")
        if (contactsArr != null) {
            for (i in 0 until contactsArr.length()) {
                val c = contactsArr.optJSONObject(i) ?: continue
                val name = c.optString("name", "").trim()
                val phone = c.optString("phoneNumber", "").trim()
                if (name.isNotEmpty() && phone.isNotEmpty()) {
                    contactsList.add(
                        SpeedDialContact(
                            id = c.optString("id").ifBlank { "c_$i" },
                            name = name,
                            aliases = c.optString("aliases", ""),
                            phoneNumber = phone
                        )
                    )
                }
            }
        }

        val appsList = mutableListOf<AppShortcut>()
        val appsArr = obj.optJSONArray("appShortcuts")
        if (appsArr != null) {
            for (i in 0 until appsArr.length()) {
                val a = appsArr.optJSONObject(i) ?: continue
                val trigger = a.optString("triggerName", "").trim()
                val pkg = a.optString("packageName", "").trim()
                if (trigger.isNotEmpty() && pkg.isNotEmpty()) {
                    appsList.add(
                        AppShortcut(
                            id = a.optString("id").ifBlank { "a_$i" },
                            triggerName = trigger,
                            packageName = pkg
                        )
                    )
                }
            }
        }

        val avatarRaw = obj.optString("avatarPath", "").ifBlank { fallbackAvatarPath }
        val validAvatar = avatarRaw?.takeIf { File(it).exists() }
        val modeRaw = obj.optString("avatarMode", AvatarDisplayMode.DEFAULT_MAYA.name)
        val parsedMode = when (modeRaw.uppercase()) {
            "CUSTOM_PHOTO", "CUSTOM" ->
                if (validAvatar != null) AvatarDisplayMode.CUSTOM_PHOTO else AvatarDisplayMode.DEFAULT_MAYA
            "DARK_CORE_ONLY", "DARK" -> AvatarDisplayMode.DARK_CORE_ONLY
            else -> AvatarDisplayMode.DEFAULT_MAYA
        }
        val assistantName = obj.optString("assistantName", "माया").ifBlank { "माया" }

        return MayaSettings(
            assistantName = assistantName,
            assistantDisplayTitle = obj.optString("assistantDisplayTitle")
                .ifBlank { deriveDisplayTitle(assistantName) },
            wakeWord = obj.optString("wakeWord", "हे माया").ifBlank { "हे माया" },
            userHonorific = obj.optString("userHonorific", "अक्षय बॉस").ifBlank { "अक्षय बॉस" },
            avatarMode = parsedMode,
            avatarPath = validAvatar,
            geminiApiKey = obj.optString("geminiApiKey", ""),
            voicePitch = obj.optDouble("voicePitch", 1.12).toFloat().coerceIn(0.6f, 1.6f),
            voiceRate = obj.optDouble("voiceRate", 0.96).toFloat().coerceIn(0.6f, 1.5f),
            contacts = if (contactsArr != null) contactsList else MayaSettings.defaultContacts(),
            appShortcuts = if (appsArr != null) appsList else MayaSettings.defaultAppShortcuts()
        )
    }

    companion object {
        private const val PREFS_NAME = "maya_ai_prefs_v1"
        private const val KEY_SETTINGS_JSON = "maya_settings_json"

        @Volatile
        private var instance: MayaSettingsRepository? = null

        fun getInstance(context: Context): MayaSettingsRepository {
            return instance ?: synchronized(this) {
                instance ?: MayaSettingsRepository(context).also { instance = it }
            }
        }
    }
}
