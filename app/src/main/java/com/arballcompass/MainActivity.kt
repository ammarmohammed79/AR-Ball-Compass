package com.arballcompass

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.arballcompass.geo.GeoShareParser
import com.arballcompass.ui.ArBallCompassScreen
import com.arballcompass.ui.ExternalLaunchCommand

class MainActivity : ComponentActivity() {

    private var pendingCommand by mutableStateOf<ExternalLaunchCommand?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Keep the screen awake while navigating inside the AR compass sphere
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        handleIncomingIntent(intent)
        setContent {
            ArBallCompassScreen(
                externalCommand = pendingCommand,
                onExternalCommandConsumed = { pendingCommand = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            ACTION_SHORTCUT_QIBLA -> {
                pendingCommand = ExternalLaunchCommand.EnableQibla
            }
            ACTION_SHORTCUT_SAVE_WAYPOINT -> {
                pendingCommand = ExternalLaunchCommand.OpenSaveWaypoint
            }
            ACTION_SHORTCUT_NIGHT_VISION -> {
                pendingCommand = ExternalLaunchCommand.ToggleNightVision
            }
            Intent.ACTION_VIEW -> {
                val uriText = intent.data?.toString()
                GeoShareParser.parseSharedLocation(uriText)?.let { wp ->
                    pendingCommand = ExternalLaunchCommand.ImportSharedWaypoint(wp)
                }
            }
            Intent.ACTION_SEND -> {
                val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
                GeoShareParser.parseSharedLocation(sharedText)?.let { wp ->
                    pendingCommand = ExternalLaunchCommand.ImportSharedWaypoint(wp)
                }
            }
        }
    }

    companion object {
        const val ACTION_SHORTCUT_QIBLA = "com.arballcompass.action.QIBLA"
        const val ACTION_SHORTCUT_SAVE_WAYPOINT = "com.arballcompass.action.SAVE_WAYPOINT"
        const val ACTION_SHORTCUT_NIGHT_VISION = "com.arballcompass.action.NIGHT_VISION"
    }
}
