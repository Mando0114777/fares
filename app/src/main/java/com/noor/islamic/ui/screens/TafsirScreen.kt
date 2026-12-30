package com.noor.islamic.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items as rowItems
import android.media.MediaPlayer
import android.widget.Toast
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noor.islamic.data.DataRepository
import com.noor.islamic.ui.components.NoorSurfaceCard
import com.noor.islamic.ui.components.toArabicDigits
import com.noor.islamic.ui.theme.MushafFontFamily
import org.json.JSONArray

/** التفسير في خلية لوحده: التفسير الميسر كاملًا أوفلاين، سورة سورة وآية آية. */
@Composable
fun TafsirScreen(onBookmarkPage: (Int, Int, Int) -> Unit = { _, _, _ -> }) {
    val context = LocalContext.current
    val allSurahs = remember { DataRepository.quran(context) }
    val tafsir by androidx.compose.runtime.produceState<List<List<String>>>(emptyList()) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val text = context.assets.open("tafsir.json").bufferedReader().use { it.readText() }
            val arr = JSONArray(text)
            List(arr.length()) { i ->
                val inner = arr.getJSONArray(i)
                List(inner.length()) { j -> inner.getString(j) }
            }
        }
    }
    var query by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    var selectedId by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<Int?>(null) }
    val selected = selectedId?.let { id -> allSurahs.firstOrNull { it.id == id } }

    // رجوع التلفون: من تفسير السورة لقائمة السور
    BackHandler(enabled = selected != null) { selectedId = null }
    val favPrefs = remember {
        context.getSharedPreferences("favorite_ayahs", android.content.Context.MODE_PRIVATE)
    }
    var favoriteAyahs by remember {
        mutableStateOf(
            favPrefs.getString("ids", "")!!.split(",").filter { it.isNotBlank() }.toSet()
        )
    }
    // صوت الآية: العفاسي / عبد الباسط مرتل / الحصري عبر everyayah SSSAAA.mp3
    val ayahReciters = listOf(
        "المنشاوي" to "Minshawy_Murattal_128kbps"
    )
    var ayahReciter by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(0) }
    var ayahPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    DisposableEffect(Unit) { onDispose { runCatching { ayahPlayer?.release() } } }

    if (selected == null) {
        LazyColumn(
            state = androidx.compose.runtime.saveable.rememberSaveable(key = "TafsirScreen-list-1", saver = androidx.compose.foundation.lazy.LazyListState.Saver) { androidx.compose.foundation.lazy.LazyListState() },            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                        .background(MaterialTheme.colorScheme.surface).padding(horizontal = 18.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    Text("التفسير الميسر", style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text("اختر سورة", color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.Bold,
                        modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 14.dp, vertical = 8.dp))
                }
            }
            item {
                OutlinedTextField(
                    value = query, onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    placeholder = { Text("ابحث باسم السورة أو رقمها...") }
                )
            }
            val normalizedQuery = normalizeIndexQuery(query)
            items(allSurahs.filter {
                normalizedQuery.isBlank() ||
                    normalizeIndexQuery(it.name).contains(normalizedQuery) ||
                    it.id.toString() == normalizedQuery
            }, key = { it.id }) { surah ->
                NoorSurfaceCard(
                    modifier = Modifier.fillMaxWidth().clickable { selectedId = surah.id }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        androidx.compose.foundation.layout.Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .border(1.dp, Color(0xFFC5A059), RoundedCornerShape(13.dp)),
                            contentAlignment = androidx.compose.ui.Alignment.Center
                        ) {
                            Text(
                                toArabicDigits(surah.id),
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
                                "${surah.revelationType} • ${toArabicDigits(surah.ayahs.size)} آية • " +
                                    "صفحة ${toArabicDigits(DataRepository.surahStartPages[surah.id - 1])} • " +
                                    "الجزء ${toArabicDigits(DataRepository.juzOfPage(DataRepository.surahStartPages[surah.id - 1]))}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        }
                    }
                }
            }
        }
    } else {
        LazyColumn(
            state = androidx.compose.runtime.saveable.rememberSaveable(key = "TafsirScreen-list-2", saver = androidx.compose.foundation.lazy.LazyListState.Saver) { androidx.compose.foundation.lazy.LazyListState() },            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                OutlinedButton(
                    onClick = { selectedId = null },
                    shape = RoundedCornerShape(12.dp)
                ) { Text("فهرس التفسير") }
            }
            item {
                Column {
                Text(
                    "تفسير سورة ${selected.name} — التفسير الميسر",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowItems(ayahReciters.indices.toList()) { i ->
                        FilterChip(
                            selected = ayahReciter == i,
                            onClick = { ayahReciter = i },
                            label = { Text("استمع: ${ayahReciters[i].first}") }
                        )
                    }
                }
                }
            }
            if (selected.showBasmalaHeader) {
                item {
                    Text(
                        DataRepository.BASMALA,
                        fontFamily = MushafFontFamily,
                        fontSize = 22.sp,
                        lineHeight = 44.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            items(selected.ayahs, key = { it.number }) { ayah ->
                NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "${DataRepository.ayahDisplayText(selected.id, ayah)} " +
                                "﴿${toArabicDigits(ayah.number)}﴾",
                            fontFamily = MushafFontFamily,
                            fontSize = 22.sp,
                            lineHeight = 44.sp,
                            textAlign = TextAlign.Justify,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            tafsir.getOrNull(selected.id - 1)?.getOrNull(ayah.number - 1) ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            lineHeight = 24.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            val favKey = "${selected.id}:${ayah.number}"
                            IconButton(onClick = {
                                favoriteAyahs = if (favKey in favoriteAyahs) {
                                    favoriteAyahs - favKey
                                } else {
                                    favoriteAyahs + favKey
                                }
                                favPrefs.edit()
                                    .putString("ids", favoriteAyahs.joinToString(","))
                                    .apply()
                            }) {
                                Icon(
                                    if (favKey in favoriteAyahs) Icons.Rounded.Favorite
                                    else Icons.Rounded.FavoriteBorder,
                                    contentDescription = "مفضلة الآية",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(onClick = {
                                val firstOnPage = selected.ayahs
                                    .firstOrNull { it.page == ayah.page } ?: ayah
                                onBookmarkPage(ayah.page, selected.id, firstOnPage.number)
                                Toast.makeText(
                                    context,
                                    "🔖 اتحفظت صفحة " + toArabicDigits(ayah.page),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }) {
                                Icon(
                                    Icons.Rounded.Bookmark,
                                    contentDescription = "حفظ صفحة الآية",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(onClick = {
                                val clip = context.getSystemService(
                                    android.content.Context.CLIPBOARD_SERVICE
                                ) as android.content.ClipboardManager
                                clip.setPrimaryClip(
                                    android.content.ClipData.newPlainText(
                                        "محراب",
                                        ayah.text + "\nالتفسير الميسر: " +
                                            (tafsir.getOrNull(selected.id - 1)
                                                ?.getOrNull(ayah.number - 1) ?: "") +
                                            "\nسورة " + selected.name + " آية " +
                                            ayah.number + " — محراب"
                                    )
                                )
                                Toast.makeText(context, "تم النسخ", Toast.LENGTH_SHORT).show()
                            }) {
                                Icon(
                                    Icons.Rounded.ContentCopy,
                                    contentDescription = "نسخ التفسير",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(onClick = {
                                val share = android.content.Intent(
                                    android.content.Intent.ACTION_SEND
                                ).apply {
                                    type = "text/plain"
                                    putExtra(
                                        android.content.Intent.EXTRA_TEXT,
                                        ayah.text + "\nالتفسير الميسر: " +
                                            (tafsir.getOrNull(selected.id - 1)
                                                ?.getOrNull(ayah.number - 1) ?: "") +
                                            "\nسورة " + selected.name + " آية " +
                                            ayah.number + " — محراب"
                                    )
                                }
                                context.startActivity(
                                    android.content.Intent.createChooser(
                                        share, "مشاركة من محراب"
                                    )
                                )
                            }) {
                                Icon(
                                    Icons.Rounded.Share,
                                    contentDescription = "مشاركة التفسير",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(onClick = {
                                val localAyah = java.io.File(
                                    context.filesDir,
                                    "audio/" + ayahReciters[ayahReciter].second + "/" +
                                        selected.id + "/" + "%03d.mp3".format(ayah.number)
                                )
                                val url = if (localAyah.exists() && localAyah.length() > 0)
                                    localAyah.absolutePath
                                else "https://everyayah.com/data/" +
                                    ayahReciters[ayahReciter].second + "/" +
                                    "%03d%03d.mp3".format(selected.id, ayah.number)
                                runCatching {
                                    val player = ayahPlayer ?: MediaPlayer().also { ayahPlayer = it }
                                    player.reset()
                                    player.setDataSource(url)
                                    player.setOnPreparedListener { it.start() }
                                    player.setOnErrorListener { _, _, _ ->
                                        Toast.makeText(
                                            context,
                                            "تعذر تشغيل صوت الآية — تأكد من الإنترنت",
                                            Toast.LENGTH_LONG
                                        ).show()
                                        true
                                    }
                                    player.prepareAsync()
                                }
                            }) {
                                Icon(
                                    Icons.Rounded.PlayArrow,
                                    contentDescription = "استمع للآية",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
