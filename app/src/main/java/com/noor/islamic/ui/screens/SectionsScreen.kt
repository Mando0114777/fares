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
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) { item { content() } }
}

@Composable
fun FastingScreen(schedule: PrayerSchedule) {
    SectionColumn {
            // تقويم الصيام الهجري (أم القرى) وإمساكية اليوم من مواقيت موقعك
            val hijri = remember {
                android.icu.util.IslamicCalendar(
                    android.icu.util.ULocale("ar@calendar=islamic-umalqura")
                )
            }
            val hDay = hijri.get(android.icu.util.Calendar.DAY_OF_MONTH)
            val hMonth = hijri.get(android.icu.util.Calendar.MONTH) + 1
            val hYear = hijri.get(android.icu.util.Calendar.YEAR)
            val weekday = java.util.Calendar.getInstance()
                .get(java.util.Calendar.DAY_OF_WEEK)
            val isEid = (hMonth == 10 && hDay == 1) || (hMonth == 12 && hDay in 10..13)
            val fastingToday = !isEid && (
                weekday == java.util.Calendar.MONDAY ||
                    weekday == java.util.Calendar.THURSDAY ||
                    hDay in 13..15
                )
            NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "تقويم الصيام والإمساكية",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "اليوم: " + toArabicDigits(hDay) + "/" + toArabicDigits(hMonth) +
                            "/" + toArabicDigits(hYear) + " هـ (أم القرى)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        when {
                            isEid -> "اليوم من أيام العيد/التشريق، لا يُصام."
                            fastingToday ->
                                "اليوم من أيام الصيام المستحبة (اثنين/خميس أو أيام بيض)."
                            else ->
                                "الصيام المستحب: الاثنين والخميس والأيام البيض ١٣–١٥ هـ."
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "إمساكية اليوم بموقعك: الفجر " +
                            PrayerTimeCalculator.formatMinutes(
                                schedule.timesMinutes[PrayerKey.FAJR] ?: 0
                            ) + " • المغرب " +
                            PrayerTimeCalculator.formatMinutes(
                                schedule.timesMinutes[PrayerKey.MAGHRIB] ?: 0
                            ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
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

@Composable
fun RamadanScreen(preferences: AppPreferences) {
    SectionColumn {
            // قسم رمضان: أيام الصيام، ختمة مرتبطة بعلامة القراءة، دعاء الإفطار
            val context = androidx.compose.ui.platform.LocalContext.current
            val ramPrefs = remember {
                context.getSharedPreferences("ramadan", android.content.Context.MODE_PRIVATE)
            }
            var ramRefresh by remember { androidx.compose.runtime.mutableStateOf(0) }
            val bookmarkPage =
                com.noor.islamic.data.DataRepository.surahStartPages[
                    (preferences.lastReadSurahId - 1).coerceIn(0, 113)
                ]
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
                        "ختمة القرآن: علامة قراءتك عند صفحة " +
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
                        if (nisab > 0 && totalWealth < nisab)
                            "لم يبلغ مالك النصاب، فلا زكاة فيه."
                        else "زكاتك (٢.٥٪): " + (totalWealth * 0.025).toLong().toString(),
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
                        columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(7),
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
