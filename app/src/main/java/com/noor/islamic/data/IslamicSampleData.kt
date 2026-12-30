package com.noor.islamic.data

object IslamicSampleData {

    val cities: List<CityConfig> = listOf(
        CityConfig("riyadh", "الرياض", "السعودية", 24.7136, 46.6753, 3.0, CalculationMethod.UMM_AL_QURA, "Asia/Riyadh"),
        CityConfig("makkah", "مكة المكرمة", "السعودية", 21.4225, 39.8262, 3.0, CalculationMethod.UMM_AL_QURA, "Asia/Riyadh"),
        CityConfig("madinah", "المدينة المنورة", "السعودية", 24.4672, 39.6111, 3.0, CalculationMethod.UMM_AL_QURA, "Asia/Riyadh"),
        CityConfig("jeddah", "جدة", "السعودية", 21.5433, 39.1728, 3.0, CalculationMethod.UMM_AL_QURA, "Asia/Riyadh"),
        CityConfig("dammam", "الدمام", "السعودية", 26.4207, 50.0888, 3.0, CalculationMethod.UMM_AL_QURA, "Asia/Riyadh"),
        CityConfig("taif", "الطائف", "السعودية", 21.2703, 40.4158, 3.0, CalculationMethod.UMM_AL_QURA, "Asia/Riyadh"),
        CityConfig("cairo", "القاهرة", "مصر", 30.0444, 31.2357, 2.0, CalculationMethod.EGYPTIAN, "Africa/Cairo"),
        CityConfig("fayoum", "الفيوم", "مصر", 29.3084, 30.8428, 2.0, CalculationMethod.EGYPTIAN, "Africa/Cairo"),
        CityConfig("alexandria", "الإسكندرية", "مصر", 31.2001, 29.9187, 2.0, CalculationMethod.EGYPTIAN, "Africa/Cairo"),
        CityConfig("abudhabi", "أبوظبي", "الإمارات", 24.4539, 54.3773, 4.0, CalculationMethod.UAE, "Asia/Dubai"),
        CityConfig("dubai", "دبي", "الإمارات", 25.2048, 55.2708, 4.0, CalculationMethod.UAE, "Asia/Dubai"),
        CityConfig("kuwait", "مدينة الكويت", "الكويت", 29.3759, 47.9774, 3.0, CalculationMethod.KUWAIT, "Asia/Kuwait"),
        CityConfig("doha", "الدوحة", "قطر", 25.2854, 51.5310, 3.0, CalculationMethod.QATAR, "Asia/Qatar"),
        CityConfig("manama", "المنامة", "البحرين", 26.2285, 50.5860, 3.0, CalculationMethod.KUWAIT, "Asia/Bahrain"),
        CityConfig("muscat", "مسقط", "عُمان", 23.5880, 58.3829, 4.0, CalculationMethod.OMAN, "Asia/Muscat"),
        CityConfig("amman", "عمّان", "الأردن", 31.9454, 35.9284, 3.0, CalculationMethod.JORDAN, "Asia/Amman"),
        CityConfig("jerusalem", "القدس", "فلسطين", 31.7683, 35.2137, 2.0, CalculationMethod.JORDAN, "Asia/Hebron"),
        CityConfig("gaza", "غزة", "فلسطين", 31.5017, 34.4668, 2.0, CalculationMethod.JORDAN, "Asia/Gaza"),
        CityConfig("beirut", "بيروت", "لبنان", 33.8938, 35.5016, 2.0, CalculationMethod.JORDAN, "Asia/Beirut"),
        CityConfig("damascus", "دمشق", "سوريا", 33.5138, 36.2765, 3.0, CalculationMethod.JORDAN, "Asia/Damascus"),
        CityConfig("baghdad", "بغداد", "العراق", 33.3152, 44.3661, 3.0, CalculationMethod.IRAQ, "Asia/Baghdad"),
        CityConfig("sanaa", "صنعاء", "اليمن", 15.3694, 44.1910, 3.0, CalculationMethod.IRAQ, "Asia/Aden"),
        CityConfig("aden", "عدن", "اليمن", 12.7855, 45.0187, 3.0, CalculationMethod.IRAQ, "Asia/Aden"),
        CityConfig("khartoum", "الخرطوم", "السودان", 15.5007, 32.5599, 2.0, CalculationMethod.IRAQ, "Africa/Khartoum"),
        CityConfig("tripoli", "طرابلس", "ليبيا", 32.8966, 13.1913, 2.0, CalculationMethod.MAGHREB, "Africa/Tripoli"),
        CityConfig("benghazi", "بنغازي", "ليبيا", 32.1167, 20.0667, 2.0, CalculationMethod.MAGHREB, "Africa/Tripoli"),
        CityConfig("tunis", "تونس", "تونس", 36.8065, 10.1815, 1.0, CalculationMethod.TUNISIA, "Africa/Tunis"),
        CityConfig("algiers", "الجزائر", "الجزائر", 36.7538, 3.0588, 1.0, CalculationMethod.MAGHREB, "Africa/Algiers"),
        CityConfig("rabat", "الرباط", "المغرب", 34.0209, -6.8416, 1.0, CalculationMethod.MOROCCO, "Africa/Casablanca"),
        CityConfig("casablanca", "الدار البيضاء", "المغرب", 33.5731, -7.5898, 1.0, CalculationMethod.MOROCCO, "Africa/Casablanca"),
        CityConfig("nouakchott", "نواكشوط", "موريتانيا", 18.0858, -15.9785, 0.0, CalculationMethod.MAGHREB, "Africa/Nouakchott"),
        CityConfig("mogadishu", "مقديشو", "الصومال", 2.0469, 45.3182, 3.0, CalculationMethod.MWL, "Africa/Mogadishu"),
        CityConfig("djibouti", "جيبوتي", "جيبوتي", 11.5721, 43.1456, 3.0, CalculationMethod.MWL, "Africa/Djibouti"),
        CityConfig("moroni", "موروني", "جزر القمر", -11.7172, 43.2473, 3.0, CalculationMethod.MWL, "Indian/Comoro")
    )

