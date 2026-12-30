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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.material.icons.rounded.BookmarkBorder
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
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
import kotlin.math.roundToInt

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



/**
 * سطر واحد من خريطة المصحف المدني مضبوط الحواف كالصفحة المطبوعة:
 * الكلمات نفسها بتشكيلها، والفرق يوزع على المسافات بينها مع تمديد
 * أفقي محدود جدًا عند الحاجة. الأسطر القصيرة جدًا (أواخر السور)
 * تبقى في الوسط كما في المصحف، فلا تتمدد بفراغات مبالغ فيها.
 */
@Composable
private fun MushafJustifiedLine(
    text: String,
    fontSizeSp: Float,
    pitchSp: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    val words = remember(text) { text.split(" ").filter { it.isNotEmpty() } }
    Layout(
        content = {
            words.forEach { word ->
                Text(
                    text = word,
                    fontFamily = MushafFontFamily,
                    fontSize = fontSizeSp.sp,
                    lineHeight = (fontSizeSp * 1.35f).sp,
                    maxLines = 1,
                    softWrap = false,
                    color = color
                )
            }
        },
        modifier = modifier
    ) { measurables, constraints ->
        val targetWidth = constraints.maxWidth
        val pitchPx = pitchSp.sp.roundToPx().coerceAtLeast(1)
        val placeables = measurables.map { measurable ->
            measurable.measure(
                Constraints(
                    maxWidth = Int.MAX_VALUE,
                    maxHeight = pitchPx
                )
            )
        }
        val wordSum = placeables.sumOf { it.width }.toFloat()
        val minGap = fontSizeSp.sp.toPx() * 0.20f
        val gaps = (placeables.size - 1).coerceAtLeast(0)
        val naturalWidth = wordSum + minGap * gaps
        val justify = placeables.size >= 3 && naturalWidth >= targetWidth * 0.60f
        var scaleX = if (justify) {
            (targetWidth / naturalWidth).coerceIn(0.78f, 1.12f)
        } else {
            1f
        }
        val gap = if (justify && gaps > 0) {
            var distributed = (targetWidth - wordSum * scaleX) / gaps
            val smallestGap = minGap * 0.45f
            if (distributed < smallestGap) {
                scaleX = ((targetWidth - smallestGap * gaps) / wordSum)
                    .coerceAtLeast(0.72f)
                distributed = (targetWidth - wordSum * scaleX) / gaps
            }
            distributed.coerceAtLeast(0f)
        } else {
            minGap
        }
        val visualWidth = wordSum * scaleX + gap * gaps
        // أول كلمة عند الحافة اليمنى في الأسطر المضبوطة، والقصيرة في الوسط.
        var cursorRight = if (justify) {
            targetWidth.toFloat()
        } else {
            (targetWidth + visualWidth) / 2f
        }
        val desiredBaseline = pitchPx * 0.74f
        layout(targetWidth, pitchPx) {
            placeables.forEach { placeable ->
                val visualWordWidth = placeable.width * scaleX
                val x = cursorRight - visualWordWidth
                val baseline = placeable[FirstBaseline]
                val y = if (baseline >= 0) {
                    (desiredBaseline - baseline).roundToInt()
                } else {
                    ((pitchPx - placeable.height) / 2f).roundToInt()
                }
                placeable.placeWithLayer(x.roundToInt(), y) {
                    this.scaleX = scaleX
                    transformOrigin = TransformOrigin(0f, 0.5f)
                }
                cursorRight -= visualWordWidth + gap
            }
        }
    }
}

/**
 * صفحة مصحف واحدة غامرة مالئة الشاشة. قياس الخط وارتفاع السطر يُحسب مرة
 * واحدة لكل صفحة/مقاس/حجم خط ويُخزَّن في [layoutCache]، فلا يعاد القياس
 * الثقيل أثناء السحب أو عند الرجوع لصفحة سبقت قراءتها.
 */
