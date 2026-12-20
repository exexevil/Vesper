package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.playback.VesperPlaybackService
import com.example.ui.VesperViewModel
import com.example.ui.navigation.VesperApp

class MainActivity : ComponentActivity() {

    private val viewModel: VesperViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        handleLaunchIntent(intent)
        setContent {
            VesperApp(viewModel = viewModel)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleLaunchIntent(intent)
    }

    private fun handleLaunchIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(VesperPlaybackService.EXTRA_OPEN_PLAYER, false) == true) {
            viewModel.openFullPlayer()
            intent.removeExtra(VesperPlaybackService.EXTRA_OPEN_PLAYER)
        }
    }
}
