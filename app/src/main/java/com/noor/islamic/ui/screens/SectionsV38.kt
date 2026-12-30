package com.noor.islamic.ui.screens

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.MediaStore
import android.widget.Toast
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.noor.islamic.data.AppPreferences
import com.noor.islamic.data.AppSettings
import com.noor.islamic.data.CityConfig
import com.noor.islamic.data.DataRepository
import com.noor.islamic.data.PrayerKey
import com.noor.islamic.data.PrayerTimeCalculator
import com.noor.islamic.ui.components.NoorSurfaceCard
import com.noor.islamic.ui.components.toArabicDigits
import com.noor.islamic.ui.theme.QuranFontFamily
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar
import java.util.TimeZone

/* إمساكية رمضان + زكاة بثلاثة تبويبات + تقويم هجري/ميلادي — مثل مصلي بلون مختلف */

private fun umalqura(): android.icu.util.IslamicCalendar =
    android.icu.util.IslamicCalendar(
        android.icu.util.ULocale("ar@calendar=islamic-umalqura"))

private val weekdayNames = listOf(
    "الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")
private val hijriMonths = listOf(
    "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
    "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة")
private val gregMonths = listOf(
    "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
    "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر")

data class ImsakiaRow(
    val weekday: String, val ramadanDay: Int, val gregorian: String,
    val fajr: String, val maghrib: String
)

