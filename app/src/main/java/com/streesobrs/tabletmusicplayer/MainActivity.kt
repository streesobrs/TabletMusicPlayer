package com.streesobrs.tabletmusicplayer

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.streesobrs.tabletmusicplayer.data.ThemeMode
import com.streesobrs.tabletmusicplayer.ui.TabletMusicApp
import com.streesobrs.tabletmusicplayer.ui.theme.TabletMusicTheme

class MainActivity : ComponentActivity() {

    private val app: TabletMusicApp get() = application as TabletMusicApp
    private val repository get() = app.repository
    private val playerManager get() = app.playerManager
    private val updateManager get() = app.updateManager
    private val lyricsRepository get() = app.lyricsRepository
    private val settings get() = app.settings
    private val playStatsRepository get() = app.playStatsRepository

    private var permissionGranted by mutableStateOf(false)
    private var pendingLrcSongId: Long? = null

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        val granted = repository.hasAudioPermission()
        permissionGranted = granted
        if (granted) repository.refresh()
    }

    /** 选择本地 .lrc 文件关联到当前歌曲 */
    private val lrcLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val songId = pendingLrcSongId
        pendingLrcSongId = null
        if (uri != null && songId != null) {
            lyricsRepository.registerCustomLrc(songId, uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        permissionGranted = repository.hasAudioPermission()
        if (permissionGranted) repository.refresh()

        setContent {
            val themeMode by settings.themeMode.collectAsStateWithLifecycle()
            val dynamicColor by settings.dynamicColor.collectAsStateWithLifecycle()
            val pureBlackDark by settings.pureBlackDark.collectAsStateWithLifecycle()
            val darkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            TabletMusicTheme(darkTheme = darkTheme, dynamicColor = dynamicColor, pureBlackDark = pureBlackDark) {
                TabletMusicApp(
                    repository = repository,
                    playerManager = playerManager,
                    updateManager = updateManager,
                    lyricsRepository = lyricsRepository,
                    settings = settings,
                    playStatsRepository = playStatsRepository,
                    hasPermission = permissionGranted,
                    onRequestPermission = { requestPermissions() },
                    onPickLrc = { songId ->
                        pendingLrcSongId = songId
                        lrcLauncher.launch(arrayOf("text/plain", "*/*"))
                    },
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
