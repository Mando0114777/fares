package com.noor.islamic.ui.screens

import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.noor.islamic.R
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.NotificationsPaused
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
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
    var prayerTab by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(0) } // 0 مواقيت، 1 وضوء، 2 صلاة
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
        // أوقف أي صوت عام شغال حتى لا يغطي على المعاينة.
        com.noor.islamic.audio.GlobalAudio.close(context)
        val resId = context.resources.getIdentifier(voice.rawResName, "raw", context.packageName)
        if (resId == 0) {
            Toast.makeText(context, "الصوت غير متاح", Toast.LENGTH_LONG).show()
            return
        }
        val created = runCatching {
            MediaPlayer().apply {
                setAudioAttributes(
                    android.media.AudioAttributes.Builder()
                        .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                        .setContentType(
                            android.media.AudioAttributes.CONTENT_TYPE_MUSIC
                        )
                        .build()
                )
                setDataSource(
                    context,
                    android.net.Uri.parse(
                        "android.resource://" + context.packageName + "/" + resId
                    )
                )
                setVolume(1f, 1f)
                setOnErrorListener { _, _, _ ->
                    Toast.makeText(
                        context, "تعذر تشغيل هذا الصوت", Toast.LENGTH_LONG
                    ).show()
                    stopPreview()
                    true
                }
                setOnCompletionListener { stopPreview() }
                prepare()
                start()
            }
        }.getOrNull()
        if (created == null) {
            // لا نُظهر «يعمل» إلا بعد بدء التشغيل فعليًا.
            Toast.makeText(context, "تعذر تشغيل هذا الصوت", Toast.LENGTH_LONG).show()
            return
        }
        mediaPlayer = created
        playingVoiceId = voice.id
    }

    DisposableEffect(Unit) {
        onDispose { stopPreview() }
    }

    LazyColumn(
        state = androidx.compose.runtime.saveable.rememberSaveable(key = "PrayerScreen-list-1", saver = androidx.compose.foundation.lazy.LazyListState.Saver) { androidx.compose.foundation.lazy.LazyListState() },        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surface).padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("الصلاة والطهارة", style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(schedule.city.name, color = Color(0xFFB8912A), fontWeight = FontWeight.Bold)
                    Icon(Icons.Rounded.Place, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(17.dp))
                }
            }
        }
        item {
            // تقسيم واضح: المواقيت / تعليم الوضوء / تعليم الصلاة
            Row(
                modifier = Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("المواقيت", "تعليم الوضوء", "تعليم الصلاة").forEachIndexed { idx, label ->
                    val active = prayerTab == idx
                    Box(
                        modifier = Modifier.weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) Color(0xFF064E3B) else Color.Transparent)
                            .clickable { prayerTab = idx }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            label,
                            color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        if (prayerTab == 0) {
        // بطاقات مواقيت بيضاء منفصلة مثل اللقطة
        PrayerKey.entries.forEach { key ->
            item {
                val isNext = key == nextKey
                val mins = schedule.timesMinutes[key] ?: 0
                val mode = preferences.adhanModes[key] ?: AdhanAlertMode.ADHAN
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(if (isNext) 1.5.dp else 1.dp,
                            if (isNext) Color(0xFFD4AF37) else extra.border,
                            RoundedCornerShape(24.dp))
                        .clickable { onCycleAdhanMode(key) }
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(modifier = Modifier.size(11.dp).clip(CircleShape)
                            .background(if (isNext) Color(0xFF064E3B) else Color(0xFFCBD5E1)))
                        Text(key.label, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        if (isNext) Text("القادمة", color = Color.White, style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(Color(0xFF064E3B))
                                .padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(PrayerTimeCalculator.formatMinutes(mins),
                            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary)
                        val bellIcon = when (mode) {
                            AdhanAlertMode.ADHAN -> Icons.Rounded.Notifications
                            AdhanAlertMode.SILENT -> Icons.Rounded.NotificationsPaused
                            AdhanAlertMode.OFF -> Icons.Rounded.NotificationsOff
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(bellIcon, contentDescription = mode.label,
                                tint = if (mode == AdhanAlertMode.OFF) Color(0xFF94A3B8) else Color(0xFFF59E0B),
                                modifier = Modifier.size(26.dp))
                            Text(mode.label, style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        item {
            Text("اضغط أي وقت لتبديل نوع التنبيه", style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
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
        } else {
            item {
                PrayerGuideCard(isWudu = prayerTab == 1)
            }
        }

    }
}

@Composable
private fun PrayerGuideCard(isWudu: Boolean) {
    val extra = LocalNoorColors.current
    val steps = if (isWudu) listOf(
        Triple("النية والتسمية", "استحضر نية الوضوء في قلبك، ثم قل: بسم الله.", "مرة واحدة"),
        Triple("غسل الكفين", "اغسل كفيك إلى الرسغين مع تخليل الأصابع.", "ثلاث مرات"),
        Triple("المضمضة", "أدخل الماء إلى فمك وحرّكه جيدًا ثم أخرجه.", "ثلاث مرات"),
        Triple("الاستنشاق والاستنثار", "استنشق الماء برفق في أنفك، ثم أخرجه بيدك اليسرى.", "ثلاث مرات"),
        Triple("غسل الوجه", "اغسل وجهك كاملًا من منبت الشعر إلى الذقن، ومن الأذن إلى الأذن.", "ثلاث مرات"),
        Triple("غسل اليدين إلى المرفقين", "اغسل يدك اليمنى من أطراف الأصابع حتى المرفق، ثم اليسرى.", "ثلاث مرات"),
        Triple("مسح الرأس والأذنين", "امسح رأسك بالماء من الأمام إلى الخلف، ثم امسح أذنيك.", "مرة واحدة"),
        Triple("غسل الرجلين إلى الكعبين", "اغسل رجلك اليمنى مع الكعبين وتخليل الأصابع، ثم اليسرى. وبعده قل: أشهد أن لا إله إلا الله وحده لا شريك له، وأشهد أن محمدًا عبده ورسوله.", "ثلاث مرات")
    ) else listOf(
        Triple("القيام وتكبيرة الإحرام", "استقبل القبلة واقفًا، وارفع يديك حذو منكبيك وقل: الله أكبر.", "ركن"),
        Triple("قراءة الفاتحة", "ضع يدك اليمنى على اليسرى فوق الصدر، واقرأ سورة الفاتحة وما تيسر من القرآن.", "ركن"),
        Triple("الركوع", "انحنِ بظهر مستقيم، وضع يديك على ركبتيك، وقل: سبحان ربي العظيم ثلاث مرات.", "ركن"),
        Triple("الرفع من الركوع", "اعتدل واقفًا وقل: سمع الله لمن حمده، ربنا ولك الحمد.", "ركن"),
        Triple("السجود", "اسجد على الأعضاء السبعة: الجبهة مع الأنف، والكفين، والركبتين، وأطراف القدمين، وقل: سبحان ربي الأعلى ثلاث مرات.", "ركن"),
        Triple("الجلوس بين السجدتين", "اجلس مطمئنًا وقل: رب اغفر لي، رب اغفر لي، ثم اسجد السجدة الثانية.", "ركن"),
        Triple("التشهد والتسليم", "اقرأ التحيات والصلاة الإبراهيمية، ثم سلّم يمينًا ويسارًا: السلام عليكم ورحمة الله.", "ختام الصلاة")
    )
    var step by remember(isWudu) { mutableStateOf(0) }
    val current = steps[step]
    NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (isWudu) "تعليم الوضوء" else "تعليم الصلاة",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    "الخطوة " + toArabicDigits(step + 1) + " من " + toArabicDigits(steps.size),
                    style = MaterialTheme.typography.labelLarge,
                    color = extra.gold,
                    fontWeight = FontWeight.Bold
                )
            }
            LinearProgressIndicator(
                progress = { (step + 1).toFloat() / steps.size },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
                color = extra.gold
            )
            Image(
                painter = painterResource(
                    if (isWudu) R.drawable.kids_wudu else R.drawable.kids_prayer
                ),
                contentDescription = if (isWudu) "تعليم الوضوء بالصور" else "تعليم الصلاة بالصور",
                contentScale = ContentScale.FillWidth,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    current.first,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    current.third,
                    style = MaterialTheme.typography.labelMedium,
                    color = extra.gold,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clip(RoundedCornerShape(999.dp))
                        .background(extra.goldSoft)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Text(
                current.second,
                style = MaterialTheme.typography.bodyLarge,
                lineHeight = MaterialTheme.typography.bodyLarge.lineHeight
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { if (step > 0) step-- },
                    enabled = step > 0,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) { Text("السابق") }
                Button(
                    onClick = { if (step < steps.lastIndex) step++ },
                    enabled = step < steps.lastIndex,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) { Text("التالي") }
            }
        }
    }
}
