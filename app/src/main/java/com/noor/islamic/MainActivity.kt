package com.noor.islamic

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.noor.islamic.audio.GlobalAudio
import com.noor.islamic.data.AdhanAlertMode
import com.noor.islamic.data.AppPreferences
import com.noor.islamic.data.IslamicSampleData
import com.noor.islamic.data.PrayerTimeCalculator
import android.widget.Toast
import com.noor.islamic.prayer.AdhanScheduler
import com.noor.islamic.prayer.LocationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import com.noor.islamic.ui.navigation.NoorTab
import com.noor.islamic.ui.screens.AdhkarScreen
import com.noor.islamic.ui.screens.HadithScreen
import com.noor.islamic.ui.screens.HomeScreen
import com.noor.islamic.ui.screens.PrayerScreen
import com.noor.islamic.ui.screens.QiblaScreen
import com.noor.islamic.ui.screens.QuranScreen
import com.noor.islamic.ui.screens.SettingsScreen
import com.noor.islamic.ui.screens.TafsirScreen
import com.noor.islamic.ui.screens.FastingScreen
import com.noor.islamic.ui.screens.RamadanScreen
import com.noor.islamic.ui.screens.ZakatScreen
import com.noor.islamic.ui.screens.HijriCalendarScreen
import androidx.compose.material.icons.rounded.ArrowForward
import com.noor.islamic.ui.theme.EmeraldDeep
import com.noor.islamic.ui.theme.GoldBright
import com.noor.islamic.ui.I18n
import com.noor.islamic.ui.theme.NoorTheme
import com.noor.islamic.widget.NextPrayerWidgetProvider
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Permissions handled gracefully */ }

    private var pendingAutoLocate = false

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.any { it }) {
            autoLocate()
        } else if (pendingAutoLocate) {
            Toast.makeText(this, "لم يُسمح بالموقع — اختر مدينتك يدويًا من تبويب المؤذن", Toast.LENGTH_LONG).show()
        }
        pendingAutoLocate = false
    }

    fun requestNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    fun requestAutoLocate() {
        if (LocationHelper.hasPermission(this)) {
            autoLocate()
        } else {
            pendingAutoLocate = true
            locationPermissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    private fun autoLocate() {
        val prefsManager = (application as NoorApplication).preferencesManager
        Toast.makeText(this, "جارٍ تحديد موقعك...", Toast.LENGTH_SHORT).show()
        CoroutineScope(Dispatchers.Main).launch {
            val location = LocationHelper.fetchLocation(this@MainActivity)
            if (location == null) {
                Toast.makeText(this@MainActivity, "تعذّر تحديد الموقع — فعّل GPS أو اختر المدينة يدويًا", Toast.LENGTH_LONG).show()
                return@launch
            }
            val nearest = IslamicSampleData.nearestCity(location.latitude, location.longitude)
            val place = LocationHelper.reverseGeocode(
                this@MainActivity, location.latitude, location.longitude)
            prefsManager.setAutoLocation(
                location.latitude, location.longitude, nearest, place)
            NextPrayerWidgetProvider.refreshAll(this@MainActivity, nearest.id)
            Toast.makeText(
                this@MainActivity,
                "تم تحديد موقعك: " + (place?.display ?: nearest.name) +
                    " — المواقيت والقبلة على إحداثياتك",
                Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        val prefsManager = (application as NoorApplication).preferencesManager
        if (LocationHelper.hasPermission(this)) autoLocate()

        setContent {
            val preferencesState by prefsManager.preferencesFlow.collectAsState(initial = null)
            val preferences = preferencesState
            if (preferences == null) {
                NoorTheme(darkTheme = false) { Surface(modifier = Modifier.fillMaxSize()) {} }
            } else NoorTheme(darkTheme = preferences.isDarkMode) {
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.ui.platform.LocalLayoutDirection provides
                        if (I18n.isRtl(preferences.language ?: "ar"))
                            androidx.compose.ui.unit.LayoutDirection.Rtl
                        else androidx.compose.ui.unit.LayoutDirection.Ltr
                ) {
                NoorAppRoot(
                    preferences = preferences,
                    onToggleDarkMode = { next ->
                        prefsManager.setDarkMode(next)
                    },
                    onSelectCity = { cityId ->
                        prefsManager.setCityId(cityId)
                        NextPrayerWidgetProvider.refreshAll(this@MainActivity, cityId)
                    },
                    onSelectMuadhin = { voice ->
                        prefsManager.setMuadhinVoice(voice)
                    },
                    onCycleAdhanMode = { key ->
                        val nextMode = (preferences.adhanModes[key] ?: AdhanAlertMode.ADHAN).next()
                        prefsManager.setAdhanMode(key, nextMode)
                    },
                    onBookmarkAyah = { surahId, ayah ->
                        prefsManager.setLastRead(surahId, ayah)
                    },
                    onToggleFavoriteHadith = { id ->
                        prefsManager.toggleFavoriteHadith(id)
                    },
                    onSelectCustomAdhan = { uri ->
                        prefsManager.setCustomAdhan(uri)
                    },
                    onAutoLocate = { requestAutoLocate() },
                    onSelectLanguage = { lang -> prefsManager.setLanguage(lang) },
                    onSelectGender = { gender -> prefsManager.setGender(gender) },
                    onOnboardingDone = { prefsManager.setOnboardingDone(true) },
                    onRequestNotifications = { requestNotifications() }
                )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NoorAppRoot(
    preferences: AppPreferences,
    onToggleDarkMode: suspend (Boolean) -> Unit,
    onSelectCity: suspend (String) -> Unit,
    onSelectMuadhin: suspend (com.noor.islamic.data.MuadhinVoice) -> Unit,
    onCycleAdhanMode: suspend (com.noor.islamic.data.PrayerKey) -> Unit,
    onBookmarkAyah: suspend (Int, Int) -> Unit,
    onToggleFavoriteHadith: suspend (String) -> Unit,
    onSelectCustomAdhan: suspend (String) -> Unit,
    onAutoLocate: () -> Unit,
    onSelectLanguage: suspend (String) -> Unit = {},
    onSelectGender: suspend (String) -> Unit = {},
    onOnboardingDone: suspend () -> Unit = {},
    onRequestNotifications: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var currentTab by remember { mutableStateOf(NoorTab.HOME) }
    var selectedSurahId by remember { mutableStateOf<Int?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var openSection by remember { mutableStateOf<String?>(null) }
    val lang = preferences.language ?: "ar"
    fun tabLabel(tab: NoorTab): String {
        val en = when (tab) {
            NoorTab.HOME -> "Home"; NoorTab.QURAN -> "Quran"; NoorTab.TAFSIR -> "Tafsir"
            NoorTab.PRAYER -> "Prayer"; NoorTab.QIBLA -> "Qibla"; NoorTab.HADITH -> "Hadith"
            NoorTab.ADHKAR -> "Adhkar"
        }
        return I18n.tr(lang, en, tab.label)
    }
    fun tabTitle(tab: NoorTab): String {
        val en = when (tab) {
            NoorTab.HOME -> "Fares"; NoorTab.QURAN -> "The Holy Quran"
            NoorTab.TAFSIR -> "Tafsir Al-Muyassar"; NoorTab.PRAYER -> "Prayer Times & Adhan"
            NoorTab.QIBLA -> "Qibla Direction"; NoorTab.HADITH -> "Authentic Hadith"
            NoorTab.ADHKAR -> "Adhkar & Duas"
        }
        return I18n.tr(lang, en, tab.title)
    }
    val sectionTitles = mapOf(
        "hijri" to I18n.tr(lang, "Hijri Calendar & Events", "التقويم الهجري والمناسبات"),
        "fasting" to I18n.tr(lang, "Fasting Calendar", "تقويم الصيام والإمساكية"),
        "ramadan" to I18n.tr(lang, "Ramadan", "رمضان المبارك"),
        "zakat" to I18n.tr(lang, "Zakat Calculator", "حاسبة الزكاة"),
        "tasbih" to I18n.tr(lang, "Tasbih", "المسبحة الإلكترونية"),
        "asma" to I18n.tr(lang, "Names of Allah", "أسماء الله الحسنى"),
        "duas" to I18n.tr(lang, "Duas", "الأدعية المأثورة"),
        "ruqyah" to I18n.tr(lang, "Ruqyah", "الرقية والتحصين"),
        "kids" to I18n.tr(lang, "Kids", "قسم الأطفال")
    )

    val city = remember(preferences.cityId, preferences.autoLatitude, preferences.autoLongitude) { IslamicSampleData.effectiveCity(preferences) }
    var settingsVersion by remember { mutableStateOf(0) }
    // تجدد المواقيت والمنبهات عند تغير اليوم ولو ظل التطبيق مفتوحًا بعد منتصف الليل
    var dayKey by remember {
        mutableStateOf(
            java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                .apply {
                    timeZone = java.util.TimeZone.getTimeZone(city.timeZoneId)
                }.format(java.util.Date())
        )
    }
    LaunchedEffect(city.timeZoneId) {
        while (true) {
            kotlinx.coroutines.delay(30_000L)
            val nowDay = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                .apply {
                    timeZone = java.util.TimeZone.getTimeZone(city.timeZoneId)
                }.format(java.util.Date())
            if (nowDay != dayKey) dayKey = nowDay
        }
    }
    PrayerTimeCalculator.use24HourFormat =
        com.noor.islamic.data.AppSettings.use24Hour(context)
    val schedule = remember(city, settingsVersion, dayKey) {
        com.noor.islamic.data.AppSettings.schedule(context, city)
    }

    // Keep alarms and home screen widget synced with current preferences
    LaunchedEffect(preferences.cityId, preferences.autoLatitude, preferences.autoLongitude, preferences.muadhinVoiceId, preferences.adhanModes, settingsVersion, dayKey) {
        AdhanScheduler.scheduleDailyPrayers(context, preferences)
        NextPrayerWidgetProvider.refreshAll(context, preferences.cityId)
        com.noor.islamic.prayer.PersistentPrayerNotification.refresh(context, preferences)
    }

    if (!preferences.onboardingDone) {
        OnboardingScreen(
            onSelectLanguage = { language -> scope.launch { onSelectLanguage(language) } },
            onSelectGender = { gender -> scope.launch { onSelectGender(gender) } },
            onAutoLocate = onAutoLocate,
            onRequestNotifications = onRequestNotifications,
            onFinish = { scope.launch { onOnboardingDone() } }
        )
        return
    }

    // زر رجوع التلفون: يرجع خطوة داخل التطبيق، والخروج من الرئيسية فقط
    BackHandler(enabled = showSettings || openSection != null || currentTab != NoorTab.HOME) {
        when {
            showSettings -> showSettings = false
            openSection != null -> openSection = null
            else -> currentTab = NoorTab.HOME
        }
    }

    Scaffold(
        topBar = {
            if (currentTab != NoorTab.HOME || showSettings || openSection != null) TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = EmeraldDeep,
                    titleContentColor = Color.White,
                    actionIconContentColor = GoldBright
                ),
                title = {
                    Column {
                        Text(if (showSettings) I18n.tr(lang, "Settings", "إعدادات الضبط") else sectionTitles[openSection] ?: tabTitle(currentTab), style = MaterialTheme.typography.titleMedium)
                    }
                },
                actions = {
                    if (openSection != null) {
                        IconButton(
                            onClick = { openSection = null },
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.12f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowForward,
                                contentDescription = "رجوع للرئيسية",
                                tint = GoldBright
                            )
                        }
                    }
                    IconButton(
                        onClick = { showSettings = !showSettings; if (showSettings) openSection = null },
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.12f))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "إعدادات الضبط",
                            tint = GoldBright
                        )
                    }
                    IconButton(
                        onClick = { scope.launch { onToggleDarkMode(!preferences.isDarkMode) } },
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.12f))
                    ) {
                        Icon(
                            imageVector = if (preferences.isDarkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = "تبديل الوضع الليلي والنهاري",
                            tint = GoldBright
                        )
                    }
                }
            )
        },
        bottomBar = {
            Column {
                GlobalAudioBar()
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                NoorTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = currentTab == tab,
                        onClick = { if (tab == NoorTab.QURAN) selectedSurahId = null; currentTab = tab; showSettings = false; openSection = null },
                        icon = { Icon(tab.icon, contentDescription = tabLabel(tab)) },
                        label = { Text(tabLabel(tab), maxLines = 1, fontSize = 9.sp) }
                    )
                }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (showSettings) {
                SettingsScreen(
                    preferences = preferences,
                    city = city,
                    onToggleDarkMode = { next -> scope.launch { onToggleDarkMode(next) } },
                    onAutoLocate = onAutoLocate,
                    onSelectCity = { id -> scope.launch { onSelectCity(id) } },
                    onOpenPrayerSettings = {
                        showSettings = false
                        currentTab = NoorTab.PRAYER
                    },
                    onSelectLanguage = { language -> scope.launch { onSelectLanguage(language) } },
                    onSettingsChanged = { settingsVersion++ }
                )
            } else if (openSection != null) {
                when (openSection) {
                    "hijri" -> com.noor.islamic.ui.screens.DualCalendarScreen()
                    "fasting" -> FastingScreen(schedule = schedule)
                    "ramadan" -> com.noor.islamic.ui.screens.RamadanScreenV38(preferences = preferences, city = city)
                    "zakat" -> com.noor.islamic.ui.screens.ZakatScreenV38()
                    else -> AdhkarScreen(section = openSection)
                }
            } else when (currentTab) {
                NoorTab.HOME -> HomeScreen(
                    preferences = preferences,
                    schedule = schedule,
                    onNavigateTab = { openSection = null; if (it == NoorTab.QURAN) selectedSurahId = null; currentTab = it },
                    onOpenSection = { openSection = it },
                    onOpenSurah = { surahId ->
                        selectedSurahId = surahId
                        currentTab = NoorTab.QURAN
                    },
                    onOpenSettings = { showSettings = true; openSection = null },
                    onToggleDarkMode = {
                        scope.launch { onToggleDarkMode(!preferences.isDarkMode) }
                    },
                    language = lang
                )

                NoorTab.QURAN -> QuranScreen(
                    preferences = preferences,
                    selectedSurahId = selectedSurahId,
                    onSelectSurah = { selectedSurahId = it },
                    onBookmarkAyah = { sId, aNum -> scope.launch { onBookmarkAyah(sId, aNum) } }
                )


                NoorTab.TAFSIR -> TafsirScreen(onBookmarkAyah = { sId, aNum -> scope.launch { onBookmarkAyah(sId, aNum) } })

                NoorTab.QIBLA -> QiblaScreen(city = city)

                NoorTab.PRAYER -> PrayerScreen(
                    preferences = preferences,
                    schedule = schedule,
                    onCycleAdhanMode = { key -> scope.launch { onCycleAdhanMode(key) } },
                    onSelectMuadhin = { voice -> scope.launch { onSelectMuadhin(voice) } },
                    onSelectCustomAdhan = { uri -> scope.launch { onSelectCustomAdhan(uri) } }
                )

                NoorTab.HADITH -> HadithScreen(
                    favoriteIds = preferences.favoriteHadithIds,
                    onToggleFavorite = { id -> scope.launch { onToggleFavoriteHadith(id) } },
                    language = lang
                )

                NoorTab.ADHKAR -> AdhkarScreen()

            }
        }
    }
}


