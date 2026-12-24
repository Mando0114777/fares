package com.noor.islamic.prayer

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.noor.islamic.data.AdhanAlertMode
import com.noor.islamic.data.AppPreferences
import com.noor.islamic.data.AppSettings
import com.noor.islamic.data.IslamicSampleData
import com.noor.islamic.data.PrayerKey
import com.noor.islamic.data.PrayerTimeCalculator
import java.util.Calendar
import java.util.TimeZone

object AdhanScheduler {

    @Volatile var adhanFixEnabled: Boolean = false

    const val ACTION_ADHAN_ALARM = "com.noor.islamic.ACTION_ADHAN_ALARM"
    const val ACTION_PRE_PRAYER_ALARM = "com.noor.islamic.ACTION_PRE_PRAYER_ALARM"
    const val PRE_PRAYER_MINUTES = 15
    const val ACTION_REMINDER = "com.noor.islamic.ACTION_REMINDER"
    const val EXTRA_REMINDER_TITLE = "extra_reminder_title"
    const val EXTRA_REMINDER_BODY = "extra_reminder_body"

    /** دقائق التنبيه قبل الصلاة من إعدادات التذكيرات (الافتراضي ١٥ باعتماد أحمد). */
    fun prePrayerMinutes(context: Context): Int =
        context.getSharedPreferences("reminders", Context.MODE_PRIVATE)
            .getInt("pre_prayer_minutes", PRE_PRAYER_MINUTES)

    fun prePrayerEnabled(context: Context): Boolean =
        context.getSharedPreferences("reminders", Context.MODE_PRIVATE)
            .getBoolean("pre_prayer_enabled", true)
    const val ACTION_HOURLY_DHIKR = "com.noor.islamic.ACTION_HOURLY_DHIKR"
    const val ACTION_RESTORE_RINGER = "com.noor.islamic.ACTION_RESTORE_RINGER"

    /**
     * أذكار كل ساعة إشعارًا نصيًا (أُزيلت ملفات صوت الأذكار في 3.16 بطلب أحمد)،
     * مضمّنة في التطبيق فتعمل دون إنترنت. لا صوت مولد ولا TTS أبدًا.
     * كل عنصر: نص الذكر واسم ملف الصوت في res/raw.
     */
    val hourlyAdhkar = listOf(
        "سبحان الله وبحمده" to "",
        "سبحان الله وبحمده، سبحان الله العظيم" to "",
        "سبحان الله، والحمد لله، ولا إله إلا الله، والله أكبر" to "",
        "لا حول ولا قوة إلا بالله" to "",
        "أحب الكلام إلى الله أربع: سبحان الله، والحمد لله، ولا إله إلا الله، والله أكبر" to "",
        "الباقيات الصالحات: سبحان الله، والحمد لله، ولا إله إلا الله، والله أكبر، ولا حول ولا قوة إلا بالله" to "",
        "أستغفر الله وأتوب إليه" to "",
        "لا إله إلا الله وحده لا شريك له، له الملك وله الحمد، وهو على كل شيء قدير" to ""
    )

    private fun hourlyPrefs(context: Context) =
        context.getSharedPreferences("reminders", Context.MODE_PRIVATE)

    fun hourlyEnabled(context: Context): Boolean =
        hourlyPrefs(context).getBoolean("hourly_enabled", true)

    fun hourlyStartHour(context: Context): Int =
        hourlyPrefs(context).getInt("hourly_start", 6).coerceIn(0, 23)

    fun hourlyEndHour(context: Context): Int =
        hourlyPrefs(context).getInt("hourly_end", 22).coerceIn(0, 23)

    /** مؤشرات الأذكار المختارة؛ الافتراضي كلها. */
    fun hourlySelected(context: Context): List<Int> {
        val raw = hourlyPrefs(context).getString("hourly_selected", null)
            ?: return hourlyAdhkar.indices.toList()
        val picked = raw.split(",").mapNotNull { it.trim().toIntOrNull() }
            .filter { it in hourlyAdhkar.indices }.distinct()
        return picked.ifEmpty { hourlyAdhkar.indices.toList() }
    }

