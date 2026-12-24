package com.noor.islamic.prayer

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.noor.islamic.MainActivity
import com.noor.islamic.R
import com.noor.islamic.data.AppPreferences
import com.noor.islamic.data.AppSettings
import com.noor.islamic.data.IslamicSampleData
import com.noor.islamic.data.PrayerTimeCalculator
import java.util.Calendar
import java.util.TimeZone

/**
 * إشعار دائم فوق الشاشة (تسحب من فوق يظهر لك): الصلاة القادمة ووقتها
 * وعدّاد حي للمتبقي والتاريخ الهجري، بنفس روح البطاقة الذهبية.
 * يتشغّل ويتوقف من الضبط، ويتحدّث عند كل صلاة وعند فتح التطبيق.
 */
object PersistentPrayerNotification {

    const val ACTION_REFRESH = "com.noor.islamic.ACTION_PERSISTENT_REFRESH"
    private const val CHANNEL_ID = "noor_persistent_prayer"
    private const val NOTIF_ID = 7101
    private const val ALARM_CODE = 7102

    fun enabled(context: Context): Boolean =
        AppSettings.bool(context, "persistent_notif", true) &&
            AppSettings.bool(context, "notifications", true)

    fun refresh(context: Context, preferences: AppPreferences) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE)
            as NotificationManager
        if (!enabled(context)) {
            manager.cancel(NOTIF_ID)
            cancelAlarm(context)
            return
        }
        PrayerTimeCalculator.use24HourFormat = AppSettings.use24Hour(context)
        val city = IslamicSampleData.effectiveCity(preferences)
        val schedule = AppSettings.schedule(context, city)
        val (nextKey, nextMins, remainingSec) =
            PrayerTimeCalculator.getNextPrayer(schedule)
        val targetMillis = System.currentTimeMillis() + remainingSec * 1000L

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                manager.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_ID,
                        "الصلاة القادمة (إشعار دائم)",
                        NotificationManager.IMPORTANCE_LOW
                    ).apply {
                        description = "إشعار دائم: الوقت الحالي والصلاة القادمة والمتبقي والتاريخ الهجري"
                        setSound(null, null)
                        enableVibration(false)
                    }
                )
            }
        }

        val hijriMonths = listOf(
            "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى",
            "جمادى الآخرة", "رجب", "شعبان", "رمضان", "شوال",
            "ذو القعدة", "ذو الحجة"
        )
        val hijri = android.icu.util.IslamicCalendar(
            android.icu.util.ULocale("ar@calendar=islamic-umalqura")
        ).apply {
            timeZone = android.icu.util.TimeZone.getTimeZone(city.timeZoneId)
        }
        fun arDigits(n: Int) = n.toString().map {
            if (it.isDigit()) "٠١٢٣٤٥٦٧٨٩"[it.digitToInt()] else it
        }.joinToString("")
        val hijriText = arDigits(hijri.get(android.icu.util.Calendar.DAY_OF_MONTH)) +
            " " + hijriMonths[hijri.get(android.icu.util.Calendar.MONTH)] +
            " " + arDigits(hijri.get(android.icu.util.Calendar.YEAR)) + " هـ"

        val openIntent = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val nowCal = Calendar.getInstance(TimeZone.getTimeZone(city.timeZoneId))
        val nowText = PrayerTimeCalculator.formatMinutes(
            nowCal.get(Calendar.HOUR_OF_DAY) * 60 + nowCal.get(Calendar.MINUTE)
        )
        // لو اتسحب الإشعار يرجع فورًا: ما يتشالش إلا بإيقافه من الضبط
        val deleteIntent = PendingIntent.getBroadcast(
            context, ALARM_CODE + 1,
            Intent(context, AdhanNotificationReceiver::class.java).apply {
                action = ACTION_REFRESH
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(
                "صلاة ${nextKey.label} " +
                    PrayerTimeCalculator.formatMinutes(nextMins)
            )
            .setContentText(
                "الساعة الآن $nowText • باقي عليها " +
                    PrayerTimeCalculator.formatCountdown(remainingSec) +
                    " • $hijriText"
            )
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "الساعة الآن $nowText • باقي عليها " +
                        PrayerTimeCalculator.formatCountdown(remainingSec) +
                        "\n$hijriText"
                )
            )
            .setDeleteIntent(deleteIntent)
            .setAutoCancel(false)
            .setColor(0xFFE0B45C.toInt())
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(true)
            .setWhen(targetMillis)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setContentIntent(openIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
        manager.notify(NOTIF_ID, notification)

        // تحديث الإشعار بعد دخول الصلاة القادمة بدقيقة ليعرض التي بعدها
        scheduleRefresh(context, targetMillis + 60_000L)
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
