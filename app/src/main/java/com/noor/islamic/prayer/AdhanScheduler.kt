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
     * ذكر كل ساعة بصوت بشري مضمّن في التطبيق فيعمل دون إنترنت.
     * لا صوت مولد ولا TTS أبدًا.
     * كل عنصر: نص الذكر واسم ملف الصوت في res/raw.
     */
    val hourlyAdhkar = listOf(
        "سبحان الله وبحمده" to "dhikr_subhanallah",
        "سبحان الله وبحمده، سبحان الله العظيم" to "dhikr_kalimatayn",
        "سبحان الله، والحمد لله، ولا إله إلا الله، والله أكبر" to "dhikr_arba",
        "لا حول ولا قوة إلا بالله" to "dhikr_hawla",
        "أحب الكلام إلى الله أربع: سبحان الله، والحمد لله، ولا إله إلا الله، والله أكبر" to "dhikr_ahabb",
        "الباقيات الصالحات: سبحان الله، والحمد لله، ولا إله إلا الله، والله أكبر، ولا حول ولا قوة إلا بالله" to "dhikr_baqiyat",
        "أستغفر الله وأتوب إليه" to "dhikr_istighfar",
        "لا إله إلا الله وحده لا شريك له، له الملك وله الحمد، وهو على كل شيء قدير" to "dhikr_tahlil"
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

    fun hourInWindow(hour: Int, start: Int, end: Int): Boolean =
        if (start <= end) hour in start..end else hour >= start || hour <= end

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
            while (!hourInWindow(get(Calendar.HOUR_OF_DAY), start, end) && guard < 48) {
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

    private fun cancelAlarm(context: Context, code: Int, action: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(PendingIntent.getBroadcast(
            context, code,
            Intent(context, AdhanNotificationReceiver::class.java).apply {
                this.action = action
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
    }

    /** إلغاء كل منبهات التطبيق عند إيقاف التنبيهات أو العمل في الخلفية. */
    fun cancelAllAlarms(context: Context) {
        // استعادة وضع الصوت أولًا قبل إلغاء منبهات الاستعادة،
        // حتى لا يبقى الهاتف صامتًا بعد إطفاء التنبيهات.
        RingerRestore.restoreIfSilenced(context)
        (1000..1005).forEach { cancelAlarm(context, it, ACTION_ADHAN_ALARM) }
        (2000..2005).forEach { cancelAlarm(context, it, ACTION_PRE_PRAYER_ALARM) }
        cancelAlarm(context, 3000, ACTION_HOURLY_DHIKR)
        (4001..4004).forEach { cancelAlarm(context, it, ACTION_REMINDER) }
        (5000..5005).forEach { cancelAlarm(context, it, ACTION_REMINDER) }
        (5100..5102).forEach { cancelAlarm(context, it, ACTION_REMINDER) }
        (5200..5205).forEach { cancelAlarm(context, it, ACTION_RESTORE_RINGER) }
    }

    fun scheduleDailyPrayers(context: Context, preferences: AppPreferences) {
        adhanFixEnabled = AppSettings.bool(context, "adhan_fix", false)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (!AppSettings.bool(context, "notifications", true) ||
            !AppSettings.bool(context, "background", true)
        ) {
            // إيقاف التنبيهات/العمل في الخلفية: إلغاء كل المنبهات فعلًا
            cancelAllAlarms(context)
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
                cancelAlarm(context, 5000 + key.ordinal, ACTION_REMINDER)
                // قبل إلغاء منبه الاستعادة: لو الهاتف صامت بسبنا نعيد صوته.
                RingerRestore.restoreIfOverdue(context)
                if (!RingerRestore.isActive(context)) {
                    cancelAlarm(context, 5200 + key.ordinal, ACTION_RESTORE_RINGER)
                }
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
                        putExtra(EXTRA_REMINDER_BODY, "حان وقت إقامة صلاة " + key.label + " — محراب")
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val iqamaTrigger = (trigger.clone() as Calendar).apply {
                    add(Calendar.MINUTE, 20)
                }
                setAlarm(alarmManager, iqamaTrigger.timeInMillis, iqamaPending)
            }
            if (!key.isObligatory || !AppSettings.bool(context, "iqama_notif", false)) {
                cancelAlarm(context, 5000 + key.ordinal, ACTION_REMINDER)
            }
            // صامت أثناء الصلاة: إعادة الصوت بعد نصف ساعة.
            // لو الهاتف صامت الآن بسبنا فمنبه الاستعادة القائم يخص
            // الصلاة الحالية؛ لا نستبدله بمنبه الغد وإلا بقي صامتًا.
            RingerRestore.restoreIfOverdue(context)
            if (key.isObligatory && AppSettings.bool(context, "silent_prayer", false) &&
                !RingerRestore.isActive(context)) {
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

            if (!key.isObligatory || !AppSettings.bool(context, "silent_prayer", false)) {
                // إطفاء الميزة أثناء الصمت: استعادة الصوت قبل إلغاء المنبه.
                if (key.isObligatory &&
                    !AppSettings.bool(context, "silent_prayer", false)) {
                    RingerRestore.restoreIfSilenced(context)
                }
                if (!RingerRestore.isActive(context)) {
                    cancelAlarm(context, 5200 + key.ordinal, ACTION_RESTORE_RINGER)
                }
            }
            // Pre-prayer reminder before each obligatory prayer:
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
            } else {
                cancelAlarm(context, 2000 + key.ordinal, ACTION_PRE_PRAYER_ALARM)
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
        if (!AppSettings.bool(context, "nawafil_notif", false)) {
            cancelAlarm(context, 5100, ACTION_REMINDER)
            cancelAlarm(context, 5101, ACTION_REMINDER)
        }
        if (AppSettings.bool(context, "nawafil_notif", false)) {
            reminderAt(5100, (schedule.timesMinutes[PrayerKey.SUNRISE] ?: 360) + 20,
                "صلاة الضحى", "حان وقت صلاة الضحى — محراب")
            reminderAt(5101, (schedule.timesMinutes[PrayerKey.ISHA] ?: 1200) + 60,
                "صلاة الوتر", "لا تنسَ صلاة الوتر قبل النوم — محراب")
        }
        if (!AppSettings.bool(context, "fasting_notif", false)) {
            cancelAlarm(context, 5102, ACTION_REMINDER)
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
                    putExtra(EXTRA_REMINDER_BODY, "غدًا من أيام الصيام المستحبة (الاثنين/الخميس) — محراب")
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
            Reminder(4001, "morning", "أذكار الصباح", "ابدأ يومك بأذكار الصباح — محراب", 7),
            Reminder(4002, "evening", "أذكار المساء", "حان وقت أذكار المساء — محراب", 17),
            Reminder(4003, "wird", "ورد القرآن", "حان وقت وردك اليومي من القرآن — محراب", 20),
            Reminder(
                4004, "kahf", "سورة الكهف",
                "يوم الجمعة: اقرأ سورة الكهف — محراب", 9, fridayOnly = true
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
