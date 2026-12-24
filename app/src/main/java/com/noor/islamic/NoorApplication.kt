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
    }
}
