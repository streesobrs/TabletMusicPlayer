package com.streesobrs.tabletmusicplayer.playback

import android.app.PendingIntent
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.streesobrs.tabletmusicplayer.MainActivity
import com.streesobrs.tabletmusicplayer.TabletMusicApp
import com.streesobrs.tabletmusicplayer.data.PlayStatsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Media3 后台播放服务：持有 ExoPlayer 与 MediaSession。
 * 通知栏、锁屏、耳机按键控制由 MediaSessionService 自动接管；
 * 均衡器通过 MediaSession 自定义命令与 session extras 与界面通信；
 * 同时负责在后台连续统计播放次数与收听时长。
 */
class PlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private var equalizerController: EqualizerController? = null
    private var player: ExoPlayer? = null

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var statsTickerJob: Job? = null
    private var lastStatsTickAt = 0L
    private var countedSongId: Long? = null
    private var completedSongId: Long? = null

    private val playStatsRepository: PlayStatsRepository
        get() = (application as TabletMusicApp).playStatsRepository

    override fun onCreate() {
        super.onCreate()
        val exoPlayer = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                true
            )
            .setHandleAudioBecomingNoisy(true)
            .build()
        player = exoPlayer

        val eq = EqualizerController(this) { extras -> mediaSession?.setSessionExtras(extras) }
        equalizerController = eq
        exoPlayer.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                eq.bind(audioSessionId)
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) {
                    countPlayIfNeeded()
                } else {
                    playStatsRepository.flush()
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                countedSongId = null
                completedSongId = null
                countPlayIfNeeded()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED || playbackState == Player.STATE_IDLE) {
                    playStatsRepository.flush()
                }
            }
        })

        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        mediaSession = MediaSession.Builder(this, exoPlayer)
            .setSessionActivity(contentIntent)
            .setSessionExtras(eq.extras())
            .setCallback(object : MediaSession.Callback {
                override fun onCustomCommand(
                    session: MediaSession,
                    controller: MediaSession.ControllerInfo,
                    command: SessionCommand,
                    args: Bundle,
                ): ListenableFuture<SessionResult> {
                    val handled = when (command.customAction) {
                        EqualizerState.CMD_SET_PRESET -> {
                            eq.applyPreset(args.getInt(EqualizerState.ARG_PRESET, -1))
                            true
                        }
                        EqualizerState.CMD_SET_BAND -> {
                            eq.setBandLevel(
                                args.getInt(EqualizerState.ARG_BAND, -1),
                                args.getInt(EqualizerState.ARG_LEVEL, 0),
                            )
                            true
                        }
                        EqualizerState.CMD_SET_ENABLED -> {
                            eq.setEnabled(args.getBoolean(EqualizerState.ARG_ENABLED, false))
                            true
                        }
                        else -> false
                    }
                    return Futures.immediateFuture(
                        SessionResult(if (handled) SessionResult.RESULT_SUCCESS else SessionResult.RESULT_ERROR_NOT_SUPPORTED)
                    )
                }
            })
            .build()

        startStatsTicker()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onDestroy() {
        statsTickerJob?.cancel()
        statsTickerJob = null
        playStatsRepository.flush()
        scope.cancel()
        equalizerController?.release()
        equalizerController = null
        mediaSession?.let { session ->
            session.player.release()
            session.release()
        }
        mediaSession = null
        player = null
        super.onDestroy()
    }

    private fun countPlayIfNeeded() {
        val p = player ?: return
        if (!p.isPlaying) return
        val id = p.currentMediaItem?.mediaId?.toLongOrNull() ?: return
        if (countedSongId == id) return
        countedSongId = id
        playStatsRepository.recordPlayStart(id)
    }

    private fun startStatsTicker() {
        lastStatsTickAt = SystemClock.elapsedRealtime()
        statsTickerJob?.cancel()
        statsTickerJob = scope.launch {
            while (isActive) {
                delay(STATS_TICK_MS)
                val p = player ?: continue
                val now = SystemClock.elapsedRealtime()
                val delta = now - lastStatsTickAt
                lastStatsTickAt = now
                if (!p.isPlaying) continue
                val id = p.currentMediaItem?.mediaId?.toLongOrNull() ?: continue
                if (delta in 1..MAX_STATS_DELTA_MS) {
                    playStatsRepository.addListening(id, delta)
                }
                if (countedSongId != id) {
                    countedSongId = id
                    playStatsRepository.recordPlayStart(id)
                }
                val duration = p.duration
                if (completedSongId != id && duration != C.TIME_UNSET && duration > 0L) {
                    val position = p.currentPosition
                    if (position >= (duration * COMPLETION_RATIO).toLong()) {
                        completedSongId = id
                        playStatsRepository.recordCompleted(id)
                    }
                }
            }
        }
    }

    companion object {
        private const val STATS_TICK_MS = 500L
        private const val MAX_STATS_DELTA_MS = 30_000L
        private const val COMPLETION_RATIO = 0.9
    }
}
