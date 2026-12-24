package com.noor.islamic.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
fun TafsirScreen(onBookmarkAyah: (Int, Int) -> Unit = { _, _ -> }) {
    val context = LocalContext.current
    val allSurahs = remember { DataRepository.quran(context) }
    val tafsir = remember {
        val text = context.assets.open("tafsir.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(text)
        List(arr.length()) { i ->
            val inner = arr.getJSONArray(i)
            List(inner.length()) { j -> inner.getString(j) }
        }
    }
    var query by remember { mutableStateOf("") }
    var selectedId by remember { mutableStateOf<Int?>(null) }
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
    var ayahReciter by remember { mutableStateOf(0) }
    val ayahPlayer = remember { MediaPlayer() }
    DisposableEffect(Unit) { onDispose { runCatching { ayahPlayer.release() } } }

    if (selected == null) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    "التفسير الميسر • اختر سورة",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            item {
                OutlinedTextField(
                    value = query, onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    placeholder = { Text("ابحث باسم السورة أو رقمها...") }
                )
            }
            items(allSurahs.filter {
                query.isBlank() || it.name.contains(query.trim()) ||
                    it.id.toString() == query.trim()
            }, key = { it.id }) { surah ->
                NoorSurfaceCard(
                    modifier = Modifier.fillMaxWidth().clickable { selectedId = surah.id }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("سورة ${surah.name}", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${toArabicDigits(surah.ayahs.size)} آية • تفسيرها الميسر كامل",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            surah.name,
                            fontFamily = MushafFontFamily,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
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
                                onBookmarkAyah(selected.id, ayah.number)
                                Toast.makeText(
                                    context, "تم حفظ موضع القراءة", Toast.LENGTH_SHORT
                                ).show()
                            }) {
                                Icon(
                                    Icons.Rounded.Bookmark,
                                    contentDescription = "حفظ موضع القراءة",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(onClick = {
                                val clip = context.getSystemService(
                                    android.content.Context.CLIPBOARD_SERVICE
                                ) as android.content.ClipboardManager
                                clip.setPrimaryClip(
                                    android.content.ClipData.newPlainText(
                                        "فارس",
                                        ayah.text + "\nالتفسير الميسر: " +
                                            (tafsir.getOrNull(selected.id - 1)
                                                ?.getOrNull(ayah.number - 1) ?: "") +
                                            "\nسورة " + selected.name + " آية " +
                                            ayah.number + " — فارس"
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
                                            ayah.number + " — فارس"
                                    )
                                }
                                context.startActivity(
                                    android.content.Intent.createChooser(
                                        share, "مشاركة من فارس"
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
                                    ayahPlayer.reset()
                                    ayahPlayer.setDataSource(url)
                                    ayahPlayer.setOnPreparedListener { it.start() }
                                    ayahPlayer.setOnErrorListener { _, _, _ ->
                                        Toast.makeText(
                                            context,
                                            "تعذر تشغيل صوت الآية — تأكد من الإنترنت",
                                            Toast.LENGTH_LONG
                                        ).show()
                                        true
                                    }
                                    ayahPlayer.prepareAsync()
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
