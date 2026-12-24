package com.noor.islamic.data

import android.content.Context

/** إعدادات الضبط المفصلة (بنود مصلي) محفوظة على الجهاز وتؤثر فعليًا في الحساب والتنبيهات. */
object AppSettings {
    private fun prefs(context: Context) =
        context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)

    fun bool(context: Context, key: String, default: Boolean): Boolean =
        prefs(context).getBoolean(key, default)

    fun setBool(context: Context, key: String, value: Boolean) {
        prefs(context).edit().putBoolean(key, value).apply()
    }

    fun string(context: Context, key: String, default: String): String =
        prefs(context).getString(key, default) ?: default

    fun setString(context: Context, key: String, value: String) {
        prefs(context).edit().putString(key, value).apply()
    }

    fun use24Hour(context: Context): Boolean =
        string(context, "time_format", "24") != "12"

    fun int(context: Context, key: String, default: Int): Int =
        prefs(context).getInt(key, default)

    fun setInt(context: Context, key: String, value: Int) {
        prefs(context).edit().putInt(key, value).apply()
    }

    /** مواقيت اليوم مع طريقة الحساب والمذهب والتصحيح والتوقيت الصيفي والمنطقة الزمنية والقطبية. */
    fun schedule(context: Context, city: CityConfig): PrayerSchedule =
        schedule(context, city, java.util.Calendar.getInstance())

    fun schedule(
        context: Context, city: CityConfig, calendar: java.util.Calendar
    ): PrayerSchedule {
        val methodName = string(context, "calc_method", "")
        val method = CalculationMethod.entries.firstOrNull { it.name == methodName }
            ?: city.method
        val asrFactor = if (string(context, "madhab", "shafii") == "hanafi") 2.0 else 1.0
        val correction = int(context, "correction_minutes", 0)
        val dst = if (bool(context, "dst", false)) 60 else 0
        val tz = string(context, "timezone", "")
        val polar = string(context, "polar", "nearest")
        val today = PrayerTimeCalculator.calculateSchedule(
            city = city,
            calendar = calendar,
            method = method,
            asrFactor = asrFactor,
            correctionMinutes = correction + dst,
            timeZoneId = tz.ifBlank { city.timeZoneId },
            polarMethod = polar
        )
        val tomorrowCal = (calendar.clone() as java.util.Calendar).apply {
            add(java.util.Calendar.DAY_OF_YEAR, 1)
        }
        val tomorrow = PrayerTimeCalculator.calculateSchedule(
            city = city,
            calendar = tomorrowCal,
            method = method,
            asrFactor = asrFactor,
            correctionMinutes = correction + dst,
            timeZoneId = tz.ifBlank { city.timeZoneId },
            polarMethod = polar
        )
        return today.copy(
            nextDayFajrMinutes = tomorrow.timesMinutes[PrayerKey.FAJR]
        )
    }
}
