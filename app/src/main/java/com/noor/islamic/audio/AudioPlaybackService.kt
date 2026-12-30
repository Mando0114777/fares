package com.noor.islamic.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioAttributes
import android.media.VolumeProvider
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import com.noor.islamic.MainActivity
import com.noor.islamic.R
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * خدمة أمامية لتشغيل الصوت في الخلفية مع إشعار تحكم،
 * مرتبطة بالمشغل العام الواحد GlobalAudio.
 *
 * صوت الأذان وذكر الساعة (تنبيه) له معاملة خاصة بطلب أحمد:
 * - زر تعلية/تخفيض الصوت يوقفه فورًا (حتى والتطبيق في الخلفية،
 *   عن طريق MediaSession بمزود صوت عن بُعد لا يفعَّل إلا للتنبيه).
 * - قلب الهاتف على وشه يوقفه.
 * التلاوة لا تتأثر: زر الصوت يعلي ويوطي عادي.
 */
class AudioPlaybackService : Service(), SensorEventListener {

    private var mediaSession: MediaSession? = null
    private var sensorManager: SensorManager? = null
    private var flipArmed = false
    private var alertStartedAt = 0L
    private var faceDownSince = 0L

    // أي ضغطة زر صوت أثناء الأذان/ذكر الساعة توقف الصوت بدل تغيير مستواه
    private val alertVolumeProvider = object : VolumeProvider(
        VOLUME_CONTROL_RELATIVE, 100, 50
    ) {
        override fun onAdjustVolume(direction: Int) {
            if (direction != 0) stopAlertAndSelf()
        }

        override fun onSetVolumeTo(volume: Int) {
            stopAlertAndSelf()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        mediaSession = MediaSession(this, "MihrabAudio").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onStop() {
                    if (GlobalAudio.alertActive) stopAlertAndSelf()
                    else {
                        GlobalAudio.close()
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    }
                }

                override fun onPause() {
                    if (GlobalAudio.alertActive) stopAlertAndSelf()
                    else if (GlobalAudio.playing) GlobalAudio.toggle()
                }
            })
            setPlaybackToLocal(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
        }
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TOGGLE -> GlobalAudio.toggle()
            ACTION_NEXT -> GlobalAudio.next(this)
            ACTION_PREVIOUS -> GlobalAudio.previous(this)
            ACTION_STOP -> {
                GlobalAudio.close()
                teardownAlertHooks()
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
        refreshAlertHooks()
        return START_STICKY
    }

    // لا توقف التلاوة عند إزالة التطبيق من الأخير
    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        teardownAlertHooks()
        runCatching { mediaSession?.release() }
        mediaSession = null
        super.onDestroy()
    }

    /**
     * تفعيل اعتراض زر الصوت وحساس القلب فقط أثناء صوت التنبيه،
     * وإلغاؤهما للتلاوة حتى يعمل زر الصوت طبيعيًا.
     */
    private fun refreshAlertHooks() {
        val session = mediaSession ?: return
        if (GlobalAudio.alertActive) {
            if (alertStartedAt == 0L) {
                alertStartedAt = SystemClock.elapsedRealtime()
                flipArmed = false
                faceDownSince = 0L
                registerFlipSensor()
            }
            runCatching {
                session.setPlaybackToRemote(alertVolumeProvider)
                session.setPlaybackState(
                    PlaybackState.Builder()
                        .setState(
                            PlaybackState.STATE_PLAYING, 0, 1f,
                            SystemClock.elapsedRealtime()
                        )
                        .setActions(
                            PlaybackState.ACTION_STOP or PlaybackState.ACTION_PAUSE
                        )
                        .build()
                )
                session.isActive = true
            }
        } else {
            teardownAlertHooks()
        }
    }

    private fun teardownAlertHooks() {
        alertStartedAt = 0L
        flipArmed = false
        faceDownSince = 0L
        runCatching { sensorManager?.unregisterListener(this) }
        runCatching {
            mediaSession?.setPlaybackState(
                PlaybackState.Builder()
                    .setState(PlaybackState.STATE_STOPPED, 0, 0f)
                    .build()
            )
            mediaSession?.isActive = false
        }
    }

    private fun stopAlertAndSelf() {
        GlobalAudio.close()
        teardownAlertHooks()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun registerFlipSensor() {
        val accel = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
        runCatching {
            sensorManager?.registerListener(
                this, accel, SensorManager.SENSOR_DELAY_NORMAL
            )
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_ACCELEROMETER) return
        if (!GlobalAudio.alertActive) return
        // مهلة قصيرة بعد بدء الأذان حتى لا يوقف نفسه لو الهاتف مقلوب أصلًا
        if (SystemClock.elapsedRealtime() - alertStartedAt < 1_000L) return
        val (x, y, z) = Triple(event.values[0], event.values[1], event.values[2])
        val magnitude = sqrt(x * x + y * y + z * z)
        val flat = magnitude in 7f..12.5f && abs(x) < 4.5f && abs(y) < 4.5f
        val faceDown = flat && z < -7f
        val faceUp = flat && z > 3f
        if (!flipArmed) {
            // نتسلح فقط لو الهاتف كان على ضهره/مائلًا أولًا، فالقلب فعل مقصود
            if (faceUp || z > -3f) flipArmed = true
            return
        }
        if (faceDown) {
            if (faceDownSince == 0L) {
                faceDownSince = SystemClock.elapsedRealtime()
            } else if (SystemClock.elapsedRealtime() - faceDownSince >= 350L) {
                stopAlertAndSelf()
            }
        } else {
            faceDownSince = 0L
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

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
                    CHANNEL_ID, "تلاوة محراب",
                    NotificationManager.IMPORTANCE_LOW
                ).apply { description = "تشغيل التلاوة في الخلفية — محراب" }
            )
        }
        val openIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alert = GlobalAudio.alertActive
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_fares)
            .setContentTitle(
                if (GlobalAudio.title.isNotBlank()) GlobalAudio.title else "محراب"
            )
            .setContentText(
                listOf(GlobalAudio.reciter, GlobalAudio.currentLabel())
                    .filter { it.isNotBlank() }.joinToString(" • ")
            )
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        if (alert) {
            // الأذان/ذكر الساعة: زر إيقاف واحد واضح، بلا سابق/التالي
            builder.addAction(
                android.R.drawable.ic_menu_close_clear_cancel, "إيقاف الصوت",
                actionIntent(ACTION_STOP, 4)
            )
        } else {
            builder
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
        }
        return builder.build()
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
