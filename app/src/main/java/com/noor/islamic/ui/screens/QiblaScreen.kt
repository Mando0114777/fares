package com.noor.islamic.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.graphics.SurfaceTexture
import android.hardware.GeomagneticField
import android.hardware.SensorManager
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.HandlerThread
import android.view.Surface
import android.view.TextureView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.noor.islamic.data.CityConfig
import com.noor.islamic.data.QiblaAstro
import com.noor.islamic.prayer.QiblaSensorManager
import com.noor.islamic.ui.components.NoorSurfaceCard
import com.noor.islamic.ui.components.toArabicDigits
import com.noor.islamic.ui.theme.LocalNoorColors
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** القبلة بخمس طرق مثل مصلي بلون مختلف: بوصلة، خريطة، واقع معزز، ظل، شمس وقمر. */

private enum class QiblaMethod(val label: String) {
    COMPASS("البوصلة"), MAP("الخريطة"), AR("الواقع المعزز"),
    SHADOW("الظل"), SUN_MOON("الشمس والقمر")
}

@Composable
fun QiblaScreen(city: CityConfig, onBack: () -> Unit = {}) {
    val context = LocalContext.current
    val extra = LocalNoorColors.current
    var method by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(QiblaMethod.COMPASS) }
    val bearing = remember(city.latitude, city.longitude) {
        QiblaAstro.bearing(city.latitude, city.longitude)
    }
    val distance = remember(city.latitude, city.longitude) {
        QiblaAstro.distanceKm(city.latitude, city.longitude)
    }
    val sensorManager = remember(context) { QiblaSensorManager(context) }
    val compassState by sensorManager.state.collectAsState()
    var simulatedAzimuth by remember { mutableFloatStateOf(0f) }
    // الحساسات تعمل فقط في الطرق التي تحتاج اتجاه الهاتف، وتقف عند مغادرتها
    val needsCompass = method == QiblaMethod.COMPASS ||
        method == QiblaMethod.MAP || method == QiblaMethod.AR
    DisposableEffect(sensorManager, needsCompass) {
        if (needsCompass) sensorManager.start()
        onDispose { sensorManager.stop() }
    }
    val declination = remember(city.latitude, city.longitude) {
        GeomagneticField(
            city.latitude.toFloat(), city.longitude.toFloat(), 0f,
            System.currentTimeMillis()
        ).declination
    }
    val azimuth = if (compassState.hasHardwareSensor) {
        (compassState.azimuthDegrees + declination + 360f) % 360f
    } else simulatedAzimuth
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) { delay(30_000); nowMillis = System.currentTimeMillis() }
    }

    LazyColumn(
        state = androidx.compose.runtime.saveable.rememberSaveable(key = "QiblaScreen-list-1", saver = androidx.compose.foundation.lazy.LazyListState.Saver) { androidx.compose.foundation.lazy.LazyListState() },        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surface).padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("رجوع ←", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { onBack() }.padding(6.dp))
                Text("بوصلة القبلة", style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.size(58.dp))
            }
        }
        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()) {
                Text(
                    "اتجاه الكعبة: ${"%.0f".format(bearing)}° • ${city.name}، ${city.country}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text(
                    "تبعد عن الكعبة ${toArabicDigits(distance.toInt())} كم • وجّه هاتفك نحو السهم الأخضر",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly) {
                QiblaMethod.entries.forEach { m ->
                    val selected = method == m
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) extra.tintSurface else Color.Transparent)
                            .clickable { method = m }
                            .padding(horizontal = 6.dp, vertical = 8.dp)
                    ) {
                        Text(when (m) {
                            QiblaMethod.COMPASS -> "🧭"; QiblaMethod.MAP -> "🗺"
                            QiblaMethod.AR -> "📷"; QiblaMethod.SHADOW -> "◐"
                            QiblaMethod.SUN_MOON -> "☀"
                        }, fontSize = 20.sp)
                        Text(m.label, fontSize = 11.sp,
                            color = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
        }
        item {
            when (method) {
                QiblaMethod.COMPASS -> CompassMethod(
                    bearing, azimuth, compassState.hasHardwareSensor,
                    compassState.accuracy == SensorManager.SENSOR_STATUS_ACCURACY_LOW,
                    simulatedAzimuth) { simulatedAzimuth = it }
                QiblaMethod.MAP -> MapMethod(city, bearing, azimuth)
                QiblaMethod.AR -> ArMethod(bearing, azimuth)
                QiblaMethod.SHADOW -> ShadowMethod(city, bearing, nowMillis)
                QiblaMethod.SUN_MOON -> SunMoonMethod(city, bearing, nowMillis)
            }
        }
        item {
            NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    when (method) {
                        QiblaMethod.COMPASS ->
                            "ضع هاتفك أفقيًا للحصول على أفضل نتيجة، بعيدًا عن المعادن، وحرّكه على شكل رقم ٨ للمعايرة. السهم يشير للقبلة وعلامة الكعبة عند طرفه."
                        QiblaMethod.MAP ->
                            "الخط الأزرق من موقعك باتجاه القبلة على الخريطة، والمثلث اتجاه وجه الهاتف الآن. بلاطات الخريطة تحتاج إنترنت، والخط والاتجاه يعملان بدونه."
                        QiblaMethod.AR ->
                            "وجّه الكاميرا حولك وحرّك الهاتف يمينًا أو يسارًا كما يرشدك الشريط حتى تستقر السجادة والسهم أمامك في اتجاه القبلة."
                        QiblaMethod.SHADOW ->
                            "ضع السهم الصغير موازيًا لظل عمود قائم ليشير السهم الكبير باتجاه القبلة."
                        QiblaMethod.SUN_MOON ->
                            "وجّه علامة الشمس (نهارًا) أو القمر (ليلًا) باتجاه قرصها في السماء ليشير السهم لاتجاه القبلة."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}

private fun signedDiff(target: Double, current: Float): Float {
    var d = ((target - current + 540.0) % 360.0) - 180.0
    return d.toFloat()
}

@Composable
private fun DialCanvas(
    bearing: Double, azimuth: Float, markerAzimuth: Double? = null,
    markerIsSun: Boolean = true, sizeDp: Int = 270
) {
    val extra = LocalNoorColors.current
    val primary = MaterialTheme.colorScheme.primary
    val needle = ((bearing - azimuth) + 360.0) % 360.0
    Canvas(modifier = Modifier.size(sizeDp.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val outerR = size.minDimension / 2f - 8.dp.toPx()
        val innerR = outerR - 16.dp.toPx()
        drawCircle(Color.White, outerR, center)
        drawCircle(Color(0xFF064E3B), outerR, center, style = Stroke(10.dp.toPx()))
        drawCircle(Color.White, innerR, center)
        // درجات البوصلة تدور مع اتجاه الهاتف
        for (deg in 0 until 360 step 15) {
            val a = Math.toRadians(deg - azimuth.toDouble() - 90.0)
            val r1 = innerR - if (deg % 90 == 0) 14.dp.toPx() else 8.dp.toPx()
            drawLine(Color(0xFFCBD5E1),
                Offset(center.x + (r1 * cos(a)).toFloat(), center.y + (r1 * sin(a)).toFloat()),
                Offset(center.x + (innerR * cos(a)).toFloat(), center.y + (innerR * sin(a)).toFloat()),
                strokeWidth = 1.5.dp.toPx())
        }
        // علامة الشمس/القمر/الظل
        if (markerAzimuth != null) {
            val a = Math.toRadians(markerAzimuth - azimuth - 90.0)
            val pos = Offset(center.x + ((innerR - 26.dp.toPx()) * cos(a)).toFloat(),
                center.y + ((innerR - 26.dp.toPx()) * sin(a)).toFloat())
            drawCircle(if (markerIsSun) Color(0xFFF59E0B) else Color(0xFF94A3B8),
                15.dp.toPx(), pos)
            drawCircle(Color.White, 15.dp.toPx(), pos, style = Stroke(2.dp.toPx()))
        }
        rotate(degrees = needle.toFloat(), pivot = center) {
            val tipY = center.y - innerR + 12.dp.toPx()
            val tailY = center.y + innerR - 20.dp.toPx()
            drawLine(Color(0xFF064E3B), center,
                Offset(center.x, tipY + 24.dp.toPx()), strokeWidth = 9.dp.toPx(),
                cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawLine(Color(0xFFD4AF37), center,
                Offset(center.x, tailY), strokeWidth = 9.dp.toPx(),
                cap = androidx.compose.ui.graphics.StrokeCap.Round)
            // الكعبة عند طرف السهم
            drawRoundRect(Color(0xFF151515),
                Offset(center.x - 11.dp.toPx(), tipY + 16.dp.toPx()),
                Size(22.dp.toPx(), 19.dp.toPx()), CornerRadius(3.dp.toPx(), 3.dp.toPx()))
            drawLine(Color(0xFFE4C35A),
                Offset(center.x - 11.dp.toPx(), tipY + 22.dp.toPx()),
                Offset(center.x + 11.dp.toPx(), tipY + 22.dp.toPx()), 3.dp.toPx())
        }
        drawCircle(Color(0xFF12241D), 13.dp.toPx(), center)
        drawCircle(Color(0xFFD4AF37), 13.dp.toPx(), center, style = Stroke(3.dp.toPx()))
    }
}

@Composable
private fun CompassMethod(
    bearing: Double, azimuth: Float, hasSensor: Boolean, lowAccuracy: Boolean,
    simulated: Float, onSimulated: (Float) -> Unit
) {
    val diff = signedDiff(bearing, azimuth)
    val aligned = abs(diff) < 3f
    var showCalibration by remember { mutableStateOf(false) }
    NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(if (aligned) "اتجاه صحيح ✓" else
                if (diff > 0) "حرّك الهاتف لليمين ${toArabicDigits(abs(diff).toInt())}°"
                else "حرّك الهاتف لليسار ${toArabicDigits(abs(diff).toInt())}°",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Box(contentAlignment = Alignment.Center) {
                DialCanvas(bearing, azimuth, sizeDp = 300)
                // حروف الجهات تدور مع القرص: موضع كل حرف بزاويته ناقص سمت الهاتف
                listOf("ش" to 0.0, "ق" to 90.0, "ج" to 180.0, "غ" to 270.0).forEach { (letter, deg) ->
                    val a = Math.toRadians(deg - azimuth - 90.0)
                    val radiusPx = with(androidx.compose.ui.platform.LocalDensity.current) { 112.dp.toPx() }
                    Text(letter,
                        modifier = Modifier.offset {
                            IntOffset((radiusPx * cos(a)).toInt(),
                                (radiusPx * sin(a)).toInt())
                        },
                        color = Color(0xFF94A3B8), fontWeight = FontWeight.Bold)
                }
            }
            Text("معايرة البوصلة", color = Color.White, fontWeight = FontWeight.Bold,
                modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(Color(0xFF064E3B))
                    .clickable { showCalibration = !showCalibration }
                    .padding(horizontal = 26.dp, vertical = 13.dp))
            if (showCalibration) {
                Text(
                    "للمعايرة: ابعد الهاتف عن المعادن والمغناطيس، وحرّكه في الهواء " +
                        "على شكل رقم ٨ عدة مرات، ثم ضعه أفقيًا وانتظر ثبات السهم.",
                    style = MaterialTheme.typography.bodyMedium)
            }
            if (!hasSensor) {
                Text("لا حساس بوصلة في هذا الجهاز — جرّب التدوير يدويًا:",
                    style = MaterialTheme.typography.labelMedium)
                Slider(value = simulated, onValueChange = onSimulated, valueRange = 0f..359f)
            } else if (lowAccuracy) {
                Text("دقة البوصلة منخفضة — حرّك الهاتف على شكل رقم ٨ للمعايرة",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun ShadowMethod(city: CityConfig, bearing: Double, nowMillis: Long) {
    val sun = remember(city.latitude, city.longitude, nowMillis / 60000) {
        QiblaAstro.sunPosition(city.latitude, city.longitude, nowMillis)
    }
    val shadowAz = (sun.azimuthDeg + 180.0) % 360.0
    val fromShadow = ((bearing - shadowAz) + 360.0) % 360.0
    NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (sun.altitudeDeg <= 0) {
                Text("الشمس تحت الأفق الآن فلا ظل — استخدم الشمس والقمر أو البوصلة.",
                    style = MaterialTheme.typography.bodyMedium)
            }
            // القرص ثابت على اتجاه الظل: العلامة فوق، وسهم القبلة بزاويته من الظل
            DialCanvas(bearing, shadowAz.toFloat(), markerAzimuth = shadowAz, markerIsSun = false)
            Text("اتجاه القبلة من الظل ${"%.2f".format(fromShadow)}° • " +
                "سمت الشمس الآن ${"%.1f".format(sun.azimuthDeg)}° وارتفاعها ${"%.1f".format(sun.altitudeDeg)}°",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SunMoonMethod(city: CityConfig, bearing: Double, nowMillis: Long) {
    val sun = remember(city.latitude, city.longitude, nowMillis / 60000) {
        QiblaAstro.sunPosition(city.latitude, city.longitude, nowMillis)
    }
    val moon = remember(city.latitude, city.longitude, nowMillis / 60000) {
        QiblaAstro.moonPosition(city.latitude, city.longitude, nowMillis)
    }
    val useSun = sun.altitudeDeg > -1.0
    val body = if (useSun) sun else moon
    val fromBody = ((bearing - body.azimuthDeg) + 360.0) % 360.0
    NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            DialCanvas(bearing, body.azimuthDeg.toFloat(),
                markerAzimuth = body.azimuthDeg, markerIsSun = useSun)
            Text(
                (if (useSun) "الشمس" else "القمر") +
                    ": سمتها ${"%.1f".format(body.azimuthDeg)}° وارتفاعها ${"%.1f".format(body.altitudeDeg)}°" +
                    " • القبلة منها بزاوية ${"%.2f".format(fromBody)}°",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (!useSun && moon.altitudeDeg <= 0) {
                Text("القمر أيضًا تحت الأفق الآن — استخدم البوصلة.",
                    style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** خريطة حقيقية ببلاطات OpenStreetMap وخط اتجاه القبلة من موقع المستخدم. */
@Composable
private fun MapMethod(city: CityConfig, bearing: Double, azimuth: Float) {
    val zoom = 14
    var tiles by remember(city.latitude, city.longitude) {
        mutableStateOf<Map<Pair<Int, Int>, ImageBitmap>>(emptyMap())
    }
    var loadFailed by remember { mutableStateOf(false) }
    var retryTick by remember { mutableIntStateOf(0) }
    val n = 2.0.pow(zoom)
    val xFloat = (city.longitude + 180.0) / 360.0 * n
    val latRad = Math.toRadians(city.latitude)
    val yFloat = (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / Math.PI) / 2.0 * n
    LaunchedEffect(city.latitude, city.longitude, retryTick) {
        withContext(Dispatchers.IO) {
            val result = mutableMapOf<Pair<Int, Int>, ImageBitmap>()
            for (dx in -1..1) for (dy in -1..1) {
                val tx = floor(xFloat).toInt() + dx
                val ty = floor(yFloat).toInt() + dy
                try {
                    val conn = URL("https://tile.openstreetmap.org/$zoom/$tx/$ty.png")
                        .openConnection() as HttpURLConnection
                    conn.setRequestProperty("User-Agent", "Mihrab/3.38 (charity app)")
                    conn.connectTimeout = 8000; conn.readTimeout = 8000
                    conn.inputStream.use { input ->
                        BitmapFactory.decodeStream(input)?.let {
                            result[dx to dy] = it.asImageBitmap()
                        }
                    }
                } catch (e: Exception) { /* بلا إنترنت: يظهر الخط على خلفية */ }
            }
            tiles = result
            loadFailed = result.isEmpty()
        }
    }
    val primary = MaterialTheme.colorScheme.primary
    val extra = LocalNoorColors.current
    NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Canvas(modifier = Modifier.fillMaxWidth().height(340.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(extra.tintSurface)) {
                val tilePx = size.width / 2.2f
                val fracX = (xFloat - floor(xFloat)).toFloat()
                val fracY = (yFloat - floor(yFloat)).toFloat()
                val originX = size.width / 2f - fracX * tilePx
                val originY = size.height / 2f - fracY * tilePx
                tiles.forEach { (offset, bmp) ->
                    drawImage(bmp,
                        dstOffset = androidx.compose.ui.unit.IntOffset(
                            (originX + offset.first * tilePx).toInt(),
                            (originY + offset.second * tilePx).toInt()),
                        dstSize = androidx.compose.ui.unit.IntSize(
                            tilePx.toInt() + 1, tilePx.toInt() + 1))
                }
                val center = Offset(size.width / 2f, size.height / 2f)
                // مخروط اتجاه وجه الهاتف
                val viewA = Math.toRadians(azimuth.toDouble() - 90.0)
                val cone = Path().apply {
                    moveTo(center.x, center.y)
                    lineTo(center.x + (150.dp.toPx() * cos(viewA - 0.45)).toFloat(),
                        center.y + (150.dp.toPx() * sin(viewA - 0.45)).toFloat())
                    lineTo(center.x + (150.dp.toPx() * cos(viewA + 0.45)).toFloat(),
                        center.y + (150.dp.toPx() * sin(viewA + 0.45)).toFloat())
                    close()
                }
                drawPath(cone, primary.copy(alpha = 0.25f))
                // خط القبلة
                val qA = Math.toRadians(bearing - 90.0)
                val end = Offset(center.x + (size.maxDimension * cos(qA)).toFloat(),
                    center.y + (size.maxDimension * sin(qA)).toFloat())
                drawLine(Color(0xFF1D4ED8), center, end, strokeWidth = 5.dp.toPx())
                drawCircle(Color(0xFFF97316), 13.dp.toPx(), center)
                drawCircle(Color.White, 6.dp.toPx(), center)
            }
            Text(
                if (loadFailed) "تعذر تحميل بلاطات الخريطة (تحتاج إنترنت) — خط القبلة واتجاهه ظاهرون."
                else "© OpenStreetMap contributors",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (loadFailed) {
                Button(onClick = { retryTick++ }) { Text("إعادة تحميل الخريطة") }
            }
        }
    }
}

/** واقع معزز بالكاميرا: سجادة وسهم يتحركان مع بوصلة الهاتف وإرشاد يمين/يسار. */
@Composable
private fun ArMethod(bearing: Double, azimuth: Float) {
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(
            context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()) { hasPermission = it }
    val diff = signedDiff(bearing, azimuth)
    val aligned = abs(diff) < 5f
    NoorSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!hasPermission) {
                Text("الواقع المعزز يحتاج إذن الكاميرا لعرض السجادة والسهم على ما حولك.",
                    style = MaterialTheme.typography.bodyMedium)
                Button(onClick = { launcher.launch(Manifest.permission.CAMERA) }) {
                    Text("السماح بالكاميرا")
                }
            } else {
                Box(modifier = Modifier.fillMaxWidth().height(380.dp)
                    .clip(RoundedCornerShape(16.dp)).background(Color.Black)) {
                    var cameraFailed by remember { mutableStateOf(false) }
                    CameraPreview(modifier = Modifier.fillMaxSize()) { cameraFailed = true }
                    if (cameraFailed) {
                        Text("تعذر فتح الكاميرا — جرّب إغلاق التطبيقات التي تستخدمها ثم أعد فتح القبلة.",
                            color = Color.White,
                            modifier = Modifier.align(Alignment.Center).padding(16.dp))
                    }
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width / 2f
                        // السجادة تنزاح أفقيًا بحسب فرق الاتجاه وتستقر في المنتصف عند القبلة
                        val shift = (-diff * 6f).coerceIn(-size.width / 2f, size.width / 2f)
                        val matW = size.width * 0.52f; val matH = size.height * 0.34f
                        val top = size.height * 0.58f
                        val mat = Path().apply {
                            moveTo(cx + shift - matW * 0.32f, top)
                            lineTo(cx + shift + matW * 0.32f, top)
                            lineTo(cx + shift + matW / 2f, top + matH)
                            lineTo(cx + shift - matW / 2f, top + matH)
                            close()
                        }
                        drawPath(mat, Color(0xFF7C2D12).copy(alpha = 0.88f))
                        drawPath(mat, Color(0xFFE4C35A), style = Stroke(3.dp.toPx()))
                        // سهم الاتجاه فوق السجادة
                        val arrow = Path().apply {
                            moveTo(cx + shift, top - 70.dp.toPx())
                            lineTo(cx + shift + 22.dp.toPx(), top - 18.dp.toPx())
                            lineTo(cx + shift + 8.dp.toPx(), top - 18.dp.toPx())
                            lineTo(cx + shift + 8.dp.toPx(), top + 6.dp.toPx())
                            lineTo(cx + shift - 8.dp.toPx(), top + 6.dp.toPx())
                            lineTo(cx + shift - 8.dp.toPx(), top - 18.dp.toPx())
                            lineTo(cx + shift - 22.dp.toPx(), top - 18.dp.toPx())
                            close()
                        }
                        drawPath(arrow, if (aligned) Color(0xFF22C55E) else Color(0xFFE4C35A))
                    }
                }
                Text(
                    when {
                        aligned -> "أنت في اتجاه القبلة ✓"
                        diff > 0 -> "حرّك الهاتف لليمين →"
                        else -> "← حرّك الهاتف لليسار"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.CenterHorizontally))
                Text("سجادة وسهم على صورة الكاميرا يتحركان ببوصلة الهاتف؛ ليست تتبعًا ثلاثي الأبعاد للأرضية.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun CameraPreview(modifier: Modifier = Modifier, onFailed: () -> Unit = {}) {
    val context = LocalContext.current
    val thread = remember { HandlerThread("qibla-camera").apply { start() } }
    val handler = remember { Handler(thread.looper) }
    var device by remember { mutableStateOf<CameraDevice?>(null) }
    DisposableEffect(Unit) {
        onDispose { device?.close(); thread.quitSafely() }
    }
    AndroidView(factory = { ctx ->
        TextureView(ctx).apply {
            surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) {
                    openCamera(ctx, st, handler) {
                        device = it
                        if (it == null) onFailed()
                    }
                }
                override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) {}
                override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                    device?.close(); device = null; return true
                }
                override fun onSurfaceTextureUpdated(st: SurfaceTexture) {}
            }
        }
    }, modifier = modifier)
}

private fun openCamera(
    context: Context, texture: SurfaceTexture, handler: Handler,
    onDevice: (CameraDevice?) -> Unit
) {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA)
        != PackageManager.PERMISSION_GRANTED) return
    val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    val cameraId = manager.cameraIdList.firstOrNull { id ->
        manager.getCameraCharacteristics(id)
            .get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
    } ?: manager.cameraIdList.firstOrNull() ?: return
    texture.setDefaultBufferSize(1280, 720)
    val surface = Surface(texture)
    try {
        manager.openCamera(cameraId, object : CameraDevice.StateCallback() {
            override fun onOpened(camera: CameraDevice) {
                onDevice(camera)
                camera.createCaptureSession(listOf(surface),
                    object : CameraCaptureSession.StateCallback() {
                        override fun onConfigured(session: CameraCaptureSession) {
                            val request = camera.createCaptureRequest(
                                CameraDevice.TEMPLATE_PREVIEW).apply {
                                addTarget(surface)
                            }
                            session.setRepeatingRequest(request.build(), null, handler)
                        }
                        override fun onConfigureFailed(session: CameraCaptureSession) {}
                    }, handler)
            }
            override fun onDisconnected(camera: CameraDevice) { camera.close(); onDevice(null) }
            override fun onError(camera: CameraDevice, error: Int) { camera.close(); onDevice(null) }
        }, handler)
    } catch (e: Exception) { onDevice(null) }
}