/** بداية التطبيق مثل مصلي بلون مختلف: لغة، جنس، موقع، تنبيهات — بتخطي في كل خطوة وبلا حساب. */
@Composable
private fun OnboardingScreen(
    onSelectLanguage: (String) -> Unit,
    onSelectGender: (String) -> Unit,
    onAutoLocate: () -> Unit,
    onRequestNotifications: () -> Unit,
    onFinish: () -> Unit
) {
    var step by remember { mutableStateOf(0) }
    var chosenLang by remember { mutableStateOf("ar") }
    var chosenGender by remember { mutableStateOf("male") }
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "فارس",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                "صدقة جارية • يعمل كاملًا بلا تسجيل",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp, bottom = 28.dp)
            )
            Column(
                modifier = Modifier.fillMaxWidth().weight(1f)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
            when (step) {
                0 -> {
                    Text("اختر اللغة • Choose language",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(bottom = 20.dp))
                    I18n.languages.forEach { (code, name) ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                                .clip(RoundedCornerShape(16.dp)),
                            color = if (chosenLang == code)
                                MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant,
                            onClick = { chosenLang = code; onSelectLanguage(code); step = 1 }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(18.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(name, style = MaterialTheme.typography.titleMedium)
                                if (chosenLang == code)
                                    Text("✓", color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    Text(
                        "نصوص القرآن والأحاديث والأذكار تبقى بالعربية كما هي.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 14.dp)
                    )
                }
                1 -> {
                    Text("حدد الجنس", style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(bottom = 20.dp))
                    listOf("male" to "مسلم", "female" to "مسلمة").forEach { (code, name) ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                                .clip(RoundedCornerShape(16.dp)),
                            color = if (chosenGender == code)
                                MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant,
                            onClick = { chosenGender = code; onSelectGender(code); step = 2 }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(18.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(name, style = MaterialTheme.typography.titleMedium)
                                if (chosenGender == code)
                                    Text("✓", color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
                2 -> {
                    Text("تحديد الموقع", style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(bottom = 12.dp))
                    Text(
                        "نحدد موقعك لحساب مواقيت الصلاة والقبلة بدقة في مدينتك.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 20.dp)
                    )
                    androidx.compose.material3.Button(
                        onClick = { onAutoLocate(); step = 3 },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) { Text("تحديد موقعي تلقائيًا") }
                }
                else -> {
                    Text("السماح بالتنبيهات", style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(bottom = 12.dp))
                    Text(
                        "اسمح بالتنبيهات ليصلك الأذان وتنبيه قبل كل صلاة بربع ساعة.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 20.dp)
                    )
                    androidx.compose.material3.Button(
                        onClick = { onRequestNotifications(); onFinish() },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) { Text("السماح بالتنبيهات") }
                }
            }
            }
            Spacer(Modifier.size(16.dp))
            androidx.compose.material3.Button(
                onClick = {
                    when (step) {
                        0 -> { onSelectLanguage(chosenLang); step = 1 }
                        1 -> { onSelectGender(chosenGender); step = 2 }
                        2 -> step = 3
                        else -> onFinish()
                    }
                },
                modifier = Modifier.fillMaxWidth().size(56.dp),
                shape = RoundedCornerShape(14.dp)
            ) { Text(if (step == 3) "ابدأ ▶" else "التالي ▶", style = MaterialTheme.typography.titleMedium) }
            androidx.compose.material3.TextButton(
                onClick = {
                    when (step) {
                        0 -> { onSelectLanguage("ar"); step = 1 }
                        1 -> step = 2
                        2 -> step = 3
                        else -> onFinish()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("تخطي") }
        }
    }
}

/** شريط المشغل العام السفلي: ظاهر في كل الشاشات فوق المحتوى. */
@Composable
private fun GlobalAudioBar() {
    if (!GlobalAudio.visible) return
    val context = LocalContext.current
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        GlobalAudio.title + " • " + GlobalAudio.reciter,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1
                    )
                    Text(
                        GlobalAudio.currentLabel(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                IconButton(onClick = { GlobalAudio.previous(context) }) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "السابق")
                }
                IconButton(onClick = { GlobalAudio.toggle() }) {
                    Icon(
                        if (GlobalAudio.playing) Icons.Rounded.Pause
                        else Icons.Rounded.PlayArrow,
                        contentDescription = if (GlobalAudio.playing) "إيقاف مؤقت" else "تشغيل"
                    )
                }
                IconButton(onClick = { GlobalAudio.next(context) }) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "التالي")
                }
                IconButton(onClick = { GlobalAudio.close() }) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق المشغل")
                }
            }
            if (GlobalAudio.total > 0) {
                LinearProgressIndicator(
                    progress = { (GlobalAudio.index + 1f) / GlobalAudio.total },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
