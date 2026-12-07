package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.maya.ui.MayaHomeScreen
import com.example.maya.ui.MayaViewModel
import com.example.ui.theme.MayaHudTheme

class MainActivity : ComponentActivity() {

    private val mayaViewModel: MayaViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(0x00000000),
            navigationBarStyle = SystemBarStyle.dark(0x00000000)
        )
        val autoListen = shouldAutoListen(intent)
        setContent {
            MayaHudTheme {
                MayaHomeScreen(
                    viewModel = mayaViewModel,
                    autoListenOnStart = autoListen
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (shouldAutoListen(intent)) {
            mayaViewModel.startVoiceListening()
        }
    }

    private fun shouldAutoListen(intent: Intent?): Boolean {
        if (intent == null) return false
        return intent.getBooleanExtra(EXTRA_AUTO_LISTEN, false) ||
            intent.action == Intent.ACTION_ASSIST ||
            intent.action == Intent.ACTION_VOICE_COMMAND
    }

    companion object {
        const val EXTRA_AUTO_LISTEN = "com.example.maya.EXTRA_AUTO_LISTEN"
    }
}
