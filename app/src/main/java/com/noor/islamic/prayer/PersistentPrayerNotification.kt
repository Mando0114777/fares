package com.noor.islamic.prayer

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.noor.islamic.MainActivity
import com.noor.islamic.R
import com.noor.islamic.data.AppPreferences
import com.noor.islamic.data.AppSettings
import com.noor.islamic.data.IslamicSampleData
import com.noor.islamic.data.PrayerKey
import com.noor.islamic.data.PrayerTimeCalculator
import java.util.Calendar
import java.util.TimeZone

/**
 * إشعار محراب الدائم على شكل مرجع «براير ناو الصلاة» بهوية محراب:
 * أيقونة، اسم الصلاة القادمة ووقتها، التاريخ الهجري، عدّاد تنازلي حي،
 * شريط تقدم، وزرا «الإعدادات» و«إيقاف».
 *
 * الإشعار مربوط بخدمة أمامية (PersistentPrayerService) لا بمجرد notify،
 * لأن الإشعار العادي وحده كان يختفي/يُسحب ولا يعود. الخدمة تبقيه ثابتًا
 * ما دام مفعّلًا، وزر «إيقاف» يوقفه من الإشعار نفسه.
 */
object PersistentPrayerNotification {

    const val ACTION_REFRESH = "com.noor.islamic.ACTION_PERSISTENT_REFRESH"
    const val ACTION_STOP = "com.noor.islamic.ACTION_PERSISTENT_STOP"
    const val EXTRA_OPEN_SETTINGS = "open_settings"

    // قناة جديدة بأهمية ظاهرة: القديمة كانت IMPORTANCE_LOW فتظهر صامتة/
    // مطوية عند بعض الأجهزة (سامسونج) أو تبقى مغلقة إن أغلقها المستخدم.
    const val CHANNEL_ID = "noor_persistent_prayer_v2"
    const val NOTIF_ID = 7101
    private const val ALARM_CODE = 7102
    private const val CACHE = "persistent_notif_cache"

    fun enabled(context: Context): Boolean =
        AppSettings.bool(context, "persistent_notif", true) &&
            AppSettings.bool(context, "notifications", true)

    fun permissionGranted(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

    /** القناة مغلقة من إعدادات الهاتف؟ */
    fun channelBlocked(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE)
            as NotificationManager
        ensureChannel(manager)
        val channel = manager.getNotificationChannel(CHANNEL_ID) ?: return false
        return channel.importance == NotificationManager.IMPORTANCE_NONE
    }

