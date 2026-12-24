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

            Intent.ACTION_BOOT_COMPLETED -> {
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
                    hour in AdhanScheduler.hourlyStartHour(context)..
                        AdhanScheduler.hourlyEndHour(context)
                ) {
                    val selected = AdhanScheduler.hourlySelected(context)
                    val (dhikr, _) = AdhanScheduler.hourlyAdhkar[
                        selected[hour % selected.size]
                    ]
                    showHourlyDhikrNotification(context, dhikr)
                    // إشعار نصي فقط: أُزيلت ملفات صوت الأذكار في 3.16
                }
                AdhanScheduler.scheduleHourlyDhikr(context)
            }

            AdhanScheduler.ACTION_RESTORE_RINGER -> {
                runCatching {
                    val audio = context.getSystemService(Context.AUDIO_SERVICE)
                        as android.media.AudioManager
                    audio.ringerMode = android.media.AudioManager.RINGER_MODE_NORMAL
                }
            }

            AdhanScheduler.ACTION_REMINDER -> {
                val title = intent.getStringExtra(AdhanScheduler.EXTRA_REMINDER_TITLE)
                    ?: "فارس"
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
                // إشعار «اقتربت صلاة …» نصيًا فقط: أُزيلت ملفات صوت الأذكار في 3.16
            }

            AdhanScheduler.ACTION_ADHAN_ALARM -> {
                val label = intent.getStringExtra(AdhanScheduler.EXTRA_PRAYER_LABEL) ?: "الصلاة"
                val voiceId = intent.getStringExtra(AdhanScheduler.EXTRA_VOICE_ID) ?: MuadhinVoice.VOICE1.id
                val modeName = intent.getStringExtra(AdhanScheduler.EXTRA_ALERT_MODE) ?: AdhanAlertMode.ADHAN.name
                val mode = AdhanAlertMode.entries.firstOrNull { it.name == modeName } ?: AdhanAlertMode.ADHAN
                val voice = MuadhinVoice.fromId(voiceId)
                val customUri = intent.getStringExtra(AdhanScheduler.EXTRA_CUSTOM_ADHAN_URI)

                showAdhanNotification(
                    context, label, voice, mode,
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
        // صامت أثناء الصلاة
        if (AppSettings.bool(context, "silent_prayer", false)) {
            runCatching {
                val audio = context.getSystemService(Context.AUDIO_SERVICE)
                    as android.media.AudioManager
                audio.ringerMode = android.media.AudioManager.RINGER_MODE_SILENT
            }
        }
        val channelId = when {
            effectiveMode == AdhanAlertMode.ADHAN -> "noor_adhan_seq"
            effectiveMode == AdhanAlertMode.SILENT -> "noor_prayer_silent"
            customAdhanUri != null ->
                "noor_adhan_custom_" + (customAdhanUri.hashCode().toUInt().toString(16))
            else -> "noor_adhan_${voice.id}"
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val existing = manager.getNotificationChannel(channelId)
            if (existing == null) {
                val importance = if (effectiveMode == AdhanAlertMode.SILENT) {
                    NotificationManager.IMPORTANCE_LOW
                } else {
                    NotificationManager.IMPORTANCE_HIGH
                }
                val channelName = when {
                    effectiveMode == AdhanAlertMode.ADHAN -> "أذان — تنبيه صوتي ثم الأذان"
                    effectiveMode == AdhanAlertMode.SILENT -> "تنبيهات صلاة صامتة"
                    customAdhanUri != null -> "أذان — من جوالي"
                    else -> "أذان — ${voice.displayName}"
                }
                val channel = NotificationChannel(channelId, channelName, importance).apply {
                    description = "تنبيهات مواقيت الصلاة من فارس"
                    if (effectiveMode == AdhanAlertMode.ADHAN) {
                        // الصوت يشتغل بتسلسل: تنبيه بشري ثم الأذان، فالقناة صامتة
                        setSound(null, null)
                    } else {
                        setSound(null, null)
                    }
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
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("صلاة $prayerLabel الآن")
            .setContentText(
                when {
                    mode == AdhanAlertMode.SILENT -> "تنبيه صامت • فارس"
                    customAdhanUri != null -> "أذان من جوالي • حيّ على الصلاة"
                    else -> "${voice.displayName} • حيّ على الصلاة"
                }
            )
            .setContentIntent(openAppIntent)
            .setAutoCancel(true)
            .setPriority(
                if (mode == AdhanAlertMode.SILENT) NotificationCompat.PRIORITY_LOW
                else NotificationCompat.PRIORITY_HIGH
            )
        if (AppSettings.bool(context, "adhan_screen", false)) {
            builder.setFullScreenIntent(openAppIntent, true)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
        }
        val notification = builder.build()

        manager.notify(prayerLabel.hashCode(), notification)
        if (effectiveMode == AdhanAlertMode.ADHAN) {
            val adhanUri = customAdhanUri?.let { Uri.parse(it) }
                ?: resolveRawSoundUri(context, voice.rawResName)
            if (adhanUri != null) {
                com.noor.islamic.audio.GlobalAudio.playQueue(
                    context, listOf(adhanUri.toString()),
                    listOf("الأذان"),
                    0, "صلاة $prayerLabel الآن", voice.displayName, -1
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
        val channelId = if (silent) "noor_prayer_silent" else "noor_pre_prayer"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            manager.getNotificationChannel(channelId) == null
        ) {
            val channel = NotificationChannel(
                channelId,
                if (silent) "تنبيهات صلاة صامتة" else "تنبيه قبل الصلاة بربع ساعة",
                if (silent) NotificationManager.IMPORTANCE_LOW
                else NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "تنبيه اقتراب وقت الصلاة قبلها بربع ساعة — فارس"
                if (silent) setSound(null, null)
            }
            manager.createNotificationChannel(channel)
        }

        val openAppIntent = PendingIntent.getActivity(
            context,
            1,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("اقتربت صلاة $prayerLabel")
            .setContentText("باقي ربع ساعة على صلاة $prayerLabel — استعد للصلاة، واذكر الله")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "باقي ربع ساعة على صلاة $prayerLabel — استعد للصلاة وتوضأ، " +
                        "واذكر الله: سبحان الله وبحمده، سبحان الله العظيم"
                )
            )
            .setContentIntent(openAppIntent)
            .setAutoCancel(true)
            .setPriority(
                if (silent) NotificationCompat.PRIORITY_LOW
                else NotificationCompat.PRIORITY_HIGH
            )
            .build()

        manager.notify(("pre_" + prayerLabel).hashCode(), notification)
    }


    private fun showHourlyDhikrNotification(context: Context, dhikr: String) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "noor_hourly_dhikr"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            manager.getNotificationChannel(channelId) == null
        ) {
            manager.createNotificationChannel(
                NotificationChannel(
                    channelId,
                    "ذكر كل ساعة",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "تذكير بالذكر كل ساعة — فارس"
                }
            )
        }
        val openAppIntent = PendingIntent.getActivity(
            context, 2,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("ذكر الساعة")
            .setContentText(dhikr)
            .setContentIntent(openAppIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        manager.notify(7001, notification)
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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(
                    "reminders", "تذكيرات فارس",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply { description = "أذكار وورد قرآن وسورة الكهف — فارس" }
            )
        }
        val openIntent = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, "reminders")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()
        manager.notify(title.hashCode(), notification)
    }
}
