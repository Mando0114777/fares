package com.noor.islamic.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.TextDecrease
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.TextIncrease
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noor.islamic.data.AppPreferences
import com.noor.islamic.data.AyahData
import com.noor.islamic.data.DataRepository
import com.noor.islamic.data.SurahData
import com.noor.islamic.ui.components.IslamicHeroCard
import com.noor.islamic.ui.components.NoorSurfaceCard
import com.noor.islamic.ui.components.toArabicDigits
import com.noor.islamic.ui.theme.LocalNoorColors
import com.noor.islamic.ui.theme.MushafFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class Reciter(val name: String, val country: String, val server: String)

/** Famous Egyptian and Saudi reciters (full 114-surah murattal/mujawwad, streamed from mp3quran). */
private val reciters = listOf(
    Reciter("ياسر الدوسري — مرتل", "السعودية", "https://cdn.mp3quran.net/audio/yasser-dosari/r1/"),
    Reciter("ماهر المعيقلي — مرتل", "السعودية", "https://cdn.mp3quran.net/audio/maher-muaiqly/r1/"),
    Reciter("محمد صديق المنشاوي — مرتل", "مصر", "https://cdn.mp3quran.net/audio/muhammad-minshawi/r1/")
)


/** Standard 30 ajza': (juz number, start surah, start ayah, juz name). */
private data class JuzStart(val number: Int, val surahId: Int, val ayah: Int, val name: String)
private val ajza = listOf(
    JuzStart(1, 1, 1, "الجزء الأول"), JuzStart(2, 2, 142, "الجزء الثاني"),
    JuzStart(3, 2, 253, "الجزء الثالث"), JuzStart(4, 3, 93, "الجزء الرابع"),
    JuzStart(5, 4, 24, "الجزء الخامس"), JuzStart(6, 4, 148, "الجزء السادس"),
    JuzStart(7, 5, 82, "الجزء السابع"), JuzStart(8, 6, 111, "الجزء الثامن"),
    JuzStart(9, 7, 88, "الجزء التاسع"), JuzStart(10, 8, 41, "الجزء العاشر"),
    JuzStart(11, 9, 93, "الجزء الحادي عشر"), JuzStart(12, 11, 6, "الجزء الثاني عشر"),
    JuzStart(13, 12, 53, "الجزء الثالث عشر"), JuzStart(14, 15, 1, "الجزء الرابع عشر"),
    JuzStart(15, 17, 1, "الجزء الخامس عشر"), JuzStart(16, 18, 75, "الجزء السادس عشر"),
    JuzStart(17, 21, 1, "الجزء السابع عشر"), JuzStart(18, 23, 1, "الجزء الثامن عشر"),
    JuzStart(19, 25, 21, "الجزء التاسع عشر"), JuzStart(20, 27, 56, "الجزء العشرون"),
    JuzStart(21, 29, 46, "الجزء الحادي والعشرون"), JuzStart(22, 33, 31, "الجزء الثاني والعشرون"),
    JuzStart(23, 36, 28, "الجزء الثالث والعشرون"), JuzStart(24, 39, 32, "الجزء الرابع والعشرون"),
    JuzStart(25, 41, 47, "الجزء الخامس والعشرون"), JuzStart(26, 46, 1, "الجزء السادس والعشرون"),
    JuzStart(27, 51, 31, "الجزء السابع والعشرون"), JuzStart(28, 58, 1, "الجزء الثامن والعشرون"),
    JuzStart(29, 67, 1, "الجزء التاسع والعشرون"), JuzStart(30, 78, 1, "الجزء الثلاثون")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranScreen(
    preferences: AppPreferences,
    selectedSurahId: Int?,
    onSelectSurah: (Int?) -> Unit,
    onBookmarkAyah: (surahId: Int, ayahNumber: Int) -> Unit
) {
    val context = LocalContext.current
    val allSurahs = remember { DataRepository.quran(context) }
    var query by remember { mutableStateOf("") }
    var showAjza by remember { mutableStateOf(false) }
    var showFavorites by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var showPages by remember { mutableStateOf(false) }
    var showAhzab by remember { mutableStateOf(false) }
    var showSajda by remember { mutableStateOf(false) }
    var ayahQuery by remember { mutableStateOf("") }
    var hideTextForHifz by remember { mutableStateOf(false) }
    val favPrefs = remember {
        context.getSharedPreferences("favorite_surahs", android.content.Context.MODE_PRIVATE)
    }
    var favoriteSurahs by remember {
        mutableStateOf(
            favPrefs.getString("ids", "")!!.split(",")
                .mapNotNull { it.toIntOrNull() }.toSet()
        )
    }
    val extra = LocalNoorColors.current
    val clipboard = LocalClipboardManager.current
    var fontSizeSp by remember { mutableFloatStateOf(27f) }
    var reciterIndex by remember { mutableIntStateOf(0) }
    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(false) }
    // مشغل السورة آية ورا آية + تنزيل أوفلاين
    val ayahReciters = listOf(
        "المنشاوي" to "Minshawy_Murattal_128kbps"
    )
    var ayahReciterIdx by remember { mutableIntStateOf(0) }
    var currentAyahIdx by remember { mutableIntStateOf(-1) }
    var ayahPlaying by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableStateOf(-1f) }
    var downloadCancelled by remember { mutableStateOf(false) }
    var savedRefresh by remember { mutableIntStateOf(0) }
    val mediaPlayer = remember { MediaPlayer() }
    DisposableEffect(Unit) {
        onDispose { runCatching { mediaPlayer.release() } }
    }

    val selectedSurah = selectedSurahId?.let { id -> allSurahs.firstOrNull { it.id == id } }

    // رجوع التلفون: من السورة لقائمة السور، ومن اللوحات المفتوحة إغلاقها
    BackHandler(
        enabled = selectedSurah != null || showAjza || showFavorites ||
            showSearch || showPages || showAhzab || showSajda
    ) {
        when {
            selectedSurah != null -> onSelectSurah(null)
            showSearch -> showSearch = false
            showPages -> showPages = false
            showAhzab -> showAhzab = false
            showSajda -> showSajda = false
            showFavorites -> showFavorites = false
            else -> showAjza = false
        }
    }

    if (selectedSurah == null) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                IslamicHeroCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "المصحف الشريف • بخط مصحف المدينة كاملًا مشكّلًا",
                                color = Color(0xFFD6E2F5),
                                style = MaterialTheme.typography.labelMedium
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                if (showAjza) "اختر جزءًا للقراءة" else "اختر سورة للقراءة",
                                color = Color.White,
                                style = MaterialTheme.typography.headlineMedium
                            )
                        }
                        Text(
                            text = if (showAjza) "٣٠ جزءًا" else "١١٤ سورة",
                            color = Color(0xFFE4C35A),
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0x33E4C35A))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            run {
                item {
                    val lastSurah = allSurahs.firstOrNull { it.id == preferences.lastReadSurahId }
                    val lastPage = lastSurah?.ayahs
                        ?.firstOrNull { it.number == preferences.lastReadAyah }?.page ?: 1
                    OutlinedButton(
                        onClick = { onSelectSurah(preferences.lastReadSurahId) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Bookmark, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(
                            "أكمل القراءة من علامتك • سورة ${lastSurah?.name ?: "الفاتحة"} " +
                                "آية ${toArabicDigits(preferences.lastReadAyah)} • صفحة ${toArabicDigits(lastPage)}"
                        )
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = query, onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    placeholder = { Text(if (showAjza) "ابحث برقم الجزء أو اسم السورة..." else "ابحث باسم السورة أو رقمها...") }
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                    FilterChip(
                        selected = !showAjza,
                        onClick = { showAjza = false },
                        label = { Text("فهرس السور") }
                    )
                    }
                    item {
                    FilterChip(
                        selected = showAjza,
                        onClick = { showAjza = true },
                        label = { Text("فهرس الأجزاء") }
                    )
                    }
                    item {
                    FilterChip(
                        selected = showFavorites,
                        onClick = { showFavorites = !showFavorites },
                        label = { Text("مفضلة السور") }
                    )
                    }
                    item {
                    FilterChip(
                        selected = showSearch,
                        onClick = { showSearch = !showSearch },
                        label = { Text("بحث في القرآن") }
                    )
                    }
                    item {
                    FilterChip(
                        selected = showPages,
                        onClick = { showPages = !showPages },
                        label = { Text("صفحات المصحف") }
                    )
                    }
                    item {
                    FilterChip(
                        selected = showAhzab,
                        onClick = { showAhzab = !showAhzab },
                        label = { Text("الأحزاب") }
                    )
                    }
                    item {
                    FilterChip(
                        selected = showSajda,
                        onClick = { showSajda = !showSajda },
                        label = { Text("سجود التلاوة") }
                    )
                    }
                }
            }
            if (showSearch) {
                item {
                    OutlinedTextField(
                        value = ayahQuery, onValueChange = { ayahQuery = it },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        placeholder = { Text("ابحث في آيات القرآن (دون إنترنت)...") },
                        trailingIcon = {
                            val voiceLauncher =
                                androidx.activity.compose.rememberLauncherForActivityResult(
                                    androidx.activity.result.contract
                                        .ActivityResultContracts.StartActivityForResult()
                                ) { result ->
                                    val spoken = result.data?.getStringArrayListExtra(
                                        android.speech.RecognizerIntent.EXTRA_RESULTS
                                    )?.firstOrNull()
                                    if (!spoken.isNullOrBlank()) ayahQuery = spoken
                                }
                            IconButton(onClick = {
                                runCatching {
                                    voiceLauncher.launch(
                                        android.content.Intent(
                                            android.speech.RecognizerIntent
                                                .ACTION_RECOGNIZE_SPEECH
                                        ).apply {
                                            putExtra(
                                                android.speech.RecognizerIntent
                                                    .EXTRA_LANGUAGE_MODEL,
                                                android.speech.RecognizerIntent
                                                    .LANGUAGE_MODEL_FREE_FORM
                                            )
                                            putExtra(
                                                android.speech.RecognizerIntent
                                                    .EXTRA_LANGUAGE, "ar"
                                            )
                                            putExtra(
                                                android.speech.RecognizerIntent
                                                    .EXTRA_PROMPT,
                                                "قل كلمات من الآية"
                                            )
                                        }
                                    )
                                }.onFailure {
                                    Toast.makeText(
                                        context,
                                        "البحث الصوتي غير متاح على هذا الجهاز",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }) {
                                Icon(
                                    Icons.Rounded.Mic,
                                    contentDescription = "بحث صوتي"
                                )
                            }
                        }
                    )
                }
                if (ayahQuery.trim().length >= 2) {
                    val normalize = { t: String ->
                        t.replace(Regex("[\\u064B-\\u065F\\u0670\\u06D6-\\u06ED]"), "")
                            .replace('إ', 'ا').replace('أ', 'ا').replace('آ', 'ا').replace('ٱ', 'ا').replace('ى', 'ي').replace('ة', 'ه')
                    }
                    val q = normalize(ayahQuery.trim())
                    val results = allSurahs.flatMap { surah ->
                        surah.ayahs.filter { normalize(it.text).contains(q) }
                            .map { surah to it }
                    }.take(100)
                    item {
                        Text(
                            "نتائج البحث: ${toArabicDigits(results.size)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    itemsIndexed(results) { _, (surah, ayah) ->
                        NoorSurfaceCard(
                            modifier = Modifier.fillMaxWidth().clickable {
                                onBookmarkAyah(surah.id, ayah.number)
                                onSelectSurah(surah.id)
                            }
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    "سورة ${surah.name} • آية ${toArabicDigits(ayah.number)}" +
                                        " • صفحة ${toArabicDigits(ayah.page)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    ayah.text,
                                    fontFamily = MushafFontFamily,
                                    fontSize = 19.sp,
                                    lineHeight = 38.sp
                                )
                            }
                        }
                    }
                }
            }
            if (showAhzab) {
                val ahzab = listOf(1 to 1, 2 to 75, 2 to 142, 2 to 203, 2 to 253, 3 to 15, 3 to 93, 3 to 171, 4 to 24, 4 to 88, 4 to 148, 5 to 27, 5 to 82, 6 to 36, 6 to 111, 7 to 1, 7 to 88, 7 to 171, 8 to 41, 9 to 34, 9 to 93, 10 to 26, 11 to 6, 11 to 84, 12 to 53, 13 to 19, 15 to 1, 16 to 51, 17 to 1, 17 to 99, 18 to 75, 20 to 1, 21 to 1, 22 to 1, 23 to 1, 24 to 21, 25 to 21, 26 to 111, 27 to 56, 28 to 51, 29 to 46, 31 to 22, 33 to 31, 34 to 24, 36 to 28, 37 to 145, 39 to 32, 40 to 41, 41 to 47, 43 to 24, 46 to 1, 48 to 18, 51 to 31, 55 to 1, 58 to 1, 62 to 1, 67 to 1, 72 to 1, 78 to 1, 87 to 1)
                itemsIndexed(ahzab) { idx, (surahId, ayahNum) ->
                    val surah = allSurahs.firstOrNull { it.id == surahId }
                    NoorSurfaceCard(
                        modifier = Modifier.fillMaxWidth().clickable {
                            onBookmarkAyah(surahId, ayahNum)
                            onSelectSurah(surahId)
                        }
                    ) {
                        Text(
                            "الحزب " + toArabicDigits(idx + 1) + " • سورة " +
                                (surah?.name ?: "") + " • آية " + toArabicDigits(ayahNum),
                            modifier = Modifier.padding(14.dp),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            if (showSajda) {
                val sajda = listOf(7 to 206, 13 to 15, 16 to 50, 17 to 109, 19 to 58, 22 to 18, 22 to 77, 25 to 60, 27 to 26, 32 to 15, 38 to 24, 41 to 38, 53 to 62, 84 to 21, 96 to 19)
                item {
                    Text(
                        "مواضع سجود التلاوة: " + toArabicDigits(sajda.size) + " موضعًا",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                itemsIndexed(sajda) { _, (surahId, ayahNum) ->
                    val surah = allSurahs.firstOrNull { it.id == surahId }
                    NoorSurfaceCard(
                        modifier = Modifier.fillMaxWidth().clickable {
                            onBookmarkAyah(surahId, ayahNum)
                            onSelectSurah(surahId)
                        }
                    ) {
                        Text(
                            "۩ سورة " + (surah?.name ?: "") +
                                " • آية " + toArabicDigits(ayahNum),
                            modifier = Modifier.padding(14.dp),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            if (showPages) {
                item {
                    Text(
                        "صفحات المصحف ٦٠٤ — اضغط صفحة لفتحها",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(6),
                        modifier = Modifier.fillMaxWidth().height(420.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        gridItems((1..604).toList()) { page ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(extra.tintSurface)
                                    .border(1.dp, extra.gold, RoundedCornerShape(10.dp))
                                    .clickable {
                                        val first = allSurahs.firstNotNullOfOrNull { surah ->
                                            surah.ayahs.firstOrNull { it.page == page }
                                                ?.let { surah to it }
                                        }
                                        if (first != null) {
                                            onBookmarkAyah(first.first.id, first.second.number)
                                            onSelectSurah(first.first.id)
                                        }
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    toArabicDigits(page),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
            if (!showAjza) {
            itemsIndexed(allSurahs.filter {
                (!showFavorites || it.id in favoriteSurahs) &&
                    (query.isBlank() || it.name.contains(query.trim()) ||
                        it.id.toString() == query.trim())
            }) { _, surah ->
                NoorSurfaceCard(
                    modifier = Modifier.fillMaxWidth().clickable { onSelectSurah(surah.id) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(extra.tintSurface)
                                    .border(1.dp, extra.gold, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = toArabicDigits(surah.id),
                                    color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            Column {
                                Text("سورة ${surah.name}", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${surah.revelationType} • ${toArabicDigits(surah.ayahs.size)} " +
                                        "${if (surah.ayahs.size in 3..10) "آيات" else "آية"} • " +
                                        "صفحة ${toArabicDigits(DataRepository.surahStartPages[surah.id - 1])}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = surah.name,
                                fontFamily = MushafFontFamily,
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            IconButton(onClick = {
                                favoriteSurahs = if (surah.id in favoriteSurahs) {
                                    favoriteSurahs - surah.id
                                } else {
                                    favoriteSurahs + surah.id
                                }
                                favPrefs.edit()
                                    .putString("ids", favoriteSurahs.joinToString(","))
                                    .apply()
                            }) {
                                Icon(
                                    if (surah.id in favoriteSurahs) Icons.Rounded.Star
                                    else Icons.Rounded.StarBorder,
                                    contentDescription = "مفضلة السور",
                                    tint = Color(0xFFE4C35A)
                                )
                            }
                        }
                    }
                }
            }

            } else {
                itemsIndexed(ajza.filter { juz ->
                    val surahName = allSurahs.firstOrNull { it.id == juz.surahId }?.name ?: ""
                    query.isBlank() || juz.name.contains(query.trim()) ||
                        surahName.contains(query.trim()) || juz.number.toString() == query.trim()
                }) { _, juz ->
                    val startSurah = allSurahs.firstOrNull { it.id == juz.surahId }
                    val startPage = startSurah?.ayahs?.firstOrNull { it.number == juz.ayah }?.page ?: 1
                    NoorSurfaceCard(
                        modifier = Modifier.fillMaxWidth().clickable {
                            onBookmarkAyah(juz.surahId, juz.ayah)
                            onSelectSurah(juz.surahId)
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(extra.tintSurface)
                                        .border(1.dp, extra.gold, RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = toArabicDigits(juz.number),
                                        color = MaterialTheme.colorScheme.primary,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                                Column {
                                    Text(juz.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "يبدأ بسورة ${startSurah?.name ?: ""} • آية ${toArabicDigits(juz.ayah)}" +
                                            " • صفحة ${toArabicDigits(startPage)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = startSurah?.name ?: "",
                                fontFamily = MushafFontFamily,
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            item {
                NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "بخط مصحف المدينة (مجمع الملك فهد) وبالرسم العثماني مشكّلًا كاملًا (١١٤ سورة • ٦٢٣٦ آية)، " +
                                "يُقرأ نصًا متصلًا كما في المصحف، ويعمل بدون إنترنت.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp),
                        lineHeight = 20.sp
                    )
                }
            }
        }
    } else {
        // المصحف صفحات تقلب يمين/شمال مثل المصحف الحقيقي (٦٠٤ صفحات)
        var currentPage by remember(selectedSurah.id) {
            mutableIntStateOf(
                if (preferences.lastReadSurahId == selectedSurah.id) {
                    selectedSurah.ayahs
                        .firstOrNull { it.number == preferences.lastReadAyah }?.page
                        ?: DataRepository.surahStartPages[selectedSurah.id - 1]
                } else {
                    DataRepository.surahStartPages[selectedSurah.id - 1]
                }
            )
        }
        var dragTotal by remember { mutableFloatStateOf(0f) }
        var showListen by remember { mutableStateOf(false) }
        var reciterDlProgress by remember { mutableStateOf(-1f) }
        var reciterDlCancelled by remember { mutableStateOf(false) }
        var reciterSavedRefresh by remember { mutableIntStateOf(0) }
        val pageGroups = remember(currentPage) {
            allSurahs.mapNotNull { surah ->
                val ayahs = surah.ayahs.filter { it.page == currentPage }
                if (ayahs.isEmpty()) null else surah to ayahs
            }
        }
        val pageSurah = pageGroups.firstOrNull()?.first ?: selectedSurah
        val juzNames = listOf(
            "الأول", "الثاني", "الثالث", "الرابع", "الخامس",
            "السادس", "السابع", "الثامن", "التاسع", "العاشر",
            "الحادي عشر", "الثاني عشر", "الثالث عشر", "الرابع عشر",
            "الخامس عشر", "السادس عشر", "السابع عشر", "الثامن عشر",
            "التاسع عشر", "العشرون", "الحادي والعشرون", "الثاني والعشرون",
            "الثالث والعشرون", "الرابع والعشرون", "الخامس والعشرون",
            "السادس والعشرون", "السابع والعشرون", "الثامن والعشرون",
            "التاسع والعشرون", "الثلاثون"
        )
        fun goPage(p: Int) {
            currentPage = p.coerceIn(1, 604)
            dragTotal = 0f
        }

        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            val isDarkPage = MaterialTheme.colorScheme.background.luminance() < 0.5f
            val headerGold = if (isDarkPage) Color(0xFFE4C35A) else Color(0xFF9A7B2D)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .graphicsLayer { translationX = dragTotal * 0.25f }
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (isDarkPage) Color(0xFF0A0A0A) else Color(0xFFFFFDF5))
                    .border(
                        1.dp,
                        if (isDarkPage) Color(0xFF2A2A2A) else Color(0xFFE4C35A),
                        RoundedCornerShape(16.dp)
                    )
                    .pointerInput(currentPage) {
                        // ضغط مطول على الصفحة = حفظ علامة القراءة هنا على طول
                        detectTapGestures(onLongPress = {
                            val first = pageGroups.firstOrNull()
                            if (first != null) {
                                onBookmarkAyah(first.first.id, first.second.first().number)
                                Toast.makeText(
                                    context,
                                    "🔖 اتحفظت علامتك: سورة ${first.first.name} • صفحة " +
                                        toArabicDigits(currentPage),
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        })
                    }
                    .pointerInput(currentPage) {
                        detectHorizontalDragGestures(
                            onDragStart = { dragTotal = 0f },
                            onDragEnd = {
                                // قلب الصفحة مثل المصحف: سحب لليمين = الصفحة التالية
                                when {
                                    dragTotal > 90f -> goPage(currentPage + 1)
                                    dragTotal < -90f -> goPage(currentPage - 1)
                                    else -> dragTotal = 0f
                                }
                            },
                            onDragCancel = { dragTotal = 0f }
                        ) { _, dragAmount -> dragTotal += dragAmount }
                    }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 12.dp, end = 12.dp, top = 34.dp, bottom = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "الجزء ${juzNames[DataRepository.juzOfPage(currentPage) - 1]}",
                            color = headerGold,
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            pageSurah.name,
                            color = headerGold,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    for ((surah, ayahs) in pageGroups) {
                        if (ayahs.first().number == 1) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.dp, headerGold, RoundedCornerShape(12.dp))
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "سورة ${surah.name}",
                                    fontFamily = MushafFontFamily,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = headerGold
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            if (surah.id != 9) {
                                Text(
                                    text = if (surah.id == 1) {
                                        DataRepository.BASMALA + " ﴿١﴾"
                                    } else {
                                        DataRepository.BASMALA
                                    },
                                    fontFamily = MushafFontFamily,
                                    fontSize = fontSizeSp.sp,
                                    lineHeight = (fontSizeSp * 1.75f).sp,
                                    textAlign = TextAlign.Center,
                                    color = if (isDarkPage) Color.White else Color(0xFF111111),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(4.dp))
                            }
                        }
                        val shown = if (surah.id == 1) {
                            ayahs.filter { it.number != 1 }
                        } else ayahs
                        if (shown.isNotEmpty()) {
                            Text(
                                text = if (hideTextForHifz) {
                                    shown.joinToString(" ") {
                                        "•••• ﴿${toArabicDigits(it.number)}﴾"
                                    }
                                } else {
                                    shown.joinToString(" ") {
                                        "${DataRepository.ayahDisplayText(surah.id, it)} " +
                                            "﴿${toArabicDigits(it.number)}﴾"
                                    }
                                },
                                fontFamily = MushafFontFamily,
                                fontSize = fontSizeSp.sp,
                                lineHeight = (fontSizeSp * 1.75f).sp,
                                textAlign = TextAlign.Justify,
                                color = if (isDarkPage) Color.White else Color(0xFF111111),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .border(1.dp, headerGold, RoundedCornerShape(50))
                                .padding(horizontal = 18.dp, vertical = 4.dp)
                        ) {
                            Text(
                                toArabicDigits(currentPage),
                                color = headerGold,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
                // أزرار صغيرة شيك فوق الصفحة لا تأخذ مساحة من القراءة
                Row(
                    modifier = Modifier.align(Alignment.TopEnd).padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = { onSelectSurah(null) },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "الفهرس",
                            modifier = Modifier.size(17.dp),
                            tint = headerGold
                        )
                    }
                    IconButton(
                        onClick = { fontSizeSp = (fontSizeSp - 2f).coerceAtLeast(17f) },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            Icons.Rounded.TextDecrease, contentDescription = "تصغير الخط",
                            modifier = Modifier.size(17.dp), tint = headerGold
                        )
                    }
                    IconButton(
                        onClick = { fontSizeSp = (fontSizeSp + 2f).coerceAtMost(38f) },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            Icons.Rounded.TextIncrease, contentDescription = "تكبير الخط",
                            modifier = Modifier.size(17.dp), tint = headerGold
                        )
                    }
                    IconButton(
                        onClick = { showListen = true },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Headphones, contentDescription = "استماع",
                            modifier = Modifier.size(17.dp), tint = headerGold
                        )
                    }
                    IconButton(
                        onClick = {
                            val first = pageGroups.firstOrNull()
                            if (first != null) {
                                onBookmarkAyah(first.first.id, first.second.first().number)
                                Toast.makeText(
                                    context,
                                    "🔖 اتحفظت علامتك: سورة ${first.first.name} • صفحة " +
                                        toArabicDigits(currentPage),
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Bookmark, contentDescription = "احفظ علامتي هنا",
                            modifier = Modifier.size(17.dp), tint = headerGold
                        )
                    }
                }
            }

        }

        if (showListen) {
            ModalBottomSheet(onDismissRequest = { showListen = false }) {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 620.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        val reciterFile = java.io.File(
                            context.filesDir,
                            "reciters/" + reciterIndex + "/" + pageSurah.id + ".mp3"
                        )
                        val reciterSaved = remember(
                            reciterIndex, pageSurah.id, reciterSavedRefresh
                        ) { reciterFile.exists() && reciterFile.length() > 0 }
                        NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    "تلاوة السورة بأصوات مشاهير قراء مصر والسعودية",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    "نزّل السورة مرة واحدة بصوت القارئ وتتحفظ على " +
                                        "جهازك وتشتغل بعدها دون إنترنت نهائيًا. " +
                                        "حجم السورة حسب طولها: القصيرة أقل من ميجا، " +
                                        "والطويلة مثل البقرة قد تصل نحو ٩٠ ميجا.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    itemsIndexed(reciters) { index, reciter ->
                                        FilterChip(
                                            selected = reciterIndex == index,
                                            onClick = { reciterIndex = index },
                                            label = { Text("${reciter.name} • ${reciter.country}") }
                                        )
                                    }
                                }
                                Button(
                                    onClick = {
                                        val url = reciters[reciterIndex].server +
                                            "%03d.mp3".format(pageSurah.id)
                                        com.noor.islamic.audio.GlobalAudio.playQueue(
                                            context = context,
                                            sources = listOf(
                                                if (reciterSaved) reciterFile.absolutePath
                                                else url
                                            ),
                                            labels = listOf("سورة " + pageSurah.name),
                                            startIndex = 0,
                                            title = "سورة " + pageSurah.name,
                                            reciter = reciters[reciterIndex].name,
                                            surahId = pageSurah.id
                                        )
                                        if (!reciterSaved) {
                                            Toast.makeText(
                                                context,
                                                "تشغيل بالإنترنت الآن — نزّلها لتشتغل دون إنترنت",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.size(6.dp))
                                    Text(
                                        "استمع لسورة ${pageSurah.name} • " +
                                            reciters[reciterIndex].name +
                                            if (reciterSaved) " (دون إنترنت ✓)" else ""
                                    )
                                }
                                if (reciterDlProgress >= 0f) {
                                    Text(
                                        "جارٍ تنزيل السورة: " +
                                            toArabicDigits((reciterDlProgress * 100).toInt()) + "٪",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    LinearProgressIndicator(
                                        progress = { reciterDlProgress },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedButton(
                                        onClick = { reciterDlCancelled = true },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text("إلغاء التنزيل") }
                                } else {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                if (!reciterSaved) {
                                                    reciterDlCancelled = false
                                                    reciterDlProgress = 0f
                                                    val dest = reciterFile
                                                    val url = reciters[reciterIndex].server +
                                                        "%03d.mp3".format(pageSurah.id)
                                                    Thread {
                                                        var failed = false
                                                        val part = java.io.File(
                                                            dest.parentFile,
                                                            dest.name + ".part"
                                                        )
                                                        runCatching {
                                                            dest.parentFile?.mkdirs()
                                                            val conn = java.net.URL(url)
                                                                .openConnection() as
                                                                java.net.HttpURLConnection
                                                            conn.connectTimeout = 20000
                                                            conn.readTimeout = 60000
                                                            val total = conn.contentLengthLong
                                                            conn.inputStream.use { input ->
                                                                part.outputStream().use { out ->
                                                                    val buf = ByteArray(65536)
                                                                    var doneBytes = 0L
                                                                    while (true) {
                                                                        if (reciterDlCancelled) break
                                                                        val n = input.read(buf)
                                                                        if (n < 0) break
                                                                        out.write(buf, 0, n)
                                                                        doneBytes += n
                                                                        if (total > 0) {
                                                                            val p = doneBytes
                                                                                .toFloat() / total
                                                                            android.os.Handler(
                                                                                android.os.Looper
                                                                                    .getMainLooper()
                                                                            ).post {
                                                                                reciterDlProgress = p
                                                                            }
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                            if (reciterDlCancelled) {
                                                                part.delete()
                                                            } else if (!part.renameTo(dest)) {
                                                                failed = true
                                                            }
                                                        }.onFailure { failed = true }
                                                        android.os.Handler(
                                                            android.os.Looper.getMainLooper()
                                                        ).post {
                                                            reciterDlProgress = -1f
                                                            reciterSavedRefresh++
                                                            Toast.makeText(
                                                                context,
                                                                when {
                                                                    reciterDlCancelled ->
                                                                        "تم إلغاء التنزيل"
                                                                    failed ->
                                                                        "تعذر التنزيل — تأكد من الإنترنت وأعد المحاولة"
                                                                    else ->
                                                                        "تم تنزيل السورة، تشتغل الآن دون إنترنت"
                                                                },
                                                                Toast.LENGTH_LONG
                                                            ).show()
                                                        }
                                                    }.start()
                                                }
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                if (reciterSaved) {
                                                    "محفوظة دون إنترنت ✓ (" +
                                                        toArabicDigits(
                                                            (reciterFile.length() / 1048576)
                                                                .toInt().coerceAtLeast(1)
                                                        ) + " ميجا)"
                                                } else {
                                                    "تنزيل السورة دون إنترنت"
                                                }
                                            )
                                        }
                                        if (reciterSaved) {
                                            OutlinedButton(
                                                onClick = {
                                                    reciterFile.delete()
                                                    reciterSavedRefresh++
                                                },
                                                shape = RoundedCornerShape(12.dp)
                                            ) { Text("حذف") }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        val surahDir = java.io.File(
                            context.filesDir,
                            "audio/" + ayahReciters[ayahReciterIdx].second + "/" + pageSurah.id
                        )
                        val savedCount = remember(pageSurah.id, ayahReciterIdx, savedRefresh) {
                            surahDir.listFiles()?.count { it.name.endsWith(".mp3") } ?: 0
                        }
                        fun ayahFile(n: Int) = java.io.File(surahDir, "%03d.mp3".format(n))
                        fun playAyah(idx: Int) {
                            val sources = pageSurah.ayahs.map { ayah ->
                                val local = ayahFile(ayah.number)
                                if (local.exists() && local.length() > 0) local.absolutePath
                                else "https://everyayah.com/data/" +
                                    ayahReciters[ayahReciterIdx].second + "/" +
                                    "%03d%03d.mp3".format(pageSurah.id, ayah.number)
                            }
                            com.noor.islamic.audio.GlobalAudio.playQueue(
                                context = context,
                                sources = sources,
                                labels = pageSurah.ayahs.map {
                                    "آية " + toArabicDigits(it.number) + " من " +
                                        toArabicDigits(pageSurah.ayahs.size)
                                },
                                startIndex = idx.coerceIn(0, sources.lastIndex),
                                title = "سورة " + pageSurah.name,
                                reciter = ayahReciters[ayahReciterIdx].first,
                                surahId = pageSurah.id
                            )
                            currentAyahIdx = idx
                            ayahPlaying = true
                        }
                        NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.Headphones, contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.size(8.dp))
                                    Text(
                                        "استمع للسورة آية ورا آية",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(ayahReciters.indices.toList()) { i ->
                                        FilterChip(
                                            selected = ayahReciterIdx == i,
                                            onClick = { ayahReciterIdx = i },
                                            label = { Text(ayahReciters[i].first) }
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(onClick = {
                                        playAyah((currentAyahIdx - 1).coerceAtLeast(0))
                                    }) {
                                        Icon(
                                            Icons.Rounded.SkipPrevious,
                                            contentDescription = "الآية السابقة"
                                        )
                                    }
                                    Button(
                                        onClick = { playAyah(0) },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.size(6.dp))
                                        Text("تشغيل السورة آية آية")
                                    }
                                    IconButton(onClick = { playAyah(currentAyahIdx + 1) }) {
                                        Icon(
                                            Icons.Rounded.SkipNext,
                                            contentDescription = "الآية التالية"
                                        )
                                    }
                                }
                                if (downloadProgress >= 0f) {
                                    Text(
                                        "جارٍ تنزيل السورة: " +
                                            toArabicDigits((downloadProgress * 100).toInt()) + "٪",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    LinearProgressIndicator(
                                        progress = { downloadProgress },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedButton(
                                        onClick = { downloadCancelled = true },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text("إلغاء التنزيل") }
                                } else {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                if (savedCount < pageSurah.ayahs.size) {
                                                    downloadCancelled = false
                                                    downloadProgress = 0f
                                                    Thread {
                                                        var done = 0
                                                        var failed = false
                                                        for (ayah in pageSurah.ayahs) {
                                                            if (downloadCancelled) break
                                                            val dest = ayahFile(ayah.number)
                                                            if (!dest.exists() || dest.length() == 0L) {
                                                                val part = java.io.File(
                                                                    surahDir,
                                                                    "%03d.part".format(ayah.number)
                                                                )
                                                                runCatching {
                                                                    surahDir.mkdirs()
                                                                    val url = java.net.URL(
                                                                        "https://everyayah.com/data/" +
                                                                            ayahReciters[ayahReciterIdx]
                                                                                .second + "/" +
                                                                            "%03d%03d.mp3".format(
                                                                                pageSurah.id,
                                                                                ayah.number
                                                                            )
                                                                    )
                                                                    url.openStream().use { input ->
                                                                        part.outputStream().use { out ->
                                                                            input.copyTo(out)
                                                                        }
                                                                    }
                                                                    part.renameTo(dest)
                                                                }.onFailure { failed = true }
                                                            }
                                                            done++
                                                            val p = done.toFloat() /
                                                                pageSurah.ayahs.size
                                                            android.os.Handler(
                                                                android.os.Looper.getMainLooper()
                                                            ).post { downloadProgress = p }
                                                        }
                                                        android.os.Handler(
                                                            android.os.Looper.getMainLooper()
                                                        ).post {
                                                            downloadProgress = -1f
                                                            savedRefresh++
                                                            Toast.makeText(
                                                                context,
                                                                when {
                                                                    downloadCancelled ->
                                                                        "تم إلغاء التنزيل"
                                                                    failed ->
                                                                        "اكتمل التنزيل مع تعذر بعض الآيات — أعد المحاولة"
                                                                    else ->
                                                                        "تم تنزيل السورة للاستماع دون إنترنت"
                                                                },
                                                                Toast.LENGTH_LONG
                                                            ).show()
                                                        }
                                                    }.start()
                                                }
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                if (savedCount >= pageSurah.ayahs.size)
                                                    "السورة محفوظة دون إنترنت ✓"
                                                else "تنزيل آية آية دون إنترنت"
                                            )
                                        }
                                        if (savedCount > 0) {
                                            OutlinedButton(
                                                onClick = {
                                                    surahDir.deleteRecursively()
                                                    savedRefresh++
                                                },
                                                shape = RoundedCornerShape(12.dp)
                                            ) { Text("حذف") }
                                        }
                                    }
                                    if (savedCount > 0) {
                                        Text(
                                            "المحفوظ على الجهاز: ${toArabicDigits(savedCount)} آية " +
                                                "من ${toArabicDigits(pageSurah.ayahs.size)} " +
                                                "بصوت ${ayahReciters[ayahReciterIdx].first}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

}
