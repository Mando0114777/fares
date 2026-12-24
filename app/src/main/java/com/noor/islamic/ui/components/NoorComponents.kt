package com.noor.islamic.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.noor.islamic.ui.theme.LocalNoorColors

/**
 * Reusable emerald gradient hero card with a subtle Islamic geometric star watermark.
 */
@Composable
fun IslamicHeroCard(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val extra = LocalNoorColors.current
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(listOf(extra.heroStart, extra.heroEnd))
            )
            .border(1.dp, Color(0x44E4C35A), shape)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val strokeColor = Color(0x22E4C35A)
            val step = 64.dp.toPx()
            var x = 0f
            while (x < size.width + step) {
                var y = 0f
                while (y < size.height + step) {
                    val r = 18.dp.toPx()
                    val path = Path().apply {
                        moveTo(x, y - r)
                        lineTo(x + r * 0.35f, y - r * 0.35f)
                        lineTo(x + r, y)
                        lineTo(x + r * 0.35f, y + r * 0.35f)
                        lineTo(x, y + r)
                        lineTo(x - r * 0.35f, y + r * 0.35f)
                        lineTo(x - r, y)
                        lineTo(x - r * 0.35f, y - r * 0.35f)
                        close()
                    }
                    drawPath(path, color = strokeColor, style = Stroke(width = 1.dp.toPx()))
                    drawCircle(color = strokeColor, radius = 4.dp.toPx(), center = Offset(x, y), style = Stroke(width = 1.dp.toPx()))
                    y += step
                }
                x += step
            }
        }
        content()
    }
}

@Composable
fun NoorSurfaceCard(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val extra = LocalNoorColors.current
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (highlighted) extra.tintSurface else MaterialTheme.colorScheme.surface)
            .border(
                width = 1.dp,
                color = if (highlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else extra.border,
                shape = shape
            ),
        content = content
    )
}

fun toArabicDigits(value: Int): String = toArabicDigits(value.toString())

fun toArabicDigits(raw: String): String {
    val map = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return buildString(raw.length) {
        for (ch in raw) {
            if (ch in '0'..'9') append(map[ch - '0']) else append(ch)
        }
    }
}