    /** Schedule the next hourly dhikr at the top of the next hour inside the chosen window. */
    fun scheduleHourlyDhikr(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (!hourlyEnabled(context) ||
            !AppSettings.bool(context, "adhkar_notif", true)
        ) {
            alarmManager.cancel(PendingIntent.getBroadcast(
                context, 3000,
                Intent(context, AdhanNotificationReceiver::class.java)
                    .apply { action = ACTION_HOURLY_DHIKR },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            return
        }
        val start = hourlyStartHour(context)
        val end = hourlyEndHour(context)
        val trigger = Calendar.getInstance().apply {
            add(Calendar.HOUR_OF_DAY, 1)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            // خارج ساعات العمل: أول ساعة عمل في اليوم التالي/نفس اليوم
            var guard = 0
            while (get(Calendar.HOUR_OF_DAY) !in start..end && guard < 48) {
                add(Calendar.HOUR_OF_DAY, 1); guard++
            }
        }
        val pending = PendingIntent.getBroadcast(
            context,
            3000,
            Intent(context, AdhanNotificationReceiver::class.java).apply {
                action = ACTION_HOURLY_DHIKR
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        setAlarm(alarmManager, trigger.timeInMillis, pending)
    }
    const val EXTRA_PRAYER_KEY = "extra_prayer_key"
    const val EXTRA_PRAYER_LABEL = "extra_prayer_label"
    const val EXTRA_VOICE_ID = "extra_voice_id"
    const val EXTRA_CUSTOM_ADHAN_URI = "extra_custom_adhan_uri"
    const val EXTRA_ALERT_MODE = "extra_alert_mode"

    fun scheduleDailyPrayers(context: Context, preferences: AppPreferences) {
        adhanFixEnabled = AppSettings.bool(context, "adhan_fix", false)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (!AppSettings.bool(context, "notifications", true) ||
            !AppSettings.bool(context, "background", true)
        ) {
            // إيقاف التنبيهات/العمل في الخلفية: إلغاء كل المنبهات
            (1000..1005).forEach { code ->
                alarmManager.cancel(PendingIntent.getBroadcast(
                    context, code,
                    Intent(context, AdhanNotificationReceiver::class.java)
                        .apply { action = ACTION_ADHAN_ALARM },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            }
            (2000..2005).forEach { code ->
                alarmManager.cancel(PendingIntent.getBroadcast(
                    context, code,
                    Intent(context, AdhanNotificationReceiver::class.java)
                        .apply { action = ACTION_PRE_PRAYER_ALARM },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            }
            alarmManager.cancel(PendingIntent.getBroadcast(
                context, 3000,
                Intent(context, AdhanNotificationReceiver::class.java)
                    .apply { action = ACTION_HOURLY_DHIKR },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            return
        }
        if (AppSettings.bool(context, "adhkar_notif", true)) scheduleHourlyDhikr(context)
        scheduleReminders(context)
        scheduleExtras(context, preferences)
        val city = IslamicSampleData.effectiveCity(preferences)
        val schedule = AppSettings.schedule(context, city)
        val tomorrowSchedule = AppSettings.schedule(
            context, city,
            Calendar.getInstance(TimeZone.getTimeZone(city.timeZoneId)).apply {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        )
        val now = Calendar.getInstance()

        PrayerKey.entries.forEach { key ->
            val mode = preferences.adhanModes[key] ?: AdhanAlertMode.OFF
            val requestCode = 1000 + key.ordinal
            val baseIntent = Intent(context, AdhanNotificationReceiver::class.java).apply {
                action = ACTION_ADHAN_ALARM
                putExtra(EXTRA_PRAYER_KEY, key.name)
                putExtra(EXTRA_PRAYER_LABEL, key.label)
                putExtra(EXTRA_VOICE_ID, preferences.muadhinVoiceId)
                putExtra(EXTRA_CUSTOM_ADHAN_URI, preferences.customAdhanUri)
                putExtra(EXTRA_ALERT_MODE, mode.name)
            }
            val pending = PendingIntent.getBroadcast(
                context,
                requestCode,
                baseIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            if (mode == AdhanAlertMode.OFF) {
                alarmManager.cancel(pending)
                val prePending = PendingIntent.getBroadcast(
                    context,
                    2000 + key.ordinal,
                    Intent(context, AdhanNotificationReceiver::class.java).apply {
                        action = ACTION_PRE_PRAYER_ALARM
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                alarmManager.cancel(prePending)
                return@forEach
            }

            val minsOfDay = schedule.timesMinutes[key] ?: return@forEach
            // المنبه بتوقيت مدينة المواقيت نفسها، وإن فاتت صلاة اليوم
            // يُستخدم وقتها الحقيقي غدًا لا وقت اليوم مضافًا إليه يوم
            val trigger = Calendar.getInstance(
                TimeZone.getTimeZone(city.timeZoneId)
            ).apply {
                set(Calendar.HOUR_OF_DAY, minsOfDay / 60)
                set(Calendar.MINUTE, minsOfDay % 60)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (!after(now)) {
                    add(Calendar.DAY_OF_YEAR, 1)
                    val tm = tomorrowSchedule.timesMinutes[key] ?: minsOfDay
                    set(Calendar.HOUR_OF_DAY, tm / 60)
                    set(Calendar.MINUTE, tm % 60)
                }
            }

            setAlarm(alarmManager, trigger.timeInMillis, pending)

            // تنبيه الإقامة بعد الأذان بعشرين دقيقة
            if (key.isObligatory && AppSettings.bool(context, "iqama_notif", false)) {
                val iqamaPending = PendingIntent.getBroadcast(
                    context, 5000 + key.ordinal,
                    Intent(context, AdhanNotificationReceiver::class.java).apply {
                        action = ACTION_REMINDER
                        putExtra(EXTRA_REMINDER_TITLE, "إقامة صلاة " + key.label)
                        putExtra(EXTRA_REMINDER_BODY, "حان وقت إقامة صلاة " + key.label + " — فارس")
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val iqamaTrigger = (trigger.clone() as Calendar).apply {
                    add(Calendar.MINUTE, 20)
                }
                setAlarm(alarmManager, iqamaTrigger.timeInMillis, iqamaPending)
            }
            // صامت أثناء الصلاة: إعادة الصوت بعد نصف ساعة
            if (key.isObligatory && AppSettings.bool(context, "silent_prayer", false)) {
                val restorePending = PendingIntent.getBroadcast(
                    context, 5200 + key.ordinal,
                    Intent(context, AdhanNotificationReceiver::class.java).apply {
                        action = ACTION_RESTORE_RINGER
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val restoreTrigger = (trigger.clone() as Calendar).apply {
                    add(Calendar.MINUTE, 30)
                }
                setAlarm(alarmManager, restoreTrigger.timeInMillis, restorePending)
            }

            // Pre-prayer reminder 15 minutes before each obligatory prayer:
            // "اقتربت صلاة العصر — باقي ربع ساعة"
            if (key.isObligatory && prePrayerEnabled(context)) {
                val preIntent = Intent(context, AdhanNotificationReceiver::class.java).apply {
                    action = ACTION_PRE_PRAYER_ALARM
                    putExtra(EXTRA_PRAYER_KEY, key.name)
                    putExtra(EXTRA_PRAYER_LABEL, key.label)
                    putExtra(EXTRA_ALERT_MODE, mode.name)
                }
                val prePending = PendingIntent.getBroadcast(
                    context,
                    2000 + key.ordinal,
                    preIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val preTrigger = (trigger.clone() as Calendar).apply {
                    add(Calendar.MINUTE, -prePrayerMinutes(context))
                }
                if (preTrigger.after(now)) {
                    setAlarm(alarmManager, preTrigger.timeInMillis, prePending)
                } else {
                    // الصلاة بعد أقل من ربع ساعة: تنبيه غدًا بوقت غدًا الحقيقي
                    val tm = tomorrowSchedule.timesMinutes[key] ?: minsOfDay
                    val tomorrowPre = Calendar.getInstance(
                        TimeZone.getTimeZone(city.timeZoneId)
                    ).apply {
                        add(Calendar.DAY_OF_YEAR, 1)
                        set(Calendar.HOUR_OF_DAY, tm / 60)
                        set(Calendar.MINUTE, tm % 60)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                        add(Calendar.MINUTE, -prePrayerMinutes(context))
                    }
                    setAlarm(alarmManager, tomorrowPre.timeInMillis, prePending)
                }
            }
        }
    }


    /** نوافل (ضحى ووتر) وتذكير صيام الاثنين والخميس. */
    fun scheduleExtras(context: Context, preferences: AppPreferences) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val city = IslamicSampleData.effectiveCity(preferences)
        val schedule = AppSettings.schedule(context, city)
        val now = Calendar.getInstance()
        fun reminderAt(code: Int, minsOfDay: Int, title: String, body: String) {
            val trigger = Calendar.getInstance(
                TimeZone.getTimeZone(city.timeZoneId)
            ).apply {
                set(Calendar.HOUR_OF_DAY, minsOfDay / 60)
                set(Calendar.MINUTE, minsOfDay % 60)
                set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                if (!after(now)) add(Calendar.DAY_OF_YEAR, 1)
            }
            setAlarm(alarmManager, trigger.timeInMillis, PendingIntent.getBroadcast(
                context, code,
                Intent(context, AdhanNotificationReceiver::class.java).apply {
                    action = ACTION_REMINDER
                    putExtra(EXTRA_REMINDER_TITLE, title)
                    putExtra(EXTRA_REMINDER_BODY, body)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
        }
        if (AppSettings.bool(context, "nawafil_notif", false)) {
            reminderAt(5100, (schedule.timesMinutes[PrayerKey.SUNRISE] ?: 360) + 20,
                "صلاة الضحى", "حان وقت صلاة الضحى — فارس")
            reminderAt(5101, (schedule.timesMinutes[PrayerKey.ISHA] ?: 1200) + 60,
                "صلاة الوتر", "لا تنسَ صلاة الوتر قبل النوم — فارس")
        }
        if (AppSettings.bool(context, "fasting_notif", false)) {
            // تذكير مساء الأحد والأربعاء بصيام الاثنين والخميس
            val trigger = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 20); set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                while (get(Calendar.DAY_OF_WEEK) != Calendar.SUNDAY &&
                    get(Calendar.DAY_OF_WEEK) != Calendar.WEDNESDAY || !after(now)
                ) add(Calendar.DAY_OF_YEAR, 1)
            }
            setAlarm(alarmManager, trigger.timeInMillis, PendingIntent.getBroadcast(
                context, 5102,
                Intent(context, AdhanNotificationReceiver::class.java).apply {
                    action = ACTION_REMINDER
                    putExtra(EXTRA_REMINDER_TITLE, "صيام غدًا")
                    putExtra(EXTRA_REMINDER_BODY, "غدًا من أيام الصيام المستحبة (الاثنين/الخميس) — فارس")
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
        }
    }

    /** تذكيرات يومية: أذكار صباح/مساء، ورد قرآن، وسورة الكهف يوم الجمعة. */
    fun scheduleReminders(context: Context) {
        val prefs = context.getSharedPreferences("reminders", Context.MODE_PRIVATE)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        data class Reminder(
            val code: Int, val key: String, val title: String, val body: String,
            val defaultHour: Int, val fridayOnly: Boolean = false
        )
        val reminders = listOf(
            Reminder(4001, "morning", "أذكار الصباح", "ابدأ يومك بأذكار الصباح — فارس", 7),
            Reminder(4002, "evening", "أذكار المساء", "حان وقت أذكار المساء — فارس", 17),
            Reminder(4003, "wird", "ورد القرآن", "حان وقت وردك اليومي من القرآن — فارس", 20),
            Reminder(
                4004, "kahf", "سورة الكهف",
                "يوم الجمعة: اقرأ سورة الكهف — فارس", 9, fridayOnly = true
            )
        )
        for (r in reminders) {
            val pending = PendingIntent.getBroadcast(
                context, r.code,
                Intent(context, AdhanNotificationReceiver::class.java).apply {
                    action = ACTION_REMINDER
                    putExtra(EXTRA_REMINDER_TITLE, r.title)
                    putExtra(EXTRA_REMINDER_BODY, r.body)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val gatedOff = when (r.key) {
                "kahf" -> !AppSettings.bool(context, "friday_notif", true)
                "morning", "evening" -> !AppSettings.bool(context, "adhkar_notif", true)
                "wird" -> !AppSettings.bool(context, "benefits_notif", true)
                else -> false
            }
            if (gatedOff || !prefs.getBoolean(r.key + "_enabled", true)) {
                alarmManager.cancel(pending)
                continue
            }
            val hour = prefs.getInt(r.key + "_hour", r.defaultHour)
            val trigger = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                if (r.fridayOnly) {
                    while (get(Calendar.DAY_OF_WEEK) != Calendar.FRIDAY || !after(Calendar.getInstance())) {
                        add(Calendar.DAY_OF_YEAR, 1)
                    }
                } else if (!after(Calendar.getInstance())) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            setAlarm(alarmManager, trigger.timeInMillis, pending)
        }
    }

    private fun setAlarm(alarmManager: AlarmManager, triggerAtMillis: Long, pending: PendingIntent) {
        try {
            // حل مشاكل الأذان لبعض الأجهزة: منبه ساعة نظام لا تؤجله إدارة البطارية
            // (يحتاج سياقًا؛ يُفعَّل من الإعدادات ويُقرأ هنا عبر علم ثابت)
            if (adhanFixEnabled) {
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerAtMillis, pending), pending
                )
                return
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
        }
    }
}
