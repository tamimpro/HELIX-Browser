package com.example.browser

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
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.core.SafeCall

/**
 * Keeps Helix alive while media plays in the background (YouTube and other
 * sites), with a small notification to pause or return. Started only while
 * something is actually playing, stopped as soon as playback pauses.
 */
class MediaPlaybackService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PAUSE -> SafeCall.safeRun("media-service-pause") { onPauseRequested?.invoke() }
            ACTION_PLAY -> SafeCall.safeRun("media-service-play") { onPlayRequested?.invoke() }
            ACTION_STOP -> {
                SafeCall.safeRun("media-service-stop") { onPauseRequested?.invoke() }
                stopSelf()
                return START_NOT_STICKY
            }
        }
        val title = intent?.getStringExtra(EXTRA_TITLE).orEmpty()
            .ifBlank { currentTitle.ifBlank { "Playing in Helix" } }
        val playing = intent?.getBooleanExtra(EXTRA_PLAYING, true) ?: true
        currentTitle = title
        SafeCall.safeRun("media-service-foreground") {
            val notification = buildNotification(title, playing)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        }
        return START_NOT_STICKY
    }

    private fun buildNotification(title: String, playing: Boolean): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager != null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Background play",
                NotificationManager.IMPORTANCE_LOW
            ).apply { description = "Shows while Helix plays media in the background" }
            manager.createNotificationChannel(channel)
        }
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        fun actionIntent(action: String, code: Int): PendingIntent =
            PendingIntent.getService(
                this,
                code,
                Intent(this, MediaPlaybackService::class.java).setAction(action),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title.take(80))
            .setContentText(if (playing) "Playing in background" else "Paused")
            .setContentIntent(openIntent)
            .setOngoing(playing)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(
                if (playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                if (playing) "Pause" else "Play",
                actionIntent(if (playing) ACTION_PAUSE else ACTION_PLAY, 1)
            )
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "Stop",
                actionIntent(ACTION_STOP, 2)
            )
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "helix_background_play"
        private const val NOTIFICATION_ID = 4201
        const val ACTION_PLAY = "com.example.helix.MEDIA_PLAY"
        const val ACTION_PAUSE = "com.example.helix.MEDIA_PAUSE"
        const val ACTION_STOP = "com.example.helix.MEDIA_STOP"
        private const val EXTRA_TITLE = "extra_title"
        private const val EXTRA_PLAYING = "extra_playing"

        @Volatile
        var onPlayRequested: (() -> Unit)? = null

        @Volatile
        var onPauseRequested: (() -> Unit)? = null

        @Volatile
        private var currentTitle: String = ""

        fun start(context: Context, title: String, playing: Boolean) {
            SafeCall.safeRun("media-service-start") {
                val intent = Intent(context, MediaPlaybackService::class.java).apply {
                    putExtra(EXTRA_TITLE, title)
                    putExtra(EXTRA_PLAYING, playing)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }

        fun stop(context: Context) {
            SafeCall.safeRun("media-service-stop-service") {
                context.stopService(Intent(context, MediaPlaybackService::class.java))
            }
        }
    }
}
