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
import androidx.compose.material.icons.rounded.Share
import android.widget.Toast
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
    onToggleFavorite: (String) -> Unit
) {
    val extra = LocalNoorColors.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var query by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    var selectedCollection by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(DataRepository.hadithCollections[0].id) }
    var showFavoritesOnly by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var loaded by remember { mutableStateOf<List<HadithItem>>(emptyList()) }
    // الأحاديث بالعربية فقط؛ لا اختيار لغة واجهة ولا ترجمة مرتبطة به.
    LaunchedEffect(selectedCollection, showFavoritesOnly) {
        loaded = withContext(Dispatchers.IO) {
            if (showFavoritesOnly) {
                DataRepository.hadithCollections.flatMap {
                    DataRepository.hadiths(context, it.id)
                }
            } else {
                DataRepository.hadiths(context, selectedCollection)
            }
        }
    }
    var visibleCount by remember(selectedCollection, query, showFavoritesOnly) {
        mutableStateOf(100)
    }
    // توافق مع مفضلة النسخ القديمة بصيغة bukhari_402 قبل صيغة
    // bukhari_<index>_402.2 الحالية، حتى لا تختفي مفضلة محفوظة.
    fun favoriteKey(item: HadithItem): String {
        if (item.id in favoriteIds) return item.id
        val collectionId = item.id.substringBefore('_')
        val legacy = collectionId + "_" + item.numberLabel
        if (legacy in favoriteIds) return legacy
        // لا مطابقة بالرقم المقطوع: 402 غير 402.2، وخلطهما كان
        // يجعل حديثين مختلفين مفضلة واحدة. الترحيل الدقيق في
        // DataRepository.migrateLegacyHadithFavoriteIds.
        return item.id
    }
    fun isFavorite(item: HadithItem): Boolean = favoriteKey(item) in favoriteIds
    val filteredAll = remember(query, loaded, favoriteIds, showFavoritesOnly) {
        fun normalize(text: String) = normalizeIndexQuery(text)
            .replace('ؤ', 'و').replace('ئ', 'ي')
        val q = normalize(query)
        loaded.filter { item ->
            (!showFavoritesOnly || isFavorite(item)) &&
                (q.isBlank() || normalize(item.text).contains(q) ||
                    normalize(item.numberLabel) == q ||
                    normalize(item.collection).contains(q))
        }
    }
    val filtered = filteredAll.take(visibleCount)

    LazyColumn(
        state = androidx.compose.runtime.saveable.rememberSaveable(key = "HadithScreen-list-1", saver = androidx.compose.foundation.lazy.LazyListState.Saver) { androidx.compose.foundation.lazy.LazyListState() },        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                placeholder = { Text("ابحث برقم الحديث أو كلمات منه...") },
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
                val isFav = isFavorite(hadith)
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
                                    onClick = { onToggleFavorite(favoriteKey(hadith)) },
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
                                        Toast.makeText(context, "تم نسخ الحديث", Toast.LENGTH_SHORT).show()
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "نسخ الحديث", modifier = Modifier.size(16.dp))
                                }
                                OutlinedButton(
                                    onClick = {
                                        val share = android.content.Intent(
                                            android.content.Intent.ACTION_SEND
                                        ).apply {
                                            type = "text/plain"
                                            putExtra(
                                                android.content.Intent.EXTRA_TEXT,
                                                "«${hadith.text}» — ${hadith.source}"
                                            )
                                        }
                                        context.startActivity(
                                            android.content.Intent.createChooser(share, "مشاركة حديث")
                                        )
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = "مشاركة الحديث", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
            if (filteredAll.size > filtered.size) {
                item {
                    OutlinedButton(
                        onClick = { visibleCount += 100 },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            "عرض المزيد • الظاهر ${toArabicDigits(filtered.size)} من " +
                                toArabicDigits(filteredAll.size)
                        )
                    }
                }
            }
        }
    }
}
