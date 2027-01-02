package com.streesobrs.tabletmusicplayer

import android.app.Application
import com.streesobrs.tabletmusicplayer.data.AppSettings
import com.streesobrs.tabletmusicplayer.data.LyricsRepository
import com.streesobrs.tabletmusicplayer.data.MusicRepository
import com.streesobrs.tabletmusicplayer.data.PlayStatsRepository
import com.streesobrs.tabletmusicplayer.playback.PlayerManager
import com.streesobrs.tabletmusicplayer.update.UpdateManager

class TabletMusicApp : Application() {

    lateinit var repository: MusicRepository
        private set
    lateinit var playerManager: PlayerManager
        private set
    lateinit var updateManager: UpdateManager
        private set
    lateinit var lyricsRepository: LyricsRepository
        private set
    lateinit var settings: AppSettings
        private set
    lateinit var playStatsRepository: PlayStatsRepository
        private set

    override fun onCreate() {
        super.onCreate()
        settings = AppSettings(this)
        repository = MusicRepository(this, settings)
        playStatsRepository = PlayStatsRepository(this)
        playerManager = PlayerManager(this, repository, settings)
        updateManager = UpdateManager(this)
        lyricsRepository = LyricsRepository(this)
    }
}
