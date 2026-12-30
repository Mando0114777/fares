@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.noor.islamic.audio.GlobalAudio
import kotlinx.coroutines.flow.first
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
import com.noor.islamic.ui.theme.GoldBright
import com.noor.islamic.ui.theme.NoorTheme
import com.noor.islamic.widget.NextPrayerWidgetProvider
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val prefsManager = (application as NoorApplication).preferencesManager
            CoroutineScope(Dispatchers.Main).launch {
                val prefs = prefsManager.preferencesFlow.first()
                com.noor.islamic.prayer.PersistentPrayerNotification.refresh(
                    this@MainActivity, prefs
                )
            }
        } else {
            Toast.makeText(
                this,
                "إذن الإشعارات مغلق — فعّله من الضبط حتى يظهر الإشعار الدائم والأذان",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    /** طلب من زر «الإعدادات» في الإشعار الدائم. */
    var openSettingsRequest by mutableStateOf(0)
        private set

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(
                com.noor.islamic.prayer.PersistentPrayerNotification.EXTRA_OPEN_SETTINGS,
                false
            )
        ) openSettingsRequest++
    }

    override fun onResume() {
        super.onResume()
        hidePhoneButtons()
        // عند العودة للتطبيق يُعاد تثبيت الإشعار الدائم وتحديثه فورًا.
        val prefsManager = (application as NoorApplication).preferencesManager
        CoroutineScope(Dispatchers.Main).launch {
            runCatching {
                val prefs = prefsManager.preferencesFlow.first()
                if (prefs.onboardingDone) {
                    maybeRequestNotificationsOnce()
                    com.noor.islamic.prayer.PersistentPrayerNotification.refresh(
                        this@MainActivity, prefs
                    )
                }
            }
        }
    }

    /**
     * من أكمل البداية في نسخة قديمة ورفض الإذن لن يُطلب منه أبدًا، فيختفي
     * الإشعار الدائم بصمت. يُطلب مرة واحدة في هذه النسخة بعد البداية.
     */
    private fun maybeRequestNotificationsOnce() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (com.noor.islamic.prayer.PersistentPrayerNotification
                .permissionGranted(this)
        ) return
        val prefs = getSharedPreferences("notif_perm", MODE_PRIVATE)
        if (prefs.getBoolean("asked_v335", false)) return
        prefs.edit().putBoolean("asked_v335", true).apply()
        requestNotifications()
    }

    private var pendingAutoLocate = false

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.any { it }) {
            autoLocate()
        } else if (pendingAutoLocate) {
            Toast.makeText(this, "لم يُسمح بالموقع — اختر مدينتك يدويًا من الضبط", Toast.LENGTH_LONG).show()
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

    // زر تعلية/تخفيض الصوت يوقف صوت الأذان أو ذكر الساعة فورًا
    // (والتطبيق مفتوح؛ في الخلفية تتولاها خدمة التشغيل).
    // التلاوة لا تتأثر: الزر يعلي ويوطي عادي.
    override fun onKeyDown(keyCode: Int, event: android.view.KeyEvent?): Boolean {
        if ((keyCode == android.view.KeyEvent.KEYCODE_VOLUME_UP ||
                keyCode == android.view.KeyEvent.KEYCODE_VOLUME_DOWN) &&
            GlobalAudio.stopAlert(this)
        ) {
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    // سبب فشل 3.40: كل لمسة كانت تُظهر الأزرار ولا شيء يعيد إخفاءها،
    // فتبقى ظاهرة طوال الاستعمال. الآن تظهر عند اللمس ثم تختفي وحدها.
    private val hideBarsHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private val hideBarsRunnable = Runnable { hidePhoneButtons() }

    /** أزرار الهاتف مخفية، وتظهر مؤقتًا عند لمس الشاشة أو السحب من الحافة ثم تختفي وحدها. */
    private fun hidePhoneButtons() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
        // سامسونج قد يعيد إظهار الأشرطة بعد الحوارات وتغير التركيز؛
        // إعادة الإخفاء بعد لحظة قصيرة تثبّتها مخفية.
        window.decorView.postDelayed({
            WindowInsetsControllerCompat(window, window.decorView)
                .hide(WindowInsetsCompat.Type.systemBars())
        }, 350L)
    }

    private fun showPhoneButtonsBriefly() {
        WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            show(WindowInsetsCompat.Type.systemBars())
        }
        hideBarsHandler.removeCallbacks(hideBarsRunnable)
        hideBarsHandler.postDelayed(hideBarsRunnable, 2_000L)
    }

    private var lastTapDownTime = 0L

    override fun dispatchTouchEvent(event: android.view.MotionEvent): Boolean {
        // الأزرار تظهر بلمس الشاشة مرتين في كل الصفحات، ثم تختفي
        // وحدها بعد ثانيتين. اللمسة الواحدة لا تظهرها.
        if (event.actionMasked == android.view.MotionEvent.ACTION_DOWN) {
            val now = event.eventTime
            if (now - lastTapDownTime in 1..350L) {
                showPhoneButtonsBriefly()
                lastTapDownTime = 0L
            } else {
                lastTapDownTime = now
            }
        }
        return super.dispatchTouchEvent(event)
    }

    override fun onPause() {
        hideBarsHandler.removeCallbacks(hideBarsRunnable)
        super.onPause()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hidePhoneButtons()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        hidePhoneButtons()
        // أي إظهار للأزرار من النظام (حوار، إذن، سحب من الحافة) في أي
        // صفحة أو قسم يعقبه إخفاء تلقائي، فلا تبقى ظاهرة في أي مكان.
        ViewCompat.setOnApplyWindowInsetsListener(window.decorView) { _, insets ->
            if (insets.isVisible(WindowInsetsCompat.Type.systemBars())) {
                hideBarsHandler.removeCallbacks(hideBarsRunnable)
                hideBarsHandler.postDelayed(hideBarsRunnable, 2_000L)
            }
            insets
        }

        val prefsManager = (application as NoorApplication).preferencesManager
        // ترحيل مفضلة الأحاديث القديمة للمعرفات الحالية دون فقدانها.
        CoroutineScope(Dispatchers.IO).launch {
            runCatching { prefsManager.migrateFavoriteHadithIds() }
            // لو فات موعد استعادة صوت الصلاة نعيده فور فتح التطبيق.
            runCatching {
                com.noor.islamic.prayer.RingerRestore.restoreIfOverdue(this@MainActivity)
            }
        }
        // إذن الإشعارات يُطلب في خطوة البداية لا قبلها؛ والموقع التلقائي
        // عند كل فتح لوضع السفر فقط حتى لا يتجاوز اختيار المدينة اليدوي.
        val travelMode = getSharedPreferences("travel", MODE_PRIVATE)
            .getBoolean("enabled", false)
        if (travelMode && LocationHelper.hasPermission(this)) autoLocate()

        setContent {
            val preferencesState by prefsManager.preferencesFlow.collectAsState(initial = null)
            val preferences = preferencesState
            if (preferences == null) {
                NoorTheme(darkTheme = false) { Surface(modifier = Modifier.fillMaxSize()) {} }
            } else NoorTheme(darkTheme = preferences.isDarkMode) {
                androidx.compose.runtime.CompositionLocalProvider(
                    // الواجهة عربية فقط واتجاهها RTL ثابت دائمًا.
                    androidx.compose.ui.platform.LocalLayoutDirection provides
                        androidx.compose.ui.unit.LayoutDirection.Rtl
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
                    onSetBookmarkPage = { page, surahId, ayah ->
                        prefsManager.setBookmarkPage(page, surahId, ayah)
                    },
                    onToggleFavoriteHadith = { id ->
                        prefsManager.toggleFavoriteHadith(id)
                    },
                    onSelectCustomAdhan = { uri ->
                        prefsManager.setCustomAdhan(uri)
                    },
                    onAutoLocate = { requestAutoLocate() },
                    onSelectGender = { gender -> prefsManager.setGender(gender) },
                    onOnboardingDone = { prefsManager.setOnboardingDone(true) },
                    onRequestNotifications = { requestNotifications() },
                    openSettingsRequest = openSettingsRequest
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
    onSetBookmarkPage: suspend (Int?, Int, Int) -> Unit,
    onToggleFavoriteHadith: suspend (String) -> Unit,
    onSelectCustomAdhan: suspend (String) -> Unit,
    onAutoLocate: () -> Unit,
    onSelectGender: suspend (String) -> Unit = {},
    onOnboardingDone: suspend () -> Unit = {},
    onRequestNotifications: () -> Unit = {},
    openSettingsRequest: Int = 0
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var currentTab by remember { mutableStateOf(NoorTab.HOME) }
    var selectedSurahId by remember { mutableStateOf<Int?>(null) }
    var selectedQuranPage by remember { mutableStateOf<Int?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var settingsFocusNotifications by remember { mutableStateOf(false) }
    LaunchedEffect(openSettingsRequest) {
        if (openSettingsRequest > 0) showSettings = true
    }
    var openSection by remember { mutableStateOf<String?>(null) }
    fun tabLabel(tab: NoorTab): String = tab.label
    fun tabTitle(tab: NoorTab): String = tab.title
    val sectionTitles = mapOf(
        "hijri" to "التقويم الهجري والمناسبات",
        "fasting" to "تقويم الصيام والإمساكية",
        "ramadan" to "رمضان المبارك",
        "zakat" to "حاسبة الزكاة",
        "tasbih" to "المسبحة الإلكترونية",
        "asma" to "أسماء الله الحسنى",
        "duas" to "الأدعية المأثورة",
        "ruqyah" to "الرقية والتحصين",
        "kids" to "قسم الأطفال"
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
            // نوم حتى بعد منتصف الليل بدل فحص كل 30 ثانية طوال اليوم
            val tz = java.util.TimeZone.getTimeZone(city.timeZoneId)
            val cal = java.util.Calendar.getInstance(tz)
            val nextMidnight = (cal.clone() as java.util.Calendar).apply {
                add(java.util.Calendar.DAY_OF_YEAR, 1)
                set(java.util.Calendar.HOUR_OF_DAY, 0)
                set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 5)
                set(java.util.Calendar.MILLISECOND, 0)
            }
            kotlinx.coroutines.delay(
                (nextMidnight.timeInMillis - cal.timeInMillis).coerceAtLeast(60_000L)
            )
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
            onSelectGender = { gender -> scope.launch { onSelectGender(gender) } },
            onAutoLocate = onAutoLocate,
            onRequestNotifications = onRequestNotifications,
            onFinish = { scope.launch { onOnboardingDone() } }
        )
        return
    }

    // صفحة استقبال قصيرة أول ما يفتح التطبيق ثم تختفي لوحدها إلى الرئيسية؛
    // لا تظهر قبل شاشات البداية في أول تشغيل، والضغط أو زر الرجوع يتجاوزها فورًا.
    var showWelcome by remember { mutableStateOf(true) }
    LaunchedEffect(showWelcome) {
        if (showWelcome) {
            kotlinx.coroutines.delay(1_600L)
            showWelcome = false
        }
    }
    BackHandler(enabled = showWelcome) { showWelcome = false }
    if (showWelcome) {
        WelcomeScreen(
            gender = preferences.gender,
            onDismiss = { showWelcome = false }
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
            val ownHeader = !showSettings && (
                openSection == "kids" || openSection == "hijri" || openSection == "tasbih" ||
                (openSection == null && currentTab in listOf(NoorTab.HOME, NoorTab.QURAN, NoorTab.PRAYER, NoorTab.QIBLA))
            )
            if (!ownHeader) TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    actionIconContentColor = MaterialTheme.colorScheme.onSurface
                ),
                title = {
                    Column {
                        Text(if (showSettings && settingsFocusNotifications) "التنبيهات" else if (showSettings) "إعدادات الضبط" else sectionTitles[openSection] ?: tabTitle(currentTab), style = MaterialTheme.typography.titleMedium)
                    }
                },
                actions = {
                    if (openSection != null) {
                        IconButton(
                            onClick = { openSection = null },
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowForward,
                                contentDescription = "رجوع للرئيسية",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    IconButton(
                        onClick = { showSettings = !showSettings },
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "إعدادات الضبط",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    IconButton(
                        onClick = { scope.launch { onToggleDarkMode(!preferences.isDarkMode) } },
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Icon(
                            imageVector = if (preferences.isDarkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = "تبديل الوضع الليلي والنهاري",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            )
        },
        bottomBar = {
            Column {
                GlobalAudioBar()
                // صفحة قراءة المصحف غامرة بلا شريط سفلي؛ يرجع في الفهرس وباقي الصفحات.
                val isReadingQuran = openSection == null &&
                    currentTab == NoorTab.QURAN && selectedSurahId != null
                val showMainBar = !showSettings && !isReadingQuran && (
                    openSection == "kids" || openSection == "hijri" ||
                    (openSection == null && currentTab in listOf(NoorTab.HOME, NoorTab.QURAN, NoorTab.PRAYER))
                )
                if (showMainBar) {
                    // شريط سفلي داكن بخمسة عناصر وزر وسط دائري أخضر بهلال ونجمة
                    Box(
                        modifier = Modifier.fillMaxWidth()
                            .background(Color(0xFF0A1E33))
                            .border(1.dp, Color(0xFFD4AF37).copy(alpha = 0.35f))
                            // الشريط كامل فوق أزرار الهاتف وأسماؤه ظاهرة
                            .windowInsetsPadding(WindowInsets.navigationBarsIgnoringVisibility)
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            @Composable
                            fun BarItem(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector,
                                        selected: Boolean, onClick: () -> Unit) {
                                Column(
                                    modifier = Modifier.weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(onClick = onClick)
                                        .padding(vertical = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(icon, contentDescription = label,
                                        tint = if (selected) Color(0xFFF6D98B) else Color(0xFFB9CCDF),
                                        modifier = Modifier.size(26.dp))
                                    Text(label, fontSize = 11.sp, lineHeight = 14.sp,
                                        maxLines = 1, textAlign = TextAlign.Center,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selected) Color(0xFFF6D98B) else Color(0xFFB9CCDF))
                                }
                            }
                            BarItem("الرئيسية", Icons.Rounded.Home,
                                openSection == null && currentTab == NoorTab.HOME) {
                                showSettings = false; openSection = null; currentTab = NoorTab.HOME
                            }
                            BarItem("المصحف", Icons.Rounded.MenuBook,
                                openSection == null && currentTab == NoorTab.QURAN) {
                                showSettings = false; openSection = null
                                selectedSurahId = null; selectedQuranPage = null
                                currentTab = NoorTab.QURAN
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Box(
                                    modifier = Modifier.size(58.dp).clip(CircleShape)
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color(0xFF0E7A5F), Color(0xFF064E3B))
                                            )
                                        )
                                        .border(2.dp, Color(0xFFD4AF37), CircleShape)
                                        .clickable {
                                            showSettings = false; openSection = null
                                            currentTab = NoorTab.PRAYER
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.NightsStay, contentDescription = "الصلاة",
                                        tint = Color(0xFFF6D98B), modifier = Modifier.size(32.dp))
                                }
                                Text("الصلاة", fontSize = 11.sp, lineHeight = 14.sp, maxLines = 1,
                                    textAlign = TextAlign.Center, fontWeight = FontWeight.Bold,
                                    color = Color(0xFFF6D98B))
                            }
                            BarItem("التقويم", Icons.Rounded.CalendarMonth,
                                openSection == "hijri") {
                                showSettings = false; openSection = "hijri"
                            }
                            BarItem("الأطفال", Icons.Rounded.ChildCare,
                                openSection == "kids") {
                                showSettings = false; openSection = "kids"
                            }
                        }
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
          // حفظ موضع التمرير وحالة كل صفحة وقسم: الرجوع خطوة يعود لنفس الموضع
          val saveableHolder = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
          val destinationKey = when {
              showSettings -> "settings"
              openSection != null -> "section-" + openSection
              else -> "tab-" + currentTab.name
          }
          saveableHolder.SaveableStateProvider(destinationKey) {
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
                            onSettingsChanged = { settingsVersion++ },
                    focusNotifications = settingsFocusNotifications
                )
            } else if (openSection != null) {
                when (openSection) {
                    "hijri" -> com.noor.islamic.ui.screens.DualCalendarScreen()
                    "fasting" -> FastingScreen(schedule = schedule)
                    "ramadan" -> com.noor.islamic.ui.screens.RamadanScreenV38(preferences = preferences, city = city)
                    "zakat" -> com.noor.islamic.ui.screens.ZakatScreenV38()
                    else -> AdhkarScreen(section = openSection, onBack = { openSection = null })
                }
            } else when (currentTab) {
                NoorTab.HOME -> HomeScreen(
                    preferences = preferences,
                    schedule = schedule,
                    onNavigateTab = { openSection = null; if (it == NoorTab.QURAN) { selectedSurahId = null; selectedQuranPage = null }; currentTab = it },
                    onOpenSection = { openSection = it },
                    onOpenSurah = { surahId, openAtBookmark ->
                        selectedSurahId = surahId
                        selectedQuranPage = if (openAtBookmark) {
                            com.noor.islamic.data.DataRepository
                                .effectiveBookmarkPage(context, preferences)
                                ?: com.noor.islamic.data.DataRepository
                                    .surahStartPages.getOrNull(surahId - 1)
                        } else {
                            com.noor.islamic.data.DataRepository
                                .surahStartPages.getOrNull(surahId - 1)
                        }
                        currentTab = NoorTab.QURAN
                    },
                    onOpenSettings = { settingsFocusNotifications = false; showSettings = true },
                    onOpenNotifications = { settingsFocusNotifications = true; showSettings = true },
                    onToggleDarkMode = {
                        scope.launch { onToggleDarkMode(!preferences.isDarkMode) }
                    },
                )

                NoorTab.QURAN -> QuranScreen(
                    preferences = preferences,
                    selectedSurahId = selectedSurahId,
                    initialPage = selectedQuranPage,
                    onSelectSurahAt = { surahId, page ->
                        selectedSurahId = surahId
                        selectedQuranPage = page
                    },
                    onSetBookmarkPage = { page, sId, aNum ->
                        scope.launch { onSetBookmarkPage(page, sId, aNum) }
                    }
                )


                NoorTab.TAFSIR -> TafsirScreen(onBookmarkPage = { page, sId, aNum ->
                    scope.launch { onSetBookmarkPage(page, sId, aNum) }
                })

                NoorTab.QIBLA -> QiblaScreen(city = city, onBack = { currentTab = NoorTab.HOME })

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
                )

                NoorTab.ADHKAR -> AdhkarScreen()

            }
          }
        }
    }
}


/** بداية التطبيق: جنس، موقع، تنبيهات — بتخطي في كل خطوة وبلا حساب. الواجهة عربية فقط. */
@Composable
private fun OnboardingScreen(
    onSelectGender: (String) -> Unit,
    onAutoLocate: () -> Unit,
    onRequestNotifications: () -> Unit,
    onFinish: () -> Unit
) {
    var step by remember { mutableStateOf(0) }
    var chosenGender by remember { mutableStateOf("male") }
    BackHandler(enabled = step > 0) { step-- }
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "محراب",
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
                    Text("حدد الجنس", style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(bottom = 20.dp))
                    listOf("male" to "مسلم", "female" to "مسلمة").forEach { (code, name) ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                                .clip(RoundedCornerShape(16.dp)),
                            color = if (chosenGender == code)
                                MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant,
                            onClick = { chosenGender = code; onSelectGender(code); step = 1 }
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
                1 -> {
                    Text("تحديد الموقع", style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(bottom = 12.dp))
                    Text(
                        "نحدد موقعك لحساب مواقيت الصلاة والقبلة بدقة في مدينتك.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 20.dp)
                    )
                    androidx.compose.material3.Button(
                        onClick = { onAutoLocate(); step = 2 },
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
                        0 -> { onSelectGender(chosenGender); step = 1 }
                        1 -> step = 2
                        else -> onFinish()
                    }
                },
                modifier = Modifier.fillMaxWidth().size(56.dp),
                shape = RoundedCornerShape(14.dp)
            ) { Text(if (step == 2) "ابدأ ▶" else "التالي ▶", style = MaterialTheme.typography.titleMedium) }
            androidx.compose.material3.TextButton(
                onClick = {
                    when (step) {
                        0 -> step = 1
                        1 -> step = 2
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
        Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 6.dp)) {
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
                IconButton(onClick = { GlobalAudio.close(context) }) {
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


@Composable
private fun WelcomeScreen(gender: String?, onDismiss: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(Color(0xFF022C22), Color(0xFF064E3B), Color(0xFF047857))
                )
            )
            .clickable(onClick = onDismiss)
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, Color(0xFFD4AF37).copy(alpha = 0.7f), RoundedCornerShape(26.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Mosque,
                    contentDescription = "محراب",
                    tint = Color(0xFFF6D98B),
                    modifier = Modifier.size(56.dp)
                )
            }
            Text(
                "مِحراب",
                color = Color.White,
                fontSize = 42.sp,
                lineHeight = 52.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                if (gender == "female") "أهلًا بكِ أختي المسلمة"
                else "أهلًا بك أخي المسلم",
                color = Color(0xFFF6D98B),
                fontSize = 20.sp,
                lineHeight = 30.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }
    }
}
