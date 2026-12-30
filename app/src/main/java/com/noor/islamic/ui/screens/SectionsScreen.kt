package com.noor.islamic.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.graphics.Color
import com.noor.islamic.ui.theme.LocalNoorColors
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.noor.islamic.data.AppPreferences
import com.noor.islamic.data.PrayerKey
import com.noor.islamic.data.PrayerSchedule
import com.noor.islamic.data.PrayerTimeCalculator
import com.noor.islamic.ui.components.NoorSurfaceCard
import com.noor.islamic.ui.components.toArabicDigits

/** شاشات الأقسام المستقلة: كل قسم لوحده بلا تكديس داخل المؤذن. */

@Composable
private fun SectionColumn(content: @Composable () -> Unit) {
    LazyColumn(
        state = androidx.compose.runtime.saveable.rememberSaveable(key = "SectionsScreen-list-1", saver = androidx.compose.foundation.lazy.LazyListState.Saver) { androidx.compose.foundation.lazy.LazyListState() },        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) { item { content() } }
}

@Composable
fun FastingScreen(schedule: PrayerSchedule) {
    val timeZone = remember(schedule.city.timeZoneId) {
        java.util.TimeZone.getTimeZone(schedule.city.timeZoneId)
    }
    fun umalqura() = android.icu.util.IslamicCalendar(
        android.icu.util.ULocale("ar@calendar=islamic-umalqura")
    ).apply { setTimeZone(android.icu.util.TimeZone.getTimeZone(schedule.city.timeZoneId)) }
    fun noon(millis: Long): Long = java.util.Calendar.getInstance(timeZone).apply {
        timeInMillis = millis
        set(java.util.Calendar.HOUR_OF_DAY, 12)
        set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0)
        set(java.util.Calendar.MILLISECOND, 0)
    }.timeInMillis

    val todayMillis = remember(schedule.city.timeZoneId) { noon(System.currentTimeMillis()) }
    var monthOffset by remember { mutableIntStateOf(0) }
    var selectedMillis by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(todayMillis) }

    val hijriMonths = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
        "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )
    val gregMonths = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )
    val weekdayNames = listOf(
        "الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"
    )

    fun fastingStatus(millis: Long): Pair<String, Boolean> {
        val hijri = umalqura().apply { timeInMillis = millis }
        val greg = java.util.Calendar.getInstance(timeZone).apply { timeInMillis = millis }
        val hDay = hijri.get(android.icu.util.Calendar.DAY_OF_MONTH)
        val hMonth = hijri.get(android.icu.util.Calendar.MONTH) + 1
        val weekday = greg.get(java.util.Calendar.DAY_OF_WEEK)
        val isEid = (hMonth == 10 && hDay == 1) || (hMonth == 12 && hDay in 10..13)
        val mondayThursday = weekday == java.util.Calendar.MONDAY ||
            weekday == java.util.Calendar.THURSDAY
        val whiteDays = hDay in 13..15
        return when {
            isEid -> "من أيام العيد/التشريق، لا يُصام" to false
            hMonth == 9 -> "من أيام رمضان، صيامه فرض" to true
            hMonth == 1 && hDay == 10 -> "يوم عاشوراء، يُستحب صيامه" to true
            hMonth == 12 && hDay == 9 -> "يوم عرفة، يُستحب صيامه لغير الحاج" to true
            mondayThursday && whiteDays ->
                "صيام مستحب: ${weekdayNames[weekday - 1]} ومن الأيام البيض" to true
            mondayThursday -> "صيام مستحب: ${weekdayNames[weekday - 1]}" to true
            whiteDays -> "صيام مستحب: من الأيام البيض ١٣–١٥" to true
            else -> "ليس من أيام الصيام المستحبة المميزة هنا" to false
        }
    }

    val (monthTitle, days) = remember(monthOffset, schedule.city.timeZoneId) {
        val cal = umalqura().apply {
            timeInMillis = todayMillis
            add(android.icu.util.Calendar.MONTH, monthOffset)
            set(android.icu.util.Calendar.DAY_OF_MONTH, 1)
            set(android.icu.util.Calendar.HOUR_OF_DAY, 12)
            set(android.icu.util.Calendar.MINUTE, 0)
            set(android.icu.util.Calendar.SECOND, 0)
            set(android.icu.util.Calendar.MILLISECOND, 0)
        }
        val count = cal.getActualMaximum(android.icu.util.Calendar.DAY_OF_MONTH)
        val first = noon(cal.timeInMillis)
        val title = hijriMonths[cal.get(android.icu.util.Calendar.MONTH)] + " " +
            toArabicDigits(cal.get(android.icu.util.Calendar.YEAR)) + " هـ"
        title to (0 until count).map { first + it * 86_400_000L }
    }
    val firstWeekday = remember(days, schedule.city.timeZoneId) {
        java.util.Calendar.getInstance(timeZone).apply { timeInMillis = days.first() }
            .get(java.util.Calendar.DAY_OF_WEEK) - 1 // 0 = الأحد
    }
    val todayStatus = fastingStatus(todayMillis)
    val selectedStatus = fastingStatus(selectedMillis)

    LazyColumn(
        state = androidx.compose.runtime.saveable.rememberSaveable(key = "SectionsScreen-list-2", saver = androidx.compose.foundation.lazy.LazyListState.Saver) { androidx.compose.foundation.lazy.LazyListState() },        modifier = Modifier.fillMaxSize().navigationBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "إمساكية اليوم",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            schedule.city.name,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("الفجر • الإمساك", style = MaterialTheme.typography.labelMedium)
                            Text(
                                PrayerTimeCalculator.formatMinutes(
                                    schedule.timesMinutes[PrayerKey.FAJR] ?: 0
                                ),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(LocalNoorColors.current.goldSoft)
                                .padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("المغرب • الإفطار", style = MaterialTheme.typography.labelMedium)
                            Text(
                                PrayerTimeCalculator.formatMinutes(
                                    schedule.timesMinutes[PrayerKey.MAGHRIB] ?: 0
                                ),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = LocalNoorColors.current.gold
                            )
                        }
                    }
                    Text(
                        todayStatus.first,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (todayStatus.second) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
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
                TextButton(onClick = { monthOffset-- }) { Text("الشهر السابق") }
                Text(
                    monthTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                TextButton(onClick = { monthOffset++ }) { Text("الشهر التالي") }
            }
            if (monthOffset != 0 || selectedMillis != todayMillis) {
                TextButton(
                    onClick = { monthOffset = 0; selectedMillis = todayMillis },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("العودة إلى اليوم") }
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                weekdayNames.forEach {
                    Text(
                        it,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            val cells: List<Long?> = List(firstWeekday) { null } + days
            LazyVerticalGrid(
                state = androidx.compose.runtime.saveable.rememberSaveable(key = "SectionsScreen-grid-1", saver = androidx.compose.foundation.lazy.grid.LazyGridState.Saver) { androidx.compose.foundation.lazy.grid.LazyGridState() },                columns = GridCells.Fixed(7),
                modifier = Modifier.fillMaxWidth().height(390.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                items(cells) { millis ->
                    if (millis == null) {
                        Box(Modifier.height(58.dp))
                    } else {
                        val hijri = umalqura().apply { timeInMillis = millis }
                        val greg = java.util.Calendar.getInstance(timeZone).apply {
                            timeInMillis = millis
                        }
                        val hDay = hijri.get(android.icu.util.Calendar.DAY_OF_MONTH)
                        val gDay = greg.get(java.util.Calendar.DAY_OF_MONTH)
                        val gMonth = greg.get(java.util.Calendar.MONTH)
                        val isToday = millis == todayMillis
                        val isSelected = millis == selectedMillis
                        val status = fastingStatus(millis)
                        val recommended = status.second
                        Box(
                            modifier = Modifier.height(58.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    when {
                                        isToday -> MaterialTheme.colorScheme.primary
                                        recommended -> LocalNoorColors.current.goldSoft
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    }
                                )
                                .border(
                                    width = when {
                                        isSelected -> 2.dp
                                        recommended -> 1.dp
                                        else -> 0.dp
                                    },
                                    color = Color(0xFFC9A227),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { selectedMillis = millis }
                                .padding(2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    toArabicDigits(hDay),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    lineHeight = 17.sp,
                                    color = if (isToday) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    toArabicDigits(gDay) + " " + gregMonths[gMonth],
                                    fontSize = 9.sp,
                                    lineHeight = 11.sp,
                                    maxLines = 1,
                                    color = if (isToday) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    if (recommended) "صيام" else "",
                                    fontSize = 9.sp,
                                    lineHeight = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isToday) Color(0xFFFFE9A8)
                                    else LocalNoorColors.current.gold
                                )
                            }
                        }
                    }
                }
            }
            Text(
                "الرقم الكبير هجري والصغير ميلادي • الأخضر اليوم الحالي • الذهبي صيام مستحب/رمضان",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            val hijri = umalqura().apply { timeInMillis = selectedMillis }
            val greg = java.util.Calendar.getInstance(timeZone).apply {
                timeInMillis = selectedMillis
            }
            val dateLine = weekdayNames[greg.get(java.util.Calendar.DAY_OF_WEEK) - 1] + " " +
                toArabicDigits(hijri.get(android.icu.util.Calendar.DAY_OF_MONTH)) + " " +
                hijriMonths[hijri.get(android.icu.util.Calendar.MONTH)] + " " +
                toArabicDigits(hijri.get(android.icu.util.Calendar.YEAR)) + " هـ • " +
                toArabicDigits(greg.get(java.util.Calendar.DAY_OF_MONTH)) + " " +
                gregMonths[greg.get(java.util.Calendar.MONTH)] + " " +
                toArabicDigits(greg.get(java.util.Calendar.YEAR)) + " م"
            NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        dateLine,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(selectedStatus.first, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "الصيام المستحب: الاثنين والخميس والأيام البيض ١٣–١٥ هـ.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "قد يختلف ثبوت الشهر الهجري باختلاف الرؤية في بلدك.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun RamadanScreen(preferences: AppPreferences) {
    SectionColumn {
            // قسم رمضان: أيام الصيام، ختمة مرتبطة بعلامة القراءة، دعاء الإفطار
            val context = androidx.compose.ui.platform.LocalContext.current
            val ramPrefs = remember {
                context.getSharedPreferences("ramadan", android.content.Context.MODE_PRIVATE)
            }
            var ramRefresh by remember { androidx.compose.runtime.mutableStateOf(0) }
            val bookmarkPage = com.noor.islamic.data.DataRepository
                .effectiveBookmarkPage(context, preferences) ?: 0
            NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "رمضان",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "سجل أيام الصيام (اضغط اليوم):",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    androidx.compose.foundation.lazy.LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items((1..30).toList()) { day ->
                            val done = ramPrefs.getBoolean("day_" + day, false)
                            androidx.compose.material3.FilterChip(
                                selected = done,
                                onClick = {
                                    ramPrefs.edit().putBoolean("day_" + day, !done).apply()
                                    ramRefresh++
                                },
                                label = { Text(toArabicDigits(day)) }
                            )
                        }
                    }
                    val fasted = (1..30).count { ramPrefs.getBoolean("day_" + it, false) }
                    if (ramRefresh >= 0) {
                        Text(
                            "صمت " + toArabicDigits(fasted) + " يومًا",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        if (bookmarkPage == 0) "ختمة القرآن: لا صفحة محفوظة بعد — اضغط مطولًا على صفحة في المصحف لحفظها" else "ختمة القرآن: صفحتك المحفوظة " +
                            toArabicDigits(bookmarkPage) + " من ٦٠٤ (" +
                            toArabicDigits(bookmarkPage * 100 / 604) + "٪)",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    androidx.compose.material3.LinearProgressIndicator(
                        progress = { bookmarkPage / 604f },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "دعاء الإفطار: ذَهَبَ الظَّمَأُ، وَابْتَلَّتِ الْعُرُوقُ، " +
                            "وَثَبَتَ الْأَجْرُ إِنْ شَاءَ اللَّهُ",
                        fontFamily = com.noor.islamic.ui.theme.QuranFontFamily,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        "رواه أبو داود • إمساكية رمضان بمواقيت موقعك في تبويب المؤذن، " +
                            "والتاريخ الهجري تقديري بأم القرى وقد يختلف بثبوت الشهر.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
    }
}

@Composable
fun ZakatScreen() {
    SectionColumn {
            // حاسبة زكاة المال والذهب والفضة + تقويم هجري بالمناسبات
            var money by remember { androidx.compose.runtime.mutableStateOf("") }
            var goldGrams by remember { androidx.compose.runtime.mutableStateOf("") }
            var goldPrice by remember { androidx.compose.runtime.mutableStateOf("") }
            var silverGrams by remember { androidx.compose.runtime.mutableStateOf("") }
            var silverPrice by remember { androidx.compose.runtime.mutableStateOf("") }
            val moneyVal = money.toDoubleOrNull() ?: 0.0
            val goldVal = (goldGrams.toDoubleOrNull() ?: 0.0) *
                (goldPrice.toDoubleOrNull() ?: 0.0)
            val silverVal = (silverGrams.toDoubleOrNull() ?: 0.0) *
                (silverPrice.toDoubleOrNull() ?: 0.0)
            val totalWealth = moneyVal + goldVal + silverVal
            // نصاب الذهب ٨٥ غرامًا والفضة ٥٩٥ غرامًا؛ الزكاة ٢.٥٪ عند بلوغ النصاب وحولان الحول
            val nisab = if ((goldPrice.toDoubleOrNull() ?: 0.0) > 0)
                85 * (goldPrice.toDoubleOrNull() ?: 0.0) else 0.0
            NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "حاسبة الزكاة",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    androidx.compose.material3.OutlinedTextField(
                        value = money, onValueChange = { money = it },
                        label = { Text("المال النقدي") }, singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        androidx.compose.material3.OutlinedTextField(
                            value = goldGrams, onValueChange = { goldGrams = it },
                            label = { Text("ذهب (غرام)") }, singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        androidx.compose.material3.OutlinedTextField(
                            value = goldPrice, onValueChange = { goldPrice = it },
                            label = { Text("سعر غرام الذهب") }, singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        androidx.compose.material3.OutlinedTextField(
                            value = silverGrams, onValueChange = { silverGrams = it },
                            label = { Text("فضة (غرام)") }, singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        androidx.compose.material3.OutlinedTextField(
                            value = silverPrice, onValueChange = { silverPrice = it },
                            label = { Text("سعر غرام الفضة") }, singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text(
                        "النصاب: ذهب ٨٥ غرامًا • فضة ٥٩٥ غرامًا" +
                            if (nisab > 0) " • نصاب المال بسعر الذهب: " +
                                nisab.toLong().toString() else "",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        when {
                            totalWealth <= 0 -> "أدخل مالك لحساب الزكاة."
                            nisab <= 0 -> "أدخل سعر غرام الذهب لمعرفة النصاب قبل حساب الزكاة."
                            totalWealth < nisab -> "لم يبلغ مالك النصاب، فلا زكاة فيه."
                            else -> "زكاتك (٢.٥٪): " + (totalWealth * 0.025).toLong().toString()
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "تجب الزكاة عند بلوغ النصاب وحولان حول هجري كامل على المال.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
    }
}

@Composable
fun HijriCalendarScreen() {
    SectionColumn {
            NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "التقويم الهجري والمناسبات",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    listOf(
                        "١ محرم: رأس السنة الهجرية",
                        "١٠ محرم: يوم عاشوراء (يُستحب صيامه)",
                        "١٢ ربيع الأول: ذكرى المولد النبوي عند من يحتفي به",
                        "٢٧ رجب: ذكرى الإسراء والمعراج",
                        "١ رمضان: بداية شهر الصيام",
                        "٢١–٢٩ رمضان: العشر الأواخر وليلة القدر",
                        "١ شوال: عيد الفطر",
                        "٩ ذو الحجة: يوم عرفة (يُستحب صيامه لغير الحاج)",
                        "١٠ ذو الحجة: عيد الأضحى",
                        "١١–١٣ ذو الحجة: أيام التشريق"
                    ).forEach {
                        Text(it, style = MaterialTheme.typography.bodyMedium)
                    }
                    Text(
                        "التواريخ بأم القرى وقد تختلف بثبوت الشهر في بلدك. " +
                            "جدول مواقيت الشهر يتغير يوميًا؛ مواقيت اليوم بموقعك في تبويب المؤذن، " +
                            "والعدّاد في الرئيسية لباقي الصلاة القادمة.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    // تقويم شهري هجري كامل مع تنقل بين الشهور
                    var monthOffset by remember {
                        androidx.compose.runtime.mutableStateOf(0)
                    }
                    val cal = remember(monthOffset) {
                        android.icu.util.IslamicCalendar(
                            android.icu.util.ULocale("ar@calendar=islamic-umalqura")
                        ).apply {
                            add(android.icu.util.Calendar.MONTH, monthOffset)
                            set(android.icu.util.Calendar.DAY_OF_MONTH, 1)
                        }
                    }
                    val monthNames = listOf(
                        "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى",
                        "جمادى الآخرة", "رجب", "شعبان", "رمضان", "شوال",
                        "ذو القعدة", "ذو الحجة"
                    )
                    val daysInMonth = cal.getActualMaximum(
                        android.icu.util.Calendar.DAY_OF_MONTH
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        androidx.compose.material3.TextButton(
                            onClick = { monthOffset-- }
                        ) { Text("الشهر السابق") }
                        Text(
                            monthNames[cal.get(android.icu.util.Calendar.MONTH)] + " " +
                                toArabicDigits(cal.get(android.icu.util.Calendar.YEAR)) +
                                " هـ",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        androidx.compose.material3.TextButton(
                            onClick = { monthOffset++ }
                        ) { Text("الشهر التالي") }
                    }
                    androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                        state = androidx.compose.runtime.saveable.rememberSaveable(key = "SectionsScreen-grid-2", saver = androidx.compose.foundation.lazy.grid.LazyGridState.Saver) { androidx.compose.foundation.lazy.grid.LazyGridState() },                        columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(7),
                        modifier = Modifier.fillMaxWidth().then(Modifier.height(240.dp)),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(daysInMonth) { i ->
                            val day = i + 1
                            val isToday = monthOffset == 0 && day ==
                                android.icu.util.IslamicCalendar(
                                    android.icu.util.ULocale(
                                        "ar@calendar=islamic-umalqura"
                                    )
                                ).get(android.icu.util.Calendar.DAY_OF_MONTH)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isToday) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    toArabicDigits(day),
                                    color = if (isToday)
                                        MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
    }
}
