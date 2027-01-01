package com.streesobrs.tabletmusicplayer

import android.app.Application
import com.streesobrs.tabletmusicplayer.data.MusicRepository
import com.streesobrs.tabletmusicplayer.playback.PlayerManager

class TabletMusicApp : Application() {

    lateinit var repository: MusicRepository
        private set
    lateinit var playerManager: PlayerManager
        private set

    override fun onCreate() {
        super.onCreate()
        repository = MusicRepository(this)
        playerManager = PlayerManager(this, repository)
    }
}
