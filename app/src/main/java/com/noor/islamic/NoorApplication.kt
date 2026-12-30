package com.noor.islamic

import android.app.Application
import com.noor.islamic.data.PreferencesManager

class NoorApplication : Application() {
    lateinit var preferencesManager: PreferencesManager
        private set

    override fun onCreate() {
        super.onCreate()
        preferencesManager = PreferencesManager(this)
        // تثبيت ملفات الصوت المضمّنة حتى لا يحذفها مصغّر الموارد
        check(com.noor.islamic.audio.KeepRawAudio.ids.isNotEmpty())
        // حذف قنوات الإشعارات العالية القديمة: الإشعارات الصوتية
        // ما عادتش تجلس أعلى الشاشة، وحلّت محلها قنوات هادئة
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            runCatching {
                val manager = getSystemService(android.app.NotificationManager::class.java)
                listOf(
                    "noor_adhan_seq", "noor_pre_prayer", "noor_hourly_dhikr",
                    "reminders", "noor_prayer_silent"
                ).forEach { manager.deleteNotificationChannel(it) }
                // قنوات الأذان القديمة لكل صوت/مخصص
                manager.notificationChannels
                    .map { it.id }
                    .filter {
                        it.startsWith("noor_adhan_") && it != "noor_adhan_quiet"
                    }
                    .forEach { manager.deleteNotificationChannel(it) }
            }
        }
    }
}
