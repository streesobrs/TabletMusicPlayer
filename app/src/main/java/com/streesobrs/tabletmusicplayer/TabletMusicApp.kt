package com.streesobrs.tabletmusicplayer

import android.app.Application
import com.streesobrs.tabletmusicplayer.data.MusicRepository
import com.streesobrs.tabletmusicplayer.playback.PlayerManager
import com.streesobrs.tabletmusicplayer.update.UpdateManager

class TabletMusicApp : Application() {

    lateinit var repository: MusicRepository
        private set
    lateinit var playerManager: PlayerManager
        private set
    lateinit var updateManager: UpdateManager
        private set

    override fun onCreate() {
        super.onCreate()
        repository = MusicRepository(this)
        playerManager = PlayerManager(this, repository)
        updateManager = UpdateManager(this)
    }
}
