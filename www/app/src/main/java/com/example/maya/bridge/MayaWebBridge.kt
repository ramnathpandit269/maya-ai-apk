package com.example.maya.bridge

import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import com.example.maya.data.MayaSettingsRepository
import com.example.maya.engine.NativeActionExecutor

/**
 * Live JavaScript bridge wired into the embedded Interactive Web HUD (assets/index.html)
 * so Web HUD actions execute real native Android calls, app launches, torch, overlay, and ZIP export.
 */
class MayaWebBridge(
    private val settingsRepo: MayaSettingsRepository,
    private val actionExecutor: NativeActionExecutor,
    private val onRequestZipDownload: () -> Unit,
    private val onToast: (String) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun makeCall(phoneNumber: String) {
        mainHandler.post {
            val status = actionExecutor.makeCall(phoneNumber)
            onToast(status)
        }
    }

    @JavascriptInterface
    fun openApp(packageName: String) {
        mainHandler.post {
            val status = actionExecutor.openApp(packageName, packageName)
            onToast(status)
        }
    }

    @JavascriptInterface
    fun toggleFlashlight(turnOn: Boolean) {
        mainHandler.post {
            val status = actionExecutor.toggleFlashlight(turnOn)
            onToast(status)
        }
    }

    @JavascriptInterface
    fun startOverlay() {
        mainHandler.post {
            val started = actionExecutor.startOverlay()
            if (!started) {
                onToast("ओवरले परमिशन दें, फिर दोबारा चालू करें।")
            }
        }
    }

    @JavascriptInterface
    fun stopOverlay() {
        mainHandler.post {
            actionExecutor.stopOverlay()
            onToast("फ्लोटिंग ओवरले बंद हो गया।")
        }
    }

    @JavascriptInterface
    fun syncSettings(json: String) {
        settingsRepo.saveSettingsFromJson(json)
    }

    @JavascriptInterface
    fun getSavedSettings(): String {
        return settingsRepo.exportForWebBridgeJson()
    }

    @JavascriptInterface
    fun downloadProjectZip() {
        mainHandler.post {
            onRequestZipDownload()
        }
    }
}
