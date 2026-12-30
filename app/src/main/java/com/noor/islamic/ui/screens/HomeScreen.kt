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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.AutoAwesome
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
    onOpenSurah: (surahId: Int, openAtBookmark: Boolean) -> Unit,
    onOpenSection: (String) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onToggleDarkMode: () -> Unit = {}
) {
    val extra = LocalNoorColors.current
    var tick by remember { mutableLongStateOf(System.currentTimeMillis()) }

    // تخفيف المعالج: الرئيسية كلها تتجدد كل 20 ثانية فقط (المواقيت والتاريخ
    // وموضع الشمس)، والعدّاد بالثانية معزول في مكوّن صغير وحده أسفل الملف
    // فلا يعيد رسم الصفحة كلها كل ثانية.
    LaunchedEffect(Unit) {
        while (true) {
            delay(20_000L)
            tick = System.currentTimeMillis()
        }
    }

    val (nextKey, nextMinutes, _) = remember(tick, schedule) {
        PrayerTimeCalculator.getNextPrayer(schedule)
    }
    val homeContext = LocalContext.current
    // متابعة القراءة بالصفحة المحفوظة؛ علامة الآية القديمة تُحوَّل لصفحتها.
    val bookmarkPage = remember(
        preferences.bookmarkPage, preferences.hasLegacyBookmark,
        preferences.lastReadSurahId, preferences.lastReadAyah
    ) { DataRepository.effectiveBookmarkPage(homeContext, preferences) }
    val bookmarkSurah = remember(bookmarkPage) {
        bookmarkPage?.let { DataRepository.surahAtPage(homeContext, it) }
    }

    LazyColumn(
        state = androidx.compose.runtime.saveable.rememberSaveable(key = "HomeScreen-list-1", saver = androidx.compose.foundation.lazy.LazyListState.Saver) { androidx.compose.foundation.lazy.LazyListState() },        modifier = Modifier.fillMaxSize().background(
            if (preferences.isDarkMode) Color(0xFF07182B) else Color(0xFFFBF8F1)
        ),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            // الرئيسية على تصميم مرجع أحمد: كحلي ليلي وذهبي، «محراب» فوق
            val dayKey = tick / 86_400_000L
            val hijri = remember(dayKey) {
                android.icu.util.IslamicCalendar(
                    android.icu.util.ULocale("ar@calendar=islamic-umalqura")
                ).apply {
                    timeZone = android.icu.util.TimeZone.getTimeZone(schedule.city.timeZoneId)
                    timeInMillis = tick
                }
            }
            val hijriMonths = listOf(
                "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
                "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
            )
            val weekdayNames = listOf("الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")
            val today = remember(dayKey) {
                java.util.Calendar.getInstance(
                    java.util.TimeZone.getTimeZone(schedule.city.timeZoneId)
                ).apply { timeInMillis = tick }
            }
            val navy = Color(0xFF0A1E33)
            val navyCard = Color(0xFF10283F)
            val gold = Color(0xFFD4AF37)
            val goldLight = Color(0xFFF6D98B)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // الرأس الكحلي: «محراب» ذهبيًا في الوسط وجرس تنبيه في الزاوية
                Box(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFF0D2742), navy)))
                        .border(1.dp, gold.copy(alpha = 0.35f), RoundedCornerShape(28.dp))
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "محراب",
                                fontFamily = QuranFontFamily,
                                color = goldLight,
                                fontSize = 34.sp, lineHeight = 42.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Box(
                                modifier = Modifier.align(Alignment.CenterEnd).size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .border(1.dp, gold.copy(alpha = 0.5f), CircleShape)
                                    .clickable { onOpenNotifications() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Notifications, contentDescription = "التنبيهات",
                                    tint = goldLight, modifier = Modifier.size(22.dp))
                                Box(
                                    modifier = Modifier.align(Alignment.TopEnd)
                                        .padding(8.dp).size(8.dp).clip(CircleShape)
                                        .background(Color(0xFFEF4444))
                                )
                            }
                            Row(
                                modifier = Modifier.align(Alignment.CenterStart),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    (if (preferences.isDarkMode) Icons.Rounded.LightMode
                                     else Icons.Rounded.DarkMode) to onToggleDarkMode,
                                    Icons.Rounded.Settings to onOpenSettings
                                ).forEach { (icon, action) ->
                                    Box(
                                        modifier = Modifier.size(36.dp).clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.08f))
                                            .border(1.dp, gold.copy(alpha = 0.5f), CircleShape)
                                            .clickable(onClick = action),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(icon, contentDescription = null,
                                            tint = goldLight, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.Place, contentDescription = null,
                                    tint = gold, modifier = Modifier.size(16.dp))
                                Text(schedule.city.name, color = Color.White,
                                    fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 20.sp)
                            }
                            Text(
                                weekdayNames[hijri.get(android.icu.util.Calendar.DAY_OF_WEEK) - 1] + "، " +
                                    toArabicDigits(hijri.get(android.icu.util.Calendar.DAY_OF_MONTH)) + " " +
                                    hijriMonths[hijri.get(android.icu.util.Calendar.MONTH)] + " " +
                                    toArabicDigits(hijri.get(android.icu.util.Calendar.YEAR)) + " هـ",
                                color = Color(0xFFD7E3F0), fontSize = 13.sp, lineHeight = 19.sp,
                                textAlign = TextAlign.End
                            )
                        }
                        Text(
                            toArabicDigits(today.get(java.util.Calendar.DAY_OF_MONTH)) + "/" +
                                toArabicDigits(today.get(java.util.Calendar.MONTH) + 1) + "/" +
                                toArabicDigits(today.get(java.util.Calendar.YEAR)) + " م",
                            color = Color(0xFF9FB6CC), fontSize = 12.sp, lineHeight = 17.sp,
                            textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                // بطاقة مواقيت الصلاة: قوس شمسي ذهبي وشمس مضيئة واسم القادمة كبيرًا
                Box(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                        .background(Brush.verticalGradient(listOf(navyCard, navy)))
                        .border(1.dp, gold.copy(alpha = 0.4f), RoundedCornerShape(24.dp))
                        .clickable { onNavigateTab(NoorTab.PRAYER) }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.KeyboardArrowRight, contentDescription = null,
                                tint = Color(0xFF9FB6CC), modifier = Modifier.size(24.dp))
                            Text("مواقيت الصلاة", color = goldLight, fontSize = 18.sp,
                                lineHeight = 25.sp, fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                            Icon(Icons.Rounded.KeyboardArrowLeft, contentDescription = null,
                                tint = Color(0xFF9FB6CC), modifier = Modifier.size(24.dp))
                        }
                        val fajrMin = schedule.timesMinutes[com.noor.islamic.data.PrayerKey.FAJR] ?: 300
                        val ishaMin = schedule.timesMinutes[com.noor.islamic.data.PrayerKey.ISHA] ?: 1200
                        val nowMin = today.get(java.util.Calendar.HOUR_OF_DAY) * 60 +
                            today.get(java.util.Calendar.MINUTE)
                        val sunFraction = ((nowMin - fajrMin).toFloat() /
                            (ishaMin - fajrMin).coerceAtLeast(1)).coerceIn(0.04f, 0.96f)
                        Box(modifier = Modifier.fillMaxWidth().height(84.dp)) {
                            androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                                val w = size.width; val h = size.height
                                val arcW = w * 0.82f; val arcH = h * 1.55f
                                val left = (w - arcW) / 2f; val top = h * 0.08f
                                // نجوم خفيفة
                                listOf(0.12f to 0.18f, 0.3f to 0.06f, 0.68f to 0.05f, 0.88f to 0.22f)
                                    .forEach { (fx, fy) ->
                                        drawCircle(Color.White.copy(alpha = 0.55f), 2.2f,
                                            androidx.compose.ui.geometry.Offset(w * fx, h * fy))
                                    }
                                drawArc(
                                    color = gold.copy(alpha = 0.35f),
                                    startAngle = 180f, sweepAngle = 180f, useCenter = false,
                                    topLeft = androidx.compose.ui.geometry.Offset(left, top),
                                    size = androidx.compose.ui.geometry.Size(arcW, arcH),
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f)
                                )
                                drawArc(
                                    color = gold,
                                    startAngle = 180f, sweepAngle = 180f * sunFraction, useCenter = false,
                                    topLeft = androidx.compose.ui.geometry.Offset(left, top),
                                    size = androidx.compose.ui.geometry.Size(arcW, arcH),
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4.5f)
                                )
                                val ang = Math.toRadians(180.0 + 180.0 * sunFraction)
                                val cx = left + arcW / 2f + (arcW / 2f) * Math.cos(ang).toFloat()
                                val cy = top + arcH / 2f + (arcH / 2f) * Math.sin(ang).toFloat()
                                drawCircle(gold.copy(alpha = 0.28f), 30f,
                                    androidx.compose.ui.geometry.Offset(cx, cy))
                                drawCircle(Color(0xFFFFC94D), 17f,
                                    androidx.compose.ui.geometry.Offset(cx, cy))
                                drawCircle(Color.White.copy(alpha = 0.9f), 4f,
                                    androidx.compose.ui.geometry.Offset(left + 2f, top + arcH / 2f))
                            }
                            Column(
                                modifier = Modifier.align(Alignment.BottomCenter)
                                    .padding(bottom = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text("الصلاة القادمة", color = Color(0xFFB9CCDF),
                                    fontSize = 14.sp, lineHeight = 19.sp, textAlign = TextAlign.Center)
                                Text(nextKey.label, color = Color.White, fontSize = 38.sp,
                                    lineHeight = 44.sp, fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center)
                                PrayerCountdownText(schedule, goldLight)
                            }
                            Text(
                                PrayerTimeCalculator.formatMinutes(nextMinutes),
                                color = Color.White, fontSize = 16.sp, lineHeight = 21.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.BottomEnd)
                            )
                            val obligatory = com.noor.islamic.data.PrayerKey.entries
                                .filter { it.isObligatory }
                            val prevKey = obligatory[
                                (obligatory.indexOf(nextKey) - 1 + obligatory.size) % obligatory.size
                            ]
                            Text(
                                PrayerTimeCalculator.formatMinutes(
                                    schedule.timesMinutes[prevKey] ?: 0
                                ),
                                color = Color(0xFFB9CCDF), fontSize = 16.sp, lineHeight = 21.sp,
                                modifier = Modifier.align(Alignment.BottomStart)
                            )
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                        Row(modifier = Modifier.fillMaxWidth()) {
                            com.noor.islamic.data.PrayerKey.entries
                                .filter { it.isObligatory }.forEach { key ->
                                    val isNext = key == nextKey
                                    Column(
                                        modifier = Modifier.weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                if (isNext) gold.copy(alpha = 0.16f)
                                                else Color.Transparent
                                            )
                                            .padding(vertical = 6.dp, horizontal = 2.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(key.label,
                                            color = if (isNext) goldLight else Color(0xFFB9CCDF),
                                            fontSize = 13.sp, lineHeight = 18.sp,
                                            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth())
                                        Text(
                                            PrayerTimeCalculator.formatMinutes(
                                                schedule.timesMinutes[key] ?: 0
                                            ),
                                            color = Color.White, fontSize = 14.sp, lineHeight = 19.sp,
                                            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth())
                                    }
                                }
                        }
                    }
                }
                // بطاقة القرآن الكريم بأيقونة مصحف
                Box(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF0E3A3A), Color(0xFF10283F))
                            )
                        )
                        .border(1.dp, gold.copy(alpha = 0.4f), RoundedCornerShape(24.dp))
                        .clickable { onNavigateTab(NoorTab.QURAN) }
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text("القرآن الكريم", color = goldLight, fontSize = 22.sp,
                                lineHeight = 29.sp, fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Start, modifier = Modifier.fillMaxWidth())
                            Text(
                                "اقرأ المصحف بالرسم العثماني صفحة صفحة، وتابع من حيث وقفت",
                                color = Color(0xFFD7E3F0), fontSize = 14.sp, lineHeight = 21.sp,
                                textAlign = TextAlign.Start, modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Box(
                            modifier = Modifier.size(62.dp).clip(RoundedCornerShape(16.dp))
                                .background(gold.copy(alpha = 0.14f))
                                .border(1.dp, gold.copy(alpha = 0.55f), RoundedCornerShape(18.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.MenuBook, contentDescription = "المصحف",
                                tint = goldLight, modifier = Modifier.size(40.dp))
                        }
                        Icon(Icons.Rounded.KeyboardArrowLeft, contentDescription = null,
                            tint = Color(0xFF9FB6CC), modifier = Modifier.size(26.dp))
                    }
                }

            }
        }

        item {
            Text(
                "الأقسام الرئيسية",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = if (preferences.isDarkMode) Color(0xFFF3EAD3) else Color(0xFF064E3B)
            )
        }
        item {
            @Composable
            fun MainTile(title: String, icon: ImageVector, tint: Color, modifier: Modifier, onClick: () -> Unit) {
                Box(
                    modifier = modifier.fillMaxHeight().heightIn(min = 118.dp).clip(RoundedCornerShape(24.dp))
                        .background(if (preferences.isDarkMode) Color(0xFF12332B) else Color.White)
                        .border(1.dp, if (preferences.isDarkMode) Color(0xFF265244) else Color(0xFFE7E2D5), RoundedCornerShape(24.dp))
                        .clickable(onClick = onClick),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(horizontal = 8.dp, vertical = 16.dp)) {
                        Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(46.dp))
                        Text(title, color = if (preferences.isDarkMode) Color(0xFFF3EAD3) else Color(0xFF12241D),
                            fontSize = 17.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MainTile("المصحف", Icons.Rounded.MenuBook, Color(0xFF0F766E), Modifier.weight(1f)) { onNavigateTab(NoorTab.QURAN) }
                    MainTile("القبلة", Icons.Rounded.Explore, Color(0xFF2563EB), Modifier.weight(1f)) { onNavigateTab(NoorTab.QIBLA) }
                    MainTile("المسبحة", Icons.Rounded.SelfImprovement, Color(0xFFB45309), Modifier.weight(1f)) { onOpenSection("tasbih") }
                }
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MainTile("الأحاديث", Icons.Rounded.AutoStories, Color(0xFF92400E), Modifier.weight(1f)) { onNavigateTab(NoorTab.HADITH) }
                    MainTile("أسماء الله", Icons.Rounded.AutoAwesome, Color(0xFFF59E0B), Modifier.weight(1f)) { onOpenSection("asma") }
                    MainTile("الأذكار", Icons.Rounded.Favorite, Color(0xFFD97706), Modifier.weight(1f)) { onNavigateTab(NoorTab.ADHKAR) }
                }
            }
        }

        if (bookmarkPage != null) {
            item {
                // متابعة القراءة من الصفحة المحفوظة
                val readPercent = (bookmarkPage * 100 / 604).coerceIn(0, 100)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            if (preferences.isDarkMode) Color(0xFF12332B) else Color.White
                        )
                        .border(
                            1.dp,
                            if (preferences.isDarkMode) Color(0xFF265244)
                            else Color(0xFFDCE8DF),
                            RoundedCornerShape(18.dp)
                        )
                        .clickable {
                            onOpenSurah(bookmarkSurah?.id ?: preferences.lastReadSurahId, true)
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "متابعة القراءة • صفحة " + toArabicDigits(bookmarkPage) +
                            (bookmarkSurah?.let { " • سورة ${it.name}" } ?: "") +
                            " (" + toArabicDigits(readPercent) + "٪)",
                        color = if (preferences.isDarkMode) Color(0xFFF3EAD3) else Color(0xFF064E3B),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "باقي أقسام محراب",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (preferences.isDarkMode) Color(0xFFF3EAD3) else Color(0xFF12241D),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "كل الأقسام باينة",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (preferences.isDarkMode) Color(0xFFB7C9BC) else Color(0xFF4B5F56),
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickActionTile("الأذان والمواقيت", Icons.Rounded.Mosque, MaterialTheme.colorScheme.primary, extra.tintSurface, Modifier.weight(1f)) { onNavigateTab(NoorTab.PRAYER) }
                QuickActionTile("التقويم الهجري", Icons.Rounded.CalendarMonth, extra.gold, extra.goldSoft, Modifier.weight(1f)) { onOpenSection("hijri") }
                QuickActionTile("التفسير", Icons.Rounded.Book, MaterialTheme.colorScheme.primary, extra.tintSurface, Modifier.weight(1f)) { onNavigateTab(NoorTab.TAFSIR) }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickActionTile("الصيام والإمساكية", Icons.Rounded.NightsStay, extra.gold, extra.goldSoft, Modifier.weight(1f)) { onOpenSection("fasting") }
                QuickActionTile("رمضان", Icons.Rounded.NightsStay, MaterialTheme.colorScheme.primary, extra.tintSurface, Modifier.weight(1f)) { onOpenSection("ramadan") }
                QuickActionTile("حاسبة الزكاة", Icons.Rounded.Calculate, extra.gold, extra.goldSoft, Modifier.weight(1f)) { onOpenSection("zakat") }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickActionTile("الأطفال", Icons.Rounded.ChildCare, MaterialTheme.colorScheme.primary, extra.tintSurface, Modifier.weight(1f)) { onOpenSection("kids") }
                QuickActionTile("أدعية مأثورة", Icons.Rounded.MenuBook, extra.gold, extra.goldSoft, Modifier.weight(1f)) { onOpenSection("duas") }
                QuickActionTile("الرقية والتحصين", Icons.Rounded.Shield, MaterialTheme.colorScheme.primary, extra.tintSurface, Modifier.weight(1f)) { onOpenSection("ruqyah") }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickActionTile("أقرب مسجد", Icons.Rounded.Place, MaterialTheme.colorScheme.primary, extra.tintSurface, Modifier.weight(1f)) {
                    runCatching {
                        homeContext.startActivity(
                            android.content.Intent(
                                android.content.Intent.ACTION_VIEW,
                                android.net.Uri.parse("geo:0,0?q=مسجد")
                            )
                        )
                    }
                }
                Spacer(Modifier.weight(2f))
            }
        }

        item {
            // قسم الأطفال باين في الرئيسية ويفتح مباشرة
            Box(
                modifier = Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF2563EB), Color(0xFF7C3AED))
                        )
                    )
                    .clickable { onOpenSection("kids") }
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
                            .background(Color.White.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChildCare,
                            contentDescription = "قسم الأطفال",
                            tint = Color(0xFFD4AF37),
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                        Text(
                            "ركن الأطفال المسلم",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "تعلّم الوضوء والصلاة بطريقة سهلة وممتعة!",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFD1FAE5)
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
                            lastTitle + (if ((listenPrefs.getString("mode", "") ?: "")
                                    .startsWith("full:")) "" else
                                " • آية " + toArabicDigits(lastIdx + 1)) +
                                " • " + lastReciter,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val surah = DataRepository.quran(context)
                                        .firstOrNull { it.id == lastSurah }
                                    if (surah != null) {
                                        val savedMode = listenPrefs.getString("mode", "") ?: ""
                                        val legacyServers = mapOf(
                                            "ياسر الدوسري — مرتل" to "https://cdn.mp3quran.net/audio/yasser-dosari/r1/",
                                            "ماهر المعيقلي — مرتل" to "https://cdn.mp3quran.net/audio/maher-muaiqly/r1/",
                                            "محمد صديق المنشاوي — مرتل" to "https://cdn.mp3quran.net/audio/muhammad-minshawi/r1/"
                                        )
                                        val mode = savedMode.ifBlank {
                                            if (lastReciter == "المنشاوي") {
                                                "ayah:Minshawy_Murattal_128kbps"
                                            } else {
                                                "full:" + (legacyServers[lastReciter]
                                                    ?: "https://cdn.mp3quran.net/audio/muhammad-minshawi/r1/")
                                            }
                                        }
                                        val isAyahMode = mode.startsWith("ayah:")
                                        val folder = mode.removePrefix("ayah:")
                                            .ifBlank { "Minshawy_Murattal_128kbps" }
                                        val server = mode.removePrefix("full:")
                                        val sources = if (isAyahMode) {
                                            surah.ayahs.map { ayah ->
                                                val local = java.io.File(
                                                    context.filesDir,
                                                    "audio/" + folder + "/" + surah.id +
                                                        "/" + "%03d.mp3".format(ayah.number)
                                                )
                                                if (local.exists() && local.length() > 0) {
                                                    local.absolutePath
                                                } else {
                                                    "https://everyayah.com/data/" + folder +
                                                        "/" + "%03d%03d.mp3".format(
                                                            surah.id, ayah.number
                                                        )
                                                }
                                            }
                                        } else {
                                            listOf(server + "%03d.mp3".format(surah.id))
                                        }
                                        com.noor.islamic.audio.GlobalAudio.playQueue(
                                            context = context,
                                            sources = sources,
                                            labels = if (isAyahMode) {
                                                surah.ayahs.map {
                                                    "آية " + toArabicDigits(it.number)
                                                }
                                            } else {
                                                listOf("سورة " + surah.name)
                                            },
                                            startIndex = if (isAyahMode) {
                                                lastIdx.coerceIn(0, surah.ayahs.lastIndex)
                                            } else 0,
                                            title = lastTitle,
                                            reciter = lastReciter,
                                            surahId = surah.id,
                                            saveListening = true,
                                            listeningMode = mode
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) { Text("أكمل الاستماع") }
                            OutlinedButton(
                                onClick = { onOpenSurah(lastSurah, false) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) { Text("افتح السورة") }
                            OutlinedButton(
                                onClick = { showClearDialog = true },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) { Text("مسح السجل") }
                        }
                    }
                }
                if (showClearDialog) {
                    AlertDialog(
                        onDismissRequest = { showClearDialog = false },
                        properties = androidx.compose.ui.window.DialogProperties(
                            decorFitsSystemWindows = false
                        ),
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
                        text = "آية اليوم ✦",
                        color = extra.gold,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(extra.goldSoft)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                    val verseRefs = listOf(
                        13 to 28, 2 to 152, 2 to 286, 94 to 6, 65 to 3,
                        40 to 60, 14 to 7, 3 to 139, 29 to 69, 2 to 45
                    )
                    val verseDay = java.util.Calendar.getInstance(
                        java.util.TimeZone.getTimeZone(schedule.city.timeZoneId)
                    ).apply { timeInMillis = tick }.get(java.util.Calendar.DAY_OF_YEAR)
                    val verseRef = verseRefs[verseDay % verseRefs.size]
                    val verseSurah = remember(verseRef) {
                        DataRepository.quran(homeContext)
                            .firstOrNull { it.id == verseRef.first }
                    }
                    val verseText = verseSurah?.ayahs
                        ?.firstOrNull { it.number == verseRef.second }?.text ?: ""
                    Text(
                        text = "﴿ $verseText ﴾",
                        fontFamily = QuranFontFamily,
                        fontSize = 19.sp,
                        lineHeight = 36.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "سورة " + (verseSurah?.name ?: "") + " • " + toArabicDigits(verseRef.second),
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
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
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
                Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(36.dp))
            }
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        }
    }
}


/** عدّاد المتبقي بالثانية، معزول حتى لا يعيد رسم الرئيسية كلها كل ثانية. */
@Composable
private fun PrayerCountdownText(schedule: PrayerSchedule, color: Color) {
    var remainingSec by remember(schedule) {
        mutableLongStateOf(PrayerTimeCalculator.getNextPrayer(schedule).third)
    }
    LaunchedEffect(schedule) {
        while (true) {
            delay(1000L)
            remainingSec = PrayerTimeCalculator.getNextPrayer(schedule).third
        }
    }
    Text(
        "المتبقي " + PrayerTimeCalculator.formatCountdown(remainingSec),
        color = color, fontSize = 14.sp, lineHeight = 19.sp,
        fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
    )
}
