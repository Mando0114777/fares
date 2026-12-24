package com.noor.islamic.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.noor.islamic.MainActivity
import com.noor.islamic.R

/**
 * خدمة أمامية لتشغيل التلاوة في الخلفية مع إشعار تحكم،
 * مرتبطة بالمشغل العام الواحد GlobalAudio.
 */
class AudioPlaybackService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TOGGLE -> GlobalAudio.toggle()
            ACTION_NEXT -> GlobalAudio.next(this)
            ACTION_PREVIOUS -> GlobalAudio.previous(this)
            ACTION_STOP -> {
                GlobalAudio.close()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
        }
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID, notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        return START_STICKY
    }

    // لا توقف التلاوة عند إزالة التطبيق من الأخير
    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
    }

    private fun actionIntent(action: String, code: Int): PendingIntent =
        PendingIntent.getService(
            this, code,
            Intent(this, AudioPlaybackService::class.java).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun buildNotification(): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID, "تلاوة فارس",
                    NotificationManager.IMPORTANCE_LOW
                ).apply { description = "تشغيل التلاوة في الخلفية — فارس" }
            )
        }
        val openIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(
                if (GlobalAudio.title.isNotBlank()) GlobalAudio.title else "فارس"
            )
            .setContentText(
                listOf(GlobalAudio.reciter, GlobalAudio.currentLabel())
                    .filter { it.isNotBlank() }.joinToString(" • ")
            )
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(
                android.R.drawable.ic_media_previous, "السابق",
                actionIntent(ACTION_PREVIOUS, 1)
            )
            .addAction(
                if (GlobalAudio.playing) android.R.drawable.ic_media_pause
                else android.R.drawable.ic_media_play,
                if (GlobalAudio.playing) "إيقاف مؤقت" else "تشغيل",
                actionIntent(ACTION_TOGGLE, 2)
            )
            .addAction(
                android.R.drawable.ic_media_next, "التالي",
                actionIntent(ACTION_NEXT, 3)
            )
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel, "إيقاف",
                actionIntent(ACTION_STOP, 4)
            )
            .build()
    }

    companion object {
        const val CHANNEL_ID = "recitation_playback"
        const val NOTIFICATION_ID = 7001
        const val ACTION_TOGGLE = "com.noor.islamic.audio.TOGGLE"
        const val ACTION_NEXT = "com.noor.islamic.audio.NEXT"
        const val ACTION_PREVIOUS = "com.noor.islamic.audio.PREVIOUS"
        const val ACTION_STOP = "com.noor.islamic.audio.STOP"
    }
}
