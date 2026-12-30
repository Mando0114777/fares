package com.noor.islamic.data

import java.time.Instant
import java.time.ZoneId
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/**
 * Pure Kotlin astronomical prayer time calculator and Qibla bearing utility.
 * Supports Umm Al-Qura, Egyptian Survey, MWL, and UAE calculation methods offline.
 */
object PrayerTimeCalculator {

    private const val KAABA_LAT = 21.422487
    private const val KAABA_LNG = 39.826206

    fun calculateSchedule(
        city: CityConfig,
        calendar: Calendar = Calendar.getInstance(TimeZone.getDefault()),
        method: CalculationMethod = city.method,
        asrFactor: Double = 1.0,
        correctionMinutes: Int = 0,
        timeZoneId: String = city.timeZoneId,
        polarMethod: String = "nearest"
    ): PrayerSchedule {
        // التاريخ المطلوب (اليوم افتراضيًا، أو يوم محدد للإمساكية) بتوقيت المدينة
        val cityCal = Calendar.getInstance(TimeZone.getTimeZone(timeZoneId)).apply {
            timeInMillis = calendar.timeInMillis
        }
        val year = cityCal.get(Calendar.YEAR)
        val month = cityCal.get(Calendar.MONTH) + 1
        val day = cityCal.get(Calendar.DAY_OF_MONTH)
        val utcOffset = ZoneId.of(timeZoneId).rules
            .getOffset(Instant.ofEpochMilli(cityCal.timeInMillis)).totalSeconds / 3600.0
        // الأماكن القطبية: أقرب خط عرض معتدل أو منتصف الليل، أو بلا معالجة
        val calcLat = when (polarMethod) {
            "nearest" -> city.latitude.coerceIn(-48.0, 48.0)
            "middle" -> city.latitude.coerceIn(-60.0, 60.0)
            else -> city.latitude
        }

        val jd = julianDate(year, month, day) - city.longitude / (15.0 * 24.0)
        val d = jd - 2451545.0

        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2 * g))
        val e = 23.439 - 0.00000036 * d

        val ra = atan2Deg(cosDeg(e) * sinDeg(l), cosDeg(l)) / 15.0
        val decl = asinDeg(sinDeg(e) * sinDeg(l))
        val eqTime = (q / 15.0) - fixHour(ra)

        val midday = fixHour(12.0 + utcOffset - city.longitude / 15.0 - eqTime)

        val sunriseAngle = 0.833
        val fajrOffset = sunAngleTime(method.fajrAngle, calcLat, decl)
        val sunriseOffset = sunAngleTime(sunriseAngle, calcLat, decl)
        val asrOffset = asrTime(factor = asrFactor, lat = calcLat, decl = decl)

        val fajr = midday - fajrOffset
        val sunrise = midday - sunriseOffset
        val dhuhr = midday
        val asr = midday + asrOffset
        val maghrib = midday + sunriseOffset
        // أم القرى: العشاء بعد المغرب ٩٠ دقيقة، وفي رمضان ١٢٠ دقيقة
        // وفق الشهر الهجري المحسوب (تقويم أم القرى) لتاريخ اليوم نفسه.
        val ishaFixedMinutes = if (method == CalculationMethod.UMM_AL_QURA &&
            isRamadanUmmAlQura(year, month, day)
        ) 120 else method.ishaFixedMinutesAfterMaghrib
        val isha = ishaFixedMinutes?.let { mins ->
            maghrib + (mins / 60.0)
        } ?: (midday + sunAngleTime(method.ishaAngle, calcLat, decl))

        val corr = correctionMinutes / 60.0
        val times = mapOf(
            PrayerKey.FAJR to toMinutes(fajr + corr),
            PrayerKey.SUNRISE to toMinutes(sunrise + corr),
            PrayerKey.DHUHR to toMinutes(dhuhr + corr),
            PrayerKey.ASR to toMinutes(asr + corr),
            PrayerKey.MAGHRIB to toMinutes(maghrib + corr),
            PrayerKey.ISHA to toMinutes(isha + corr)
        )

        return PrayerSchedule(city = city, timesMinutes = times)
    }

    /**
     * Returns (PrayerKey, targetTimeMinutes, remainingSecondsUntilPrayer).
     */
    fun getNextPrayer(schedule: PrayerSchedule, now: Calendar = Calendar.getInstance()): Triple<PrayerKey, Int, Long> {
        // «الآن» بتوقيت مدينة المواقيت نفسها، لا توقيت جهاز مختلف
        val cityNow = Calendar.getInstance(TimeZone.getTimeZone(schedule.city.timeZoneId)).apply {
            timeInMillis = now.timeInMillis
        }
        val nowSeconds = cityNow.get(Calendar.HOUR_OF_DAY) * 3600L +
            cityNow.get(Calendar.MINUTE) * 60L +
            cityNow.get(Calendar.SECOND)

        val obligatory = PrayerKey.entries.filter { it.isObligatory }
        for (key in obligatory) {
            val mins = schedule.timesMinutes[key] ?: continue
            val targetSec = mins * 60L
            if (targetSec > nowSeconds) {
                return Triple(key, mins, targetSec - nowSeconds)
            }
        }
        // بعد العشاء: فجر الغد الحقيقي، فقد يختلف عن فجر اليوم بدقيقة
        val fajrMins = schedule.nextDayFajrMinutes
            ?: schedule.timesMinutes[PrayerKey.FAJR] ?: 300
        val nextDaySec = fajrMins * 60L + 24L * 3600L
        return Triple(PrayerKey.FAJR, fajrMins, nextDaySec - nowSeconds)
    }

    /**
     * Computes great-circle initial bearing from the given coordinate toward the Kaaba (0..360° clockwise from True North).
     */
    fun calculateQiblaBearing(latitude: Double, longitude: Double): Double {
        val phiK = Math.toRadians(KAABA_LAT)
        val lambdaK = Math.toRadians(KAABA_LNG)
        val phi = Math.toRadians(latitude)
        val lambda = Math.toRadians(longitude)

        val dLambda = lambdaK - lambda
        val y = sin(dLambda)
        val x = cos(phi) * tan(phiK) - sin(phi) * cos(dLambda)
        val bearing = Math.toDegrees(atan2(y, x))
        return fixAngle(bearing)
    }

    /** صيغة عرض الوقت: 24 ساعة افتراضيًا، أو 12 ساعة بص/م من الضبط. */
    @Volatile var use24HourFormat: Boolean = true

    fun formatMinutes(minutesOfDay: Int): String {
        val normalized = ((minutesOfDay % 1440) + 1440) % 1440
        val h = normalized / 60
        val m = normalized % 60
        return if (use24HourFormat) {
            "%02d:%02d".format(java.util.Locale.US, h, m)
        } else {
            val h12 = if (h % 12 == 0) 12 else h % 12
            "%d:%02d %s".format(java.util.Locale.US, h12, m, if (h < 12) "ص" else "م")
        }
    }

    /** الساعة الحالية الحية بتوقيت مدينة المواقيت، بصيغة 12/24 من الضبط. */
    fun formatCurrentClock(city: CityConfig, nowMillis: Long): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone(city.timeZoneId)).apply {
            timeInMillis = nowMillis
        }
        val h = cal.get(Calendar.HOUR_OF_DAY)
        val m = cal.get(Calendar.MINUTE)
        val sec = cal.get(Calendar.SECOND)
        return if (use24HourFormat) {
            "%02d:%02d:%02d".format(java.util.Locale.US, h, m, sec)
        } else {
            val h12 = if (h % 12 == 0) 12 else h % 12
            "%d:%02d:%02d %s".format(
                java.util.Locale.US, h12, m, sec, if (h < 12) "ص" else "م"
            )
        }
    }

    fun formatCountdown(seconds: Long): String {
        val s = seconds.coerceAtLeast(0)
        val h = s / 3600
        val m = (s % 3600) / 60
        val rem = s % 60
        return "%02d:%02d:%02d".format(java.util.Locale.US, h, m, rem)
    }

    /** هل التاريخ الميلادي في شهر رمضان بتقويم أم القرى؟ */
    private fun isRamadanUmmAlQura(year: Int, month: Int, day: Int): Boolean =
        runCatching {
            java.time.chrono.HijrahDate.from(java.time.LocalDate.of(year, month, day))
                .get(java.time.temporal.ChronoField.MONTH_OF_YEAR) == 9
        }.getOrDefault(false)

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun sunAngleTime(angle: Double, lat: Double, decl: Double): Double {
        val term = (-sinDeg(angle) - sinDeg(lat) * sinDeg(decl)) / (cosDeg(lat) * cosDeg(decl))
        return acosDeg(term.coerceIn(-1.0, 1.0)) / 15.0
    }

    private fun asrTime(factor: Double, lat: Double, decl: Double): Double {
        val angle = -Math.toDegrees(atan(1.0 / (factor + tan(Math.toRadians(abs(lat - decl))))))
        return sunAngleTime(angle, lat, decl)
    }

    private fun toMinutes(hours: Double): Int {
        // تقريب لأعلى دقيقة كما في جداول أم القرى المنشورة
        val normalized = fixHour(hours)
        return kotlin.math.ceil(normalized * 60.0 - 1e-6).toInt() % 1440
    }

    private fun sinDeg(d: Double) = sin(Math.toRadians(d))
    private fun cosDeg(d: Double) = cos(Math.toRadians(d))
    private fun acosDeg(x: Double) = Math.toDegrees(acos(x))
    private fun asinDeg(x: Double) = Math.toDegrees(asin(x))
    private fun atan2Deg(y: Double, x: Double) = Math.toDegrees(atan2(y, x))

    private fun fixAngle(a: Double): Double {
        var r = a % 360.0
        if (r < 0) r += 360.0
        return r
    }

    private fun fixHour(h: Double): Double {
        var r = h % 24.0
        if (r < 0) r += 24.0
        return r
    }
}