@Composable
private fun MushafPage(
    page: Int,
    blocks: List<Triple<String, Int, Boolean>>,
    surahName: String,
    juzName: String,
    isDarkPage: Boolean,
    fontSizeSp: Float,
    hideTextForHifz: Boolean,
    layoutCache: MutableMap<String, Pair<Float, Float>>,
    isBookmarked: Boolean,
    onTap: () -> Unit,
    onLongPress: () -> Unit
) {
    // فكرة نافعة من عارضات المصحف الثابتة: الشاشة تبقى مضيئة أثناء
    // القراءة فقط، وتعود لطبيعتها عند مغادرة الصفحة.
    val pageView = LocalView.current
    DisposableEffect(pageView) {
        pageView.keepScreenOn = true
        onDispose { pageView.keepScreenOn = false }
    }
    // صفحة غامقة مريحة: خلفية زمردية ليلية ونص كريمي بلا وهج أبيض.
    val headerGold = if (isDarkPage) Color(0xFFD4AF37) else Color(0xFF9A7B2D)
    val pageInk = if (isDarkPage) Color(0xFFF3EAD3) else Color(0xFF111111)
    Box(
        modifier = Modifier
            .fillMaxSize()
            // إطار الصفحة كله فوق أزرار الهاتف: آخر سطر ورقم الصفحة
            // لا ينزلان خلف شريط التنقل أبدًا.
            .navigationBarsPadding()
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(if (isDarkPage) Color(0xFF10241E) else Color.White)
            .border(
                1.dp,
                if (isDarkPage) Color(0xFF2A4A3E) else Color(0xFFE7D8A8),
                RoundedCornerShape(24.dp)
            )
            .pointerInput(page) {
                detectTapGestures(
                    onTap = { onTap() },
                    onLongPress = { onLongPress() }
                )
            }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val measurer = rememberTextMeasurer()
            val density = LocalDensity.current
            val layoutKey = "$page|${maxWidth.value}|${maxHeight.value}|$fontSizeSp|$hideTextForHifz"
            val layout = remember(layoutKey) {
                layoutCache.getOrPut(layoutKey) {
                    val widthPx = with(density) { (maxWidth - 20.dp).roundToPx() }
                        .coerceAtLeast(200)
                    // الارتفاع المحجوز فعليًا حول الأسطر: حشوة 6+6، رأس 24،
                    // فراغان 4+4، ورقم صفحة 30 = 78dp. القياس بنفس الرقم
                    // حتى لا يفيض آخر سطر أو رقم الصفحة خارج الإطار.
                    val availPx = with(density) { (maxHeight - 78.dp).roundToPx() }
                        .coerceAtLeast(200)
                    // نسبة صفحة ثابتة تقريبية مستفادة من فكرة صفحات
                    // المصحف الجاهزة: لا نمد الأسطر لملء شاشة أطول من
                    // الصفحة، بل نوازن الفراغ فوق الكتلة وتحتها. 1.75
                    // حل وسط بين نسبة الصفحة المطبوعة وملء جوال طويل.
                    val targetPx = minOf(availPx, (widthPx * 1.75f).roundToInt())
                        .coerceAtLeast(200)
                    fun blockHeight(text: String, kind: Int, fontSp: Float, lineFactor: Float): Int {
                        val sizeSp = when (kind) {
                            0 -> (fontSp * 0.82f).coerceIn(19f, 26f)
                            1 -> fontSp * 0.96f
                            else -> fontSp
                        }
                        return when (kind) {
                            0 -> with(density) { (sizeSp * 1.35f).sp.roundToPx() }
                            1 -> with(density) { (sizeSp * 1.45f).sp.roundToPx() }
                            3 -> with(density) { (fontSp * lineFactor).sp.roundToPx() }
                            else -> measurer.measure(
                                AnnotatedString(text),
                                TextStyle(
                                    fontFamily = MushafFontFamily,
                                    fontSize = sizeSp.sp,
                                    lineHeight = (sizeSp * lineFactor).sp,
                                    textAlign = TextAlign.Justify
                                ),
                                constraints = Constraints(maxWidth = widthPx)
                            ).size.height
                        }
                    }
                    fun totalHeight(fontSp: Float, lineFactor: Float): Int =
                        blocks.sumOf { (text, kind, _) ->
                            blockHeight(text, kind, fontSp, lineFactor)
                        }
                    // أسطر الخريطة لا تلتف وتضبط حوافها بتوزيع المسافات،
                    // مع انضغاط أفقي محدود حتى 0.80 لأطول سطر. لذلك يمكن
                    // تكبير الخط قليلًا بدل ترك الأسطر قصيرة في وسط الصفحة.
                    fun fitsWidth(fontSp: Float): Boolean = blocks.all { (text, kind, _) ->
                        val sizeSp = when (kind) {
                            0 -> (fontSp * 0.82f).coerceIn(19f, 26f)
                            1 -> fontSp * 0.96f
                            else -> fontSp
                        }
                        val measured = measurer.measure(
                            AnnotatedString(text),
                            TextStyle(
                                fontFamily = MushafFontFamily,
                                fontSize = sizeSp.sp,
                                lineHeight = (sizeSp * 1.42f).sp,
                                fontWeight = if (kind == 0) FontWeight.Bold else FontWeight.Normal,
                                textAlign = if (kind >= 2) TextAlign.Justify else TextAlign.Center
                            ),
                            constraints = Constraints(maxWidth = Int.MAX_VALUE)
                        ).size.width
                        if (kind == 3) measured <= widthPx / 0.80f else measured <= widthPx
                    }
                    fun fits(fontSp: Float, lineFactor: Float): Boolean =
                        totalHeight(fontSp, lineFactor) <= targetPx && fitsWidth(fontSp)
                    // أكبر خط يسع العرض وارتفاع الصفحة المستهدف بتباعد
                    // أساسي معتدل، ثم يوزع الباقي داخل الكتلة نفسها.
                    val userScale = fontSizeSp / 27f
                    val maxFont = (38f * userScale).coerceIn(18f, 44f)
                    var loF = 11f
                    var hiF = maxFont
                    if (fits(hiF, 1.50f)) {
                        loF = hiF
                    } else {
                        repeat(8) {
                            val mid = (loF + hiF) / 2f
                            if (fits(mid, 1.50f)) loF = mid else hiF = mid
                        }
                    }
                    val bestFont = loF
                    var lo = 1.50f
                    var hi = 2.00f
                    if (totalHeight(bestFont, hi) > targetPx) {
                        repeat(8) {
                            val mid = (lo + hi) / 2f
                            if (totalHeight(bestFont, mid) <= targetPx) lo = mid else hi = mid
                        }
                    } else {
                        lo = hi
                    }
                    val bestLine = lo
                    bestFont to bestLine
                }
            }
            val pageFontSp = layout.first
            val pageLineFactor = layout.second

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(24.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "الجزء $juzName",
                        color = headerGold,
                        style = MaterialTheme.typography.labelMedium
                    )
                    Text(
                        surahName,
                        color = headerGold,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                Spacer(Modifier.height(4.dp))
                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    // الكتلة في الوسط: أي فراغ زائد عن نسبة الصفحة
                    // يتقسم فوقها وتحتها بالتساوي، لا فوق فقط.
                    verticalArrangement = Arrangement.Center
                ) {
                    blocks.forEach { (text, kind, _) ->
                        val sizeSp = when (kind) {
                            0 -> (pageFontSp * 0.82f).coerceIn(19f, 26f)
                            1 -> pageFontSp * 0.96f
                            else -> pageFontSp
                        }
                        if (kind == 3) {
                            MushafJustifiedLine(
                                text = text,
                                fontSizeSp = sizeSp,
                                pitchSp = sizeSp * pageLineFactor,
                                color = pageInk,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            Text(
                                text = text,
                                fontFamily = MushafFontFamily,
                                fontSize = sizeSp.sp,
                                lineHeight = (when (kind) {
                                    0 -> sizeSp * 1.35f
                                    1 -> sizeSp * 1.45f
                                    else -> sizeSp * pageLineFactor
                                }).sp,
                                fontWeight = if (kind == 0) FontWeight.Bold else FontWeight.Normal,
                                textAlign = if (kind >= 2) TextAlign.Justify else TextAlign.Center,
                                color = if (kind == 0) headerGold else pageInk,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().height(30.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (isBookmarked) Color(0xFF064E3B) else Color.Transparent
                            )
                            .border(1.dp, headerGold, RoundedCornerShape(50))
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isBookmarked) {
                            Icon(
                                Icons.Rounded.Bookmark,
                                contentDescription = "صفحة محفوظة",
                                tint = Color(0xFFF6D98B),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            toArabicDigits(page),
                            color = if (isBookmarked) Color.White else headerGold,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isBookmarked) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}

/** تطبيع بحث الفهرس: يقبل «الكهف» و«سورة الكهف» و١٨ و18 والهمزات المختلفة. */
internal fun normalizeIndexQuery(text: String): String {
    val westernDigits = text.map { ch ->
        when (ch) {
            in '٠'..'٩' -> ('0'.code + (ch.code - '٠'.code)).toChar()
            in '۰'..'۹' -> ('0'.code + (ch.code - '۰'.code)).toChar()
            else -> ch
        }
    }.joinToString("")
    return westernDigits
        .replace(Regex("[\\u064B-\\u065F\\u0670\\u06D6-\\u06ED]"), "")
        .replace('إ', 'ا').replace('أ', 'ا').replace('آ', 'ا').replace('ٱ', 'ا')
        .replace('ى', 'ي').replace('ة', 'ه').replace('ؤ', 'و').replace('ئ', 'ي')
        .trim().removePrefix("سورة").trim().replace(Regex("\\s+"), " ")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranScreen(
    preferences: AppPreferences,
    selectedSurahId: Int?,
    initialPage: Int?,
    onSelectSurahAt: (surahId: Int?, page: Int?) -> Unit,
    onSetBookmarkPage: (page: Int?, surahId: Int, firstAyahNumber: Int) -> Unit
) {
    val context = LocalContext.current
    val allSurahs = remember { DataRepository.quran(context) }
    // الحفظ بالصفحة؛ علامة الآية القديمة تُحوَّل لصفحتها عند القراءة.
    val effectiveBookmarkPage = remember(
        preferences.bookmarkPage, preferences.hasLegacyBookmark,
        preferences.lastReadSurahId, preferences.lastReadAyah
    ) { DataRepository.effectiveBookmarkPage(context, preferences) }
    var query by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    var showAjza by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var showFavorites by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var showSearch by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var showPages by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var showAhzab by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var showSajda by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var ayahQuery by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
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

    val selectedSurah = selectedSurahId?.let { id -> allSurahs.firstOrNull { it.id == id } }

    // رجوع التلفون: من السورة لقائمة السور، ومن اللوحات المفتوحة إغلاقها
    BackHandler(
        enabled = selectedSurah != null || showAjza || showFavorites ||
            showSearch || showPages || showAhzab || showSajda
    ) {
        when {
            selectedSurah != null -> onSelectSurahAt(null, null)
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
            state = androidx.compose.runtime.saveable.rememberSaveable(key = "QuranScreen-list-1", saver = androidx.compose.foundation.lazy.LazyListState.Saver) { androidx.compose.foundation.lazy.LazyListState() },            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                        .background(MaterialTheme.colorScheme.surface).padding(horizontal = 18.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("المصحف", style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text(if (showAjza) "٣٠ جزءًا" else "١١٤ سورة",
                        color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.Bold,
                        modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 14.dp, vertical = 8.dp))
                }
            }

            if (effectiveBookmarkPage != null) {
                item {
                    val bookmarkSurah = DataRepository.surahAtPage(
                        context, effectiveBookmarkPage
                    )
                    OutlinedButton(
                        onClick = {
                            onSelectSurahAt(
                                bookmarkSurah?.id ?: preferences.lastReadSurahId,
                                effectiveBookmarkPage
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Bookmark, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(
                            "أكمل القراءة من الصفحة المحفوظة • صفحة " +
                                toArabicDigits(effectiveBookmarkPage) +
                                (bookmarkSurah?.let { " • سورة ${it.name}" } ?: "")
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
                        t.replace(Regex("[\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u08F0-\\u08F2]"), "")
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
                                onSelectSurahAt(surah.id, ayah.page)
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
                            val targetPage = surah?.ayahs
                                ?.firstOrNull { it.number == ayahNum }?.page ?: 1
                            onSelectSurahAt(surahId, targetPage)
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
                            val targetPage = surah?.ayahs
                                ?.firstOrNull { it.number == ayahNum }?.page ?: 1
                            onSelectSurahAt(surahId, targetPage)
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
                        state = androidx.compose.runtime.saveable.rememberSaveable(key = "QuranScreen-grid-1", saver = androidx.compose.foundation.lazy.grid.LazyGridState.Saver) { androidx.compose.foundation.lazy.grid.LazyGridState() },                        columns = GridCells.Fixed(6),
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
                                            onSelectSurahAt(first.first.id, page)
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
            val normalizedQuery = normalizeIndexQuery(query)
            itemsIndexed(
                allSurahs.filter {
                    (!showFavorites || it.id in favoriteSurahs) &&
                        (normalizedQuery.isBlank() ||
                            normalizeIndexQuery(it.name).contains(normalizedQuery) ||
                            it.id.toString() == normalizedQuery)
                },
                key = { _, surah -> surah.id }
            ) { _, surah ->
                val startPage = DataRepository.surahStartPages[surah.id - 1]
                val startJuz = DataRepository.juzOfPage(startPage)
                val isFavorite = surah.id in favoriteSurahs
                NoorSurfaceCard(
                    modifier = Modifier.fillMaxWidth().clickable {
                        onSelectSurahAt(surah.id, startPage)
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .heightIn(min = 76.dp)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(extra.tintSurface)
                                .border(1.dp, extra.gold, RoundedCornerShape(13.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = toArabicDigits(surah.id),
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "سورة ${surah.name}",
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1
                            )
                            Text(
                                "${surah.revelationType} • ${toArabicDigits(surah.ayahs.size)} " +
                                    "${if (surah.ayahs.size in 3..10) "آيات" else "آية"} • " +
                                    "صفحة ${toArabicDigits(startPage)} • " +
                                    "الجزء ${toArabicDigits(startJuz)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                lineHeight = 19.sp
                            )
                        }
                        IconButton(
                            onClick = {
                                favoriteSurahs = if (isFavorite) {
                                    favoriteSurahs - surah.id
                                } else {
                                    favoriteSurahs + surah.id
                                }
                                favPrefs.edit()
                                    .putString("ids", favoriteSurahs.joinToString(","))
                                    .apply()
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                if (isFavorite) Icons.Rounded.Star
                                else Icons.Rounded.StarBorder,
                                contentDescription = if (isFavorite) {
                                    "إزالة سورة ${surah.name} من المفضلة"
                                } else {
                                    "إضافة سورة ${surah.name} إلى المفضلة"
                                },
                                tint = if (isFavorite) Color(0xFFD9A514)
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(25.dp)
                            )
                        }
                    }
                }
            }

            } else {
                val normalizedJuzQuery = normalizeIndexQuery(query)
                itemsIndexed(
                    ajza.filter { juz ->
                        val surahName = allSurahs.firstOrNull { it.id == juz.surahId }?.name ?: ""
                        normalizedJuzQuery.isBlank() ||
                            normalizeIndexQuery(juz.name).contains(normalizedJuzQuery) ||
                            normalizeIndexQuery(surahName).contains(normalizedJuzQuery) ||
                            juz.number.toString() == normalizedJuzQuery
                    },
                    key = { _, juz -> juz.number }
                ) { _, juz ->
                    val startSurah = allSurahs.firstOrNull { it.id == juz.surahId }
                    val startPage = startSurah?.ayahs?.firstOrNull { it.number == juz.ayah }?.page ?: 1
                    NoorSurfaceCard(
                        modifier = Modifier.fillMaxWidth().clickable {
                            onSelectSurahAt(juz.surahId, startPage)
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(juz.name, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                                    Text(
                                        "يبدأ بسورة ${startSurah?.name ?: ""} • آية ${toArabicDigits(juz.ayah)}" +
                                            " • صفحة ${toArabicDigits(startPage)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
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
        // مقلّب صفحات حقيقي: الصفحة المجاورة مركّبة وجاهزة قبل السحب،
        // والسحب يتبع الإصبع وينتهي بحركة ناعمة، فلا قفز ولا وميض.
        // بطاقة السورة في الفهرس تفتح أول صفحة للسورة دائمًا؛
        // صفحة العلامة لا تُفتح إلا من زر «أكمل القراءة» صراحة.
        val startPage = remember(selectedSurah.id, initialPage) {
            (initialPage ?: DataRepository.surahStartPages[selectedSurah.id - 1])
                .coerceIn(1, 604)
        }
        val pagerState = rememberPagerState(
            initialPage = (startPage - 1).coerceIn(0, 603)
        ) { 604 }
        val currentPage = pagerState.currentPage + 1
        var showListen by remember { mutableStateOf(false) }
        var reciterDlProgress by remember { mutableStateOf(-1f) }
        var reciterDlCancelled by remember { mutableStateOf(false) }
        var reciterSavedRefresh by remember { mutableIntStateOf(0) }
        // فهرس الصفحات يُبنى مرة واحدة بدل مسح كل الآيات عند كل تقليبة.
        val pageIndex = remember(allSurahs) {
            val index = Array(605) { mutableListOf<Pair<SurahData, List<AyahData>>>() }
            for (surah in allSurahs) {
                for ((page, ayahs) in surah.ayahs.groupBy { it.page }) {
                    if (page in 1..604) index[page].add(surah to ayahs)
                }
            }
            index
        }
        val pageGroups = pageIndex[currentPage]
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
        // كتل كل صفحة وقياسات خطها تُخزَّن، فالرجوع لصفحة مقروءة فوري.
        val blocksCache = remember {
            mutableMapOf<Pair<Int, Boolean>, List<Triple<String, Int, Boolean>>>()
        }
        val layoutCache = remember { mutableMapOf<String, Pair<Float, Float>>() }
        val mushafLayout = remember { DataRepository.mushafLayout(context) }
        fun blocksFor(page: Int): List<Triple<String, Int, Boolean>> =
            blocksCache.getOrPut(page to hideTextForHifz) {
                val layoutLines = if (hideTextForHifz) null else mushafLayout[page]
                if (layoutLines != null) {
                    // أسطر المصحف المدني كما هي: كل سطر كتلة واحدة لا تلتف،
                    // والنص من quran.json نفسه كلمة كلمة.
                    buildList {
                        var titledSurah = -1
                        for (line in layoutLines) {
                            val firstSeg = line.firstOrNull() ?: continue
                            // عنوان السورة وبسملتها قبل أول سطر يبدأ بها
                            if (firstSeg[1] == 1 && firstSeg[2] == 1 &&
                                titledSurah != firstSeg[0]
                            ) {
                                titledSurah = firstSeg[0]
                                val surah = allSurahs[firstSeg[0] - 1]
                                add(Triple("سورة " + surah.name, 0, true))
                                if (surah.id != 9 && surah.id != 1) {
                                    add(Triple(DataRepository.BASMALA, 1, false))
                                }
                            }
                            val text = line.joinToString(" ") { seg ->
                                val surah = allSurahs[seg[0] - 1]
                                val ayah = surah.ayahs[seg[1] - 1]
                                val words = ayah.text.split(" ")
                                val part = words.subList(
                                    (seg[2] - 1).coerceIn(0, words.size),
                                    seg[3].coerceIn(0, words.size)
                                ).joinToString(" ")
                                if (seg[3] >= words.size) {
                                    part + " ﴿" + toArabicDigits(seg[1]) + "﴾"
                                } else part
                            }
                            // بسملة الفاتحة آية أولى في الخريطة؛ تظهر بسطرها مع رقمها
                            val kind = if (page == 1 && firstSeg[0] == 1 &&
                                firstSeg[1] == 1
                            ) 1 else 3
                            add(Triple(text, kind, false))
                        }
                    }
                } else buildList {
                    for ((surah, ayahs) in pageIndex[page]) {
                        if (ayahs.first().number == 1) {
                            add(Triple("سورة " + surah.name, 0, true))
                            if (surah.id != 9) {
                                add(
                                    Triple(
                                        if (surah.id == 1) DataRepository.BASMALA + " ﴿١﴾"
                                        else DataRepository.BASMALA,
                                        1, false
                                    )
                                )
                            }
                        }
                        val shown = if (surah.id == 1) ayahs.filter { it.number != 1 } else ayahs
                        if (shown.isNotEmpty()) {
                            add(
                                Triple(
                                    if (hideTextForHifz) {
                                        shown.joinToString(" ") {
                                            "•••• ﴿" + toArabicDigits(it.number) + "﴾"
                                        }
                                    } else {
                                        shown.joinToString(" ") {
                                            DataRepository.ayahDisplayText(surah.id, it) +
                                                " ﴿" + toArabicDigits(it.number) + "﴾"
                                        }
                                    },
                                    2, false
                                )
                            )
                        }
                    }
                }
            }

        // صفحة قراءة غامرة: لا شريط علوي ولا سفلي أثناء القراءة؛
        // الضغط على الصفحة يُظهر الأدوات مؤقتًا، والسحب يقلب الصفحة.
        var showTools by remember(selectedSurah.id) { mutableStateOf(false) }
        LaunchedEffect(showTools, currentPage) {
            if (showTools) {
                kotlinx.coroutines.delay(3500L)
                showTools = false
            }
        }
        val isDarkPage = MaterialTheme.colorScheme.background.luminance() < 0.5f

        // ضغط مطول: يحفظ الصفحة الحالية، ومرة أخرى على المحفوظة يلغي الحفظ.
        fun toggleBookmarkPage(
            page: Int,
            groups: List<Pair<SurahData, List<AyahData>>>
        ) {
            val first = groups.firstOrNull() ?: return
            if (effectiveBookmarkPage == page) {
                onSetBookmarkPage(null, first.first.id, first.second.first().number)
                Toast.makeText(
                    context,
                    "اتلغى حفظ صفحة " + toArabicDigits(page),
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                onSetBookmarkPage(page, first.first.id, first.second.first().number)
                Toast.makeText(
                    context,
                    "🔖 اتحفظت صفحة " + toArabicDigits(page),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            // اتجاه المصحف ثابت: السحب لليمين يأتي بالصفحة التالية.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 1,
                    modifier = Modifier.fillMaxSize()
                ) { index ->
                    val page = index + 1
                    val groups = pageIndex[page]
                    MushafPage(
                        page = page,
                        blocks = blocksFor(page),
                        surahName = groups.firstOrNull()?.first?.name ?: selectedSurah.name,
                        juzName = juzNames[DataRepository.juzOfPage(page) - 1],
                        isDarkPage = isDarkPage,
                        fontSizeSp = fontSizeSp,
                        hideTextForHifz = hideTextForHifz,
                        layoutCache = layoutCache,
                        isBookmarked = effectiveBookmarkPage == page,
                        onTap = { showTools = !showTools },
                        onLongPress = { toggleBookmarkPage(page, groups) }
                    )
                }
            }

            if (showTools) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 40.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xF2064E3B))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { showTools = false; onSelectSurahAt(null, null) },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "رجوع للفهرس",
                            tint = Color.White
                        )
                    }
                    IconButton(
                        onClick = {
                            toggleBookmarkPage(currentPage, pageGroups)
                            showTools = false
                        },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            if (effectiveBookmarkPage == currentPage) {
                                Icons.Rounded.Bookmark
                            } else {
                                Icons.Rounded.BookmarkBorder
                            },
                            contentDescription = if (effectiveBookmarkPage == currentPage) {
                                "إلغاء حفظ الصفحة"
                            } else {
                                "احفظ الصفحة"
                            },
                            tint = if (effectiveBookmarkPage == currentPage) {
                                Color(0xFFF6D98B)
                            } else {
                                Color.White
                            }
                        )
                    }
                    IconButton(
                        onClick = { showTools = false; showListen = true },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Headphones,
                            contentDescription = "استماع",
                            tint = Color.White
                        )
                    }
                    IconButton(
                        onClick = { fontSizeSp = (fontSizeSp - 2f).coerceAtLeast(17f) },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            Icons.Rounded.TextDecrease,
                            contentDescription = "تصغير الخط",
                            tint = Color.White
                        )
                    }
                    IconButton(
                        onClick = { fontSizeSp = (fontSizeSp + 2f).coerceAtMost(38f) },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            Icons.Rounded.TextIncrease,
                            contentDescription = "تكبير الخط",
                            tint = Color.White
                        )
                    }
                }
            }
        }

        if (showListen) {
            ModalBottomSheet(onDismissRequest = { showListen = false }) {
                LazyColumn(
                    state = androidx.compose.runtime.saveable.rememberSaveable(key = "QuranScreen-list-2", saver = androidx.compose.foundation.lazy.LazyListState.Saver) { androidx.compose.foundation.lazy.LazyListState() },                    modifier = Modifier.fillMaxWidth().heightIn(max = 620.dp),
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
                        ) {
                            com.noor.islamic.audio.AudioDownload.validLocal(reciterFile)
                        }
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
                                            surahId = pageSurah.id,
                                            saveListening = true,
                                            listeningMode = "full:" + reciters[reciterIndex].server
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
                                                        val ok =
                                                            com.noor.islamic.audio
                                                                .AudioDownload.download(
                                                                    url, dest,
                                                                    cancelled = {
                                                                        reciterDlCancelled
                                                                    },
                                                                    onProgress = { p ->
                                                                        android.os.Handler(
                                                                            android.os.Looper
                                                                                .getMainLooper()
                                                                        ).post {
                                                                            reciterDlProgress = p
                                                                        }
                                                                    }
                                                                )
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
                                                                    !ok ->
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
                            surahDir.listFiles()?.count {
                                it.name.endsWith(".mp3") &&
                                    com.noor.islamic.audio.AudioDownload.isMp3(it)
                            } ?: 0
                        }
                        fun ayahFile(n: Int) = java.io.File(surahDir, "%03d.mp3".format(n))
                        fun playAyah(idx: Int) {
                            val sources = pageSurah.ayahs.map { ayah ->
                                val local = ayahFile(ayah.number)
                                if (com.noor.islamic.audio.AudioDownload
                                        .validLocal(local)
                                ) local.absolutePath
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
                                surahId = pageSurah.id,
                                saveListening = true,
                                listeningMode = "ayah:" + ayahReciters[ayahReciterIdx].second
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
                                                            if (!com.noor.islamic.audio
                                                                    .AudioDownload
                                                                    .validLocal(dest)
                                                            ) {
                                                                val ok =
                                                                    com.noor.islamic.audio
                                                                        .AudioDownload
                                                                        .download(
                                                                            "https://everyayah.com/data/" +
                                                                                ayahReciters[ayahReciterIdx]
                                                                                    .second + "/" +
                                                                                "%03d%03d.mp3".format(
                                                                                    pageSurah.id,
                                                                                    ayah.number
                                                                                ),
                                                                            dest,
                                                                            cancelled = {
                                                                                downloadCancelled
                                                                            }
                                                                        )
                                                                if (!ok && !downloadCancelled) {
                                                                    failed = true
                                                                }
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
