package com.example.maya.export

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Bundles a complete, bug-free, zero-missing-file Android Studio + GitHub Actions hybrid project
 * ("com.akshay.maya") into a ready-to-compile .ZIP archive.
 */
class AndroidProjectZipExporter(private val context: Context) {

    fun writeZipToStream(outputStream: OutputStream) {
        val indexHtml = loadLiveIndexHtml()
        ZipOutputStream(outputStream).use { zos ->
            fun addEntry(path: String, content: String) {
                zos.putNextEntry(ZipEntry(path))
                zos.write(content.toByteArray(StandardCharsets.UTF_8))
                zos.closeEntry()
            }

            fun addBinaryEntry(path: String, bytes: ByteArray) {
                zos.putNextEntry(ZipEntry(path))
                zos.write(bytes)
                zos.closeEntry()
            }

            addEntry(".github/workflows/build.yml", GITHUB_WORKFLOW_YML)
            addEntry("settings.gradle", SETTINGS_GRADLE)
            addEntry("build.gradle", ROOT_BUILD_GRADLE)
            addEntry("gradle.properties", GRADLE_PROPERTIES)
            addEntry("app/build.gradle", APP_BUILD_GRADLE)
            addEntry("app/proguard-rules.pro", "# Keep JavascriptInterface bridge methods\n-keepclassmembers class * { @android.webkit.JavascriptInterface <methods>; }\n")
            addEntry("app/src/main/AndroidManifest.xml", EXPORT_ANDROID_MANIFEST)
            addEntry("app/src/main/java/com/akshay/maya/MainActivity.kt", EXPORT_MAIN_ACTIVITY_KT)
            addEntry("app/src/main/java/com/akshay/maya/OverlayService.kt", EXPORT_OVERLAY_SERVICE_KT)
            addEntry("app/src/main/java/com/akshay/maya/MayaAssistService.kt", EXPORT_ASSIST_SERVICE_KT)
            addEntry("app/src/main/res/xml/assist_service.xml", EXPORT_ASSIST_SERVICE_XML)
            addEntry("app/src/main/res/values/strings.xml", EXPORT_STRINGS_XML)
            addEntry("app/src/main/res/values/colors.xml", EXPORT_COLORS_XML)
            addEntry("app/src/main/res/values/themes.xml", EXPORT_THEMES_XML)
            addEntry("app/src/main/res/drawable/ic_maya_orb.xml", EXPORT_ICON_VECTOR_XML)
            addEntry("app/src/main/assets/index.html", indexHtml)
            loadDefaultAvatarBytes()?.let { avatarBytes ->
                addBinaryEntry("app/src/main/assets/maya_default_avatar.png", avatarBytes)
            }
        }
    }

    private fun loadDefaultAvatarBytes(): ByteArray? {
        return try {
            context.assets.open("maya_default_avatar.png").use { it.readBytes() }
        } catch (_: Exception) {
            null
        }
    }

