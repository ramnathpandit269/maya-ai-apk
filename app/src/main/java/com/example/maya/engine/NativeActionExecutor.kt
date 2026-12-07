package com.example.maya.engine

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.example.maya.service.OverlayService

class NativeActionExecutor(context: Context) {

    private val appContext = context.applicationContext

    fun makeCall(phoneNumber: String): String {
        val sanitized = phoneNumber.replace(Regex("""[^\d+*#]"""), "")
        if (sanitized.isBlank()) {
            return "अमान्य फ़ोन नंबर।"
        }
        val hasCallPermission = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED

        val action = if (hasCallPermission) Intent.ACTION_CALL else Intent.ACTION_DIAL
        return try {
            val intent = Intent(action, Uri.parse("tel:${Uri.encode(sanitized)}")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(intent)
            if (hasCallPermission) {
                "डायरेक्ट कॉल शुरू: $sanitized"
            } else {
                "डायलर खोला गया (डायरेक्ट कॉल के लिए Call परमिशन दें): $sanitized"
            }
        } catch (e: Exception) {
            "कॉल शुरू नहीं हो सकी: ${e.localizedMessage ?: "अज्ञात त्रुटि"}"
        }
    }

    fun openApp(appName: String, packageName: String): String {
        return try {
            val launchIntent = appContext.packageManager.getLaunchIntentForPackage(packageName)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                appContext.startActivity(launchIntent)
                "$appName खोला गया।"
            } else {
                "$appName ($packageName) इस डिवाइस पर इंस्टॉल नहीं है।"
            }
        } catch (e: Exception) {
            "$appName नहीं खुल सका: ${e.localizedMessage ?: "त्रुटि"}"
        }
    }

    fun toggleFlashlight(turnOn: Boolean): String {
        return try {
            val cameraManager =
                appContext.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
                    ?: return "कैमरा सर्विस उपलब्ध नहीं है।"
            val flashCameraId = cameraManager.cameraIdList.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return "इस डिवाइस में फ्लैशलाइट हार्डवेयर उपलब्ध नहीं है।"

            cameraManager.setTorchMode(flashCameraId, turnOn)
            if (turnOn) "फ्लैशलाइट चालू हो गई।" else "फ्लैशलाइट बंद हो गई।"
        } catch (e: Exception) {
            "फ्लैशलाइट कंट्रोल नहीं हो सका: ${e.localizedMessage ?: "हार्डवेयर अनुपलब्ध"}"
        }
    }

    fun canDrawOverlays(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(appContext)
        } else {
            true
        }
    }

    fun openOverlayPermissionSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${appContext.packageName}")
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                appContext.startActivity(intent)
            } catch (_: Exception) {
                // Ignore on devices without overlay settings activity
            }
        }
    }

    fun openDefaultAssistantSettings() {
        try {
            val intent = Intent(Settings.ACTION_VOICE_INPUT_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(intent)
        } catch (_: Exception) {
            try {
                val fallback = Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                appContext.startActivity(fallback)
            } catch (_: Exception) {
                // Ignore
            }
        }
    }

    fun startOverlay(): Boolean {
        if (!canDrawOverlays()) {
            openOverlayPermissionSettings()
            return false
        }
        val intent = Intent(appContext, OverlayService::class.java)
        ContextCompat.startForegroundService(appContext, intent)
        return true
    }

    fun stopOverlay() {
        val intent = Intent(appContext, OverlayService::class.java)
        appContext.stopService(intent)
    }
}
