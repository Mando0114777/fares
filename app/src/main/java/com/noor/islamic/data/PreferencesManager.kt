package com.noor.islamic.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.noorDataStore by preferencesDataStore(name = "noor_preferences")

class PreferencesManager(private val context: Context) {

    private object Keys {
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val GENDER = stringPreferencesKey("gender")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val CITY_ID = stringPreferencesKey("city_id")
        val AUTO_LAT = doublePreferencesKey("auto_lat")
        val AUTO_LON = doublePreferencesKey("auto_lon")
        val AUTO_CITY_NAME = stringPreferencesKey("auto_city_name")
        val AUTO_DISTRICT = stringPreferencesKey("auto_district")
        val AUTO_COUNTRY = stringPreferencesKey("auto_country")
        val MUADHIN_VOICE_ID = stringPreferencesKey("muadhin_voice_id")
        val CUSTOM_ADHAN_URI = stringPreferencesKey("custom_adhan_uri")
        val LAST_SURAH_ID = intPreferencesKey("last_surah_id")
        val LAST_AYAH = intPreferencesKey("last_ayah")
        val BOOKMARK_PAGE = intPreferencesKey("bookmark_page")
        val FAVORITE_HADITHS = stringPreferencesKey("favorite_hadith_ids")
        fun adhanMode(key: PrayerKey) = stringPreferencesKey("adhan_mode_${key.name}")
    }

    val preferencesFlow: Flow<AppPreferences> = context.noorDataStore.data.map { prefs ->
        val modes = PrayerKey.entries.associateWith { key ->
            val stored = prefs[Keys.adhanMode(key)]
            AdhanAlertMode.entries.firstOrNull { it.name == stored }
                ?: if (key == PrayerKey.SUNRISE) AdhanAlertMode.SILENT else AdhanAlertMode.ADHAN
        }

        AppPreferences(
            isDarkMode = prefs[Keys.DARK_MODE] ?: false,
            gender = prefs[Keys.GENDER],
            onboardingDone = prefs[Keys.ONBOARDING_DONE] ?: false,
            cityId = prefs[Keys.CITY_ID] ?: "riyadh",
            autoLatitude = prefs[Keys.AUTO_LAT],
            autoLongitude = prefs[Keys.AUTO_LON],
            autoCityName = prefs[Keys.AUTO_CITY_NAME],
            autoDistrict = prefs[Keys.AUTO_DISTRICT],
            autoCountry = prefs[Keys.AUTO_COUNTRY],
            muadhinVoiceId = prefs[Keys.MUADHIN_VOICE_ID]
                ?.takeIf { it == "custom" || MuadhinVoice.entries.any { v -> v.id == it } }
                ?: MuadhinVoice.MAKKAH.id,
            customAdhanUri = prefs[Keys.CUSTOM_ADHAN_URI],
            lastReadSurahId = prefs[Keys.LAST_SURAH_ID] ?: 1,
            lastReadAyah = prefs[Keys.LAST_AYAH] ?: 1,
            bookmarkPage = prefs[Keys.BOOKMARK_PAGE]?.takeIf { it in 1..604 },
            hasLegacyBookmark = prefs[Keys.BOOKMARK_PAGE] == null &&
                (prefs.contains(Keys.LAST_SURAH_ID) || prefs.contains(Keys.LAST_AYAH)),
            favoriteHadithIds = prefs[Keys.FAVORITE_HADITHS]
                ?.split(",")?.filter { it.isNotBlank() }?.toSet() ?: emptySet(),
            adhanModes = modes
        )
    }

    suspend fun setGender(gender: String) {
        context.noorDataStore.edit { it[Keys.GENDER] = gender }
    }