    fun ensureChannel(manager: NotificationManager) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "الصلاة القادمة (إشعار دائم)",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "إشعار دائم بالصلاة القادمة ووقتها والعدّاد والتاريخ الهجري"
                    setSound(null, null)
                    enableVibration(false)
                    setShowBadge(false)
                }
            )
        }
    }

    private data class Snapshot(
        val prayerLabel: String,
        val prayerTime: String,
        val hijriDate: String,
        val targetMillis: Long,
        val progressPercent: Int
    )

    private fun snapshot(context: Context, preferences: AppPreferences): Snapshot {
        PrayerTimeCalculator.use24HourFormat = AppSettings.use24Hour(context)
        val city = IslamicSampleData.effectiveCity(preferences)
        val schedule = AppSettings.schedule(context, city)
        val (nextKey, nextMinutes, remainingSec) =
            PrayerTimeCalculator.getNextPrayer(schedule)
        val nowMillis = System.currentTimeMillis()
        val targetMillis = nowMillis + remainingSec * 1000L

        // شريط التقدم: من الصلاة السابقة إلى القادمة.
        val obligatory = PrayerKey.entries.filter { it.isObligatory }
        val cityNow = Calendar.getInstance(TimeZone.getTimeZone(city.timeZoneId)).apply {
            timeInMillis = nowMillis
        }
        val nowSec = cityNow.get(Calendar.HOUR_OF_DAY) * 3600L +
            cityNow.get(Calendar.MINUTE) * 60L + cityNow.get(Calendar.SECOND)
        val previousSec: Long = when {
            nextKey != PrayerKey.FAJR -> {
                val idx = obligatory.indexOf(nextKey)
                val prev = obligatory.getOrNull(idx - 1)
                (prev?.let { schedule.timesMinutes[it] } ?: 0) * 60L
            }
            // بعد العشاء: السابقة عشاء اليوم؛ قبل الفجر: عشاء أمس تقريبًا.
            nowSec >= (schedule.timesMinutes[PrayerKey.ISHA] ?: 0) * 60L ->
                (schedule.timesMinutes[PrayerKey.ISHA] ?: 0) * 60L
            else -> (schedule.timesMinutes[PrayerKey.ISHA] ?: 0) * 60L - 24L * 3600L
        }
        val totalSec = (remainingSec + (nowSec - previousSec)).coerceAtLeast(1L)
        val elapsedSec = (nowSec - previousSec).coerceIn(0L, totalSec)
        val progress = ((elapsedSec * 100L) / totalSec).toInt().coerceIn(0, 100)

        return Snapshot(
            prayerLabel = nextKey.label,
            prayerTime = PrayerTimeCalculator.formatMinutes(nextMinutes),
            hijriDate = hijriDate(city.timeZoneId, nowMillis),
            targetMillis = targetMillis,
            progressPercent = progress
        )
    }

    private fun hijriDate(timeZoneId: String, millis: Long): String {
        val months = listOf(
            "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
            "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
        )
        return runCatching {
            val hijri = android.icu.util.IslamicCalendar(
                android.icu.util.ULocale("ar@calendar=islamic-umalqura")
            ).apply {
                timeZone = android.icu.util.TimeZone.getTimeZone(timeZoneId)
                timeInMillis = millis
            }
            "${hijri.get(android.icu.util.Calendar.DAY_OF_MONTH)} " +
                "${months[hijri.get(android.icu.util.Calendar.MONTH)]} " +
                "${hijri.get(android.icu.util.Calendar.YEAR)}هـ"
        }.getOrDefault("")
    }

    private fun cache(context: Context, snap: Snapshot) {
        context.getSharedPreferences(CACHE, Context.MODE_PRIVATE).edit()
            .putString("label", snap.prayerLabel)
            .putString("time", snap.prayerTime)
            .putString("hijri", snap.hijriDate)
            .putLong("target", snap.targetMillis)
            .putInt("progress", snap.progressPercent)
            .apply()
    }

    private fun cached(context: Context): Snapshot? {
        val prefs = context.getSharedPreferences(CACHE, Context.MODE_PRIVATE)
        val label = prefs.getString("label", null) ?: return null
        return Snapshot(
            prayerLabel = label,
            prayerTime = prefs.getString("time", "") ?: "",
            hijriDate = prefs.getString("hijri", "") ?: "",
            targetMillis = prefs.getLong("target", System.currentTimeMillis()),
            progressPercent = prefs.getInt("progress", 0)
        )
    }

    /** بناء الإشعار من آخر لقطة محفوظة (تستخدمها الخدمة فور بدئها). */
    fun buildNotification(context: Context): Notification {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE)
            as NotificationManager
        ensureChannel(manager)
        val snap = cached(context) ?: Snapshot(
            prayerLabel = "الصلاة القادمة",
            prayerTime = "",
            hijriDate = "",
            targetMillis = System.currentTimeMillis(),
            progressPercent = 0
        )
        val remainingSec =
            ((snap.targetMillis - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
        val countdownBase = android.os.SystemClock.elapsedRealtime() +
            remainingSec * 1000L

        val settingsIntent = PendingIntent.getActivity(
            context, 1,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_OPEN_SETTINGS, true)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getBroadcast(
            context, 2,
            Intent(context, AdhanNotificationReceiver::class.java).apply {
                action = ACTION_STOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        fun view(layout: Int): RemoteViews {
            val v = RemoteViews(context.packageName, layout)
            v.setTextViewText(R.id.persistent_prayer_label, snap.prayerLabel)
            v.setTextViewText(R.id.persistent_prayer_time, snap.prayerTime)
            v.setTextViewText(R.id.persistent_hijri_date, snap.hijriDate)
            v.setChronometer(
                R.id.persistent_prayer_countdown, countdownBase, null, true
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                v.setChronometerCountDown(R.id.persistent_prayer_countdown, true)
            }
            v.setProgressBar(
                R.id.persistent_prayer_progress, 100, snap.progressPercent, false
            )
            // الزرين داخل RemoteViews نفسهما حتى يظهرا في المطوي والموسع
            // على سامسونج، بدل الاعتماد على أزرار النظام التي تخفيها
            // بعض الواجهات في العرض المطوي.
            v.setOnClickPendingIntent(R.id.persistent_settings_button, settingsIntent)
            v.setOnClickPendingIntent(R.id.persistent_stop_button, stopIntent)
            return v
        }

        val openIntent = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        // لو سحبه المستخدم على أندرويد حديث يعيده التحديث فورًا ما دام مفعّلًا.
        val deleteIntent = PendingIntent.getBroadcast(
            context, ALARM_CODE + 1,
            Intent(context, AdhanNotificationReceiver::class.java).apply {
                action = ACTION_REFRESH
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_fares)
            .setContentTitle(snap.prayerLabel + " " + snap.prayerTime)
            .setContentText(
                listOf(snap.hijriDate, PrayerTimeCalculator.formatCountdown(remainingSec))
                    .filter { it.isNotBlank() }.joinToString(" • ")
            )
            .setCustomContentView(view(R.layout.notification_persistent_prayer))
            .setCustomBigContentView(view(R.layout.notification_persistent_prayer_big))
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setDeleteIntent(deleteIntent)
            .setAutoCancel(false)
            .setColor(0xFFD4AF37.toInt())
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(false)
            .setContentIntent(openIntent)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
    }

    /**
     * تحديث اللقطة وتشغيل الخدمة الثابتة. يُستدعى عند فتح التطبيق وتغير
     * الموقع/الإعدادات وبعد إعادة التشغيل وعند دخول كل صلاة.
     */
    fun refresh(context: Context, preferences: AppPreferences, startService: Boolean = true) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE)
            as NotificationManager
        if (!enabled(context)) {
            stop(context)
            return
        }
        val snap = snapshot(context, preferences)
        cache(context, snap)
        ensureChannel(manager)
        // إظهار فوري حتى لو تأخرت الخدمة، ثم الخدمة تثبّته وتحدّثه.
        runCatching { manager.notify(NOTIF_ID, buildNotification(context)) }
        // الخدمة نفسها تستدعي refresh بتحديث الإشعار فقط؛ لو أعادت تشغيل
        // نفسها هنا لدخلت حلقة onStartCommand -> refresh -> start بلا نهاية.
        if (startService) PersistentPrayerService.start(context)
        scheduleRefresh(context, snap.targetMillis + 60_000L)
    }

    fun stop(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE)
            as NotificationManager
        cancelAlarm(context)
        PersistentPrayerService.stop(context)
        manager.cancel(NOTIF_ID)
    }

    /** إيقاف من زر «إيقاف» في الإشعار نفسه: يطفئ المفتاح في الضبط أيضًا. */
    fun stopFromNotification(context: Context) {
        AppSettings.setBool(context, "persistent_notif", false)
        stop(context)
    }

    private fun refreshPending(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context, ALARM_CODE,
            Intent(context, AdhanNotificationReceiver::class.java).apply {
                action = ACTION_REFRESH
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun scheduleRefresh(context: Context, triggerAtMillis: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE)
            as AlarmManager
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                alarmManager.canScheduleExactAlarms()
            ) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP, triggerAtMillis, refreshPending(context)
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP, triggerAtMillis, refreshPending(context)
                )
            }
        }
    }

    private fun cancelAlarm(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE)
            as AlarmManager
        alarmManager.cancel(refreshPending(context))
    }
}
