package com.noor.islamic.ui.screens

import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noor.islamic.data.AppPreferences
import com.noor.islamic.data.CityConfig
import com.noor.islamic.data.IslamicSampleData
import com.noor.islamic.data.MuadhinVoice
import com.noor.islamic.ui.components.NoorSurfaceCard
import com.noor.islamic.data.AppSettings
import com.noor.islamic.data.CalculationMethod
import com.noor.islamic.data.PrayerKey
import com.noor.islamic.data.PrayerTimeCalculator
import androidx.compose.foundation.lazy.LazyRow as SettingsLazyRow

/** إعدادات الضبط: المظهر، الموقع، المؤذن، وعن التطبيق. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    preferences: AppPreferences,
    city: CityConfig,
    onToggleDarkMode: (Boolean) -> Unit,
    onAutoLocate: () -> Unit,
    onSelectCity: (String) -> Unit,
    onOpenPrayerSettings: () -> Unit,
    onSettingsChanged: () -> Unit = {},
    focusNotifications: Boolean = false
) {
    val context = LocalContext.current
    val voiceName = if (preferences.muadhinVoiceId == "custom") {
        "أذان من جوالك"
    } else {
        MuadhinVoice.entries.firstOrNull { it.id == preferences.muadhinVoiceId }?.displayName
            ?: MuadhinVoice.MAKKAH.displayName
    }

    // الجرس يفتح صفحة التنبيهات وإعداداتها مباشرة (بطاقة المؤذن والتنبيهات)
    val listState = androidx.compose.runtime.saveable.rememberSaveable(
        key = "settings-list-$focusNotifications",
        saver = LazyListState.Saver
    ) {
        LazyListState(firstVisibleItemIndex = if (focusNotifications) 2 else 0)
    }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.DarkMode,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.size(10.dp))
                            Column {
                                Text("الوضع الغامق", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    if (preferences.isDarkMode) "زمردي ليلي هادئ بنص كريمي"
                                    else "كريمي فاتح بنص أسود",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = preferences.isDarkMode,
                            onCheckedChange = onToggleDarkMode
                        )
                    }
                }
            }
        }

        item {
            NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.size(10.dp))
                        Column {
                            Text("الموقع والمدينة", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${city.country}، ${city.name} • " +
                                (com.noor.islamic.data.CalculationMethod.entries.firstOrNull {
                                    it.name == AppSettings.string(context, "calc_method", "")
                                }?.label ?: city.method.label),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onAutoLocate, modifier = Modifier.fillMaxWidth()) {
                        Text("تحديد موقعي تلقائيًا")
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "أو ابحث عن مدينتك:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    // الدول والمدن مخفية، لا تظهر إلا عند البحث
                    var cityQuery by remember { mutableStateOf("") }
                    androidx.compose.material3.OutlinedTextField(
                        value = cityQuery,
                        onValueChange = { cityQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        placeholder = { Text("ابحث باسم المدينة أو الدولة...") }
                    )
                    if (cityQuery.isNotBlank()) {
                        val normalizedCityQuery = normalizeIndexQuery(cityQuery)
                        val results = IslamicSampleData.cities.filter {
                            normalizeIndexQuery(it.name).contains(normalizedCityQuery) ||
                                normalizeIndexQuery(it.country).contains(normalizedCityQuery)
                        }
                        Spacer(Modifier.height(8.dp))
                        if (results.isEmpty()) {
                            Text(
                                "لا نتائج — جرّب اسمًا آخر أو حدّد موقعك تلقائيًا.",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(results, key = { it.id }) { option ->
                                    FilterChip(
                                        selected = preferences.autoLatitude == null &&
                                            preferences.cityId == option.id,
                                        onClick = { onSelectCity(option.id) },
                                        label = { Text("${option.name} • ${option.country}") }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Mosque,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.size(10.dp))
                        Column {
                            Text("المؤذن والتنبيهات", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "الصوت الحالي: $voiceName • تنبيه قبل كل صلاة بربع ساعة • ذكر كل ساعة",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onOpenPrayerSettings, modifier = Modifier.fillMaxWidth()) {
                        Text("صوت المؤذن وتنبيه كل صلاة من تبويب المؤذن")
                    }
                }
            }
        }

        item {
            // إعدادات التذكيرات: مفاتيح وأوقات، وتنبيه قبل الصلاة (الافتراضي ١٥)
            val context = LocalContext.current
            val remPrefs = remember {
                context.getSharedPreferences("reminders", android.content.Context.MODE_PRIVATE)
            }
            var refresh by remember { mutableStateOf(0) }
            val reminderRows = listOf(
                Triple("morning", "أذكار الصباح", 7),
                Triple("evening", "أذكار المساء", 17),
                Triple("wird", "ورد القرآن", 20),
                Triple("kahf", "سورة الكهف (الجمعة)", 9)
            )
            NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("التذكيرات", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "تذكيرات يومية تعمل حتى بعد إعادة تشغيل الجوال",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    // تنبيه قبل الصلاة
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("تنبيه قبل الصلاة")
                        Switch(
                            checked = remPrefs.getBoolean("pre_prayer_enabled", true),
                            onCheckedChange = { v ->
                                remPrefs.edit().putBoolean("pre_prayer_enabled", v).apply()
                                refresh++; onSettingsChanged()
                            }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(5, 10, 15, 20, 30).forEach { mins ->
                            FilterChip(
                                selected = remPrefs.getInt("pre_prayer_minutes", 15) == mins,
                                onClick = {
                                    remPrefs.edit().putInt("pre_prayer_minutes", mins).apply()
                                    refresh++; onSettingsChanged()
                                },
                                label = { Text("$mins دقيقة") }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    // ذكر كل ساعة بصوت بشري — تشغيل وأذكار وساعات
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("ذكر كل ساعة")
                            Text(
                                "ذكر بصوت بشري كل ساعة، " +
                                    "تعمل دون إنترنت، ولا صوت مولد أبدًا",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = remPrefs.getBoolean("hourly_enabled", true),
                            onCheckedChange = { v ->
                                remPrefs.edit().putBoolean("hourly_enabled", v).apply()
                                com.noor.islamic.prayer.AdhanScheduler
                                    .scheduleHourlyDhikr(context)
                                refresh++
                            }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("ساعات العمل: من " +
                            remPrefs.getInt("hourly_start", 6).toString() +
                            " إلى " + remPrefs.getInt("hourly_end", 22).toString())
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = {
                                val h = (remPrefs.getInt("hourly_start", 6) + 23) % 24
                                remPrefs.edit().putInt("hourly_start", h).apply()
                                com.noor.islamic.prayer.AdhanScheduler
                                    .scheduleHourlyDhikr(context); refresh++
                            }) { Text("من -") }
                            TextButton(onClick = {
                                val h = (remPrefs.getInt("hourly_start", 6) + 1) % 24
                                remPrefs.edit().putInt("hourly_start", h).apply()
                                com.noor.islamic.prayer.AdhanScheduler
                                    .scheduleHourlyDhikr(context); refresh++
                            }) { Text("من +") }
                            TextButton(onClick = {
                                val h = (remPrefs.getInt("hourly_end", 22) + 23) % 24
                                remPrefs.edit().putInt("hourly_end", h).apply()
                                com.noor.islamic.prayer.AdhanScheduler
                                    .scheduleHourlyDhikr(context); refresh++
                            }) { Text("إلى -") }
                            TextButton(onClick = {
                                val h = (remPrefs.getInt("hourly_end", 22) + 1) % 24
                                remPrefs.edit().putInt("hourly_end", h).apply()
                                com.noor.islamic.prayer.AdhanScheduler
                                    .scheduleHourlyDhikr(context); refresh++
                            }) { Text("إلى +") }
                        }
                    }
                    Text("الأذكار المختارة (تتناوب كل ساعة):",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    com.noor.islamic.prayer.AdhanScheduler.hourlyAdhkar
                        .forEachIndexed { idx, (dhikrText, _) ->
                            val selectedNow = com.noor.islamic.prayer.AdhanScheduler
                                .hourlySelected(context)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(dhikrText, modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodyMedium)
                                Switch(
                                    checked = idx in selectedNow,
                                    onCheckedChange = { v ->
                                        val next = if (v) (selectedNow + idx).distinct()
                                            else selectedNow - idx
                                        if (next.isNotEmpty()) {
                                            remPrefs.edit().putString(
                                                "hourly_selected",
                                                next.joinToString(",")).apply()
                                            com.noor.islamic.prayer.AdhanScheduler
                                                .scheduleHourlyDhikr(context)
                                        }
                                        refresh++
                                    }
                                )
                            }
                        }
                    Spacer(Modifier.height(6.dp))
                    reminderRows.forEach { (key, label, defaultHour) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                label + " • الساعة " +
                                    remPrefs.getInt(key + "_hour", defaultHour).toString()
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = {
                                    val h = (remPrefs.getInt(key + "_hour", defaultHour) + 23) % 24
                                    remPrefs.edit().putInt(key + "_hour", h).apply()
                                    com.noor.islamic.prayer.AdhanScheduler
                                        .scheduleReminders(context)
                                    refresh++
                                }) { Text("-") }
                                TextButton(onClick = {
                                    val h = (remPrefs.getInt(key + "_hour", defaultHour) + 1) % 24
                                    remPrefs.edit().putInt(key + "_hour", h).apply()
                                    com.noor.islamic.prayer.AdhanScheduler
                                        .scheduleReminders(context)
                                    refresh++
                                }) { Text("+") }
                                Switch(
                                    checked = remPrefs.getBoolean(key + "_enabled", true),
                                    onCheckedChange = { v ->
                                        remPrefs.edit().putBoolean(key + "_enabled", v).apply()
                                        com.noor.islamic.prayer.AdhanScheduler
                                            .scheduleReminders(context)
                                        refresh++
                                    }
                                )
                            }
                        }
                    }
                    if (refresh < 0) Text("")
                }
            }
        }

        item {
            // عباداتي اليومية: قائمة يومية تُحفظ على الجهاز وتتجدد كل يوم
            val context = LocalContext.current
            val today = remember {
                java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                    .format(java.util.Date())
            }
            val dailyPrefs = remember {
                context.getSharedPreferences("daily_worship", android.content.Context.MODE_PRIVATE)
            }
            val worshipItems = listOf(
                "fajr" to "صلاة الفجر", "dhuhr" to "صلاة الظهر", "asr" to "صلاة العصر",
                "maghrib" to "صلاة المغرب", "isha" to "صلاة العشاء",
                "morning" to "أذكار الصباح", "evening" to "أذكار المساء",
                "quran" to "قراءة من القرآن"
            )
            var done by remember {
                mutableStateOf(
                    worshipItems.map { it.first }
                        .filter { dailyPrefs.getBoolean(today + "_" + it, false) }.toSet()
                )
            }
            NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.size(10.dp))
                        Column {
                            Text("عباداتي اليومية", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "أنجزت ${done.size} من ${worshipItems.size} اليوم",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    worshipItems.forEach { (key, label) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = key in done,
                                onCheckedChange = { checked ->
                                    dailyPrefs.edit().putBoolean(today + "_" + key, checked).apply()
                                    done = if (checked) done + key else done - key
                                }
                            )
                            Text(label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }

        item {
            // وضع السفر + صوت الأذان لكل صلاة
            val context = LocalContext.current
            val travelPrefs = remember {
                context.getSharedPreferences("travel", android.content.Context.MODE_PRIVATE)
            }
            var travelRefresh by remember { mutableStateOf(0) }
            NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("وضع السفر", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "يحدث الموقع والمواقيت تلقائيًا عند فتح التطبيق " +
                                    "ويعيد جدولة الأذان والتنبيهات والقبلة عند تغير المدينة، " +
                                    "بدون تتبع مستمر حفاظًا على البطارية.",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = travelPrefs.getBoolean("enabled", false),
                            onCheckedChange = { v ->
                                travelPrefs.edit().putBoolean("enabled", v).apply()
                                travelRefresh++
                                if (v) onAutoLocate()
                            }
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "صوت الأذان لكل صلاة",
                        style = MaterialTheme.typography.titleMedium
                    )
                    listOf(
                        "FAJR" to "الفجر", "DHUHR" to "الظهر", "ASR" to "العصر",
                        "MAGHRIB" to "المغرب", "ISHA" to "العشاء"
                    ).forEach { (key, label) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(label)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(0 to "كتم", 50 to "متوسط", 100 to "كامل")
                                    .forEach { (vol, volLabel) ->
                                        FilterChip(
                                            selected = travelPrefs.getInt(
                                                "adhan_vol_" + key, 100
                                            ) == vol,
                                            onClick = {
                                                travelPrefs.edit()
                                                    .putInt("adhan_vol_" + key, vol).apply()
                                                travelRefresh++
                                            },
                                            label = { Text(volLabel) }
                                        )
                                    }
                            }
                        }
                    }
                    if (travelRefresh < 0) Text("")
                }
            }
        }


        item {
            // أقسام الضبط مثل مصلي بلون مختلف، وكل بند شغال فعليًا
            val context = LocalContext.current
            var refresh by remember { mutableStateOf(0) }
            fun changed() { refresh++; onSettingsChanged() }
            @Composable
            fun SectionTitle(title: String) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
                )
            }
            @Composable
            fun SwitchRow(title: String, key: String, default: Boolean) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(title, style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f))
                    Switch(
                        checked = AppSettings.bool(context, key, default),
                        onCheckedChange = { AppSettings.setBool(context, key, it); changed() }
                    )
                }
            }
            @Composable
            fun ChipsRow(title: String, key: String, default: String,
                         options: List<Pair<String, String>>) {
                Column {
                    Text(title, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(6.dp))
                    SettingsLazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(options, key = { it.first }) { (value, label) ->
                            FilterChip(
                                selected = AppSettings.string(context, key, default) == value,
                                onClick = { AppSettings.setString(context, key, value); changed() },
                                label = { Text(label) }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
            if (refresh < 0) Text("")
            NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    SectionTitle("إعدادات عامة")
                    SwitchRow("تفعيل التنبيهات", "notifications", true)
                    SwitchRow(
                        "إشعار دائم بالصلاة القادمة فوق الشاشة",
                        "persistent_notif", true
                    )
                    Text(
                        "اسحب الشاشة من فوق وهتلاقي الصلاة القادمة ووقتها " +
                            "والتاريخ الهجري وعدّادًا وشريط تقدم، مع زري " +
                            "«الإعدادات» و«إيقاف». يبقى ثابتًا ما دام مفعّلًا.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    // حالة إذن الإشعارات والقناة فعليًا، لا شرح عام فقط:
                    // لو مغلق من إعدادات الهاتف يقال صراحة مع زر يفتح مكانه.
                    val notifPerm =
                        com.noor.islamic.prayer.PersistentPrayerNotification
                            .permissionGranted(context)
                    val notifChannelBlocked =
                        com.noor.islamic.prayer.PersistentPrayerNotification
                            .channelBlocked(context)
                    if (!notifPerm || notifChannelBlocked) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            if (!notifPerm)
                                "إذن إشعارات «محراب» مغلق من إعدادات الهاتف، " +
                                    "لذلك لا يظهر الإشعار الدائم ولا تنبيهات الأذان."
                            else
                                "قناة «الصلاة القادمة» مغلقة من إعدادات الهاتف، " +
                                    "لذلك لا يظهر الإشعار الدائم.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        Button(onClick = {
                            val intent = if (
                                android.os.Build.VERSION.SDK_INT >=
                                android.os.Build.VERSION_CODES.O
                            ) {
                                android.content.Intent(
                                    android.provider.Settings
                                        .ACTION_APP_NOTIFICATION_SETTINGS
                                ).putExtra(
                                    android.provider.Settings.EXTRA_APP_PACKAGE,
                                    context.packageName
                                )
                            } else {
                                android.content.Intent(
                                    android.provider.Settings
                                        .ACTION_APPLICATION_DETAILS_SETTINGS,
                                    android.net.Uri.parse(
                                        "package:" + context.packageName
                                    )
                                )
                            }
                            runCatching { context.startActivity(intent) }
                        }) { Text("فتح إعدادات إشعارات الهاتف") }
                    }
                    SwitchRow("العمل في الخلفية", "background", true)
                    SwitchRow("حل مشاكل الأذان لبعض الأجهزة", "adhan_fix", false)
                    ChipsRow("نمط صوت الأذان", "adhan_sound_mode", "full",
                        listOf("full" to "كامل", "medium" to "متوسط", "silent" to "صامت"))
                    ChipsRow("صيغة التوقيت", "time_format", "24",
                        listOf("24" to "٢٤ ساعة", "12" to "١٢ ساعة (ص/م)"))
                    ChipsRow("صوت التنبيه", "notif_sound", "default",
                        listOf("default" to "افتراضي", "vibrate" to "اهتزاز", "silent" to "صامت"))

                    SectionTitle("تصحيح مواقيت الصلاة")
                    ChipsRow("طريقة الحساب", "calc_method", "",
                        listOf("" to "حسب المدينة") +
                            CalculationMethod.entries.map { it.name to it.label })
                    ChipsRow("المذهب (حساب العصر)", "madhab", "shafii",
                        listOf("shafii" to "شافعي/جمهور", "hanafi" to "حنفي"))
                    SwitchRow("التوقيت الصيفي (+ساعة)", "dst", false)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("تصحيح مواقيت الصلاة (دقائق)",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f))
                        TextButton(onClick = {
                            AppSettings.setInt(context, "correction_minutes",
                                AppSettings.int(context, "correction_minutes", 0) - 1)
                            changed()
                        }) { Text("-") }
                        Text(AppSettings.int(context, "correction_minutes", 0).toString())
                        TextButton(onClick = {
                            AppSettings.setInt(context, "correction_minutes",
                                AppSettings.int(context, "correction_minutes", 0) + 1)
                            changed()
                        }) { Text("+") }
                    }
                    ChipsRow("المنطقة الزمنية", "timezone", "",
                        listOf("" to "حسب المدينة", "Asia/Riyadh" to "الرياض",
                            "Africa/Cairo" to "القاهرة", "Asia/Dubai" to "دبي",
                            "Europe/London" to "لندن", "America/New_York" to "نيويورك"))
                    ChipsRow("حساب الأماكن القطبية", "polar", "nearest",
                        listOf("nearest" to "أقرب خط عرض", "middle" to "منتصف الليل",
                            "none" to "بدون معالجة"))
                    Button(
                        onClick = {
                            AppSettings.setString(context, "calc_method", "")
                            AppSettings.setString(context, "madhab", "shafii")
                            AppSettings.setBool(context, "dst", false)
                            AppSettings.setInt(context, "correction_minutes", 0)
                            AppSettings.setString(context, "timezone", "")
                            AppSettings.setString(context, "polar", "nearest")
                            changed()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("الإعدادات الافتراضية للصلاة") }

                    SectionTitle("الموقع ووضع التنقل")
                    Text(
                        "تحديد الموقع ووضع السفر/التنقل في قسم الموقع والمدينة أعلاه، " +
                            "ويُحدَّث الموقع والمواقيت تلقائيًا عند فتح التطبيق.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    SectionTitle("إعدادات الأذكار والأذان")
                    SwitchRow("تنبيهات الأذكار", "adhkar_notif", true)
                    SwitchRow("شاشة الأذان كاملة عند دخول الصلاة", "adhan_screen", false)
                    SwitchRow("إظهار أوقات النهي عن الصلاة", "nahy_times", true)
                    if (AppSettings.bool(context, "nahy_times", true)) {
                        val sch = AppSettings.schedule(context, city)
                        val sunrise = sch.timesMinutes[PrayerKey.SUNRISE] ?: 0
                        val dhuhr = sch.timesMinutes[PrayerKey.DHUHR] ?: 0
                        val maghrib = sch.timesMinutes[PrayerKey.MAGHRIB] ?: 0
                        Text(
                            "أوقات النهي اليوم: بعد الشروق حتى " +
                                PrayerTimeCalculator.formatMinutes(sunrise + 15) +
                                " • قبل الظهر بقليل " +
                                PrayerTimeCalculator.formatMinutes(dhuhr - 10) +
                                " • قبل المغرب " +
                                PrayerTimeCalculator.formatMinutes(maghrib - 15),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    val cacheSize = remember(refresh) {
                        fun dirSize(f: java.io.File): Long =
                            if (f.isDirectory) f.listFiles()?.sumOf { dirSize(it) } ?: 0
                            else f.length()
                        (dirSize(context.cacheDir) +
                            dirSize(java.io.File(context.filesDir, "audio")) +
                            dirSize(java.io.File(context.filesDir, "hadith-tr"))) / 1024
                    }
                    Text(
                        "البيانات المخزنة: " + cacheSize.toString() + " كيلوبايت (مؤقت وتلاوات محفوظة)",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Button(
                        onClick = {
                            context.cacheDir.deleteRecursively()
                            java.io.File(context.filesDir, "audio").deleteRecursively()
                            java.io.File(context.filesDir, "hadith-tr").deleteRecursively()
                            changed()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("مسح البيانات المخزنة المؤقتة") }

                    SectionTitle("التنبيهات")
                    SwitchRow("تنبيه الأذان والإقامة", "iqama_notif", false)
                    SwitchRow("تنبيهات النوافل (الضحى والوتر)", "nawafil_notif", false)
                    SwitchRow("تنبيه الجمعة (سورة الكهف)", "friday_notif", true)
                    SwitchRow("تنبيهات الصيام (الاثنين والخميس)", "fasting_notif", false)
                    SwitchRow("صامت أثناء الصلاة", "silent_prayer", false)
                    if (AppSettings.bool(context, "silent_prayer", false)) {
                        val dndGranted = android.os.Build.VERSION.SDK_INT < 23 ||
                            (context.getSystemService(android.content.Context.NOTIFICATION_SERVICE)
                                as android.app.NotificationManager)
                                .isNotificationPolicyAccessGranted
                        Text(
                            if (dndGranted) {
                                "إذن «عدم الإزعاج» ممنوح، فيُكتم الرنين وقت الصلاة " +
                                    "ويعود بعده بنصف ساعة."
                            } else {
                                "يحتاج إذن «عدم الإزعاج» من إعدادات أندرويد، " +
                                    "وبدونه لن يُعدَّل الرنين."
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!dndGranted) {
                            Button(
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            android.content.Intent(
                                                android.provider.Settings
                                                    .ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS
                                            )
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("منح إذن عدم الإزعاج") }
                        }
                    }
                    SwitchRow("تنبيهات الفوائد وورد القرآن", "benefits_notif", true)
                }
            }
        }

        item {
            NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    val context = LocalContext.current
                    Text("ويدجت أعلى الشاشة", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "ويدجت دائم على الشاشة الرئيسية يعطيك التاريخ الهجري " +
                            "وكم متبقي على الصلاة القادمة بعدّاد حي، دون فتح التطبيق.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            val manager = android.appwidget.AppWidgetManager
                                .getInstance(context)
                            val provider = android.content.ComponentName(
                                context,
                                com.noor.islamic.widget.NextPrayerWidgetProvider::class.java
                            )
                            val pinned = if (
                                android.os.Build.VERSION.SDK_INT >= 26 &&
                                manager.isRequestPinAppWidgetSupported
                            ) {
                                manager.requestPinAppWidget(provider, null, null)
                            } else false
                            if (!pinned) {
                                android.widget.Toast.makeText(
                                    context,
                                    "اضغط مطولًا على الشاشة الرئيسية ثم اختر " +
                                        "الأدوات المصغرة ثم محراب",
                                    android.widget.Toast.LENGTH_LONG
                                ).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("إضافة الويدجت أعلى الشاشة") }
                }
            }
        }

        item {
            NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    val context = LocalContext.current
                    Text("عن التطبيق", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Button(
                        onClick = {
                            val favSurahs = context.getSharedPreferences(
                                "favorite_surahs", android.content.Context.MODE_PRIVATE
                            ).getString("ids", "")
                            val favAyahs = context.getSharedPreferences(
                                "favorite_ayahs", android.content.Context.MODE_PRIVATE
                            ).getString("ids", "")
                            val savedPage = com.noor.islamic.data.DataRepository
                                .effectiveBookmarkPage(context, preferences)
                            val backup = "نسخة محراب الاحتياطية\n" +
                                "الصفحة المحفوظة: " +
                                (savedPage?.toString() ?: "لا توجد") + "\n" +
                                "مفضلة السور: " + favSurahs + "\n" +
                                "مفضلة الآيات: " + favAyahs + "\n" +
                                "مفضلة الأحاديث: " +
                                preferences.favoriteHadithIds.joinToString(",")
                            val share = android.content.Intent(
                                android.content.Intent.ACTION_SEND
                            ).apply {
                                type = "text/plain"
                                putExtra(android.content.Intent.EXTRA_TEXT, backup)
                            }
                            context.startActivity(
                                android.content.Intent.createChooser(
                                    share, "نسخ احتياطي — محراب"
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("نسخ احتياطي للمفضلة والعلامات") }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "عن التطبيق والمصادر: محراب صدقة جارية. المصحف بالرسم " +
                            "العثماني وخط حفص مجمع الملك فهد، التفسير الميسر، " +
                            "الأحاديث من البخاري ومسلم والأربعون النووية والقدسية، " +
                            "الأذكار من حصن المسلم، والمواقيت بحساب فلكي بموقعك. " +
                            "صوت الرقية الشرعية بصوت مشاري العفاسي، والأذكار والأدعية قراءة نصية، " +
                            "ولا يوجد صوت مولد في التطبيق.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "المصحف دون إنترنت: جاهز ✓ (١١٤ سورة • ٦٢٣٦ آية داخل التطبيق)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "محراب • إصدار ٣.٣٨\n" +
                            "المصحف بخط مصحف المدينة (مجمع الملك فهد) وبالرسم العثماني مشكّلًا، " +
                            "وفهرس سور وأجزاء، وأحاديث مؤكدة، ومؤذن وأذكار وقبلة.\n" +
                            "صدقة جارية، تقبل الله منا ومنكم.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(14.dp))
                    // غلاف بسيط هادئ في آخر الصفحة من تحت
                    androidx.compose.material3.Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                        colors = androidx.compose.material3.CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                "🤲",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "صدقة جارية على روح جدي حميدة وعمي توبة وابن عمي حمودة وخالي جابر، " +
                                    "وجميع موتانا وموتى المسلمين. ادعوا لهم بالرحمة والمغفرة.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                lineHeight = 22.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