    suspend fun setOnboardingDone(done: Boolean) {
        context.noorDataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setCityId(cityId: String) {
        context.noorDataStore.edit {
            it[Keys.CITY_ID] = cityId
            it.remove(Keys.AUTO_LAT)
            it.remove(Keys.AUTO_LON)
            it.remove(Keys.AUTO_CITY_NAME)
            it.remove(Keys.AUTO_DISTRICT)
            it.remove(Keys.AUTO_COUNTRY)
        }
    }

    suspend fun setAutoLocation(
        latitude: Double, longitude: Double, nearestCity: CityConfig,
        place: com.noor.islamic.prayer.PlaceName? = null
    ) {
        context.noorDataStore.edit {
            it[Keys.CITY_ID] = nearestCity.id
            it[Keys.AUTO_LAT] = latitude
            it[Keys.AUTO_LON] = longitude
            it[Keys.AUTO_CITY_NAME] = place?.city ?: nearestCity.name
            if (place?.district != null) it[Keys.AUTO_DISTRICT] = place.district
            else it.remove(Keys.AUTO_DISTRICT)
            if (place?.country != null) it[Keys.AUTO_COUNTRY] = place.country
            else it.remove(Keys.AUTO_COUNTRY)
        }
    }

    suspend fun setMuadhinVoice(voice: MuadhinVoice) {
        context.noorDataStore.edit { it[Keys.MUADHIN_VOICE_ID] = voice.id }
    }

    /** Adhan audio picked from the user's phone. */
    suspend fun setCustomAdhan(uri: String) {
        context.noorDataStore.edit {
            it[Keys.CUSTOM_ADHAN_URI] = uri
            it[Keys.MUADHIN_VOICE_ID] = "custom"
        }
    }

    suspend fun setLastRead(surahId: Int, ayahNumber: Int) {
        context.noorDataStore.edit {
            it[Keys.LAST_SURAH_ID] = surahId
            it[Keys.LAST_AYAH] = ayahNumber
        }
    }

    /**
     * حفظ صفحة المصحف أو إلغاء حفظها. عند الحفظ تُحدَّث علامة الآية القديمة
     * لأول آية في الصفحة لتوافق باقي الشاشات، وعند الإلغاء تُمسح العلامتان
     * حتى لا تعود علامة قديمة للظهور.
     */
    suspend fun setBookmarkPage(page: Int?, surahId: Int, firstAyahNumber: Int) {
        context.noorDataStore.edit {
            if (page == null) {
                it[Keys.BOOKMARK_PAGE] = 0
                it.remove(Keys.LAST_SURAH_ID)
                it.remove(Keys.LAST_AYAH)
            } else {
                it[Keys.BOOKMARK_PAGE] = page.coerceIn(1, 604)
                it[Keys.LAST_SURAH_ID] = surahId
                it[Keys.LAST_AYAH] = firstAyahNumber
            }
        }
    }



    /** ترحيل معرفات مفضلة الأحاديث القديمة مرة واحدة عند فتح التطبيق. */
    suspend fun migrateFavoriteHadithIds() {
        val current = preferencesFlowFirstFavoriteIds()
        val migrated = DataRepository.migrateLegacyHadithFavoriteIds(context, current)
        if (migrated != current) {
            context.noorDataStore.edit { prefs ->
                prefs[Keys.FAVORITE_HADITHS] = migrated.joinToString(",")
            }
        }
    }

    private suspend fun preferencesFlowFirstFavoriteIds(): Set<String> =
        context.noorDataStore.data.first()[Keys.FAVORITE_HADITHS]
            ?.split(",")?.filter { it.isNotBlank() }?.toSet() ?: emptySet()

    suspend fun toggleFavoriteHadith(id: String) {
        context.noorDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_HADITHS]
                ?.split(",")?.filter { it.isNotBlank() }?.toMutableSet() ?: mutableSetOf()
            if (!current.add(id)) current.remove(id)
            prefs[Keys.FAVORITE_HADITHS] = current.joinToString(",")
        }
    }

    suspend fun setAdhanMode(prayerKey: PrayerKey, mode: AdhanAlertMode) {
        context.noorDataStore.edit { it[Keys.adhanMode(prayerKey)] = mode.name }
    }
}
