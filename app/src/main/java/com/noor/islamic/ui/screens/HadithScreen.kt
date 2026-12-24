package com.noor.islamic.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalContext
import com.noor.islamic.data.DataRepository
import com.noor.islamic.data.HadithItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.noor.islamic.ui.components.NoorSurfaceCard
import com.noor.islamic.ui.components.toArabicDigits
import com.noor.islamic.ui.theme.LocalNoorColors
import com.noor.islamic.ui.theme.QuranFontFamily

@Composable
fun HadithScreen(
    favoriteIds: Set<String>,
    onToggleFavorite: (String) -> Unit,
    language: String = "ar"
) {
    val extra = LocalNoorColors.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var selectedCollection by remember { mutableStateOf(DataRepository.hadithCollections[0].id) }
    var showFavoritesOnly by remember { mutableStateOf(false) }
    var loaded by remember { mutableStateOf<List<HadithItem>>(emptyList()) }
    // ترجمة معاني الأحاديث تحت الأصل العربي من طبعات fawazahmed0/hadith-api
    // المعروفة (إنجليزي/أردو/فرنسي/روسي للصحيحين، إنجليزي/فرنسي للنووية
    // والقدسية). الإسبانية والبرتغالية والصينية لا طبعة موثقة لها في المصدر،
    // فتظهر ملحوظة صريحة ويبقى الأصل العربي، بلا ترجمة آلية.
    val editionPrefix = mapOf(
        "en" to "eng", "ur" to "urd", "fr" to "fra", "ru" to "rus")[language]
    val editionAvailable = editionPrefix != null &&
        (selectedCollection == "bukhari" || selectedCollection == "muslim" ||
            language == "en" || language == "fr")
    var translations by remember { mutableStateOf<Map<Int, String>>(emptyMap()) }
    var translationState by remember { mutableStateOf("") }
    LaunchedEffect(selectedCollection, language) {
        translations = emptyMap()
        if (language == "ar") { translationState = ""; return@LaunchedEffect }
        if (!editionAvailable) { translationState = "unavailable"; return@LaunchedEffect }
        translationState = "loading"
        val edition = editionPrefix + "-" + selectedCollection
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val cache = java.io.File(context.filesDir, "hadith-tr/$edition.min.json")
                val json = if (cache.exists() && cache.length() > 0) cache.readText()
                else {
                    val conn = java.net.URL(
                        "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/$edition.min.json"
                    ).openConnection() as java.net.HttpURLConnection
                    conn.connectTimeout = 15000; conn.readTimeout = 30000
                    val text = conn.inputStream.bufferedReader().readText()
                    cache.parentFile?.mkdirs(); cache.writeText(text)
                    text
                }
                val arr = org.json.JSONObject(json).getJSONArray("hadiths")
                val map = HashMap<Int, String>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val num = o.optInt("hadithnumber", -1)
                    val text = o.optString("text").trim()
                    if (num > 0 && text.isNotEmpty() && !map.containsKey(num))
                        map[num] = text
                }
                map
            }.getOrNull()
        }
        if (result.isNullOrEmpty()) translationState = "error"
        else { translations = result; translationState = "ok" }
    }
    LaunchedEffect(selectedCollection) {
        loaded = withContext(Dispatchers.IO) { DataRepository.hadiths(context, selectedCollection) }
    }
    val filtered = remember(query, loaded, favoriteIds, showFavoritesOnly) {
        loaded.filter { item ->
            (!showFavoritesOnly || item.id in favoriteIds) &&
            (query.isBlank() || item.text.contains(query.trim()))
        }.take(300)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                placeholder = { Text("ابحث في الأحاديث الشريفة...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true
            )
        }

        item {
            Text(
                text = "الأحاديث المؤكدة فقط • الصحيحان والأربعون النووية والقدسية • ${toArabicDigits(DataRepository.totalHadiths)} حديثًا بدون إنترنت",
                style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary
            )
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(selected = showFavoritesOnly,
                        onClick = { showFavoritesOnly = !showFavoritesOnly },
                        label = { Text("المفضلة (${toArabicDigits(favoriteIds.size)})") })
                }
                items(DataRepository.hadithCollections) { col ->
                    FilterChip(
                        selected = selectedCollection == col.id,
                        onClick = { selectedCollection = col.id },
                        label = { Text("${col.title} (${toArabicDigits(col.count)})") }
                    )
                }
            }
        }

        if (language != "ar") {
            item {
                NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = when (translationState) {
                            "loading" -> "…"
                            "ok" -> com.noor.islamic.ui.I18n.tr(language,
                                "Translation of meanings below the Arabic original • Source: fawazahmed0/hadith-api editions",
                                "ترجمة المعاني تحت الأصل العربي")
                            "unavailable" -> com.noor.islamic.ui.I18n.tr(language,
                                "No verified translation edition is available for this language/collection in our source yet; the Arabic original remains. No machine translation is used.",
                                "لا توجد طبعة ترجمة موثقة لهذه اللغة/المجموعة في مصدرنا بعد؛ يبقى الأصل العربي، وبلا ترجمة آلية.")
                            else -> com.noor.islamic.ui.I18n.tr(language,
                                "Translation could not be loaded (internet needed first time, then cached). The Arabic original remains.",
                                "تعذر تحميل الترجمة (تحتاج إنترنت أول مرة ثم تُحفظ). يبقى الأصل العربي.")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "لا توجد أحاديث مطابقة لبحثك حالياً.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { hadith ->
                val isFav = hadith.id in favoriteIds
                NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(hadith.category, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Text(hadith.collection, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            text = "«${hadith.text}»",
                            fontFamily = QuranFontFamily,
                            fontSize = 19.sp,
                            lineHeight = 34.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val hadithNumber = hadith.id.substringAfterLast("_").toIntOrNull()
                        val translation = hadithNumber?.let { translations[it] }
                        if (translation != null) {
                            Text(
                                text = translation,
                                fontSize = 16.sp,
                                lineHeight = 26.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        HorizontalDivider(color = extra.border)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = hadith.source,
                                style = MaterialTheme.typography.labelMedium,
                                color = extra.gold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { onToggleFavorite(hadith.id) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isFav) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = if (isFav) extra.gold else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.size(4.dp))
                                    Text(if (isFav) "محفوظ" else "حفظ")
                                }
                                OutlinedButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString("«${hadith.text}» — ${hadith.source}"))
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
