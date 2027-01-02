package com.streesobrs.tabletmusicplayer.playback

import android.app.PendingIntent
import android.content.Intent
import android.os.Bundle
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.streesobrs.tabletmusicplayer.MainActivity

/**
 * Media3 后台播放服务：持有 ExoPlayer 与 MediaSession。
 * 通知栏、锁屏、耳机按键控制由 MediaSessionService 自动接管；
 * 均衡器通过 MediaSession 自定义命令与 session extras 与界面通信。
 */
class PlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private var equalizerController: EqualizerController? = null

    override fun onCreate() {
        super.onCreate()
        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                true
            )
            .setHandleAudioBecomingNoisy(true)
            .build()

        val eq = EqualizerController(this) { extras -> mediaSession?.setSessionExtras(extras) }
        equalizerController = eq
        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                eq.bind(audioSessionId)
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

        mediaSession = MediaSession.Builder(this, player)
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
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onDestroy() {
        equalizerController?.release()
        equalizerController = null
        mediaSession?.let { session ->
            session.player.release()
            session.release()
        }
        mediaSession = null
        super.onDestroy()
    }
}
