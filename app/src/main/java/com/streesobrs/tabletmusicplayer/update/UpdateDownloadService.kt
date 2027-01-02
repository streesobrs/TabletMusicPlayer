package com.streesobrs.tabletmusicplayer.update

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.streesobrs.tabletmusicplayer.MainActivity
import com.streesobrs.tabletmusicplayer.R
import com.streesobrs.tabletmusicplayer.TabletMusicApp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import java.util.Locale

/**
 * 应用内更新下载前台服务（dataSync）：
 * 息屏、切到后台或锁屏时继续下载 APK，并在通知栏展示进度与取消按钮。
 * 实际网络下载与校验复用 UpdateManager.performDownload，完成后通知用户回到应用安装。
 */
class UpdateDownloadService : Service() {

    private val updateManager: UpdateManager
        get() = (application as TabletMusicApp).updateManager

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var downloadJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        isRunning.set(true)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_CANCEL) {
            updateManager.onDownloadCancelled(updateManager.pendingDownloadInfo())
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val info = updateManager.pendingDownloadInfo()
        if (info == null) {
            stopSelf()
            return START_NOT_STICKY
        }

        startForeground(NOTIFICATION_ID, buildProgressNotification(info, 0L, info.sizeBytes), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        if (downloadJob?.isActive == true) return START_NOT_STICKY

        downloadJob = scope.launch {
            var lastNotificationAt = 0L
            try {
                updateManager.performDownload(info) { downloaded, total ->
                    val now = SystemClock.elapsedRealtime()
                    updateManager.onDownloadProgress(info, downloaded, total)
                    if (now - lastNotificationAt >= 400L || (total > 0L && downloaded >= total)) {
                        lastNotificationAt = now
                        notificationManager.notify(NOTIFICATION_ID, buildProgressNotification(info, downloaded, total))
                    }
                }
                updateManager.onDownloadSucceeded(info)
                notificationManager.notify(NOTIFICATION_ID, buildCompletedNotification(info))
                stopForeground(STOP_FOREGROUND_DETACH)
                stopSelf()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                updateManager.onDownloadFailed(info, e)
                notificationManager.notify(NOTIFICATION_ID, buildFailedNotification(info, e))
                stopForeground(STOP_FOREGROUND_DETACH)
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        isRunning.set(false)
        downloadJob?.cancel()
        downloadJob = null
        scope.cancel()
        super.onDestroy()
    }

    private val notificationManager: NotificationManager
        get() = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "应用更新",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "显示新版本 APK 的后台下载进度"
            setShowBadge(false)
        }
        notificationManager.createNotificationChannel(channel)
    }

    private fun contentPendingIntent(): PendingIntent = PendingIntent.getActivity(
        this,
        0,
        Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        },
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun cancelPendingIntent(): PendingIntent = PendingIntent.getService(
        this,
        1,
        Intent(this, UpdateDownloadService::class.java).setAction(ACTION_CANCEL),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun baseBuilder(info: UpdateInfo): NotificationCompat.Builder =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setColor(getColor(R.color.notification_accent))
            .setContentIntent(contentPendingIntent())
            .setOnlyAlertOnce(true)

    private fun buildProgressNotification(info: UpdateInfo, downloaded: Long, total: Long): Notification {
        val knownTotal = total > 0L
        val percent = if (knownTotal) (downloaded * 100 / total).toInt().coerceIn(0, 100) else -1
        val detail = if (knownTotal) {
            "$percent% · ${formatSize(downloaded)} / ${formatSize(total)}"
        } else {
            "已下载 ${formatSize(downloaded)}"
        }
        return baseBuilder(info)
            .setContentTitle("正在下载新版本 v${info.versionName}")
            .setContentText(detail)
            .setProgress(if (knownTotal) 100 else 0, percent.coerceAtLeast(0), !knownTotal)
            .setOngoing(true)
            .setCategory(Notification.CATEGORY_PROGRESS)
            .addAction(0, "取消下载", cancelPendingIntent())
            .build()
    }

    private fun buildCompletedNotification(info: UpdateInfo): Notification =
        baseBuilder(info)
            .setContentTitle("新版本 v${info.versionName} 已下载完成")
            .setContentText("点击返回应用安装更新")
            .setAutoCancel(true)
            .setCategory(Notification.CATEGORY_STATUS)
            .build()

    private fun buildFailedNotification(info: UpdateInfo, e: Exception): Notification =
        baseBuilder(info)
            .setContentTitle("新版本 v${info.versionName} 下载失败")
            .setContentText(e.message?.takeIf { it.isNotBlank() } ?: "请回到应用重试")
            .setAutoCancel(true)
            .setCategory(Notification.CATEGORY_ERROR)
            .build()

    private fun formatSize(bytes: Long): String = when {
        bytes <= 0L -> "0 B"
        bytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / 1024.0 / 1024.0)
        bytes >= 1024L -> String.format(Locale.US, "%.0f KB", bytes / 1024.0)
        else -> "$bytes B"
    }

    companion object {
        private const val ACTION_START = "com.streesobrs.tabletmusicplayer.update.START"
        private const val ACTION_CANCEL = "com.streesobrs.tabletmusicplayer.update.CANCEL"
        private const val CHANNEL_ID = "update_download"
        private const val NOTIFICATION_ID = 2027

        val isRunning = AtomicBoolean(false)

        fun start(context: Context) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, UpdateDownloadService::class.java).setAction(ACTION_START),
            )
        }

        fun cancel(context: Context) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, UpdateDownloadService::class.java).setAction(ACTION_CANCEL),
            )
        }
    }
}
