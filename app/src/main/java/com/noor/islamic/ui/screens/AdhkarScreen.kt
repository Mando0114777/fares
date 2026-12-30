package com.noor.islamic.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import com.noor.islamic.R
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.noor.islamic.data.DataRepository
import com.noor.islamic.ui.components.NoorSurfaceCard
import com.noor.islamic.ui.components.toArabicDigits
import com.noor.islamic.ui.theme.LocalNoorColors
import com.noor.islamic.ui.theme.QuranFontFamily

@Composable
fun AdhkarScreen(section: String? = null, onBack: () -> Unit = {}) {
    val context = LocalContext.current
    val adhkarCategories = remember { DataRepository.adhkar(context) }
    val extra = LocalNoorColors.current
    val haptic = LocalHapticFeedback.current
    var selectedCategoryId by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<String?>(null) }
    var adhkarQuery by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    var showTasbih by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(section == "tasbih") }
    var showAsma by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(section == "asma") }
    var showDuas by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(section == "duas") }
    var showRuqyah by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(section == "ruqyah") }
    var showKids by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(section == "kids") }
    var showHisn by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    val ruqyah by androidx.compose.runtime.produceState<List<List<String>>>(emptyList()) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val arr = org.json.JSONArray(
            context.assets.open("ruqyah.json").bufferedReader().use { it.readText() }
        )
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            listOf(
                o.getString("cat"), o.getString("title"),
                o.getString("text"), o.getString("source")
            )
        }
        }
    }
    var duaQuery by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    val duas by androidx.compose.runtime.produceState<List<List<String>>>(emptyList()) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val arr = org.json.JSONArray(
            context.assets.open("duas.json").bufferedReader().use { it.readText() }
        )
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            listOf(o.getString("cat"), o.getString("text"), o.getString("source"), o.optString("audio"))
        }
        }
    }
    var asmaQuery by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    val asma by androidx.compose.runtime.produceState<List<Triple<Int, String, String>>>(emptyList()) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val arr = org.json.JSONArray(
            context.assets.open("asma.json").bufferedReader().use { it.readText() }
        )
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Triple(o.getInt("n"), o.getString("name"), o.getString("meaning"))
        }
        }
    }
    val dhikrCounts = remember { mutableStateMapOf<String, Int>() }
    val wirdPrefs = remember {
        context.getSharedPreferences("wird", android.content.Context.MODE_PRIVATE)
    }
    val wirdTodayKey = remember {
        "wird_" + java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            .format(java.util.Date())
    }
    var wirdTarget by remember {
        mutableStateOf(wirdPrefs.getInt("wird_target", 100))
    }
    var wirdCount by remember {
        mutableStateOf(wirdPrefs.getInt(wirdTodayKey, 0))
    }
    var wirdPhrase by remember {
        mutableStateOf(wirdPrefs.getString("wird_phrase", "سُبْحَانَ اللهِ وَبِحَمْدِهِ") ?: "سُبْحَانَ اللهِ وَبِحَمْدِهِ")
    }


    // رجوع التلفون داخل الأذكار: من السبحة/الباب/حصن المسلم خطوة للخلف
    BackHandler(
        enabled = section == null &&
            (showTasbih || showHisn || selectedCategoryId != null)
    ) {
        when {
            showTasbih -> showTasbih = false
            selectedCategoryId != null -> selectedCategoryId = null
            else -> { showHisn = false; adhkarQuery = "" }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
            val category = adhkarCategories.firstOrNull { it.id == selectedCategoryId }

            LazyColumn(
                state = androidx.compose.runtime.saveable.rememberSaveable(key = "AdhkarScreen-list-1", saver = androidx.compose.foundation.lazy.LazyListState.Saver) { androidx.compose.foundation.lazy.LazyListState() },                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (section == null && category == null && !showTasbih && !showHisn) {
                    item {
                        // ورد الأذكار بالتاريخين وهدف يومي قابل للتحديد
                        val hijriCal = remember {
                            android.icu.util.IslamicCalendar(
                                android.icu.util.ULocale("ar@calendar=islamic-umalqura"))
                        }
                        val hijriMonthsNames = listOf(
                            "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى",
                            "جمادى الآخرة", "رجب", "شعبان", "رمضان", "شوال",
                            "ذو القعدة", "ذو الحجة")
                        val weekdayNamesAr = listOf(
                            "الأحد", "الاثنين", "الثلاثاء", "الأربعاء",
                            "الخميس", "الجمعة", "السبت")
                        val gregCal = java.util.Calendar.getInstance()
                        NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("ورد الأذكار",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold)
                                Text(
                                    weekdayNamesAr[gregCal.get(java.util.Calendar.DAY_OF_WEEK) - 1] +
                                        " " + toArabicDigits(gregCal.get(java.util.Calendar.DAY_OF_MONTH)) +
                                        " " + listOf("يناير","فبراير","مارس","أبريل","مايو","يونيو",
                                            "يوليو","أغسطس","سبتمبر","أكتوبر","نوفمبر","ديسمبر")[
                                            gregCal.get(java.util.Calendar.MONTH)] +
                                        " - " + toArabicDigits(
                                            hijriCal.get(android.icu.util.Calendar.DAY_OF_MONTH)) +
                                        " " + hijriMonthsNames[
                                            hijriCal.get(android.icu.util.Calendar.MONTH)],
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(wirdPhrase, fontFamily = QuranFontFamily,
                                    fontSize = 22.sp,
                                    color = MaterialTheme.colorScheme.primary)
                                androidx.compose.material3.LinearProgressIndicator(
                                    progress = {
                                        if (wirdTarget > 0)
                                            (wirdCount.toFloat() / wirdTarget).coerceIn(0f, 1f)
                                        else 0f
                                    },
                                    modifier = Modifier.fillMaxWidth())
                                Text(
                                    "أنجزت " + toArabicDigits(wirdCount) + " من " +
                                        toArabicDigits(wirdTarget) +
                                        if (wirdCount >= wirdTarget) " — تم ورد اليوم ✓" else "",
                                    style = MaterialTheme.typography.labelMedium)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = {
                                        haptic.performHapticFeedback(
                                            HapticFeedbackType.TextHandleMove)
                                        wirdCount++
                                        wirdPrefs.edit().putInt(wirdTodayKey, wirdCount).apply()
                                    }, shape = RoundedCornerShape(12.dp)) {
                                        Text("سبّح وعدّ")
                                    }
                                    IconButton(onClick = {
                                        wirdCount = 0
                                        wirdPrefs.edit().putInt(wirdTodayKey, 0).apply()
                                    }) {
                                        Icon(Icons.Rounded.Refresh,
                                            contentDescription = "إعادة ورد اليوم")
                                    }
                                }
                                Text("تحديد ورد الذكر والهدف اليومي:",
                                    style = MaterialTheme.typography.labelMedium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(listOf(
                                        "سُبْحَانَ اللهِ وَبِحَمْدِهِ", "أَسْتَغْفِرُ الله",
                                        "لَا إِلَهَ إِلَّا الله",
                                        "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ وَعَلَى آلِ مُحَمَّد")) { phrase ->
                                        FilterChip(selected = wirdPhrase == phrase,
                                            onClick = {
                                                wirdPhrase = phrase
                                                wirdPrefs.edit()
                                                    .putString("wird_phrase", phrase).apply()
                                            },
                                            label = { Text(phrase, fontFamily = QuranFontFamily) })
                                    }
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(listOf(33, 100, 300, 500, 1000)) { t ->
                                        FilterChip(selected = wirdTarget == t,
                                            onClick = {
                                                wirdTarget = t
                                                wirdPrefs.edit()
                                                    .putInt("wird_target", t).apply()
                                            },
                                            label = { Text("هدف " + toArabicDigits(t)) })
                                    }
                                }
                            }
                        }
                    }
                    item {
                        // بطاقات مصورة للأبواب الرئيسية بلا إعلانات
                        val featured = listOf(
                            Triple("أذكار الصباح", "🌅", "أذكار الصباح"),
                            Triple("أذكار المساء", "🌙", "أذكار المساء"),
                            Triple("أذكار النوم", "🛏", "أذكار النوم"),
                            Triple("أذكار الاستيقاظ", "⏰", "أذكار الاستيقاظ من النوم"),
                            Triple("أذكار بعد الصلاة", "🕌", "الأذكار بعد السلام من الصلاة"),
                            Triple("كنوز", "💎", "التسبيح، التحميد، التهليل، التكبير"),
                            Triple("حصن المسلم", "🛡", "hisn"),
                            Triple("تسبيح", "🔢", "tasbih")
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            featured.chunked(3).forEach { rowItems ->
                                Row(modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    rowItems.forEach { (label, emoji, target) ->
                                        NoorSurfaceCard(
                                            modifier = Modifier.weight(1f).clickable {
                                                when (target) {
                                                    "tasbih" -> { showTasbih = true; showHisn = false }
                                                    "hisn" -> { showHisn = true; adhkarQuery = "" }
                                                    else -> selectedCategoryId =
                                                        adhkarCategories.firstOrNull {
                                                            it.title == target
                                                        }?.id
                                                }
                                            }) {
                                            Column(
                                                modifier = Modifier.padding(12.dp)
                                                    .fillMaxWidth(),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(emoji, fontSize = 30.sp)
                                                Text(label,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                    repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                }
                if (section == null && category == null && !showTasbih) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    if (showHisn) "حصن المسلم" else "أبواب الأذكار",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                if (showHisn) {
                                    Button(
                                        onClick = { showHisn = false; adhkarQuery = "" },
                                        shape = RoundedCornerShape(12.dp)
                                    ) { Text("رجوع للأذكار") }
                                }
                            }
                            Text(
                                toArabicDigits(adhkarCategories.size) + " بابًا • اضغط أي باب لفتح أذكاره",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            androidx.compose.material3.OutlinedTextField(
                                value = adhkarQuery, onValueChange = { adhkarQuery = it },
                                modifier = Modifier.fillMaxWidth(), singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                placeholder = { Text("ابحث في أبواب الأذكار...") }
                            )
                        }
                    }
                    val shownCategories = adhkarCategories.filter {
                        adhkarQuery.isBlank() || it.title.contains(adhkarQuery.trim())
                    }
                    items(shownCategories.chunked(2), key = { it.first().id }) { rowCats ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowCats.forEach { cat ->
                                NoorSurfaceCard(
                                    modifier = Modifier.weight(1f)
                                        .clickable { selectedCategoryId = cat.id }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            cat.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            toArabicDigits(cat.items.size) + " ذكرًا",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = extra.gold
                                        )
                                    }
                                }
                            }
                            if (rowCats.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
                if (section == null && category != null) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                category.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { selectedCategoryId = null },
                                shape = RoundedCornerShape(12.dp)
                            ) { Text("كل الأبواب") }
                        }
                    }
                }

                if (showTasbih) {
                    if (section == null) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "المسبحة الإلكترونية",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = { showTasbih = false },
                                    shape = RoundedCornerShape(12.dp)
                                ) { Text("رجوع للأذكار") }
                            }
                        }
                    }
                    item { TasbihCard(onBack = if (section == "tasbih") onBack else ({ showTasbih = false })) }
                }
                if (showAsma) {
                    item {
                        androidx.compose.material3.OutlinedTextField(
                            value = asmaQuery, onValueChange = { asmaQuery = it },
                            modifier = Modifier.fillMaxWidth(), singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            placeholder = { Text("ابحث في أسماء الله الحسنى...") }
                        )
                    }
                    items(
                        asma.filter {
                            asmaQuery.isBlank() || it.second.contains(asmaQuery.trim()) ||
                                it.third.contains(asmaQuery.trim())
                        },
                        key = { it.first }
                    ) { (num, name, meaning) ->
                        var count by remember(num) { mutableStateOf(0) }
                        NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    toArabicDigits(num) + ". " + name,
                                    fontFamily = QuranFontFamily,
                                    fontSize = 24.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    meaning,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = {
                                        haptic.performHapticFeedback(
                                            HapticFeedbackType.TextHandleMove
                                        )
                                        count++
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("ردد الاسم: " + toArabicDigits(count))
                                }
                            }
                        }
                    }
                }

                if (showDuas) {
                    item {
                        androidx.compose.material3.OutlinedTextField(
                            value = duaQuery, onValueChange = { duaQuery = it },
                            modifier = Modifier.fillMaxWidth(), singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            placeholder = { Text("ابحث في الأدعية المأثورة...") }
                        )
                    }
                    items(
                        duas.filter {
                            duaQuery.isBlank() || it[0].contains(duaQuery.trim()) ||
                                it[1].contains(duaQuery.trim())
                        },
                        key = { it[1] }
                    ) { dua ->
                        val cat = dua[0]; val text = dua[1]
                        val source = dua[2]; val audioName = dua[3]
                        NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    cat,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text, fontFamily = QuranFontFamily,
                                    fontSize = 19.sp, lineHeight = 36.sp
                                )
                                Text(
                                    "المصدر: " + source,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            val clip = context.getSystemService(
                                                android.content.Context.CLIPBOARD_SERVICE
                                            ) as android.content.ClipboardManager
                                            clip.setPrimaryClip(
                                                android.content.ClipData.newPlainText(
                                                    "محراب", text + "\n" + source +
                                                        " — محراب"
                                                )
                                            )
                                            android.widget.Toast.makeText(
                                                context, "تم النسخ",
                                                android.widget.Toast.LENGTH_SHORT
                                            ).show()
                                        },
                                        shape = RoundedCornerShape(12.dp)
                                    ) { Text("نسخ") }
                                    Button(
                                        onClick = {
                                            val share = android.content.Intent(
                                                android.content.Intent.ACTION_SEND
                                            ).apply {
                                                type = "text/plain"
                                                putExtra(
                                                    android.content.Intent.EXTRA_TEXT,
                                                    text + "\n" + source + " — محراب"
                                                )
                                            }
                                            context.startActivity(
                                                android.content.Intent.createChooser(
                                                    share, "مشاركة من محراب"
                                                )
                                            )
                                        },
                                        shape = RoundedCornerShape(12.dp)
                                    ) { Text("مشاركة") }
                                }
                            }
                        }
                    }
                }
                if (showRuqyah) {
                    items(ruqyah, key = { it[1] }) { item ->
                        var count by remember(item[1]) { mutableStateOf(0) }
                        NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    item[0] + " • " + item[1],
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    item[2], fontFamily = QuranFontFamily,
                                    fontSize = 20.sp, lineHeight = 40.sp
                                )
                                Text(
                                    "المصدر: " + item[3],
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            haptic.performHapticFeedback(
                                                HapticFeedbackType.TextHandleMove
                                            )
                                            count++
                                        },
                                        shape = RoundedCornerShape(12.dp)
                                    ) { Text("كرر: " + toArabicDigits(count)) }
                                    Button(
                                        onClick = {
                                            val clip = context.getSystemService(
                                                android.content.Context.CLIPBOARD_SERVICE
                                            ) as android.content.ClipboardManager
                                            clip.setPrimaryClip(
                                                android.content.ClipData.newPlainText(
                                                    "محراب",
                                                    item[2] + "\n" + item[3] + " — محراب"
                                                )
                                            )
                                            android.widget.Toast.makeText(
                                                context, "تم النسخ",
                                                android.widget.Toast.LENGTH_SHORT
                                            ).show()
                                        },
                                        shape = RoundedCornerShape(12.dp)
                                    ) { Text("نسخ") }
                                    Button(
                                        onClick = {
                                            // صوت الرقية الشرعية بس (بطلب أحمد): الفاتحة
                                            // والكرسي وخواتيم البقرة والمعوذات آية آية
                                            val refs = listOf(
                                                1 to 1, 1 to 2, 1 to 3, 1 to 4, 1 to 5,
                                                1 to 6, 1 to 7, 2 to 255, 2 to 285, 2 to 286,
                                                112 to 1, 112 to 2, 112 to 3, 112 to 4,
                                                113 to 1, 113 to 2, 113 to 3, 113 to 4, 113 to 5,
                                                114 to 1, 114 to 2, 114 to 3, 114 to 4,
                                                114 to 5, 114 to 6
                                            )
                                            com.noor.islamic.audio.GlobalAudio.playQueue(
                                                context = context,
                                                sources = refs.map { (surah, ayah) ->
                                                    "android.resource://" + context.packageName +
                                                        "/raw/afasy_" + "%03d%03d".format(surah, ayah)
                                                },
                                                labels = refs.map { (surah, ayah) ->
                                                    "سورة " + toArabicDigits(surah) +
                                                        " آية " + toArabicDigits(ayah)
                                                },
                                                startIndex = 0,
                                                title = "الرقية الشرعية",
                                                reciter = "العفاسي",
                                                surahId = 1
                                            )
                                        },
                                        shape = RoundedCornerShape(12.dp)
                                    ) { Text("استمع للرقية") }
                                }
                            }
                        }
                    }
                }
                if (showKids) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
                                    .background(Brush.linearGradient(listOf(Color(0xFF2563EB), Color(0xFF7C3AED))))
                                    .padding(20.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Rounded.Star, contentDescription = null, tint = Color(0xFFFACC15), modifier = Modifier.size(30.dp))
                                        Text("ركن الأطفال المسلم", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Text("تعلّم الوضوء والصلاة بطريقة سهلة وممتعة!", color = Color(0xFFDBEAFE), fontSize = 15.sp)
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                listOf(
                                    Triple("تعليم الوضوء", "بالصور والخطوات", Icons.Rounded.WaterDrop),
                                    Triple("تعليم الصلاة", "خطوة بخطوة", Icons.Rounded.Mosque)
                                ).forEach { (title, sub, icon) ->
                                    Box(
                                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(24.dp))
                                            .background(Color.White)
                                            .border(1.5.dp, Color(0xFFBAE6FD), RoundedCornerShape(24.dp))
                                            .padding(vertical = 20.dp, horizontal = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(icon, contentDescription = title,
                                                tint = if (title.contains("الوضوء")) Color(0xFF0284C7) else Color(0xFFD97706),
                                                modifier = Modifier.size(52.dp))
                                            Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E3A8A))
                                            Text(sub, color = Color(0xFF94A3B8), fontSize = 13.sp)
                                        }
                                    }
                                }
                            }
                            var duaDone by remember { mutableStateOf(false) }
                            var quizAnswer by remember { mutableStateOf<Int?>(null) }
                            NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("دعاء الصباح للصغار", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0369A1))
                                    Text("«أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ.»",
                                        fontFamily = QuranFontFamily, fontSize = 20.sp, lineHeight = 36.sp)
                                    Button(
                                        onClick = { duaDone = true },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD4AF37), contentColor = Color(0xFF422006)),
                                        shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.size(6.dp))
                                        Text(if (duaDone) "أحسنت! كسبت نجمة" else "حفظت الدعاء", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("سؤال اليوم", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Color(0xFF6D28D9))
                                    Text("كم عدد أركان الإسلام؟", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(3, 5, 7).forEach { n ->
                                            val chosen = quizAnswer == n
                                            Box(
                                                modifier = Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                                                    .background(when {
                                                        chosen && n == 5 -> Color(0xFFBBF7D0)
                                                        chosen -> Color(0xFFFECACA)
                                                        else -> Color(0xFFF1F5F9)
                                                    })
                                                    .clickable { quizAnswer = n }
                                                    .padding(vertical = 12.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(toArabicDigits(n) + " أركان", fontWeight = FontWeight.Bold,
                                                    color = if (chosen && n == 5) Color(0xFF166534) else Color(0xFF334155))
                                            }
                                        }
                                    }
                                    if (quizAnswer != null) Text(
                                        if (quizAnswer == 5) "إجابة صحيحة! بارك الله فيك" else "حاول مرة أخرى يا بطل",
                                        color = if (quizAnswer == 5) Color(0xFF166534) else Color(0xFFB91C1C),
                                        fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    item {
                        var stars by remember { mutableStateOf(0) }
                        var pickedLetter by remember { mutableStateOf("") }
                        NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    "نجومي وتشجيعي",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    if (stars == 0) "كل ما تتعلم خطوة أو تقرأ سورة، دوس الزر واكسب نجمة!"
                                    else "أحسنت يا بطل! عندك " + toArabicDigits(stars) + " نجمة",
                                    fontSize = 20.sp, lineHeight = 32.sp
                                )
                                Text("★".repeat(stars.coerceAtMost(10)), fontSize = 28.sp)
                                Button(
                                    onClick = { if (stars < 10) stars++ },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("تعلمت خطوة جديدة") }
                                Text(
                                    "الحروف القرآنية — دوس أي حرف",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                listOf("ا ب ت ث ج ح خ", "د ذ ر ز س ش ص", "ض ط ظ ع غ ف ق", "ك ل م ن هـ و ي").forEach { row ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly
                                    ) {
                                        row.split(" ").forEach { letter ->
                                            Box(
                                                modifier = Modifier.size(44.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (pickedLetter == letter)
                                                            Color(0xFFE0B45C)
                                                        else Color(0xFFEFF6FF)
                                                    )
                                                    .clickable {
                                                        pickedLetter = letter
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    letter, fontSize = 22.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF14102E)
                                                )
                                            }
                                        }
                                    }
                                }
                                if (pickedLetter.isNotEmpty()) {
                                    Text(
                                        "حرف «" + pickedLetter + "» — ردده بصوت عالٍ، ودور عليه في سورة الفاتحة، واسمع الحروف كلها بالزر اللي تحت",
                                        fontSize = 19.sp, lineHeight = 30.sp
                                    )
                                }
                                Button(
                                    onClick = {
                                        com.noor.islamic.audio.GlobalAudio.playRawQueue(
                                            context = context,
                                            resIds = listOf(R.raw.kids_alphabet),
                                            labels = listOf("الحروف كلها"),
                                            title = "الحروف القرآنية",
                                            reciter = "تسجيل بشري"
                                        )
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("اسمع الحروف كلها") }
                                Text(
                                    "قصار السور — اقرأ وردد",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "اسمع السورة بصوت مشاري راشد العفاسي وردد معه، " +
                                        "الصوت يعمل دون إنترنت.",
                                    fontSize = 19.sp, lineHeight = 30.sp
                                )
                                // قصار السور صوتًا من ملفات العفاسي المضمّنة أوفلاين
                                // بمعرّفات الموارد مباشرة لا بروابط اسم، حتى تعمل دائمًا
                                listOf(
                                    Triple("الفاتحة", 1, listOf(
                                        R.raw.afasy_001001, R.raw.afasy_001002, R.raw.afasy_001003,
                                        R.raw.afasy_001004, R.raw.afasy_001005, R.raw.afasy_001006,
                                        R.raw.afasy_001007)),
                                    Triple("الإخلاص", 112, listOf(
                                        R.raw.afasy_112001, R.raw.afasy_112002,
                                        R.raw.afasy_112003, R.raw.afasy_112004)),
                                    Triple("الفلق", 113, listOf(
                                        R.raw.afasy_113001, R.raw.afasy_113002, R.raw.afasy_113003,
                                        R.raw.afasy_113004, R.raw.afasy_113005)),
                                    Triple("الناس", 114, listOf(
                                        R.raw.afasy_114001, R.raw.afasy_114002, R.raw.afasy_114003,
                                        R.raw.afasy_114004, R.raw.afasy_114005, R.raw.afasy_114006))
                                ).forEach { (name, surah, resIds) ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "سورة " + name,
                                            fontSize = 19.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Button(onClick = {
                                            com.noor.islamic.audio.GlobalAudio
                                                .playRawQueue(
                                                    context = context,
                                                    resIds = resIds,
                                                    labels = resIds.indices.map {
                                                        "آية " + (it + 1)
                                                    },
                                                    title = "سورة " + name,
                                                    reciter = "مشاري راشد العفاسي",
                                                    surahId = surah
                                                )
                                        }) { Text("استمع وردد") }
                                    }
                                }
                                TextButton(onClick = {
                                    com.noor.islamic.audio.GlobalAudio.close(context)
                                }) { Text("إيقاف الصوت") }
                                Text(
                                    "نشاط اليوم: صلِّ ركعتين مع بابا أو ماما، واقرأ سورة الإخلاص ثلاث مرات، ثم اكسب نجمة جديدة!",
                                    fontSize = 19.sp, lineHeight = 30.sp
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
                                Image(
                                    painter = painterResource(R.drawable.kids_wudu),
                                    contentDescription = "تعليم الوضوء بالصور",
                                    contentScale = ContentScale.FillWidth,
                                    modifier = Modifier.fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                )
                                Text(
                                    "تعليم الوضوء",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    "١- أقول بسم الله\n٢- أغسل يدي ثلاثًا\n٣- أتمضمض وأستنشق ثلاثًا\n٤- أغسل وجهي ثلاثًا\n٥- أغسل يدي إلى المرفقين ثلاثًا\n٦- أمسح رأسي وأذني\n٧- أغسل قدمي إلى الكعبين ثلاثًا\nثم أقول: أشهد أن لا إله إلا الله وحده لا شريك له، وأشهد أن محمدًا عبده ورسوله",
                                    fontFamily = QuranFontFamily,
                                    fontSize = 20.sp, lineHeight = 38.sp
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
                                Image(
                                    painter = painterResource(R.drawable.kids_prayer),
                                    contentDescription = "تعليم الصلاة بالصور",
                                    contentScale = ContentScale.FillWidth,
                                    modifier = Modifier.fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                )
                                Text(
                                    "تعليم الصلاة",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    "١- أقف وأقول الله أكبر\n٢- أقرأ سورة الفاتحة\n٣- أركع وأقول سبحان ربي العظيم\n٤- أقف وأقول سمع الله لمن حمده\n٥- أسجد وأقول سبحان ربي الأعلى\n٦- أجلس وأتشهد\n٧- أسلم يمينًا وشمالًا: السلام عليكم ورحمة الله",
                                    fontFamily = QuranFontFamily,
                                    fontSize = 20.sp, lineHeight = 38.sp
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
                                    "الحروف القرآنية",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    "ا ب ت ث ج ح خ د ذ ر ز س ش ص ض ط ظ ع غ ف ق ك ل م ن هـ و ي\nاقرأ كل حرف بصوت عالٍ، ثم ابحث عنه في سورة الفاتحة.",
                                    fontFamily = QuranFontFamily,
                                    fontSize = 20.sp, lineHeight = 38.sp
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
                                    "سور قصيرة للأطفال",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    "ابدأ بسورة الفاتحة، ثم الإخلاص والفلق والناس، وكرر كل آية ثلاث مرات مع المعلم أو الوالدين.",
                                    fontFamily = QuranFontFamily,
                                    fontSize = 20.sp, lineHeight = 38.sp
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
                                    "أذكار سهلة",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    "سبحان الله • الحمد لله • الله أكبر • لا إله إلا الله\nردد كل ذكر عشر مرات.",
                                    fontFamily = QuranFontFamily,
                                    fontSize = 20.sp, lineHeight = 38.sp
                                )
                                Button(
                                    onClick = {
                                        com.noor.islamic.audio.GlobalAudio.playRawQueue(
                                            context = context,
                                            resIds = listOf(R.raw.dhikr_arba),
                                            labels = listOf("أذكار سهلة"),
                                            title = "أذكار سهلة للأطفال",
                                            reciter = "ذكر"
                                        )
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("اسمع الأذكار وردد") }
                            }
                        }
                    }
                }
                items(if (category == null || showTasbih || showAsma || showDuas || showRuqyah || showKids) emptyList() else category.items, key = { it.id }) { item ->
                    val current = dhikrCounts[item.id] ?: 0
                    val done = current >= item.targetCount
                    val remaining = (item.targetCount - current).coerceAtLeast(0)

                    NoorSurfaceCard(
                        modifier = Modifier.fillMaxWidth(),
                        highlighted = done
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = item.text,
                                fontFamily = QuranFontFamily,
                                fontSize = 18.sp,
                                lineHeight = 34.sp
                            )
                            Text(
                                text = item.virtue,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = {
                                        if (!done) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            dhikrCounts[item.id] = current + 1
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (done) extra.gold else MaterialTheme.colorScheme.primary,
                                        contentColor = if (done) Color(0xFF15251F) else Color.White
                                    )
                                ) {
                                    Text(
                                        if (done) "تم الإنجاز ✓"
                                        else "اضغط للعد (متبقي ${toArabicDigits(remaining)} من ${toArabicDigits(item.targetCount)})"
                                    )
                                }
                                IconButton(
                                    onClick = { dhikrCounts[item.id] = 0 },
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "إعادة")
                                }
                            }
                        }
                    }
                }
            }
    }
}