    fun cityById(id: String): CityConfig = cities.firstOrNull { it.id == id } ?: cities.first()

    fun nearestCity(latitude: Double, longitude: Double): CityConfig =
        cities.minByOrNull { city ->
            val dLat = Math.toRadians(city.latitude - latitude)
            val dLon = Math.toRadians(city.longitude - longitude)
            val a = kotlin.math.sin(dLat / 2) * kotlin.math.sin(dLat / 2) +
                kotlin.math.cos(Math.toRadians(latitude)) * kotlin.math.cos(Math.toRadians(city.latitude)) *
                kotlin.math.sin(dLon / 2) * kotlin.math.sin(dLon / 2)
            a
        } ?: cities.first()

    fun effectiveCity(preferences: AppPreferences): CityConfig {
        val base = cityById(preferences.cityId)
        val lat = preferences.autoLatitude
        val lon = preferences.autoLongitude
        return if (lat != null && lon != null) {
            val cityName = preferences.autoCityName ?: base.name
            val nearest = nearestCity(lat, lon)
            val dLat = Math.toRadians(nearest.latitude - lat)
            val dLon = Math.toRadians(nearest.longitude - lon)
            val hav = kotlin.math.sin(dLat / 2) * kotlin.math.sin(dLat / 2) +
                kotlin.math.cos(Math.toRadians(lat)) *
                kotlin.math.cos(Math.toRadians(nearest.latitude)) *
                kotlin.math.sin(dLon / 2) * kotlin.math.sin(dLon / 2)
            val distanceKm = 6371.0 * 2 * kotlin.math.asin(kotlin.math.sqrt(hav))
            val deviceZone = java.util.TimeZone.getDefault()
            base.copy(
                name = preferences.autoDistrict?.let { "حي $it، $cityName" } ?: cityName,
                country = preferences.autoCountry ?: base.country,
                latitude = lat,
                longitude = lon,
                // الموقع التلقائي بتوقيت الجهاز نفسه، لا توقيت أقرب مدينة عربية؛
                // وخارج نطاق المدن المعروفة طريقة رابطة العالم الإسلامي.
                utcOffsetHours = deviceZone.getOffset(System.currentTimeMillis()) / 3600000.0,
                method = if (distanceKm <= 500.0) nearest.method
                    else CalculationMethod.MWL,
                timeZoneId = deviceZone.id
            )
        } else base
    }

