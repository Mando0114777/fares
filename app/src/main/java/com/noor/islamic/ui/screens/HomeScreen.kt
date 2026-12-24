package com.noor.islamic.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noor.islamic.data.AppPreferences
import androidx.compose.ui.platform.LocalContext
import com.noor.islamic.data.DataRepository
import com.noor.islamic.data.PrayerSchedule
import com.noor.islamic.data.PrayerTimeCalculator
import com.noor.islamic.ui.components.IslamicHeroCard
import com.noor.islamic.ui.components.NoorSurfaceCard
import com.noor.islamic.ui.components.toArabicDigits
import com.noor.islamic.ui.navigation.NoorTab
import com.noor.islamic.ui.theme.LocalNoorColors
import com.noor.islamic.ui.theme.QuranFontFamily
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    preferences: AppPreferences,
    schedule: PrayerSchedule,
    onNavigateTab: (NoorTab) -> Unit,
    onOpenSurah: (Int) -> Unit,
    onOpenSection: (String) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onToggleDarkMode: () -> Unit = {},
    language: String = "ar"
) {
    val extra = LocalNoorColors.current
    fun t(ar: String, en: String) = com.noor.islamic.ui.I18n.tr(language, en, ar)
    var tick by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            tick = System.currentTimeMillis()
        }
    }

    val (nextKey, nextMinutes, remainingSec) = remember(tick, schedule) {
        PrayerTimeCalculator.getNextPrayer(schedule)
    }
    val homeContext = LocalContext.current
    val lastSurah = remember(preferences.lastReadSurahId) {
        val all = DataRepository.quran(homeContext)
        all.firstOrNull { it.id == preferences.lastReadSurahId } ?: all.first()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(
                listOf(Color(0xFF0A0E2E), Color(0xFF101A30), Color(0xFF0A0E2E))
            )
        ),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            // التصميم الليلي الذهبي المعتمد: هلال ومسجد ونجوم
            val dayKey = tick / 86_400_000L
            val hijri = remember(dayKey) {
                android.icu.util.IslamicCalendar(
                    android.icu.util.ULocale("ar@calendar=islamic-umalqura")
                ).apply {
                    timeZone = android.icu.util.TimeZone.getTimeZone(
                        schedule.city.timeZoneId
                    )
                    timeInMillis = tick
                }
            }
            val hijriMonths = listOf(
                "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
                "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF0A0E2E), Color(0xFF1B1446),
                                Color(0xFF3B1D5E), Color(0xFF5E2A5E)
                            )
                        )
                    )
            ) {
                androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width; val h = size.height
                    // نجوم
                    val stars = listOf(
                        0.08f to 0.10f, 0.18f to 0.22f, 0.30f to 0.08f, 0.72f to 0.12f,
                        0.85f to 0.20f, 0.92f to 0.08f, 0.62f to 0.30f, 0.12f to 0.38f,
                        0.88f to 0.42f, 0.25f to 0.48f, 0.78f to 0.52f, 0.45f to 0.16f,
                        0.55f to 0.06f, 0.05f to 0.55f, 0.95f to 0.60f
                    )
                    stars.forEachIndexed { i, (x, y) ->
                        drawCircle(
                            color = Color.White.copy(alpha = 0.55f + (i % 3) * 0.15f),
                            radius = 2.2f + (i % 3),
                            center = androidx.compose.ui.geometry.Offset(w * x, h * y)
                        )
                    }
                    // هلال ذهبي
                    val crescent = androidx.compose.ui.graphics.Path().apply {
                        fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd
                        addOval(
                            androidx.compose.ui.geometry.Rect(
                                w * 0.35f, h * 0.20f, w * 0.65f, h * 0.50f
                            )
                        )
                        addOval(
                            androidx.compose.ui.geometry.Rect(
                                w * 0.44f, h * 0.17f, w * 0.71f, h * 0.44f
                            )
                        )
                    }
                    drawPath(
                        crescent,
                        brush = Brush.verticalGradient(
                            listOf(Color(0xFFF6D98B), Color(0xFFE0B45C), Color(0xFFC9962E))
                        )
                    )
                    // مسجد: قباب ومئذنتان بلون ليلي وحد ذهبي
                    val mosque = Color(0xFF070D24)
                    val gold = Color(0xFFE0B45C)
                    val baseY = h
                    // مئذنتان
                    listOf(0.06f, 0.88f).forEach { x ->
                        drawRect(
                            mosque,
                            topLeft = androidx.compose.ui.geometry.Offset(w * x, h * 0.48f),
                            size = androidx.compose.ui.geometry.Size(w * 0.06f, h * 0.52f)
                        )
                        drawRect(
                            gold,
                            topLeft = androidx.compose.ui.geometry.Offset(w * x, h * 0.48f),
                            size = androidx.compose.ui.geometry.Size(w * 0.06f, h * 0.52f),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(2f)
                        )
                        val spire = androidx.compose.ui.graphics.Path().apply {
                            moveTo(w * (x - 0.015f), h * 0.48f)
                            lineTo(w * (x + 0.03f), h * 0.36f)
                            lineTo(w * (x + 0.075f), h * 0.48f)
                            close()
                        }
                        drawPath(spire, mosque)
                        drawPath(
                            spire, gold,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(2f)
                        )
                    }
                    // قبة وسطى
                    val dome = androidx.compose.ui.graphics.Path().apply {
                        moveTo(w * 0.28f, baseY)
                        lineTo(w * 0.28f, h * 0.72f)
                        quadraticBezierTo(w * 0.30f, h * 0.52f, w * 0.50f, h * 0.42f)
                        quadraticBezierTo(w * 0.70f, h * 0.52f, w * 0.72f, h * 0.72f)
                        lineTo(w * 0.72f, baseY)
                        close()
                    }
                    drawPath(dome, mosque)
                    drawPath(
                        dome, gold,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(2.5f)
                    )
                    // قبتان جانبيتان
                    listOf(0.13f to 0.30f, 0.70f to 0.87f).forEach { (x1, x2) ->
                        val side = androidx.compose.ui.graphics.Path().apply {
                            moveTo(w * x1, baseY)
                            lineTo(w * x1, h * 0.78f)
                            quadraticBezierTo(
                                w * x1, h * 0.62f, w * ((x1 + x2) / 2), h * 0.62f
                            )
                            quadraticBezierTo(w * x2, h * 0.62f, w * x2, h * 0.78f)
                            lineTo(w * x2, baseY)
                            close()
                        }
                        drawPath(side, mosque)
                        drawPath(
                            side, gold,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(2f)
                        )
                    }
                    // نوافذ ذهبية مقوسة
                    listOf(0.465f to 0.07f, 0.20f to 0.045f, 0.755f to 0.045f)
                        .forEach { (x, ww) ->
                            drawRoundRect(
                                color = Color(0xFFF6D98B),
                                topLeft = androidx.compose.ui.geometry.Offset(
                                    w * x, h * 0.82f
                                ),
                                size = androidx.compose.ui.geometry.Size(w * ww, h * 0.18f),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(
                                    w * ww / 2, w * ww / 2
                                )
                            )
                        }
                }
                // «فارس» أقصى اليمين فوق، والتاريخ الهجري وتحته الميلادي
                // أقصى اليسار فوق، داخل التصميم نفسه وبلا شريط منفصل
                Text(
                    "فارس",
                    color = Color(0xFFF6D98B),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(androidx.compose.ui.AbsoluteAlignment.TopRight).padding(16.dp)
                )
                Column(
                    horizontalAlignment = Alignment.Start,
                    modifier = Modifier.align(androidx.compose.ui.AbsoluteAlignment.TopLeft).padding(16.dp)
                ) {
                    Text(
                        toArabicDigits(
                            hijri.get(android.icu.util.Calendar.DAY_OF_MONTH)
                        ) + " " +
                            hijriMonths[hijri.get(android.icu.util.Calendar.MONTH)] +
                            " " + toArabicDigits(
                                hijri.get(android.icu.util.Calendar.YEAR)
                            ) + " هـ",
                        color = Color(0xFFF3E9D2),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    val today = remember(dayKey) {
                        java.util.Calendar.getInstance(
                            java.util.TimeZone.getTimeZone(schedule.city.timeZoneId)
                        ).apply { timeInMillis = tick }
                    }
                    val gregMonths = listOf(
                        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
                        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
                    )
                    Text(
                        toArabicDigits(today.get(java.util.Calendar.DAY_OF_MONTH)) +
                            " " + gregMonths[today.get(java.util.Calendar.MONTH)] +
                            " " + toArabicDigits(today.get(java.util.Calendar.YEAR)) +
                            " م",
                        color = Color(0xFFD8CFF5),
                        style = MaterialTheme.typography.labelMedium
                    )
                    Text(
                        schedule.city.name,
                        color = Color(0xFFD8CFF5),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                // أيقونتا الضبط والليلي تحت الاسم في السما، بعيد عن المسجد والهلال
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.align(androidx.compose.ui.AbsoluteAlignment.TopRight)
                        .padding(end = 16.dp, top = 58.dp)
                ) {
                    listOf(
                        Icons.Rounded.Settings to onOpenSettings,
                        (if (preferences.isDarkMode) Icons.Rounded.LightMode
                         else Icons.Rounded.DarkMode) to onToggleDarkMode
                    ).forEach { (icon, action) ->
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.14f))
                                .border(1.dp, Color(0xFF8A6A20), CircleShape)
                                .clickable(onClick = action),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                icon,
                                contentDescription = null,
                                tint = Color(0xFFF6D98B),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            // بطاقة ذهبية: الصلاة القادمة مثل المرجع
            val remH = (remainingSec / 3600).toInt()
            val remM = ((remainingSec % 3600) / 60).toInt()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFFF0CE7E), Color(0xFFE0B45C), Color(0xFFD9A441))
                        )
                    )
                    .clickable { onNavigateTab(NoorTab.PRAYER) }
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "الصلاة القادمة",
                                color = Color(0xFF5A4310),
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                nextKey.label,
                                color = Color(0xFF14102E),
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "الآن " + PrayerTimeCalculator.formatCurrentClock(
                                    schedule.city, tick
                                ),
                                color = Color(0xFF5A4310),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                PrayerTimeCalculator.formatMinutes(nextMinutes),
                                color = Color(0xFF14102E),
                                fontSize = 40.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "المتبقي " +
                                    PrayerTimeCalculator.formatCountdown(remainingSec),
                                color = Color(0xFF14102E),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "بعد " + toArabicDigits(remH) + " ساعة و" +
                                    toArabicDigits(remM) + " دقيقة",
                                color = Color(0xFF5A4310),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                    HorizontalDivider(color = Color(0xFF8A6A20).copy(alpha = 0.35f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        com.noor.islamic.data.PrayerKey.entries.forEach { key ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    key.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFF5A4310),
                                    fontWeight = if (key == nextKey) FontWeight.Bold
                                    else FontWeight.Normal
                                )
                                Text(
                                    PrayerTimeCalculator.formatMinutes(
                                        schedule.timesMinutes[key] ?: 0
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFF14102E),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            // أزرار الأقسام الستة الداكنة بإطار ذهبي مثل المرجع
            @Composable
            fun NightButton(title: String, modifier: Modifier, onClick: () -> Unit) {
                Box(
                    modifier = modifier
                        .height(64.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF101A30))
                        .border(1.dp, Color(0xFF8A6A20), RoundedCornerShape(18.dp))
                        .clickable(onClick = onClick),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        title, color = Color(0xFFF3E9D2),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NightButton("المصحف", Modifier.weight(1f)) {
                        onNavigateTab(NoorTab.QURAN)
                    }
                    NightButton("الأذان", Modifier.weight(1f)) {
                        onNavigateTab(NoorTab.PRAYER)
                    }
                    NightButton("القبلة", Modifier.weight(1f)) {
                        onNavigateTab(NoorTab.QIBLA)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NightButton("الأذكار", Modifier.weight(1f)) {
                        onNavigateTab(NoorTab.ADHKAR)
                    }
                    NightButton("السبحة", Modifier.weight(1f)) { onOpenSection("tasbih") }
                    NightButton("التقويم", Modifier.weight(1f)) { onOpenSection("hijri") }
                }
            }
        }

        item {
            // متابعة القراءة زر عريض داكن مثل المرجع
            val readPercent = remember(preferences.lastReadSurahId, preferences.lastReadAyah) {
                val all = DataRepository.quran(homeContext)
                val before = all.filter { it.id < preferences.lastReadSurahId }
                    .sumOf { it.ayahs.size } + preferences.lastReadAyah
                (before * 100 / 6236).coerceIn(0, 100)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF101A30))
                    .border(1.dp, Color(0xFF8A6A20), RoundedCornerShape(18.dp))
                    .clickable { onOpenSurah(lastSurah.id) }
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "متابعة القراءة • سورة ${lastSurah.name} – الآية " +
                        toArabicDigits(preferences.lastReadAyah) +
                        " (" + toArabicDigits(readPercent) + "٪)",
                    color = Color(0xFFF3E9D2),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    t("باقي أقسام فارس", "More Sections"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFF3E9D2)
                )
                Text(
                    "كل الأقسام باينة",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFD8CFF5)
                )
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickActionTile(t("الصيام والإمساكية", "Fasting"), Icons.Rounded.NightsStay, extra.gold, extra.goldSoft, Modifier.weight(1f)) { onOpenSection("fasting") }
                QuickActionTile(t("رمضان", "Ramadan"), Icons.Rounded.NightsStay, MaterialTheme.colorScheme.primary, extra.tintSurface, Modifier.weight(1f)) { onOpenSection("ramadan") }
                QuickActionTile(t("حاسبة الزكاة", "Zakat"), Icons.Rounded.Calculate, extra.gold, extra.goldSoft, Modifier.weight(1f)) { onOpenSection("zakat") }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickActionTile(t("أسماء الله الحسنى", "Allah Names"), Icons.Rounded.Favorite, MaterialTheme.colorScheme.primary, extra.tintSurface, Modifier.weight(1f)) { onOpenSection("asma") }
                QuickActionTile(t("أدعية مأثورة", "Duas"), Icons.Rounded.MenuBook, extra.gold, extra.goldSoft, Modifier.weight(1f)) { onOpenSection("duas") }
                QuickActionTile(t("الرقية والتحصين", "Ruqyah"), Icons.Rounded.Shield, MaterialTheme.colorScheme.primary, extra.tintSurface, Modifier.weight(1f)) { onOpenSection("ruqyah") }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickActionTile(t("أقرب مسجد", "Nearest Mosque"), Icons.Rounded.Place, MaterialTheme.colorScheme.primary, extra.tintSurface, Modifier.weight(1f)) {
                    runCatching {
                        homeContext.startActivity(
                            android.content.Intent(
                                android.content.Intent.ACTION_VIEW,
                                android.net.Uri.parse("geo:0,0?q=مسجد")
                            )
                        )
                    }
                }
                QuickActionTile(t("التفسير", "Tafsir"), Icons.Rounded.Book, extra.gold, extra.goldSoft, Modifier.weight(1f)) { onNavigateTab(NoorTab.TAFSIR) }
                QuickActionTile(t("الأحاديث", "Hadith"), Icons.Rounded.MenuBook, MaterialTheme.colorScheme.primary, extra.tintSurface, Modifier.weight(1f)) { onNavigateTab(NoorTab.HADITH) }
                Spacer(Modifier.weight(1f))
            }
        }

        item {
            // قسم الأطفال باين في الرئيسية ويفتح مباشرة
            NoorSurfaceCard(
                modifier = Modifier.fillMaxWidth().clickable { onOpenSection("kids") }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(extra.goldSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChildCare,
                            contentDescription = "قسم الأطفال",
                            tint = extra.gold,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            t("قسم الأطفال", "Kids"),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "تعليم الصلاة والوضوء والحروف القرآنية",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            // متابعة آخر تلاوة + سجل الاستماع
            val context = LocalContext.current
            val listenPrefs = remember {
                context.getSharedPreferences("listening", android.content.Context.MODE_PRIVATE)
            }
            var clearRefresh by remember { mutableStateOf(0) }
            var showClearDialog by remember { mutableStateOf(false) }
            val lastSurah = listenPrefs.getInt("surah", -1)
            if (lastSurah > 0 && clearRefresh >= 0) {
                val lastTitle = listenPrefs.getString("title", "") ?: ""
                val lastReciter = listenPrefs.getString("reciter", "") ?: ""
                val lastIdx = listenPrefs.getInt("ayah_index", 0)
                NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "متابعة آخر تلاوة",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            lastTitle + " • آية " + toArabicDigits(lastIdx + 1) +
                                " • " + lastReciter,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val surah = DataRepository.quran(context)
                                        .firstOrNull { it.id == lastSurah }
                                    if (surah != null) {
                                        val folders = mapOf(
                                            "المنشاوي" to "Minshawy_Murattal_128kbps",
                                        )
                                        val folder = folders[lastReciter]
                                            ?: "Minshawy_Murattal_128kbps"
                                        com.noor.islamic.audio.GlobalAudio.playQueue(
                                            context = context,
                                            sources = surah.ayahs.map { ayah ->
                                                val local = java.io.File(
                                                    context.filesDir,
                                                    "audio/" + folder + "/" + surah.id +
                                                        "/" + "%03d.mp3".format(ayah.number)
                                                )
                                                if (local.exists() && local.length() > 0)
                                                    local.absolutePath
                                                else "https://everyayah.com/data/" + folder +
                                                    "/" + "%03d%03d.mp3".format(
                                                        surah.id, ayah.number
                                                    )
                                            },
                                            labels = surah.ayahs.map {
                                                "آية " + toArabicDigits(it.number)
                                            },
                                            startIndex = lastIdx.coerceIn(
                                                0, surah.ayahs.lastIndex
                                            ),
                                            title = lastTitle,
                                            reciter = lastReciter,
                                            surahId = surah.id
                                        )
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) { Text("أكمل الاستماع") }
                            OutlinedButton(
                                onClick = { onOpenSurah(lastSurah) },
                                shape = RoundedCornerShape(12.dp)
                            ) { Text("افتح السورة") }
                            OutlinedButton(
                                onClick = { showClearDialog = true },
                                shape = RoundedCornerShape(12.dp)
                            ) { Text("مسح السجل") }
                        }
                    }
                }
                if (showClearDialog) {
                    AlertDialog(
                        onDismissRequest = { showClearDialog = false },
                        title = { Text("مسح سجل التلاوات؟") },
                        text = { Text("سيتم حذف آخر موضع استماع من الجهاز.") },
                        confirmButton = {
                            TextButton(onClick = {
                                listenPrefs.edit().clear().apply()
                                showClearDialog = false
                                clearRefresh++
                            }) { Text("مسح") }
                        },
                        dismissButton = {
                            TextButton(onClick = { showClearDialog = false }) {
                                Text("إلغاء")
                            }
                        }
                    )
                }
            }
        }

        item {
            NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "آية اليوم",
                        color = extra.gold,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(extra.goldSoft)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                    Text(
                        text = "﴿ اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ﴾",
                        fontFamily = QuranFontFamily,
                        fontSize = 19.sp,
                        lineHeight = 36.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "سورة البقرة — آية الكرسي (255)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

    }
}

@Composable
private fun QuickActionTile(
    title: String,
    icon: ImageVector,
    tint: Color,
    bg: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF101A30))
            .border(1.dp, Color(0xFF8A6A20), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = tint)
            }
            Text(title, style = MaterialTheme.typography.labelMedium, color = Color(0xFFF3E9D2), textAlign = TextAlign.Center)
        }
    }
}