@Composable
fun RamadanScreenV38(preferences: AppPreferences, city: CityConfig) {
    val context = LocalContext.current
    val ramPrefs = remember {
        context.getSharedPreferences("ramadan", Context.MODE_PRIVATE)
    }
    var refresh by remember { mutableIntStateOf(0) }
    var themeIndex by remember {
        mutableIntStateOf(ramPrefs.getInt("imsakia_theme", 0))
    }
    val themes = listOf(
        Triple("زمردي", Color(0xFF0B3D2E), Color(0xFFC9A227)),
        Triple("كحلي", Color(0xFF0B1F4A), Color(0xFFE4C35A)),
        Triple("عنابي", Color(0xFF4A0E18), Color(0xFFF59E0B))
    )
    val theme = themes[themeIndex.coerceIn(0, themes.lastIndex)]

    val (hijriYear, rows) = remember(city.id, city.latitude, city.longitude) {
        val now = umalqura()
        val hMonth = now.get(android.icu.util.Calendar.MONTH) + 1
        val hYear = now.get(android.icu.util.Calendar.YEAR)
        val year = if (hMonth <= 9) hYear else hYear + 1
        val start = umalqura().apply {
            set(android.icu.util.Calendar.YEAR, year)
            set(android.icu.util.Calendar.MONTH, 8) // رمضان
            set(android.icu.util.Calendar.DAY_OF_MONTH, 1)
        }
        val daysInRamadan = start.getActualMaximum(android.icu.util.Calendar.DAY_OF_MONTH)
        val list = (1..daysInRamadan).map { day ->
            val cal = Calendar.getInstance(TimeZone.getTimeZone(city.timeZoneId)).apply {
                timeInMillis = start.timeInMillis + (day - 1) * 86400000L
                set(Calendar.HOUR_OF_DAY, 12); set(Calendar.MINUTE, 0)
            }
            val sched = AppSettings.schedule(context, city, cal)
            ImsakiaRow(
                weekday = weekdayNames[cal.get(Calendar.DAY_OF_WEEK) - 1],
                ramadanDay = day,
                gregorian = "${cal.get(Calendar.DAY_OF_MONTH)}/${cal.get(Calendar.MONTH) + 1}",
                fajr = PrayerTimeCalculator.formatMinutes(
                    sched.timesMinutes[PrayerKey.FAJR] ?: 0),
                maghrib = PrayerTimeCalculator.formatMinutes(
                    sched.timesMinutes[PrayerKey.MAGHRIB] ?: 0)
            )
        }
        year to list
    }
    val bookmarkPage = DataRepository.effectiveBookmarkPage(context, preferences) ?: 0

    LazyColumn(
        state = androidx.compose.runtime.saveable.rememberSaveable(key = "SectionsV38-list-1", saver = androidx.compose.foundation.lazy.LazyListState.Saver) { androidx.compose.foundation.lazy.LazyListState() },        modifier = Modifier.fillMaxSize().navigationBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("رمضان", style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary)
                    Text("سجل أيام الصيام (اضغط اليوم):",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items((1..30).toList()) { day ->
                            val done = ramPrefs.getBoolean("day_$day", false)
                            FilterChip(selected = done, onClick = {
                                ramPrefs.edit().putBoolean("day_$day", !done).apply()
                                refresh++
                            }, label = { Text(toArabicDigits(day)) })
                        }
                    }
                    if (refresh >= 0) Text(
                        "صمت ${toArabicDigits((1..30).count {
                            ramPrefs.getBoolean("day_$it", false) })} يومًا",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary)
                    Text(if (bookmarkPage == 0) "ختمة القرآن: لا صفحة محفوظة بعد — اضغط مطولًا على صفحة في المصحف لحفظها" else "ختمة القرآن: صفحتك المحفوظة " +
                        "${toArabicDigits(bookmarkPage)} من ٦٠٤ " +
                        "(${toArabicDigits(bookmarkPage * 100 / 604)}٪)",
                        style = MaterialTheme.typography.bodyMedium)
                    LinearProgressIndicator(
                        progress = { bookmarkPage / 604f },
                        modifier = Modifier.fillMaxWidth())
                    Text("دعاء الإفطار: ذَهَبَ الظَّمَأُ، وَابْتَلَّتِ الْعُرُوقُ، " +
                        "وَثَبَتَ الْأَجْرُ إِنْ شَاءَ اللَّهُ",
                        fontFamily = QuranFontFamily,
                        style = MaterialTheme.typography.bodyLarge)
                    Text("رواه أبو داود • التاريخ الهجري تقديري بأم القرى وقد يختلف بثبوت الشهر.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("لون الإمساكية:", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    themes.forEachIndexed { i, t ->
                        FilterChip(selected = themeIndex == i, onClick = {
                            themeIndex = i
                            ramPrefs.edit().putInt("imsakia_theme", i).apply()
                        }, label = { Text(t.first) })
                    }
                }
            }
        }
        item {
            Column(
                modifier = Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(theme.second)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("إمساكية رمضان لعام ${toArabicDigits(hijriYear)} هجريًا",
                    color = Color.White, fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.align(Alignment.CenterHorizontally))
                Text("📍 ${city.country} / ${city.name}",
                    color = theme.third,
                    modifier = Modifier.align(Alignment.CenterHorizontally))
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primary)
                    .padding(vertical = 8.dp)) {
                    listOf("المغرب", "الفجر", "الميلادي", "رمضان", "اليوم").forEach {
                        Text(it, color = Color.White, fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                }
                rows.forEach { row ->
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
                        listOf(row.maghrib, row.fajr, row.gregorian,
                            toArabicDigits(row.ramadanDay), row.weekday).forEach {
                            Text(it, color = Color.White,
                                modifier = Modifier.weight(1f),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        }
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp)
                        .background(Color.White.copy(alpha = 0.25f)))
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly) {
                Button(onClick = {
                    shareText(context, imsakiaText(city, hijriYear, rows),
                        "إمساكية رمضان من محراب")
                }) { Text("مشاركة") }
                Button(onClick = { printImsakia(context, city, hijriYear, rows) }) {
                    Text("طباعة")
                }
                Button(onClick = { saveImsakiaPdf(context, city, hijriYear, rows) }) {
                    Text("PDF")
                }
            }
        }
    }
}

private fun imsakiaText(city: CityConfig, year: Int, rows: List<ImsakiaRow>): String =
    buildString {
        appendLine("إمساكية رمضان $year هـ — ${city.country} / ${city.name}")
        appendLine("اليوم | رمضان | الميلادي | الفجر | المغرب")
        rows.forEach {
            appendLine("${it.weekday} | ${it.ramadanDay} | ${it.gregorian} | ${it.fajr} | ${it.maghrib}")
        }
        appendLine("— محراب")
    }

