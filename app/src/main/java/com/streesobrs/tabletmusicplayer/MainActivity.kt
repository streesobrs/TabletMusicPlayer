package com.streesobrs.tabletmusicplayer

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.streesobrs.tabletmusicplayer.ui.TabletMusicApp
import com.streesobrs.tabletmusicplayer.ui.theme.TabletMusicTheme

class MainActivity : ComponentActivity() {

    private val app: TabletMusicApp get() = application as TabletMusicApp
    private val repository get() = app.repository
    private val playerManager get() = app.playerManager
    private val updateManager get() = app.updateManager

    private var permissionGranted by mutableStateOf(false)

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        val granted = repository.hasAudioPermission()
        permissionGranted = granted
        if (granted) repository.refresh()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        permissionGranted = repository.hasAudioPermission()
        if (permissionGranted) repository.refresh()

        setContent {
            TabletMusicTheme {
                TabletMusicApp(
                    repository = repository,
                    playerManager = playerManager,
                    updateManager = updateManager,
                    hasPermission = permissionGranted,
                    onRequestPermission = { requestPermissions() },
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        playerManager.connect()
    }

    override fun onStop() {
        super.onStop()
        playerManager.disconnect()
    }

    /** 请求读取音频权限（Android 13+ 同时请求通知权限，保证播放通知可见） */
    private fun requestPermissions() {
        val permissions = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.READ_MEDIA_AUDIO)
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            permissions.add(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        permissionLauncher.launch(permissions.toTypedArray())
    }
}
