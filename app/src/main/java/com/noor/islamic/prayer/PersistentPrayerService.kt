package com.noor.islamic.prayer

import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import com.noor.islamic.data.PreferencesManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * خدمة أمامية تثبّت إشعار الصلاة القادمة الدائم وتحدّث شريط التقدم
 * والتاريخ والصلاة كل خمس دقائق (العدّاد نفسه يحسبه النظام حيًا). بدونها كان الإشعار مجرد notify عاديًا
 * يختفي بالسحب أو بإغلاق التطبيق ولا يعود.
 */
class PersistentPrayerService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private val ticker = object : Runnable {
        override fun run() {
            refreshFromPrefs()
            handler.postDelayed(this, 300_000L)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!PersistentPrayerNotification.enabled(this)) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        val notification = PersistentPrayerNotification.buildNotification(this)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    PersistentPrayerNotification.NOTIF_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(PersistentPrayerNotification.NOTIF_ID, notification)
            }
        }.onFailure {
            // بعض الأجهزة ترفض بدء الخدمة من الخلفية؛ يبقى الإشعار
            // المنشور من refresh ويُعاد عند فتح التطبيق أو المنبه.
            val manager = getSystemService(Context.NOTIFICATION_SERVICE)
                as NotificationManager
            runCatching {
                manager.notify(PersistentPrayerNotification.NOTIF_ID, notification)
            }
            stopSelf()
            return START_NOT_STICKY
        }
        handler.removeCallbacks(ticker)
        handler.postDelayed(ticker, 300_000L)
        refreshFromPrefs()
        return START_STICKY
    }

    private fun refreshFromPrefs() {
        if (!PersistentPrayerNotification.enabled(this)) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return
        }
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val prefs = PreferencesManager(this@PersistentPrayerService)
                    .preferencesFlow.first()
                PersistentPrayerNotification.refresh(this@PersistentPrayerService, prefs, startService = false)
            }
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(ticker)
        super.onDestroy()
    }

    companion object {
        fun start(context: Context) {
            runCatching {
                val intent = Intent(context, PersistentPrayerService::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, PersistentPrayerService::class.java))
            }
        }
    }
}
