package com.noor.islamic.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.noor.islamic.MainActivity
import com.noor.islamic.R
import com.noor.islamic.data.AppSettings
import com.noor.islamic.data.IslamicSampleData
import com.noor.islamic.data.PrayerTimeCalculator
import com.noor.islamic.data.PreferencesManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Home screen widget displaying the current city, next prayer name, remaining time, and time badge.
 */
class NextPrayerWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = PreferencesManager(context).preferencesFlow.first()
                updateWidgetsWithCity(
                    context, appWidgetManager, appWidgetIds,
                    IslamicSampleData.effectiveCity(prefs)
                )
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        fun refreshAll(context: Context, cityId: String) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, NextPrayerWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                CoroutineScope(Dispatchers.IO).launch {
                    val prefs = PreferencesManager(context).preferencesFlow.first()
                    updateWidgetsWithCity(
                        context, manager, ids,
                        IslamicSampleData.effectiveCity(prefs)
                    )
                }
            }
        }

        private fun updateWidgetsWithCity(
            context: Context,
            manager: AppWidgetManager,
            widgetIds: IntArray,
            city: com.noor.islamic.data.CityConfig
        ) {
            PrayerTimeCalculator.use24HourFormat = AppSettings.use24Hour(context)
            val schedule = AppSettings.schedule(context, city)
            val (nextKey, nextMins, remainingSec) = PrayerTimeCalculator.getNextPrayer(schedule)

            val launchIntent = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            // التاريخ الهجري بأم القرى، يظهر دائمًا أعلى الشاشة في الويدجت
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
                if (it.isDigit()) "٠١٢٣٤٥٦٧٨٩".get(it.digitToInt()) else it
            }.joinToString("")
            val hijriText = arDigits(hijri.get(android.icu.util.Calendar.DAY_OF_MONTH)) +
                " " + hijriMonths[hijri.get(android.icu.util.Calendar.MONTH)] +
                " " + arDigits(hijri.get(android.icu.util.Calendar.YEAR)) + " هـ"

            for (id in widgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_next_prayer).apply {
                    setTextViewText(R.id.widget_city, "فارس • ${city.name}")
                    setTextViewText(R.id.widget_prayer_name, "صلاة ${nextKey.label}")
                    setTextViewText(R.id.widget_hijri, hijriText)
                    val nowCal = java.util.Calendar.getInstance(
                        java.util.TimeZone.getTimeZone(city.timeZoneId)
                    )
                    val nowMins = nowCal.get(java.util.Calendar.HOUR_OF_DAY) * 60 +
                        nowCal.get(java.util.Calendar.MINUTE)
                    setTextViewText(
                        R.id.widget_now,
                        "الساعة الآن " + PrayerTimeCalculator.formatMinutes(nowMins)
                    )
                    // عدّاد حي ينقص كل ثانية حتى الصلاة القادمة
                    setChronometer(
                        R.id.widget_countdown,
                        android.os.SystemClock.elapsedRealtime() + remainingSec * 1000L,
                        "%s",
                        true
                    )
                    if (android.os.Build.VERSION.SDK_INT >= 24) {
                        setChronometerCountDown(R.id.widget_countdown, true)
                    }
                    setTextViewText(R.id.widget_prayer_time, PrayerTimeCalculator.formatMinutes(nextMins))
                    setOnClickPendingIntent(R.id.widget_root, launchIntent)
                }
                manager.updateAppWidget(id, views)
            }
        }
    }
}