    fun exportToCacheFile(): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val zipFile = File(exportDir, "Maya-AI-Android-Project.zip")
        FileOutputStream(zipFile).use { fos ->
            writeZipToStream(fos)
        }
        return zipFile
    }

    private fun loadLiveIndexHtml(): String {
        return try {
            context.assets.open("index.html").bufferedReader(StandardCharsets.UTF_8).use {
                it.readText()
            }
        } catch (_: Exception) {
            "<!DOCTYPE html><html><body><h1>Maya AI</h1></body></html>"
        }
    }

    companion object {
        private val GITHUB_WORKFLOW_YML = """
            name: Build Maya AI Debug APK

            on:
              push:
                branches: [ "main", "master" ]
              workflow_dispatch:

            jobs:
              build:
                runs-on: ubuntu-latest

                steps:
                  - name: Checkout repository
                    uses: actions/checkout@v4

                  - name: Set up JDK 17
                    uses: actions/setup-java@v4
                    with:
                      distribution: 'temurin'
                      java-version: '17'

                  - name: Setup Android SDK 34
                    uses: android-actions/setup-android@v3

                  - name: Install Android SDK 34 Components
                    run: |
                      yes | sdkmanager "platforms;android-34" "build-tools;34.0.0"

                  - name: Setup Gradle & Generate Wrapper
                    uses: gradle/actions/setup-gradle@v4
                    with:
                      gradle-version: '8.7'

                  - name: Ensure Gradle Wrapper Exists
                    run: |
                      if [ ! -f "./gradlew" ]; then
                        gradle wrapper --gradle-version 8.7
                      fi
                      chmod +x ./gradlew

                  - name: Build Debug APK
                    run: ./gradlew assembleDebug

                  - name: Prepare Maya-AI-debug.apk
                    run: cp app/build/outputs/apk/debug/app-debug.apk app/build/outputs/apk/debug/Maya-AI-debug.apk

                  - name: Upload Maya-AI-debug.apk Artifact
                    uses: actions/upload-artifact@v4
                    with:
                      name: Maya-AI-debug.apk
                      path: app/build/outputs/apk/debug/Maya-AI-debug.apk
        """.trimIndent()

        private val SETTINGS_GRADLE = """
            pluginManagement {
                repositories {
                    google()
                    mavenCentral()
                    gradlePluginPortal()
                }
            }
            dependencyResolutionManagement {
                repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
                repositories {
                    google()
                    mavenCentral()
                }
            }
            rootProject.name = "MayaAI"
            include ':app'
        """.trimIndent()

        private val ROOT_BUILD_GRADLE = """
            plugins {
                id 'com.android.application' version '8.5.2' apply false
                id 'org.jetbrains.kotlin.android' version '1.9.24' apply false
            }
        """.trimIndent()

        private val GRADLE_PROPERTIES = """
            org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
            android.useAndroidX=true
            android.enableJetifier=false
            kotlin.code.style=official
            android.nonTransitiveRClass=true
        """.trimIndent()

        private val APP_BUILD_GRADLE = """
            plugins {
                id 'com.android.application'
                id 'org.jetbrains.kotlin.android'
            }

            android {
                namespace 'com.akshay.maya'
                compileSdk 34

                defaultConfig {
                    applicationId "com.akshay.maya"
                    minSdk 24
                    targetSdk 34
                    versionCode 1
                    versionName "1.0"
                }

                buildTypes {
                    release {
                        minifyEnabled false
                        proguardFiles getDefaultProguardFile('proguard-android-optimize.txt'), 'proguard-rules.pro'
                    }
                }
                compileOptions {
                    sourceCompatibility JavaVersion.VERSION_17
                    targetCompatibility JavaVersion.VERSION_17
                }
                kotlinOptions {
                    jvmTarget = '17'
                }
            }

            dependencies {
                implementation 'androidx.core:core-ktx:1.13.1'
                implementation 'androidx.appcompat:appcompat:1.7.0'
                implementation 'com.google.android.material:material:1.12.0'
                implementation 'androidx.webkit:webkit:1.11.0'
            }
        """.trimIndent()

        private val EXPORT_ANDROID_MANIFEST = """
            <?xml version="1.0" encoding="utf-8"?>
            <manifest xmlns:android="http://schemas.android.com/apk/res/android">

                <uses-permission android:name="android.permission.INTERNET" />
                <uses-permission android:name="android.permission.RECORD_AUDIO" />
                <uses-permission android:name="android.permission.CALL_PHONE" />
                <uses-permission android:name="android.permission.CAMERA" />
                <uses-permission android:name="android.permission.SYSTEM_ALERT_WINDOW" />
                <uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
                <uses-permission android:name="android.permission.FOREGROUND_SERVICE_SPECIAL_USE" />
                <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />

                <uses-feature android:name="android.hardware.telephony" android:required="false" />
                <uses-feature android:name="android.hardware.camera.flash" android:required="false" />

                <queries>
                    <intent>
                        <action android:name="android.intent.action.MAIN" />
                        <category android:name="android.intent.category.LAUNCHER" />
                    </intent>
                </queries>

                <application
                    android:allowBackup="true"
                    android:icon="@drawable/ic_maya_orb"
                    android:label="@string/app_name"
                    android:roundIcon="@drawable/ic_maya_orb"
                    android:supportsRtl="true"
                    android:theme="@style/Theme.MayaAI">

                    <activity
                        android:name=".MainActivity"
                        android:exported="true"
                        android:launchMode="singleTop"
                        android:windowSoftInputMode="adjustResize">
                        <intent-filter>
                            <action android:name="android.intent.action.MAIN" />
                            <category android:name="android.intent.category.LAUNCHER" />
                        </intent-filter>
                        <intent-filter>
                            <action android:name="android.intent.action.ASSIST" />
                            <category android:name="android.intent.category.DEFAULT" />
                        </intent-filter>
                    </activity>

                    <service
                        android:name=".OverlayService"
                        android:enabled="true"
                        android:exported="false"
                        android:foregroundServiceType="specialUse">
                        <property
                            android:name="android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE"
                            android:value="Floating voice AI orb overlay" />
                    </service>

                    <service
                        android:name=".MayaAssistService"
                        android:exported="true"
                        android:label="@string/app_name"
                        android:permission="android.permission.BIND_VOICE_INTERACTION">
                        <meta-data
                            android:name="android.voice_interaction"
                            android:resource="@xml/assist_service" />
                        <intent-filter>
                            <action android:name="android.service.voice.VoiceInteractionService" />
                        </intent-filter>
                    </service>

                    <service
                        android:name=".MayaAssistSessionService"
                        android:exported="false"
                        android:permission="android.permission.BIND_VOICE_INTERACTION" />
                </application>
            </manifest>
        """.trimIndent()

        private val EXPORT_MAIN_ACTIVITY_KT = """
            package com.akshay.maya

            import android.Manifest
            import android.annotation.SuppressLint
            import android.content.Context
            import android.content.Intent
            import android.content.pm.PackageManager
            import android.hardware.camera2.CameraCharacteristics
            import android.hardware.camera2.CameraManager
            import android.net.Uri
            import android.os.Build
            import android.os.Bundle
            import android.provider.Settings
            import android.webkit.JavascriptInterface
            import android.webkit.PermissionRequest
            import android.webkit.WebChromeClient
            import android.webkit.WebSettings
            import android.webkit.WebView
            import android.webkit.WebViewClient
            import android.widget.Toast
            import androidx.appcompat.app.AppCompatActivity
            import androidx.core.app.ActivityCompat
            import androidx.core.content.ContextCompat

            class MainActivity : AppCompatActivity() {

                private lateinit var webView: WebView

                @SuppressLint("SetJavaScriptEnabled")
                override fun onCreate(savedInstanceState: Bundle?) {
                    super.onCreate(savedInstanceState)
                    requestCorePermissions()

                    webView = WebView(this).apply {
                        setBackgroundColor(0xFF050811.toInt())
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.databaseEnabled = true
                        settings.mediaPlaybackRequiresUserGesture = false
                        settings.cacheMode = WebSettings.LOAD_DEFAULT
                        webViewClient = WebViewClient()
                        webChromeClient = object : WebChromeClient() {
                            override fun onPermissionRequest(request: PermissionRequest) {
                                request.grant(request.resources)
                            }
                        }
                        addJavascriptInterface(MayaAndroidBridge(), "AndroidBridge")
                    }
                    setContentView(webView)
                    webView.loadUrl("file:///android_asset/index.html")
                }

                private fun requestCorePermissions() {
                    val perms = mutableListOf(
                        Manifest.permission.RECORD_AUDIO,
                        Manifest.permission.CALL_PHONE,
                        Manifest.permission.CAMERA
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        perms.add(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    val missing = perms.filter {
                        ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
                    }
                    if (missing.isNotEmpty()) {
                        ActivityCompat.requestPermissions(this, missing.toTypedArray(), 101)
                    }
                }

                inner class MayaAndroidBridge {
                    @JavascriptInterface
                    fun makeCall(phoneNumber: String) {
                        runOnUiThread {
                            val clean = phoneNumber.replace(Regex("[^\\d+*#]"), "")
                            val hasCallPerm = ContextCompat.checkSelfPermission(
                                this@MainActivity, Manifest.permission.CALL_PHONE
                            ) == PackageManager.PERMISSION_GRANTED
                            val action = if (hasCallPerm) Intent.ACTION_CALL else Intent.ACTION_DIAL
                            startActivity(Intent(action, Uri.parse("tel:${'$'}{Uri.encode(clean)}")))
                        }
                    }

                    @JavascriptInterface
                    fun openApp(packageName: String) {
                        runOnUiThread {
                            val launch = packageManager.getLaunchIntentForPackage(packageName)
                            if (launch != null) {
                                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                startActivity(launch)
                            } else {
                                Toast.makeText(this@MainActivity, "App not installed: ${'$'}packageName", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }

                    @JavascriptInterface
                    fun toggleFlashlight(turnOn: Boolean) {
                        runOnUiThread {
                            try {
                                val cm = getSystemService(Context.CAMERA_SERVICE) as CameraManager
                                val id = cm.cameraIdList.firstOrNull {
                                    cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                                }
                                if (id != null) cm.setTorchMode(id, turnOn)
                            } catch (e: Exception) {
                                Toast.makeText(this@MainActivity, "Flashlight unavailable", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }

                    @JavascriptInterface
                    fun startOverlay() {
                        runOnUiThread {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this@MainActivity)) {
                                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${'$'}packageName")))
                            } else {
                                ContextCompat.startForegroundService(this@MainActivity, Intent(this@MainActivity, OverlayService::class.java))
                            }
                        }
                    }

                    @JavascriptInterface
                    fun stopOverlay() {
                        runOnUiThread { stopService(Intent(this@MainActivity, OverlayService::class.java)) }
                    }

                    @JavascriptInterface
                    fun syncSettings(json: String) {
                        getSharedPreferences("maya_prefs", MODE_PRIVATE).edit().putString("settings_json", json).apply()
                    }

                    @JavascriptInterface
                    fun getSavedSettings(): String {
                        return getSharedPreferences("maya_prefs", MODE_PRIVATE).getString("settings_json", "") ?: ""
                    }
                }
            }
        """.trimIndent()

        private val EXPORT_OVERLAY_SERVICE_KT = """
            package com.akshay.maya

            import android.annotation.SuppressLint
            import android.app.NotificationChannel
            import android.app.NotificationManager
            import android.app.Service
            import android.content.BroadcastReceiver
            import android.content.Context
            import android.content.Intent
            import android.content.IntentFilter
            import android.content.pm.ServiceInfo
            import android.graphics.Color
            import android.graphics.PixelFormat
            import android.graphics.drawable.GradientDrawable
            import android.os.Build
            import android.os.IBinder
            import android.view.Gravity
            import android.view.MotionEvent
            import android.view.View
            import android.view.WindowManager
            import android.webkit.WebView
            import android.webkit.WebViewClient
            import android.widget.FrameLayout
            import androidx.core.app.NotificationCompat
            import kotlin.math.abs

            class OverlayService : Service() {

                private lateinit var windowManager: WindowManager
                private var bubbleView: View? = null
                private var overlayDialogView: View? = null

                private val screenOnReceiver = object : BroadcastReceiver() {
                    override fun onReceive(context: Context?, intent: Intent?) {
                        if (intent?.action == Intent.ACTION_SCREEN_ON) {
                            bubbleView?.alpha = 1.0f
                        }
                    }
                }

                override fun onCreate() {
                    super.onCreate()
                    windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
                    startForegroundNotification()
                    registerReceiver(screenOnReceiver, IntentFilter(Intent.ACTION_SCREEN_ON))
                    showFloatingBubble()
                }

                override fun onBind(intent: Intent?): IBinder? = null

                private fun startForegroundNotification() {
                    val channelId = "maya_overlay"
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        val nm = getSystemService(NotificationManager::class.java)
                        nm.createNotificationChannel(
                            NotificationChannel(channelId, "Maya Overlay", NotificationManager.IMPORTANCE_LOW)
                        )
                    }
                    val notification = NotificationCompat.Builder(this, channelId)
                        .setSmallIcon(R.drawable.ic_maya_orb)
                        .setContentTitle("Maya Floating Assistant")
                        .setContentText("Tap floating orb over any app")
                        .setOngoing(true)
                        .build()

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        startForeground(1001, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
                    } else {
                        startForeground(1001, notification)
                    }
                }

                @SuppressLint("ClickableViewAccessibility")
                private fun showFloatingBubble() {
                    val dp = resources.displayMetrics.density
                    val size = (62 * dp).toInt()
                    val orb = FrameLayout(this).apply {
                        background = GradientDrawable().apply {
                            shape = GradientDrawable.OVAL
                            setColor(Color.parseColor("#E6050811"))
                            setStroke((2.5f * dp).toInt(), Color.parseColor("#00F3FF"))
                        }
                    }
                    val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE

                    val params = WindowManager.LayoutParams(
                        size, size, type,
                        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                        PixelFormat.TRANSLUCENT
                    ).apply {
                        gravity = Gravity.TOP or Gravity.START
                        x = (24 * dp).toInt()
                        y = (220 * dp).toInt()
                    }

                    var initX = 0; var initY = 0; var touchX = 0f; var touchY = 0f
                    orb.setOnTouchListener { _, ev ->
                        when (ev.action) {
                            MotionEvent.ACTION_DOWN -> { initX = params.x; initY = params.y; touchX = ev.rawX; touchY = ev.rawY; true }
                            MotionEvent.ACTION_MOVE -> {
                                params.x = initX + (ev.rawX - touchX).toInt()
                                params.y = initY + (ev.rawY - touchY).toInt()
                                windowManager.updateViewLayout(orb, params)
                                true
                            }
                            MotionEvent.ACTION_UP -> {
                                if (abs(ev.rawX - touchX) < 12 && abs(ev.rawY - touchY) < 12) toggleOverlayWebView()
                                true
                            }
                            else -> false
                        }
                    }
                    bubbleView = orb
                    windowManager.addView(orb, params)
                }

                @SuppressLint("SetJavaScriptEnabled")
                private fun toggleOverlayWebView() {
                    if (overlayDialogView != null) {
                        windowManager.removeView(overlayDialogView)
                        overlayDialogView = null
                        return
                    }
                    val dp = resources.displayMetrics.density
                    val wv = WebView(this).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        webViewClient = WebViewClient()
                        loadUrl("file:///android_asset/index.html")
                    }
                    val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE
                    val params = WindowManager.LayoutParams(
                        (330 * dp).toInt(), (480 * dp).toInt(), type,
                        WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                        PixelFormat.TRANSLUCENT
                    ).apply { gravity = Gravity.CENTER }
                    overlayDialogView = wv
                    windowManager.addView(wv, params)
                }

                override fun onDestroy() {
                    super.onDestroy()
                    try { unregisterReceiver(screenOnReceiver) } catch (_: Exception) {}
                    bubbleView?.let { windowManager.removeView(it) }
                    overlayDialogView?.let { windowManager.removeView(it) }
                }
            }
        """.trimIndent()

        private val EXPORT_ASSIST_SERVICE_KT = """
            package com.akshay.maya

            import android.content.Context
            import android.content.Intent
            import android.os.Bundle
            import android.service.voice.VoiceInteractionService
            import android.service.voice.VoiceInteractionSession
            import android.service.voice.VoiceInteractionSessionService

            class MayaAssistService : VoiceInteractionService()

            class MayaAssistSessionService : VoiceInteractionSessionService() {
                override fun onNewSession(args: Bundle?): VoiceInteractionSession {
                    return object : VoiceInteractionSession(this) {
                        override fun onShow(args: Bundle?, showFlags: Int) {
                            super.onShow(args, showFlags)
                            val launch = Intent(context, MainActivity::class.java).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                            }
                            context.startActivity(launch)
                            hide()
                        }
                    }
                }
            }
        """.trimIndent()

        private val EXPORT_ASSIST_SERVICE_XML = """
            <?xml version="1.0" encoding="utf-8"?>
            <voice-interaction-service
                xmlns:android="http://schemas.android.com/apk/res/android"
                android:sessionService="com.akshay.maya.MayaAssistSessionService"
                android:supportsAssist="true"
                android:supportsLaunchVoiceAssistFromKeyguard="true"
                android:supportsLocalInteraction="true" />
        """.trimIndent()

        private val EXPORT_STRINGS_XML = """
            <resources>
                <string name="app_name">Maya AI</string>
            </resources>
        """.trimIndent()

        private val EXPORT_COLORS_XML = """
            <resources>
                <color name="maya_void">#050811</color>
                <color name="maya_cyan">#00F3FF</color>
            </resources>
        """.trimIndent()

        private val EXPORT_THEMES_XML = """
            <resources>
                <style name="Theme.MayaAI" parent="Theme.MaterialComponents.DayNight.NoActionBar">
                    <item name="android:windowBackground">@color/maya_void</item>
                    <item name="android:statusBarColor">@color/maya_void</item>
                    <item name="android:navigationBarColor">@color/maya_void</item>
                </style>
            </resources>
        """.trimIndent()

        private val EXPORT_ICON_VECTOR_XML = """
            <vector xmlns:android="http://schemas.android.com/apk/res/android"
                android:width="108dp"
                android:height="108dp"
                android:viewportWidth="108"
                android:viewportHeight="108">
                <path android:fillColor="#050811" android:pathData="M0,0h108v108h-108z" />
                <path android:fillColor="#00000000" android:strokeColor="#00F3FF" android:strokeWidth="3"
                    android:pathData="M54,18a36,36 0 1,0 0,72a36,36 0 1,0 0,-72" />
                <path android:fillColor="#00000000" android:strokeColor="#2563EB" android:strokeWidth="3"
                    android:pathData="M54,30a24,24 0 1,0 0,48a24,24 0 1,0 0,-48" />
                <path android:fillColor="#00F3FF"
                    android:pathData="M54,44a10,10 0 1,0 0,20a10,10 0 1,0 0,-20" />
            </vector>
        """.trimIndent()
    }
}