    val adhkarCategories: List<DhikrCategory> = listOf(
        DhikrCategory(
            id = "morning",
            title = "الصباح",
            items = listOf(
                DhikrItem(
                    id = "m1",
                    text = "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ.",
                    virtue = "سيد الاستغفار • من قالها موقناً بها فمات من يومه دخل الجنة",
                    targetCount = 1
                ),
                DhikrItem(
                    id = "m2",
                    text = "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ.",
                    virtue = "حفظ من الأذى بإذن الله",
                    targetCount = 3
                ),
                DhikrItem(
                    id = "m3",
                    text = "رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ نَبِيًّا.",
                    virtue = "كان حقاً على الله أن يرضيه يوم القيامة",
                    targetCount = 3
                ),
                DhikrItem(
                    id = "m4",
                    text = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ.",
                    virtue = "حُطّت خطاياه وإن كانت مثل زبد البحر",
                    targetCount = 100
                )
            )
        ),
        DhikrCategory(
            id = "evening",
            title = "المساء",
            items = listOf(
                DhikrItem(
                    id = "e1",
                    text = "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ.",
                    virtue = "ذكر المساء الجامع",
                    targetCount = 1
                ),
                DhikrItem(
                    id = "e2",
                    text = "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ.",
                    virtue = "وقاية من الشرور ليلاً",
                    targetCount = 3
                ),
                DhikrItem(
                    id = "e3",
                    text = "اللَّهُمَّ بِكَ أَمْسَيْنَا، وَبِكَ أَصْبَحْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ الْمَصِيرُ.",
                    virtue = "تجديد التوكل على الله",
                    targetCount = 1
                )
            )
        ),
        DhikrCategory(
            id = "after_prayer",
            title = "بعد الصلاة",
            items = listOf(
                DhikrItem(
                    id = "p1",
                    text = "أَسْتَغْفِرُ اللَّهَ، أَسْتَغْفِرُ اللَّهَ، أَسْتَغْفِرُ اللَّهَ. اللَّهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ، تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ.",
                    virtue = "عقب التسليم من الفريضة",
                    targetCount = 1
                ),
                DhikrItem("p2", "سُبْحَانَ اللَّهِ", "التسبيح دبر الصلاة", 33),
                DhikrItem("p3", "الْحَمْدُ لِلَّهِ", "التحميد دبر الصلاة", 33),
                DhikrItem("p4", "اللَّهُ أَكْبَرُ", "التكبير دبر الصلاة", 34)
            )
        ),
        DhikrCategory(
            id = "sleep",
            title = "النوم",
            items = listOf(
                DhikrItem(
                    id = "s1",
                    text = "بِاسْمِكَ رَبِّي وَضَعْتُ جَنْبِي، وَبِكَ أَرْفَعُهُ، فَإِنْ أَمْسَكْتَ نَفْسِي فَارْحَمْهَا، وَإِنْ أَرْسَلْتَهَا فَاحْفَظْهَا بِمَا تَحْفَظُ بِهِ عِبَادَكَ الصَّالِحِينَ.",
                    virtue = "دعاء عند النوم",
                    targetCount = 1
                ),
                DhikrItem("s2", "اللَّهُمَّ قِنِي عَذَابَكَ يَوْمَ تَبْعَثُ عِبَادَكَ.", "عند وضع اليد تحت الخد الأيمن", 3)
            )
        )
    )


}