/** فضل الذكر من مصادر موثقة فقط (البخاري ومسلم). */
private fun dhikrVirtue(phrase: String): String = when {
    phrase.contains("وَبِحَمْدِهِ") ->
        "«كَلِمَتَانِ خَفِيفَتَانِ عَلَى اللِّسَانِ، ثَقِيلَتَانِ فِي الْمِيزَانِ، " +
            "حَبِيبَتَانِ إِلَى الرَّحْمَنِ: سُبْحَانَ اللهِ وَبِحَمْدِهِ، سُبْحَانَ اللهِ الْعَظِيمِ»\n" +
            "رواه البخاري (٦٤٠٦) ومسلم — متفق عليه، صحيح."
    phrase.contains("أَسْتَغْفِرُ") ->
        "«وَاللهِ إِنِّي لَأَسْتَغْفِرُ اللهَ وَأَتُوبُ إِلَيْهِ فِي الْيَوْمِ أَكْثَرَ مِنْ سَبْعِينَ مَرَّةً»\n" +
            "رواه البخاري (٦٣٠٧) عن أبي هريرة — صحيح."
    phrase.contains("صَلِّ عَلَى مُحَمَّد") ->
        "«مَنْ صَلَّى عَلَيَّ صَلَاةً صَلَّى اللهُ عَلَيْهِ بِهَا عَشْرًا»\n" +
            "رواه مسلم عن عبد الله بن عمرو — صحيح."
    else ->
        "«أَحَبُّ الْكَلَامِ إِلَى اللهِ أَرْبَعٌ: سُبْحَانَ اللهِ، وَالْحَمْدُ لِلَّهِ، " +
            "وَلَا إِلَهَ إِلَّا اللهُ، وَاللهُ أَكْبَرُ، لَا يَضُرُّكَ بِأَيِّهِنَّ بَدَأْتَ»\n" +
            "رواه مسلم عن سمرة بن جندب — صحيح."
}