private fun shareText(context: Context, text: String, title: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, title))
}

private fun buildImsakiaPdf(city: CityConfig, year: Int, rows: List<ImsakiaRow>): PdfDocument {
    val doc = PdfDocument()
    val paint = Paint().apply { textSize = 13f; isAntiAlias = true }
    val titlePaint = Paint().apply {
        textSize = 18f; isFakeBoldText = true; isAntiAlias = true
    }
    val perPage = 30
    rows.chunked(perPage).forEachIndexed { pageIndex, pageRows ->
        val page = doc.startPage(
            PdfDocument.PageInfo.Builder(595, 842, pageIndex + 1).create())
        val canvas = page.canvas
        var y = 60f
        canvas.drawText("Imsakia Ramadan $year AH - ${city.name}", 40f, y, titlePaint)
        y += 30f
        canvas.drawText("Day        Ramadan   Gregorian   Fajr    Maghrib", 40f, y, paint)
        y += 10f
        canvas.drawLine(40f, y, 555f, y, paint); y += 24f
        pageRows.forEach { row ->
            canvas.drawText(
                "${row.ramadanDay}          ${row.gregorian}        ${row.fajr}   ${row.maghrib}",
                40f, y, paint)
            y += 24f
        }
        doc.finishPage(page)
    }
    return doc
}

private fun saveImsakiaPdf(context: Context, city: CityConfig, year: Int, rows: List<ImsakiaRow>) {
    val fileName = "imsakia-ramadan-$year.pdf"
    try {
        val doc = buildImsakiaPdf(city, year, rows)
        if (Build.VERSION.SDK_INT >= 29) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
            }
            val uri = context.contentResolver.insert(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("no uri")
            context.contentResolver.openOutputStream(uri)?.use { doc.writeTo(it) }
            Toast.makeText(context, "حُفظت الإمساكية PDF في التنزيلات",
                Toast.LENGTH_LONG).show()
        } else {
            val file = File(context.cacheDir, fileName)
            FileOutputStream(file).use { doc.writeTo(it) }
            val uri = FileProvider.getUriForFile(
                context, context.packageName + ".fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"; putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "حفظ/مشاركة الإمساكية PDF"))
        }
        doc.close()
    } catch (e: Exception) {
        Toast.makeText(context, "تعذر حفظ PDF: ${e.message}", Toast.LENGTH_LONG).show()
    }
}

private fun printImsakia(context: Context, city: CityConfig, year: Int, rows: List<ImsakiaRow>) {
    val manager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
    val adapter = object : PrintDocumentAdapter() {
        override fun onLayout(
            old: PrintAttributes?, new: PrintAttributes?,
            signal: CancellationSignal?, callback: LayoutResultCallback?, extras: Bundle?
        ) {
            callback?.onLayoutFinished(
                PrintDocumentInfo.Builder("imsakia-ramadan-$year.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1).build(), true)
        }
        override fun onWrite(
            pages: Array<out PageRange>?, destination: ParcelFileDescriptor?,
            signal: CancellationSignal?, callback: WriteResultCallback?
        ) {
            try {
                val doc = buildImsakiaPdf(city, year, rows)
                FileOutputStream(destination!!.fileDescriptor).use { doc.writeTo(it) }
                doc.close()
                callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            } catch (e: Exception) {
                callback?.onWriteFailed(e.message)
            }
        }
    }
    manager.print("إمساكية رمضان $year", adapter, PrintAttributes.Builder().build())
}

/* ---------------- حاسبة الزكاة بثلاثة تبويبات ---------------- */

@Composable
fun ZakatScreenV38() {
    var tab by remember { mutableIntStateOf(0) }
    var currency by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("ريال سعودي") }
    val currencies = listOf("ريال سعودي", "جنيه مصري", "درهم إماراتي",
        "دينار كويتي", "ريال قطري", "دولار", "يورو")
    LazyColumn(
        state = androidx.compose.runtime.saveable.rememberSaveable(key = "SectionsV38-list-2", saver = androidx.compose.foundation.lazy.LazyListState.Saver) { androidx.compose.foundation.lazy.LazyListState() },        modifier = Modifier.fillMaxSize().navigationBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()) {
                listOf("زكاة المال 💰", "زكاة الأنعام 🐑", "زكاة الثمار 🌱")
                    .forEachIndexed { i, label ->
                        FilterChip(selected = tab == i, onClick = { tab = i },
                            label = { Text(label) }, modifier = Modifier.weight(1f))
                    }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("اختيار عملة حساب الزكاة",
                    style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(currencies) { c ->
                        FilterChip(selected = currency == c,
                            onClick = { currency = c }, label = { Text(c) })
                    }
                }
            }
        }
        item {
            when (tab) {
                0 -> ZakatMoney(currency)
                1 -> ZakatAnimals()
                else -> ZakatCrops(currency)
            }
        }
    }
}

