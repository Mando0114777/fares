package com.noor.islamic.data

import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/** حسابات القبلة والشمس والقمر والظل — كلها على الجهاز بلا إنترنت. */
object QiblaAstro {
    const val KAABA_LAT = 21.422487
    const val KAABA_LNG = 39.826206

    fun bearing(lat: Double, lng: Double): Double =
        PrayerTimeCalculator.calculateQiblaBearing(lat, lng)

    /** البعد عن الكعبة بالكيلومتر (دائرة عظمى). */
    fun distanceKm(lat: Double, lng: Double): Double {
        val p1 = Math.toRadians(lat); val p2 = Math.toRadians(KAABA_LAT)
        val dl = Math.toRadians(KAABA_LNG - lng)
        val c = (sin(p1) * sin(p2) + cos(p1) * cos(p2) * cos(dl)).coerceIn(-1.0, 1.0)
        return 6371.0 * acos(c)
    }

    data class BodyPosition(val azimuthDeg: Double, val altitudeDeg: Double)

    private fun julianDay(millis: Long): Double = millis / 86400000.0 + 2440587.5
    private fun fix360(a: Double): Double { var r = a % 360.0; if (r < 0) r += 360.0; return r }
    private fun sinD(d: Double) = sin(Math.toRadians(d))
    private fun cosD(d: Double) = cos(Math.toRadians(d))

    private fun altAz(raDeg: Double, decDeg: Double, lat: Double, lng: Double, millis: Long): BodyPosition {
        val jd = julianDay(millis)
        val gmst = fix360(280.46061837 + 360.98564736629 * (jd - 2451545.0))
        val lst = fix360(gmst + lng)
        var ha = lst - raDeg
        if (ha > 180) ha -= 360; if (ha < -180) ha += 360
        val alt = Math.toDegrees(asin((sinD(decDeg) * sinD(lat) + cosD(decDeg) * cosD(lat) * cosD(ha)).coerceIn(-1.0, 1.0)))
        val az = fix360(Math.toDegrees(atan2(sinD(ha), cosD(ha) * sinD(lat) - tan(Math.toRadians(decDeg)) * cosD(lat))) + 180.0)
        return BodyPosition(az, alt)
    }

    /** موضع الشمس الآن: السمت من الشمال والارتفاع فوق الأفق. */
    fun sunPosition(lat: Double, lng: Double, millis: Long = System.currentTimeMillis()): BodyPosition {
        val d = julianDay(millis) - 2451545.0
        val g = fix360(357.529 + 0.98560028 * d)
        val q = fix360(280.459 + 0.98564736 * d)
        val l = fix360(q + 1.915 * sinD(g) + 0.020 * sinD(2 * g))
        val e = 23.439 - 0.00000036 * d
        val ra = fix360(Math.toDegrees(atan2(cosD(e) * sinD(l), cosD(l))))
        val dec = Math.toDegrees(asin(sinD(e) * sinD(l)))
        return altAz(ra, dec, lat, lng, millis)
    }

    /** موضع القمر التقريبي الآن (دقة بضع درجات، تكفي للإرشاد). */
    fun moonPosition(lat: Double, lng: Double, millis: Long = System.currentTimeMillis()): BodyPosition {
        val d = julianDay(millis) - 2451545.0
        val l = fix360(218.316 + 13.176396 * d)
        val m = fix360(134.963 + 13.064993 * d)
        val f = fix360(93.272 + 13.229350 * d)
        val lon = l + 6.289 * sinD(m)
        val latE = 5.128 * sinD(f)
        val e = 23.439
        val ra = fix360(Math.toDegrees(atan2(sinD(lon) * cosD(e) - tan(Math.toRadians(latE)) * sinD(e), cosD(lon))))
        val dec = Math.toDegrees(asin(sinD(latE) * cosD(e) + cosD(latE) * sinD(e) * sinD(lon)))
        return altAz(ra, dec, lat, lng, millis)
    }

    /** اتجاه ظل عمود قائم = عكس سمت الشمس. */
    fun shadowAzimuth(lat: Double, lng: Double, millis: Long = System.currentTimeMillis()): Double =
        fix360(sunPosition(lat, lng, millis).azimuthDeg + 180.0)
}
