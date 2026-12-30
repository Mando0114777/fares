package com.noor.islamic.data

enum class MuadhinVoice(
    val id: String,
    val displayName: String,
    val location: String,
    val rawResName: String
) {
    MAKKAH("makkah", "أذان مكة", "المسجد الحرام", "adhan_makkah"),
    MADINAH("madinah", "أذان المدينة", "المسجد النبوي", "adhan_madinah"),
    VOICE2("voice2", "المؤذن الثاني", "صوت أذان ٢", "adhan_2"),
    VOICE3("voice3", "المؤذن الثالث", "صوت أذان ٣", "adhan_3"),
    VOICE4("voice4", "المؤذن الرابع", "صوت أذان ٤", "adhan_4"),
    VOICE6("voice6", "المؤذن السادس", "صوت أذان ٦", "adhan_6");

    companion object {
        fun fromId(id: String): MuadhinVoice = entries.firstOrNull { it.id == id } ?: MAKKAH
    }
}

enum class AdhanAlertMode(val label: String) {
    ADHAN("أذان"),
    SILENT("صامت"),
    OFF("موقف");

    fun next(): AdhanAlertMode = when (this) {
        ADHAN -> SILENT
        SILENT -> OFF
        OFF -> ADHAN
    }
}

enum class CalculationMethod(
    val label: String,
    val fajrAngle: Double,
    val ishaAngle: Double,
    val ishaFixedMinutesAfterMaghrib: Int? = null
) {
    UMM_AL_QURA("تقويم أم القرى", fajrAngle = 18.5, ishaAngle = 0.0, ishaFixedMinutesAfterMaghrib = 90),
    EGYPTIAN("الهيئة المصرية للمساحة", fajrAngle = 19.5, ishaAngle = 17.5),
    MWL("رابطة العالم الإسلامي", fajrAngle = 18.0, ishaAngle = 17.0),
    UAE("الهيئة العامة للشؤون الإسلامية (الإمارات)", fajrAngle = 18.2, ishaAngle = 18.2),
    KUWAIT("طريقة الكويت الرسمية", fajrAngle = 18.0, ishaAngle = 17.5),
    QATAR("طريقة قطر الرسمية", fajrAngle = 18.0, ishaAngle = 0.0, ishaFixedMinutesAfterMaghrib = 90),
    OMAN("طريقة عُمان الرسمية", fajrAngle = 18.0, ishaAngle = 18.0),
    JORDAN("طريقة الأردن وفلسطين ولبنان وسوريا", fajrAngle = 18.0, ishaAngle = 18.0),
    IRAQ("طريقة العراق واليمن والسودان", fajrAngle = 18.0, ishaAngle = 17.0),
    MAGHREB("طريقة الجزائر وليبيا وموريتانيا", fajrAngle = 18.0, ishaAngle = 17.0),
    TUNISIA("طريقة تونس الرسمية", fajrAngle = 18.0, ishaAngle = 18.0),
    MOROCCO("طريقة المغرب الرسمية", fajrAngle = 19.0, ishaAngle = 17.0)
}

data class CityConfig(
    val id: String,
    val name: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val utcOffsetHours: Double,
    val method: CalculationMethod,
    val timeZoneId: String = "Asia/Riyadh"
)

enum class PrayerKey(val label: String, val isObligatory: Boolean) {
    FAJR("الفجر", true),
    SUNRISE("الشروق", false),
    DHUHR("الظهر", true),
    ASR("العصر", true),
    MAGHRIB("المغرب", true),
    ISHA("العشاء", true)
}

data class PrayerSchedule(
    val city: CityConfig,
    val timesMinutes: Map<PrayerKey, Int>,
    /** فجر الغد الحقيقي (لا فجر اليوم) لحساب المتبقي بعد العشاء بدقة. */
    val nextDayFajrMinutes: Int? = null
)

data class AyahData(
    val number: Int,
    val text: String,
    val page: Int = 1
)

data class SurahData(
    val id: Int,
    val name: String,
    val revelationType: String,
    val showBasmalaHeader: Boolean,
    val ayahs: List<AyahData>
)

data class DhikrItem(
    val id: String,
    val text: String,
    val virtue: String,
    val targetCount: Int
)

data class DhikrCategory(
    val id: String,
    val title: String,
    val items: List<DhikrItem>
)

data class HadithItem(
    val id: String,
    val numberLabel: String,
    val text: String,
    val category: String,
    val collection: String,
    val source: String
)

data class HadithCollection(
    val id: String,
    val title: String,
    val count: Int
)

data class AppPreferences(
    val isDarkMode: Boolean = false,
    val gender: String? = null,
    val onboardingDone: Boolean = false,
    val cityId: String = "riyadh",
    val autoLatitude: Double? = null,
    val autoLongitude: Double? = null,
    val autoCityName: String? = null,
    val autoDistrict: String? = null,
    val autoCountry: String? = null,
    val muadhinVoiceId: String = MuadhinVoice.MAKKAH.id,
    val customAdhanUri: String? = null,
    val lastReadSurahId: Int = 1,
    val lastReadAyah: Int = 1,
    // علامة المصحف بالصفحة لا بالآية؛ null يعني لا صفحة محفوظة.
    val bookmarkPage: Int? = null,
    // علامة آية من نسخة قديمة لم تُحوَّل بعد إلى صفحتها.
    val hasLegacyBookmark: Boolean = false,
    val favoriteHadithIds: Set<String> = emptySet(),
    val adhanModes: Map<PrayerKey, AdhanAlertMode> = PrayerKey.entries.associateWith {
        if (it == PrayerKey.SUNRISE) AdhanAlertMode.SILENT else AdhanAlertMode.ADHAN
    }
)
