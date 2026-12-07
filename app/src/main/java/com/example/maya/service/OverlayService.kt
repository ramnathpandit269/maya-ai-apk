package com.example.maya.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.maya.data.MayaSettingsRepository
import com.example.maya.engine.MayaVoiceEngine
import com.example.maya.engine.NativeActionExecutor
import com.example.maya.engine.OfflineCommandRouter
import com.example.maya.model.AvatarDisplayMode
import com.example.maya.model.MayaAction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.abs

class OverlayService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var windowManager: WindowManager
    private lateinit var settingsRepo: MayaSettingsRepository
    private lateinit var voiceEngine: MayaVoiceEngine
    private lateinit var commandRouter: OfflineCommandRouter
    private lateinit var actionExecutor: NativeActionExecutor

    private var bubbleView: View? = null
    private var panelView: View? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var panelParams: WindowManager.LayoutParams? = null
    private var statusTextView: TextView? = null
    private var titleTextView: TextView? = null
    private var bubbleAvatarView: ImageView? = null
    private var bubbleCoreDot: View? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        settingsRepo = MayaSettingsRepository.getInstance(this)
        voiceEngine = MayaVoiceEngine(this)
        commandRouter = OfflineCommandRouter()
        actionExecutor = NativeActionExecutor(this)

        startForegroundNotification()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this)) {
            setupFloatingBubble()
            observeSettings()
            _isRunning.value = true
        } else {
            stopSelf()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startForegroundNotification() {
        val channelId = "maya_overlay_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                getString(R.string.overlay_notification_channel),
                NotificationManager.IMPORTANCE_LOW
            )
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }

        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, OverlayService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.overlay_notification_title))
            .setContentText(getString(R.string.overlay_notification_text))
            .setContentIntent(openAppIntent)
            .addAction(0, "Stop Overlay", stopIntent)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun setupFloatingBubble() {
        val dp = resources.displayMetrics.density
        val orbSize = (64 * dp).toInt()

        val root = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#E6050811"))
                setStroke((2.5f * dp).toInt(), Color.parseColor("#00F3FF"))
            }
            elevation = 14f * dp
            clipToOutline = true
        }

        val innerDot = View(this).apply {
            val dotSize = (26 * dp).toInt()
            layoutParams = FrameLayout.LayoutParams(dotSize, dotSize, Gravity.CENTER)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#3300F3FF"))
                setStroke((2 * dp).toInt(), Color.parseColor("#00F3FF"))
            }
        }
        bubbleCoreDot = innerDot
        root.addView(innerDot)

        val avatarImg = ImageView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            scaleType = ImageView.ScaleType.CENTER_CROP
            visibility = View.GONE
        }
        bubbleAvatarView = avatarImg
        root.addView(avatarImg)

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            orbSize,
            orbSize,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (20 * dp).toInt()
            y = (220 * dp).toInt()
        }

        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f

        root.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX + (event.rawX - touchX).toInt()
                    params.y = initialY + (event.rawY - touchY).toInt()
                    try {
                        windowManager.updateViewLayout(root, params)
                    } catch (_: Exception) {
                        // Ignore
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    val moved = abs(event.rawX - touchX) > 12 || abs(event.rawY - touchY) > 12
                    if (!moved) {
                        toggleMiniCommandPanel()
                    }
                    true
                }
                else -> false
            }
        }

        bubbleParams = params
        bubbleView = root
        try {
            windowManager.addView(root, params)
        } catch (_: Exception) {
            stopSelf()
        }
    }

    private fun observeSettings() {
        serviceScope.launch {
            settingsRepo.settings.collect { settings ->
                titleTextView?.text = "${settings.assistantDisplayTitle} // FLOATING HUD"
                when (settings.avatarMode) {
                    AvatarDisplayMode.DARK_CORE_ONLY -> {
                        bubbleAvatarView?.visibility = View.GONE
                        bubbleCoreDot?.visibility = View.VISIBLE
                    }
                    AvatarDisplayMode.CUSTOM_PHOTO -> {
                        val avatarPath = settings.avatarPath
                        val bmp = if (avatarPath != null && File(avatarPath).exists()) {
                            BitmapFactory.decodeFile(avatarPath)
                        } else null
                        if (bmp != null) {
                            bubbleAvatarView?.setImageBitmap(bmp)
                        } else {
                            bubbleAvatarView?.setImageResource(R.drawable.maya_default_avatar)
                        }
                        bubbleAvatarView?.visibility = View.VISIBLE
                        bubbleCoreDot?.visibility = View.GONE
                    }
                    AvatarDisplayMode.DEFAULT_MAYA -> {
                        bubbleAvatarView?.setImageResource(R.drawable.maya_default_avatar)
                        bubbleAvatarView?.visibility = View.VISIBLE
                        bubbleCoreDot?.visibility = View.GONE
                    }
                }
            }
        }
    }

    private fun toggleMiniCommandPanel() {
        if (panelView != null) {
            removeMiniPanel()
            return
        }
        val dp = resources.displayMetrics.density
        val settings = settingsRepo.settings.value

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((16 * dp).toInt(), (14 * dp).toInt(), (16 * dp).toInt(), (14 * dp).toInt())
            background = GradientDrawable().apply {
                cornerRadius = 18f * dp
                setColor(Color.parseColor("#F00A1122"))
                setStroke((1.5f * dp).toInt(), Color.parseColor("#00F3FF"))
            }
        }

        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val title = TextView(this).apply {
            text = "${settings.assistantDisplayTitle} // FLOATING HUD"
            setTextColor(Color.parseColor("#00F3FF"))
            textSize = 13f
            typeface = Typeface.MONOSPACE
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        titleTextView = title

        val closeBtn = TextView(this).apply {
            text = "✕"
            setTextColor(Color.parseColor("#E6F4FF"))
            textSize = 16f
            setPadding((12 * dp).toInt(), (4 * dp).toInt(), (6 * dp).toInt(), (4 * dp).toInt())
            setOnClickListener { removeMiniPanel() }
        }
        headerRow.addView(title)
        headerRow.addView(closeBtn)
        container.addView(headerRow)

        val status = TextView(this).apply {
            text = "जी ${settings.userHonorific}, कमांड के लिए तैयार हूँ।"
            setTextColor(Color.parseColor("#E6F4FF"))
            textSize = 13f
            setPadding(0, (10 * dp).toInt(), 0, (12 * dp).toInt())
        }
        statusTextView = status
        container.addView(status)

        val actionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val listenBtn = makeOverlayButton("🎤 बोलें", "#1F00F3FF", "#00F3FF") {
            triggerOverlayVoiceListen()
        }
        val openAppBtn = makeOverlayButton("⚡ Full HUD", "#262563EB", "#E6F4FF") {
            removeMiniPanel()
            val intent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            startActivity(intent)
        }
        val stopOverlayBtn = makeOverlayButton("बंद करें", "#26EF4444", "#FCA5A5") {
            stopSelf()
        }

        actionRow.addView(listenBtn)
        actionRow.addView(openAppBtn)
        actionRow.addView(stopOverlayBtn)
        container.addView(actionRow)

        val quickRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, (10 * dp).toInt(), 0, 0)
        }
        val topContact = settings.contacts.firstOrNull()
        if (topContact != null) {
            quickRow.addView(
                makeOverlayButton("📞 ${topContact.name}", "#1A10B981", "#6EE7B7") {
                    executeOverlayCommand("${topContact.name} को कॉल लगाओ")
                }
            )
        }
        quickRow.addView(
            makeOverlayButton("🔦 टॉर्च", "#1AF59E0B", "#FDE68A") {
                executeOverlayCommand("टॉर्च जलाओ")
            }
        )
        container.addView(quickRow)

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            (300 * dp).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
        }

        panelParams = params
        panelView = container
        try {
            windowManager.addView(container, params)
        } catch (_: Exception) {
            panelView = null
        }
    }

    private fun makeOverlayButton(
        label: String,
        bgHex: String,
        textHex: String,
        onClick: () -> Unit
    ): TextView {
        val dp = resources.displayMetrics.density
        return TextView(this).apply {
            text = label
            setTextColor(Color.parseColor(textHex))
            textSize = 12f
            gravity = Gravity.CENTER
            setPadding((10 * dp).toInt(), (9 * dp).toInt(), (10 * dp).toInt(), (9 * dp).toInt())
            background = GradientDrawable().apply {
                cornerRadius = 10f * dp
                setColor(Color.parseColor(bgHex))
                setStroke((1 * dp).toInt(), Color.parseColor("#4400F3FF"))
            }
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            ).apply {
                marginEnd = (6 * dp).toInt()
            }
            setOnClickListener { onClick() }
        }
    }

    private fun triggerOverlayVoiceListen() {
        statusTextView?.text = "सुन रही हूँ... बोलिए"
        voiceEngine.startListening(
            onReady = { statusTextView?.text = "🎤 सुन रही हूँ..." },
            onRmsChanged = {},
            onPartialResult = { partial -> statusTextView?.text = "“$partial”" },
            onFinalResult = { spoken -> executeOverlayCommand(spoken) },
            onError = { err -> statusTextView?.text = err }
        )
    }

    private fun executeOverlayCommand(commandText: String) {
        val settings = settingsRepo.settings.value
        val result = commandRouter.route(commandText, settings)
        val spokenText = if (result.requiresOnlineAi) {
            "जी ${settings.userHonorific}, सामान्य सवाल के लिए कृपया फुल माया हब खोलें।"
        } else {
            result.spokenReply
        }
        statusTextView?.text = spokenText

        voiceEngine.speak(
            text = spokenText,
            pitch = settings.voicePitch,
            rate = settings.voiceRate,
            onComplete = {
                when (val action = result.action) {
                    is MayaAction.MakeCall -> {
                        removeMiniPanel()
                        actionExecutor.makeCall(action.phoneNumber)
                    }
                    is MayaAction.OpenApp -> {
                        removeMiniPanel()
                        actionExecutor.openApp(action.appName, action.packageName)
                    }
                    is MayaAction.ToggleFlashlight -> {
                        statusTextView?.text = actionExecutor.toggleFlashlight(action.turnOn)
                    }
                    is MayaAction.ToggleOverlay -> {
                        if (!action.enable) stopSelf()
                    }
                    else -> Unit
                }
            }
        )
    }

    private fun removeMiniPanel() {
        panelView?.let { view ->
            try {
                windowManager.removeView(view)
            } catch (_: Exception) {
                // Ignore
            }
        }
        panelView = null
        statusTextView = null
        titleTextView = null
    }

    override fun onDestroy() {
        super.onDestroy()
        _isRunning.value = false
        removeMiniPanel()
        bubbleView?.let { view ->
            try {
                windowManager.removeView(view)
            } catch (_: Exception) {
                // Ignore
            }
        }
        bubbleView = null
        voiceEngine.release()
        serviceScope.cancel()
    }

    companion object {
        private const val NOTIFICATION_ID = 7071
        const val ACTION_STOP = "com.example.maya.ACTION_STOP_OVERLAY"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()
    }
}
