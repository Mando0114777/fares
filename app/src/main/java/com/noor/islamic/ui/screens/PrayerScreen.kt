package com.noor.islamic.ui.screens

import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.NotificationsPaused
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.noor.islamic.data.AdhanAlertMode
import com.noor.islamic.data.AppPreferences
import com.noor.islamic.data.MuadhinVoice
import com.noor.islamic.data.PrayerKey
import com.noor.islamic.data.PrayerSchedule
import com.noor.islamic.data.PrayerTimeCalculator
import com.noor.islamic.ui.components.NoorSurfaceCard
import com.noor.islamic.ui.components.toArabicDigits
import com.noor.islamic.ui.theme.LocalNoorColors

@Composable
fun PrayerScreen(
    preferences: AppPreferences,
    schedule: PrayerSchedule,
    onCycleAdhanMode: (PrayerKey) -> Unit,
    onSelectMuadhin: (MuadhinVoice) -> Unit,
    onSelectCustomAdhan: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val extra = LocalNoorColors.current
    val (nextKey, _, _) = remember(schedule) { PrayerTimeCalculator.getNextPrayer(schedule) }

    var playingVoiceId by remember { mutableStateOf<String?>(null) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    fun stopPreview() {
        mediaPlayer?.release()
        mediaPlayer = null
        playingVoiceId = null
    }

    fun togglePreview(voice: MuadhinVoice) {
        if (playingVoiceId == voice.id) {
            stopPreview()
            return
        }
        stopPreview()
        val resId = context.resources.getIdentifier(voice.rawResName, "raw", context.packageName)
        if (resId == 0) {
            Toast.makeText(
                context,
                "الصوت غير متاح",
                Toast.LENGTH_LONG
            ).show()
            return
        }
        mediaPlayer = MediaPlayer.create(context, resId)?.apply {
            setOnCompletionListener { stopPreview() }
            start()
        }
        playingVoiceId = voice.id
    }

    DisposableEffect(Unit) {
        onDispose { stopPreview() }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Daily Prayer Times Table
        item {
            NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(extra.tintSurface)
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "مواقيت اليوم (اضغط لتبديل نوع التنبيه)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    PrayerKey.entries.forEachIndexed { idx, key ->
                        val isNext = key == nextKey
                        val mins = schedule.timesMinutes[key] ?: 0
                        val mode = preferences.adhanModes[key] ?: AdhanAlertMode.ADHAN
                        if (idx > 0) HorizontalDivider(color = extra.border)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isNext) extra.goldSoft else Color.Transparent)
                                .clickable { onCycleAdhanMode(key) }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(key.label, style = MaterialTheme.typography.titleMedium)
                                if (isNext) {
                                    Text(
                                        text = "القادمة",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(MaterialTheme.colorScheme.primary)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = PrayerTimeCalculator.formatMinutes(mins),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                val (icon, chipBg, chipFg) = when (mode) {
                                    AdhanAlertMode.ADHAN -> Triple(Icons.Rounded.NotificationsActive, MaterialTheme.colorScheme.primary, Color.White)
                                    AdhanAlertMode.SILENT -> Triple(Icons.Rounded.NotificationsPaused, extra.goldSoft, extra.gold)
                                    AdhanAlertMode.OFF -> Triple(Icons.Rounded.NotificationsOff, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(chipBg)
                                        .padding(horizontal = 8.dp, vertical = 5.dp)
                                ) {
                                    Icon(icon, contentDescription = mode.label, tint = chipFg, modifier = Modifier.size(15.dp))
                                    Text(mode.label, color = chipFg, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Multiple Muadhin Voices Selector
        item {
            NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("صوت المؤذن", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "اختر المؤذن المفضل لإشعارات الصلاة، أو أضف أذانًا من جوالك.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    MuadhinVoice.entries.forEach { voice ->
                        val selected = voice.id == preferences.muadhinVoiceId
                        val isPlaying = playingVoiceId == voice.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) extra.tintSurface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .clickable { onSelectMuadhin(voice) }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = voice.displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = voice.location,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (selected) {
                                    Text("مختار ✓", color = extra.gold, style = MaterialTheme.typography.labelMedium)
                                    Spacer(Modifier.size(4.dp))
                                }
                                IconButton(onClick = { togglePreview(voice) }) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                        contentDescription = "معاينة صوت ${voice.displayName}",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                    val customSelected = preferences.muadhinVoiceId == "custom"
                    val adhanPicker = rememberLauncherForActivityResult(
                        ActivityResultContracts.OpenDocument()
                    ) { uri: Uri? ->
                        if (uri != null) {
                            runCatching {
                                context.contentResolver.takePersistableUriPermission(
                                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                                )
                            }
                            onSelectCustomAdhan(uri.toString())
                            Toast.makeText(
                                context, "تم اختيار أذان من جوالك", Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (customSelected) extra.tintSurface
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            )
                            .clickable {
                                if (preferences.customAdhanUri != null) {
                                    onSelectCustomAdhan(preferences.customAdhanUri)
                                } else {
                                    adhanPicker.launch(arrayOf("audio/*"))
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "أذان من جوالي",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (customSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (customSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (preferences.customAdhanUri != null)
                                    "ملف صوتي اخترته من جهازك"
                                else "اختر ملف أذان صوتي من جهازك",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (customSelected) {
                            Text("مختار ✓", color = extra.gold, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Button(
                        onClick = { adhanPicker.launch(arrayOf("audio/*")) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("إضافة أذان من الجوال")
                    }
                }
            }
        }

    }
}