@Composable
private fun NumField(label: String, value: String, onChange: (String) -> Unit,
                     modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.filter { ch -> ch.isDigit() || ch == '.' }) },
        label = { Text(label) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
private fun ZakatMoney(currency: String) {
    var money by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    var goldGrams by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    var goldPrice by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    var silverGrams by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    var silverPrice by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    var debts by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    val total = (money.toDoubleOrNull() ?: 0.0) +
        (goldGrams.toDoubleOrNull() ?: 0.0) * (goldPrice.toDoubleOrNull() ?: 0.0) +
        (silverGrams.toDoubleOrNull() ?: 0.0) * (silverPrice.toDoubleOrNull() ?: 0.0) -
        (debts.toDoubleOrNull() ?: 0.0)
    val nisab = 85 * (goldPrice.toDoubleOrNull() ?: 0.0)
    NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("زكاة المال", style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary)
            NumField("المال النقدي ($currency)", money, { money = it })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("ذهب (غرام)", goldGrams, { goldGrams = it }, Modifier.weight(1f))
                NumField("سعر غرام الذهب", goldPrice, { goldPrice = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("فضة (غرام)", silverGrams, { silverGrams = it }, Modifier.weight(1f))
                NumField("سعر غرام الفضة", silverPrice, { silverPrice = it }, Modifier.weight(1f))
            }
            NumField("ديون عليك تُخصم", debts, { debts = it })
            Text("النصاب: ذهب ٨٥ غرامًا • فضة ٥٩٥ غرامًا" +
                if (nisab > 0) " • نصاب المال بسعر الذهب: ${nisab.toLong()} $currency" else "",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                when {
                    total <= 0 -> "أدخل مالك لحساب الزكاة."
                    nisab <= 0 -> "أدخل سعر غرام الذهب لمعرفة النصاب قبل حساب الزكاة."
                    total < nisab -> "لم يبلغ مالك النصاب، فلا زكاة فيه."
                    else -> "زكاتك (٢.٥٪): ${(total * 0.025).toLong()} $currency"
                },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary)
            Text("تجب الزكاة عند بلوغ النصاب وحولان حول هجري كامل على المال.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun camelZakat(n: Int): String = when {
    n < 5 -> "لا زكاة (النصاب ٥)"
    n in 5..9 -> "شاة واحدة"
    n in 10..14 -> "شاتان"
    n in 15..19 -> "٣ شياه"
    n in 20..24 -> "٤ شياه"
    n in 25..35 -> "بنت مخاض (أنثى أتمت سنة)"
    n in 36..45 -> "بنت لبون (أتمت سنتين)"
    n in 46..60 -> "حِقّة (أتمت ثلاث سنين)"
    n in 61..75 -> "جذعة (أتمت أربع سنين)"
    n in 76..90 -> "بنتا لبون"
    n in 91..120 -> "حِقّتان"
    else -> "في كل أربعين بنت لبون، وفي كل خمسين حِقّة"
}

private fun cowZakat(n: Int): String = when {
    n < 30 -> "لا زكاة (النصاب ٣٠)"
    n in 30..39 -> "تبيع أو تبيعة (أتم سنة)"
    n in 40..59 -> "مسنّة (أتمت سنتين)"
    n in 60..69 -> "تبيعان"
    else -> "في كل ثلاثين تبيع، وفي كل أربعين مسنّة"
}

private fun sheepZakat(n: Int): String = when {
    n < 40 -> "لا زكاة (النصاب ٤٠)"
    n in 40..120 -> "شاة واحدة"
    n in 121..200 -> "شاتان"
    n in 201..300 -> "٣ شياه"
    else -> "${(n - 1) / 100 + 1} شياه (في كل مائة شاة)"
}

@Composable
private fun ZakatAnimals() {
    var camels by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    var cows by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    var sheep by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("زكاة الأنعام", style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary)
            Text("نصاب الإبل (٥) رؤوس - نصاب البقر (٣٠) رأسًا - نصاب الغنم (٤٠) رأسًا",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary)
            Text("يشترط لزكاة الأنعام أن تكون سائمة ترعى في المراعي الطبيعية دون كلفة، " +
                "وأن يحول عليها عام كامل بعد بلوغها النصاب، وألا تكون عاملة بحيث توفر دخلًا " +
                "لصاحبها، وإلا تعتبر من عروض التجارة.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            NumField("عدد الإبل 🐪", camels, { camels = it })
            Text("زكاة الإبل: " + camelZakat(camels.toIntOrNull() ?: 0),
                fontWeight = FontWeight.Bold)
            NumField("عدد البقر 🐄", cows, { cows = it })
            Text("زكاة البقر: " + cowZakat(cows.toIntOrNull() ?: 0),
                fontWeight = FontWeight.Bold)
            NumField("عدد الأغنام 🐑", sheep, { sheep = it })
            Text("زكاة الغنم: " + sheepZakat(sheep.toIntOrNull() ?: 0),
                fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ZakatCrops(currency: String) {
    var cropType by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    var weightKg by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    var withMachine by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(true) }
    var pricePerKg by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    val weight = weightKg.toDoubleOrNull() ?: 0.0
    val rate = if (withMachine) 0.05 else 0.10
    val zakatKg = if (weight >= 615) weight * rate else 0.0
    NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("زكاة الثمار والزروع", style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary)
            Text("نصاب زكاة الزروع والثمار يبدأ من (٦١٥) كيلو جرام تقريبًا.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary)
            OutlinedTextField(value = cropType, onValueChange = { cropType = it },
                label = { Text("نوع الزرع") }, singleLine = true,
                modifier = Modifier.fillMaxWidth())
            NumField("وزن الزرع (بالكيلو جرام)", weightKg, { weightKg = it })
            Text("نوع السقي", style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = withMachine, onClick = { withMachine = true },
                    label = { Text("سقي بآلة (٥٪)") })
                FilterChip(selected = !withMachine, onClick = { withMachine = false },
                    label = { Text("سقي بدون آلة (١٠٪)") })
            }
            NumField("سعر الكيلو ($currency) — إن أردت قيمة زكاتك ماديًا",
                pricePerKg, { pricePerKg = it })
            Text(
                if (weight < 615) "لم يبلغ المحصول النصاب (٦١٥ كجم تقريبًا)، فلا زكاة فيه."
                else "زكاتك: ${"%.1f".format(zakatKg)} كجم من ${cropType.ifBlank { "المحصول" }}" +
                    ((pricePerKg.toDoubleOrNull() ?: 0.0).let {
                        if (it > 0) " = ${(zakatKg * it).toLong()} $currency" else ""
                    }),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary)
        }
    }
}

/* ---------------- تقويم هجري/ميلادي مزدوج ---------------- */

private val hijriEvents: Map<Pair<Int, Int>, String> = mapOf(
    (1 to 1) to "١ محرم: رأس السنة الهجرية، بداية العام الهجري الجديد.",
    (1 to 10) to "١٠ محرم: يوم عاشوراء، يُستحب صيامه؛ صامه النبي ﷺ وأمر بصيامه (متفق عليه).",
    (3 to 12) to "١٢ ربيع الأول: المشهور عند كثيرين أنه يوم المولد النبوي، وقد اختلف العلماء في تعيين اليوم وفي حكم تخصيصه باحتفال.",
    (7 to 27) to "٢٧ رجب: المشهور أنه ليلة الإسراء والمعراج، وقد اختلف العلماء في تعيين تاريخها.",
    (9 to 1) to "١ رمضان: بداية شهر الصيام.",
    (9 to 17) to "١٧ رمضان: المشهور أن غزوة بدر الكبرى كانت فيه في السنة الثانية للهجرة.",
    (9 to 21) to "٢١ رمضان: بداية العشر الأواخر من رمضان، وفيها ليلة القدر.",
    (10 to 1) to "١ شوال: عيد الفطر المبارك.",
    (12 to 9) to "٩ ذو الحجة: يوم عرفة، يُستحب صيامه لغير الحاج؛ يكفّر سنة ماضية وسنة باقية (رواه مسلم).",
    (12 to 10) to "١٠ ذو الحجة: عيد الأضحى المبارك.",
    (12 to 11) to "١١ ذو الحجة: أول أيام التشريق.",
    (12 to 12) to "١٢ ذو الحجة: ثاني أيام التشريق.",
    (12 to 13) to "١٣ ذو الحجة: ثالث أيام التشريق."
)

@Composable
fun DualCalendarScreen() {
    val context = LocalContext.current
    var hijriTab by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(true) }
    var monthOffset by remember { mutableIntStateOf(0) }
    val todayMillis = remember { noonMillis(System.currentTimeMillis()) }
    var selectedMillis by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<Long?>(todayMillis) }

    // أيام الشهر المعروض كتواريخ ميلادية (منتصف النهار)
    val (title, days) = remember(hijriTab, monthOffset) {
        if (hijriTab) {
            val cal = umalqura().apply {
                add(android.icu.util.Calendar.MONTH, monthOffset)
                set(android.icu.util.Calendar.DAY_OF_MONTH, 1)
            }
            val count = cal.getActualMaximum(android.icu.util.Calendar.DAY_OF_MONTH)
            val first = noonMillis(cal.timeInMillis)
            val t = hijriMonths[cal.get(android.icu.util.Calendar.MONTH)] + " " +
                toArabicDigits(cal.get(android.icu.util.Calendar.YEAR)) + " هـ"
            t to (0 until count).map { first + it * 86400000L }
        } else {
            val cal = Calendar.getInstance().apply {
                add(Calendar.MONTH, monthOffset)
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 12); set(Calendar.MINUTE, 0)
            }
            val count = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            val t = gregMonths[cal.get(Calendar.MONTH)] + " " +
                toArabicDigits(cal.get(Calendar.YEAR)) + " م"
            t to (0 until count).map { noonMillis(cal.timeInMillis) + it * 86400000L }
        }
    }
    val firstWeekday = remember(days) {
        Calendar.getInstance().apply { timeInMillis = days.first() }
            .get(Calendar.DAY_OF_WEEK) - 1 // 0 = الأحد
    }

    LazyColumn(
        state = androidx.compose.runtime.saveable.rememberSaveable(key = "SectionsV38-list-3", saver = androidx.compose.foundation.lazy.LazyListState.Saver) { androidx.compose.foundation.lazy.LazyListState() },        modifier = Modifier.fillMaxSize().navigationBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()) {
                FilterChip(selected = hijriTab,
                    onClick = { hijriTab = true; monthOffset = 0 },
                    label = { Text("هجري") }, modifier = Modifier.weight(1f))
                FilterChip(selected = !hijriTab,
                    onClick = { hijriTab = false; monthOffset = 0 },
                    label = { Text("ميلادي") }, modifier = Modifier.weight(1f))
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { monthOffset-- }) { Text("الشهر السابق") }
                Text(title, style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary)
                TextButton(onClick = { monthOffset++ }) { Text("الشهر التالي") }
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("أحد", "اثنين", "ثلاثاء", "أربعاء", "خميس", "جمعة", "سبت")
                    .forEach {
                        Text(it, modifier = Modifier.weight(1f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
            }
        }
        item {
            val cells: List<Long?> = List(firstWeekday) { null } + days
            LazyVerticalGrid(
                state = androidx.compose.runtime.saveable.rememberSaveable(key = "SectionsV38-grid-1", saver = androidx.compose.foundation.lazy.grid.LazyGridState.Saver) { androidx.compose.foundation.lazy.grid.LazyGridState() },                columns = GridCells.Fixed(7),
                modifier = Modifier.fillMaxWidth().height(392.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                items(cells) { millis ->
                    if (millis == null) {
                        Box(Modifier.height(58.dp))
                    } else {
                        val greg = Calendar.getInstance().apply { timeInMillis = millis }
                        val hij = umalqura().apply { timeInMillis = millis }
                        val gDay = greg.get(Calendar.DAY_OF_MONTH)
                        val hDay = hij.get(android.icu.util.Calendar.DAY_OF_MONTH)
                        val isToday = millis == todayMillis
                        val isSelected = selectedMillis == millis
                        Box(
                            modifier = Modifier.height(58.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(when {
                                    isToday -> MaterialTheme.colorScheme.primary
                                    isSelected -> MaterialTheme.colorScheme.primaryContainer
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                })
                                .border(
                                    width = if (isSelected) 2.dp else 0.dp,
                                    color = Color(0xFFC9A227),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { selectedMillis = millis }
                                .padding(3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(toArabicDigits(if (hijriTab) hDay else gDay),
                                    fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 18.sp,
                                    color = if (isToday)
                                        MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface)
                                Text(toArabicDigits(if (hijriTab) gDay else hDay),
                                    fontSize = 11.sp, lineHeight = 13.sp,
                                    color = if (isToday)
                                        MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            Text("الرقم الكبير ${if (hijriTab) "هجري" else "ميلادي"} والصغير " +
                "${if (hijriTab) "ميلادي" else "هجري"} • الأخضر اليوم الحالي • الذهبي اليوم المختار",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            val millis = selectedMillis ?: todayMillis
            val hij = umalqura().apply { timeInMillis = millis }
            val greg = Calendar.getInstance().apply { timeInMillis = millis }
            val hDay = hij.get(android.icu.util.Calendar.DAY_OF_MONTH)
            val hMonth = hij.get(android.icu.util.Calendar.MONTH) + 1
            val event = hijriEvents[hMonth to hDay]
            val dateLine = "${weekdayNames[greg.get(Calendar.DAY_OF_WEEK) - 1]} " +
                "${toArabicDigits(hDay)} ${hijriMonths[hMonth - 1]} " +
                "${toArabicDigits(hij.get(android.icu.util.Calendar.YEAR))} هـ • " +
                "${toArabicDigits(greg.get(Calendar.DAY_OF_MONTH))} " +
                "${gregMonths[greg.get(Calendar.MONTH)]} " +
                "${toArabicDigits(greg.get(Calendar.YEAR))} م"
            NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("حدث في مثل هذا اليوم",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold)
                    Text(dateLine, style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(event ?: "لا حدث مسجل عندنا في هذا اليوم.",
                        style = MaterialTheme.typography.bodyLarge)
                    Button(onClick = {
                        shareText(context,
                            "حدث في مثل هذا اليوم\n$dateLine\n" +
                                (event ?: "لا حدث مسجل عندنا في هذا اليوم.") +
                                "\n— محراب",
                            "مشاركة من محراب")
                    }) { Text("مشاركة البطاقة") }
                    Text("التواريخ الهجرية بأم القرى وقد تختلف بثبوت الشهر في بلدك.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

private fun noonMillis(millis: Long): Long =
    Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 12); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
