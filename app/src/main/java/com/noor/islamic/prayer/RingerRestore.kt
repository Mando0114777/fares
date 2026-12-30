package com.noor.islamic.prayer

import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager
import android.os.Build

/**
 * استعادة وضع رنين الهاتف بعد «صامت أثناء الصلاة».
 *
 * القاعدة: لا يُلغى منبه الاستعادة ولا تُطفأ الميزة قبل إعادة الرنين
 * لما كان عليه، حتى لا يبقى الهاتف صامتًا. ولا نستعيد إلا إذا كنا
 * نحن من صمّت الهاتف (علامة active)، حتى لا نغيّر وضعًا اختاره
 * المستخدم بنفسه.
 */
object RingerRestore {

    private const val PREFS = "ringer"
    private const val KEY_ACTIVE = "silent_active"
    private const val KEY_PREVIOUS = "previous_mode"
    private const val KEY_RESTORE_AT = "restore_at"

    fun isActive(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_ACTIVE, false)

    fun restoreAt(context: Context): Long =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getLong(KEY_RESTORE_AT, 0L)

    private fun policyGranted(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE)
            as NotificationManager
        return nm.isNotificationPolicyAccessGranted
    }

    /** تصميت الهاتف للصلاة مع حفظ الوضع السابق وموعد الاستعادة. */
    fun silenceForPrayer(context: Context, restoreAfterMinutes: Int = 30) {
        runCatching {
            if (!policyGranted(context)) return@runCatching
            val audio = context.getSystemService(Context.AUDIO_SERVICE)
                as AudioManager
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val editor = prefs.edit()
            // لو كنا صمّتنا أصلًا لا نكتب «صامت» فوق الوضع الأصلي.
            if (!prefs.getBoolean(KEY_ACTIVE, false)) {
                editor.putInt(KEY_PREVIOUS, audio.ringerMode)
            }
            editor.putBoolean(KEY_ACTIVE, true)
                .putLong(
                    KEY_RESTORE_AT,
                    System.currentTimeMillis() + restoreAfterMinutes * 60_000L
                )
                .apply()
            audio.ringerMode = AudioManager.RINGER_MODE_SILENT
        }
    }

    /**
     * إعادة الرنين لما كان عليه إن كنا نحن من صمّته.
     * تُستدعى قبل إلغاء أي منبه استعادة أو إطفاء التنبيهات/الميزة.
     */
    fun restoreIfSilenced(context: Context) {
        runCatching {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            if (!prefs.getBoolean(KEY_ACTIVE, false)) return@runCatching
            if (!policyGranted(context)) return@runCatching
            val audio = context.getSystemService(Context.AUDIO_SERVICE)
                as AudioManager
            val previous = prefs.getInt(KEY_PREVIOUS, AudioManager.RINGER_MODE_NORMAL)
            audio.ringerMode = previous
            prefs.edit()
                .putBoolean(KEY_ACTIVE, false)
                .remove(KEY_RESTORE_AT)
                .apply()
        }
    }

    /** لو فات موعد الاستعادة (إعادة تشغيل/تأجيل) نستعيد فورًا. */
    fun restoreIfOverdue(context: Context) {
        if (isActive(context) && restoreAt(context) in 1..System.currentTimeMillis()) {
            restoreIfSilenced(context)
        }
    }
}
