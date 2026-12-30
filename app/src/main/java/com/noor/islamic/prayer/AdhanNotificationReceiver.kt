package com.noor.islamic.prayer

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import java.util.Calendar
import java.util.Locale
import androidx.core.app.NotificationCompat
import com.noor.islamic.MainActivity
import com.noor.islamic.R
import com.noor.islamic.data.AdhanAlertMode
import com.noor.islamic.data.AppSettings
import com.noor.islamic.data.MuadhinVoice
import com.noor.islamic.data.PreferencesManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AdhanNotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            PersistentPrayerNotification.ACTION_STOP -> {
                PersistentPrayerNotification.stopFromNotification(context)
            }

            PersistentPrayerNotification.ACTION_REFRESH -> {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val prefs = PreferencesManager(context).preferencesFlow.first()
                        PersistentPrayerNotification.refresh(context, prefs)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val prefs = PreferencesManager(context).preferencesFlow.first()
                        AdhanScheduler.scheduleDailyPrayers(context, prefs)
                        PersistentPrayerNotification.refresh(context, prefs)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            AdhanScheduler.ACTION_HOURLY_DHIKR -> {
                val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                if (AdhanScheduler.hourlyEnabled(context) &&
                    AdhanScheduler.hourInWindow(
                        hour,
                        AdhanScheduler.hourlyStartHour(context),
                        AdhanScheduler.hourlyEndHour(context)
                    )
                ) {
                    val selected = AdhanScheduler.hourlySelected(context)
                    val absoluteHour = Calendar.getInstance()
                        .get(Calendar.DAY_OF_YEAR) * 24 + hour
                    val (dhikr, dhikrSound) = AdhanScheduler.hourlyAdhkar[
                        selected[absoluteHour % selected.size]
                    ]
                    showHourlyDhikrNotification(context, dhikr)
                    // صوت بشري لذكر كل ساعة فقط (قرار أحمد 25 ديسمبر 2026)
                    resolveRawSoundUri(context, dhikrSound)?.let { uri ->
                        com.noor.islamic.audio.GlobalAudio.playQueue(
                            context, listOf(uri.toString()),
                            listOf(dhikr), 0, "ذكر الساعة", "محراب", -1,
                            com.noor.islamic.audio.GlobalAudio.Kind.ALERT
                        )
                    }
                }
                AdhanScheduler.scheduleHourlyDhikr(context)
            }

            AdhanScheduler.ACTION_RESTORE_RINGER -> {
                runCatching {
                    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE)
                        as NotificationManager
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
                        !nm.isNotificationPolicyAccessGranted
                    ) return@runCatching
                    val audio = context.getSystemService(Context.AUDIO_SERVICE)
                        as android.media.AudioManager
                    val previous = context.getSharedPreferences("ringer", Context.MODE_PRIVATE)
                        .getInt("previous_mode", android.media.AudioManager.RINGER_MODE_NORMAL)
                    audio.ringerMode = previous
                }
            }

            AdhanScheduler.ACTION_REMINDER -> {
                val title = intent.getStringExtra(AdhanScheduler.EXTRA_REMINDER_TITLE)
                    ?: "محراب"
                val body = intent.getStringExtra(AdhanScheduler.EXTRA_REMINDER_BODY) ?: ""
                showReminderNotification(context, title, body)
                AdhanScheduler.scheduleReminders(context)
            }

            AdhanScheduler.ACTION_PRE_PRAYER_ALARM -> {
                val label = intent.getStringExtra(AdhanScheduler.EXTRA_PRAYER_LABEL) ?: "الصلاة"
                val modeName = intent.getStringExtra(AdhanScheduler.EXTRA_ALERT_MODE)
                    ?: AdhanAlertMode.ADHAN.name
                val mode = AdhanAlertMode.entries.firstOrNull { it.name == modeName }
                    ?: AdhanAlertMode.ADHAN
                showPrePrayerNotification(context, label, mode)
                // إشعار «اقتربت صلاة …» نصيًا هادئًا بلا صوت
            }

            AdhanScheduler.ACTION_ADHAN_ALARM -> {
                val label = intent.getStringExtra(AdhanScheduler.EXTRA_PRAYER_LABEL) ?: "الصلاة"
                val voiceId = intent.getStringExtra(AdhanScheduler.EXTRA_VOICE_ID) ?: MuadhinVoice.MAKKAH.id
                val modeName = intent.getStringExtra(AdhanScheduler.EXTRA_ALERT_MODE) ?: AdhanAlertMode.ADHAN.name
                val mode = AdhanAlertMode.entries.firstOrNull { it.name == modeName } ?: AdhanAlertMode.ADHAN
                val voice = MuadhinVoice.fromId(voiceId)
                val customUri = intent.getStringExtra(AdhanScheduler.EXTRA_CUSTOM_ADHAN_URI)

                val prayerKey = intent.getStringExtra(AdhanScheduler.EXTRA_PRAYER_KEY) ?: ""
                showAdhanNotification(
                    context, label, voice, mode, prayerKey,
                    customAdhanUri = if (voiceId == "custom") customUri else null
                )

                // Reschedule next day's prayers
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val prefs = PreferencesManager(context).preferencesFlow.first()
                        AdhanScheduler.scheduleDailyPrayers(context, prefs)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    private fun showAdhanNotification(
        context: Context,
        prayerLabel: String,
        voice: MuadhinVoice,
        mode: AdhanAlertMode,
        prayerKey: String = "",
        customAdhanUri: String? = null
    ) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val prayerKeys = mapOf(
            "الفجر" to "FAJR", "الظهر" to "DHUHR", "العصر" to "ASR",
            "المغرب" to "MAGHRIB", "العشاء" to "ISHA"
        )
        val volume = context.getSharedPreferences("travel", Context.MODE_PRIVATE)
            .getInt("adhan_vol_" + (prayerKeys[prayerLabel] ?: ""), 100)
        val soundMode = AppSettings.string(context, "adhan_sound_mode", "full")
        val effectiveMode = if (volume == 0 || soundMode == "silent")
            AdhanAlertMode.SILENT else mode
        // صامت أثناء الصلاة للفرائض فقط، لا الشروق؛ ونحفظ وضع الرنين
        // السابق لنعيده كما كان لا «طبيعي» دائمًا.
        if (prayerKey != "SUNRISE" &&
            AppSettings.bool(context, "silent_prayer", false)) {
            runCatching {
                // بلا إذن «عدم الإزعاج» لا يُعدَّل الرنين (يفشل بصمت في أندرويد).
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
                    !manager.isNotificationPolicyAccessGranted
                ) return@runCatching
                val audio = context.getSystemService(Context.AUDIO_SERVICE)
                    as android.media.AudioManager
                context.getSharedPreferences("ringer", Context.MODE_PRIVATE).edit()
                    .putInt("previous_mode", audio.ringerMode).apply()
                audio.ringerMode = android.media.AudioManager.RINGER_MODE_SILENT
            }
        }
        // قنوات هادئة جديدة: الإشعار ما يجلسش أعلى الشاشة (heads-up)،
        // والصوت نفسه يشتغل من المشغل. القنوات القديمة العالية لا تنخفض أهميتها.
        val channelId = if (effectiveMode == AdhanAlertMode.SILENT) {
            "noor_prayer_silent_quiet"
        } else {
            "noor_adhan_quiet"
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val existing = manager.getNotificationChannel(channelId)
            if (existing == null) {
                val channelName = if (effectiveMode == AdhanAlertMode.SILENT) {
                    "تنبيهات صلاة صامتة"
                } else {
                    "الأذان"
                }
                val channel = NotificationChannel(
                    channelId, channelName, NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "تنبيهات مواقيت الصلاة من محراب — بلا ظهور أعلى الشاشة"
                    // صوت الأذان من المشغل، فالقناة نفسها صامتة
                    setSound(null, null)
                    enableVibration(false)
                }
                manager.createNotificationChannel(channel)
            }
        }

        val openAppIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_fares)
            .setContentTitle("صلاة $prayerLabel الآن")
            .setContentText(
                when {
                    mode == AdhanAlertMode.SILENT -> "تنبيه صامت • محراب"
                    customAdhanUri != null -> "أذان من جوالي • حيّ على الصلاة"
                    else -> "${voice.displayName} • حيّ على الصلاة"
                }
            )
            .setContentIntent(openAppIntent)
            .setAutoCancel(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
        if (AppSettings.bool(context, "adhan_screen", false)) {
            builder.setFullScreenIntent(openAppIntent, true)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
        }
        val notification = builder.build()

        manager.notify(prayerLabel.hashCode(), notification)
        if (effectiveMode == AdhanAlertMode.ADHAN) {
            val customReadable = customAdhanUri?.let { uriText ->
                runCatching {
                    context.contentResolver.openInputStream(Uri.parse(uriText))?.use { true }
                        ?: false
                }.getOrDefault(false)
            } ?: false
            val adhanUri = if (customReadable) Uri.parse(customAdhanUri)
                else resolveRawSoundUri(context, voice.rawResName)
            if (adhanUri != null) {
                val modeVolume = if (soundMode == "medium") 0.5f else 1f
                com.noor.islamic.audio.GlobalAudio.playQueue(
                    context, listOf(adhanUri.toString()),
                    listOf("الأذان"),
                    0, "صلاة $prayerLabel الآن", voice.displayName, -1,
                    com.noor.islamic.audio.GlobalAudio.Kind.ALERT,
                    volume = (volume / 100f) * modeVolume
                )
            }
        }
    }

    /** Reminder 15 minutes before each prayer, with a dhikr prompt. */
    private fun showPrePrayerNotification(
        context: Context,
        prayerLabel: String,
        mode: AdhanAlertMode
    ) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val silent = mode == AdhanAlertMode.SILENT
        val channelId = if (silent) "noor_prayer_silent_quiet" else "noor_pre_prayer_quiet"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            manager.getNotificationChannel(channelId) == null
        ) {
            val channel = NotificationChannel(
                channelId,
                if (silent) "تنبيهات صلاة صامتة" else "تنبيه قبل الصلاة",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "تنبيه اقتراب وقت الصلاة — محراب، بلا ظهور أعلى الشاشة"
                setSound(null, null)
                enableVibration(false)
            }
            manager.createNotificationChannel(channel)
        }

        val openAppIntent = PendingIntent.getActivity(
            context,
            1,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val minutes = AdhanScheduler.prePrayerMinutes(context)
        val minutesText = if (minutes == 15) "ربع ساعة" else "$minutes دقيقة"
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_fares)
            .setContentTitle("اقتربت صلاة $prayerLabel")
            .setContentText("باقي $minutesText على صلاة $prayerLabel — استعد للصلاة، واذكر الله")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "باقي $minutesText على صلاة $prayerLabel — استعد للصلاة وتوضأ، " +
                        "واذكر الله: سبحان الله وبحمده، سبحان الله العظيم"
                )
            )
            .setContentIntent(openAppIntent)
            .setAutoCancel(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        manager.notify(("pre_" + prayerLabel).hashCode(), notification)
    }


    private fun showHourlyDhikrNotification(context: Context, dhikr: String) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "noor_hourly_dhikr_quiet"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            manager.getNotificationChannel(channelId) == null
        ) {
            manager.createNotificationChannel(
                NotificationChannel(
                    channelId,
                    "ذكر كل ساعة",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "تذكير بالذكر كل ساعة — محراب، بلا ظهور أعلى الشاشة"
                    // صوت الذكر من المشغل، فالقناة نفسها صامتة
                    setSound(null, null)
                    enableVibration(false)
                }
            )
        }
        val openAppIntent = PendingIntent.getActivity(
            context, 2,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_fares)
            .setContentTitle("ذكر الساعة")
            .setContentText(dhikr)
            .setContentIntent(openAppIntent)
            .setAutoCancel(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        // 7001 محجوز لإشعار خدمة التشغيل، فذكر الساعة برقم مستقل
        manager.notify(7201, notification)
    }

    private fun resolveRawSoundUri(context: Context, rawName: String): Uri? {
        val resId = context.resources.getIdentifier(rawName, "raw", context.packageName)
        return if (resId != 0) {
            Uri.parse("${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/$resId")
        } else {
            null
        }
    }

    private fun showReminderNotification(context: Context, title: String, body: String) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE)
            as NotificationManager
        val notifMode = AppSettings.string(context, "notif_sound", "default")
        val channelId = "reminders_" + notifMode
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            manager.getNotificationChannel(channelId) == null
        ) {
            manager.createNotificationChannel(
                NotificationChannel(
                    channelId, "تذكيرات محراب",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "أذكار وورد قرآن وسورة الكهف — محراب، بلا ظهور أعلى الشاشة"
                    when (notifMode) {
                        "vibrate" -> {
                            setSound(null, null)
                            enableVibration(true)
                            vibrationPattern = longArrayOf(0, 250, 150, 250)
                        }
                        "silent" -> {
                            setSound(null, null)
                            enableVibration(false)
                        }
                        else -> enableVibration(false)
                    }
                }
            )
        }
        val openIntent = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_fares)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setSilent(notifMode == "silent")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openIntent)
            .build()
        manager.notify(title.hashCode(), notification)
    }
}