/**
 * المسبحة: عدّاد دائري كبير واضح بحلقة تقدم، الذكر وفضله موثقًا،
 * هدف وإعادة واهتزاز وعدّ صوتي بالتعرف على الكلام. بلا خرز.
 */
@Composable
private fun TasbihCard(onBack: () -> Unit = {}) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val prefs = remember {
        context.getSharedPreferences("tasbih", android.content.Context.MODE_PRIVATE)
    }
    val phrases = listOf(
        "سُبْحَانَ الله", "الْحَمْدُ لِلَّه", "اللهُ أَكْبَر", "لَا إِلَهَ إِلَّا الله",
        "أَسْتَغْفِرُ الله", "سُبْحَانَ اللهِ وَبِحَمْدِهِ",
        "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ وَعَلَى آلِ مُحَمَّد"
    )
    var phraseIndex by remember {
        mutableStateOf(prefs.getInt("phrase", 0).coerceIn(phrases.indices))
    }
    var target by remember { mutableStateOf(prefs.getInt("target", 33)) }
    var count by remember { mutableStateOf(prefs.getInt("count", 0)) }
    var total by remember { mutableStateOf(prefs.getInt("total", 0)) }
    var voiceOn by remember { mutableStateOf(false) }
    var voiceNote by remember { mutableStateOf("") }
    val todayKey = remember {
        "tasbeeh_daily_" + java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            .format(java.util.Date())
    }
    var todayTotal by remember { mutableStateOf(prefs.getInt(todayKey, 0)) }

    fun increment(by: Int = 1) {
        val before = count
        count += by; total += by; todayTotal += by
        haptic.performHapticFeedback(
            if (before < target && count >= target) HapticFeedbackType.LongPress
            else HapticFeedbackType.TextHandleMove)
        prefs.edit().putInt("count", count).putInt("total", total)
            .putInt(todayKey, todayTotal).apply()
    }
    fun reset() {
        count = 0
        prefs.edit().putInt("count", 0).apply()
    }

    // العدّ الصوتي: التعرف على الكلام بالعربية، كل نطق للذكر يزيد العدّاد
    val speechRecognizer = remember {
        if (android.speech.SpeechRecognizer.isRecognitionAvailable(context))
            android.speech.SpeechRecognizer.createSpeechRecognizer(context)
        else null
    }
    DisposableEffect(speechRecognizer) {
        onDispose { speechRecognizer?.destroy() }
    }
    fun startListening() {
        val recognizer = speechRecognizer ?: run {
            voiceNote = "التعرف على الكلام غير متاح على هذا الجهاز."
            voiceOn = false
            return
        }
        val keywords = listOf("سبحان", "الحمد", "أكبر", "اكبر", "إله", "اله",
            "أستغفر", "استغفر", "صلى", "صل")
        recognizer.setRecognitionListener(object : android.speech.RecognitionListener {
            override fun onResults(results: android.os.Bundle?) {
                val texts = results?.getStringArrayList(
                    android.speech.SpeechRecognizer.RESULTS_RECOGNITION)
                val heard = texts?.firstOrNull().orEmpty()
                val hits = keywords.sumOf { kw ->
                    heard.split(kw).size - 1
                }.coerceAtLeast(if (heard.isNotBlank()) 1 else 0)
                if (hits > 0) increment(hits)
                voiceNote = if (heard.isNotBlank()) "سمعت: $heard" else ""
                if (voiceOn) startListening()
            }
            override fun onError(error: Int) {
                if (voiceOn) {
                    voiceNote = "لم أسمع الذكر، كرر بصوت واضح…"
                    startListening()
                }
            }
            override fun onReadyForSpeech(params: android.os.Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: android.os.Bundle?) {}
            override fun onEvent(eventType: Int, params: android.os.Bundle?) {}
        })
        val intent = android.content.Intent(
            android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, "ar")
            putExtra(android.speech.RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        }
        runCatching { recognizer.startListening(intent) }
            .onFailure { voiceNote = "تعذر بدء العدّ الصوتي."; voiceOn = false }
    }
    val micLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) { voiceOn = true; startListening() }
        else voiceNote = "العدّ الصوتي يحتاج إذن الميكروفون."
    }

    NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surface).padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("رجوع ←", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { onBack() }.padding(4.dp))
                Text("المسبحة الإلكترونية", style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text("تصفير", color = Color(0xFFDC2626), fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { reset() }.padding(4.dp))
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(phrases.indices.toList()) { i ->
                    FilterChip(
                        selected = phraseIndex == i,
                        onClick = {
                            phraseIndex = i; count = 0
                            prefs.edit().putInt("phrase", i).putInt("count", 0).apply()
                        },
                        label = { Text(phrases[i], fontFamily = QuranFontFamily) }
                    )
                }
            }
            // الذكر فوق داخل شريط ذهبي
            Box(
                modifier = Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, LocalNoorColors.current.border, RoundedCornerShape(50))
                    .padding(vertical = 10.dp, horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(phrases[phraseIndex], fontFamily = QuranFontFamily,
                    fontSize = 26.sp, lineHeight = 38.sp,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
            // فضل الذكر موثقًا
            Box(
                modifier = Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(LocalNoorColors.current.goldSoft)
                    .padding(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("فضل الذكر", fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelMedium)
                    Text(dhikrVirtue(phrases[phraseIndex]),
                        fontFamily = QuranFontFamily, fontSize = 17.sp,
                        lineHeight = 30.sp)
                }
            }

            // عدّاد دائري كبير بحلقة تقدم: اضغط في أي مكان داخل الدائرة
            val extraColors = LocalNoorColors.current
            val done = count >= target
            Box(
                modifier = Modifier.size(272.dp).clickable { increment() },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 14.dp.toPx()
                    val inset = stroke / 2f + 2.dp.toPx()
                    val arcSize = androidx.compose.ui.geometry.Size(
                        size.width - inset * 2, size.height - inset * 2)
                    drawArc(
                        color = extraColors.goldSoft,
                        startAngle = -90f, sweepAngle = 360f, useCenter = false,
                        topLeft = Offset(inset, inset), size = arcSize,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(
                            width = stroke,
                            cap = androidx.compose.ui.graphics.StrokeCap.Round))
                    val progress = if (target > 0)
                        (count.toFloat() / target).coerceIn(0f, 1f) else 0f
                    drawCircle(
                        color = extraColors.gold.copy(alpha = 0.45f),
                        radius = (size.minDimension / 2f) - inset - 10.dp.toPx(),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()))
                    if (progress > 0f) {
                        drawArc(
                            color = extraColors.gold,
                            startAngle = -90f, sweepAngle = 360f * progress,
                            useCenter = false,
                            topLeft = Offset(inset, inset), size = arcSize,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(
                                width = stroke,
                                cap = androidx.compose.ui.graphics.StrokeCap.Round))
                    }
                }
                Box(
                    modifier = Modifier.size(238.dp).clip(CircleShape)
                        .background(if (done) Color(0xFFB8912A) else Color(0xFF064E3B))
                        .border(10.dp, Color(0xFF8A8B5C), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(toArabicDigits(count), fontSize = 84.sp, lineHeight = 92.sp,
                            fontWeight = FontWeight.Bold, color = Color.White)
                        Text(
                            if (done) "تم الهدف ✓ اضغط للمتابعة"
                            else "من ${toArabicDigits(target)} • باقي " +
                                toArabicDigits((target - count).coerceAtLeast(0)),
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge)
                        Text("اضغط للتسبيح", color = Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            Text("إجمالي تسبيحات اليوم: " + toArabicDigits(todayTotal),
                fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color(0xFF475569))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf(33, 100, 500, 1000)) { t ->
                    FilterChip(
                        selected = target == t,
                        onClick = {
                            target = t; count = 0
                            prefs.edit().putInt("target", t).putInt("count", 0).apply()
                        },
                        label = { Text("هدف ${toArabicDigits(t)}") }
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Text("اليوم: ${toArabicDigits(todayTotal)} • الكلي: ${toArabicDigits(total)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row {
                    Button(onClick = {
                        if (voiceOn) {
                            voiceOn = false
                            speechRecognizer?.stopListening()
                            voiceNote = ""
                        } else {
                            val granted = androidx.core.content.ContextCompat
                                .checkSelfPermission(context,
                                    android.Manifest.permission.RECORD_AUDIO) ==
                                android.content.pm.PackageManager.PERMISSION_GRANTED
                            if (granted) { voiceOn = true; startListening() }
                            else micLauncher.launch(
                                android.Manifest.permission.RECORD_AUDIO)
                        }
                    }, shape = RoundedCornerShape(12.dp)) {
                        Text(if (voiceOn) "إيقاف العدّ الصوتي 🎙" else "عدّ صوتي 🎙")
                    }
                    IconButton(onClick = { reset() }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "إعادة العدّاد")
                    }
                }
            }
            if (voiceNote.isNotBlank()) {
                Text(voiceNote, style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (voiceOn) {
                Text("قل الذكر بصوت واضح وسيُعدّ تلقائيًا (قد تحتاج خدمة التعرف على الكلام إنترنت بحسب الجهاز).",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
