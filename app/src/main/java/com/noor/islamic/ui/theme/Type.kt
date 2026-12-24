package com.noor.islamic.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.noor.islamic.R

/** Amiri — classic Naskh script for hadith/adhkar text. */
val QuranFontFamily: FontFamily = FontFamily(
    Font(R.font.amiri_regular, FontWeight.Normal),
    Font(R.font.amiri_bold, FontWeight.Bold)
)

/**
 * KFGQPC HAFS Uthmanic Script v0.18 — the King Fahd Complex (Madinah mushaf)
 * typeface, as in the printed Saudi mushaf page Ahmed sent. Used only for
 * mushaf text; the text itself stays in the naskh/imla'i spelling he asked
 * for (e.g. التَّوْرَاةَ), fully vocalised.
 */
val MushafFontFamily: FontFamily = FontFamily(
    Font(R.font.kfgqpc_hafs, FontWeight.Normal),
    Font(R.font.kfgqpc_hafs, FontWeight.Bold)
)
val UiFontFamily: FontFamily = FontFamily.SansSerif

val NoorTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = UiFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 34.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = UiFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 28.sp
    ),
    titleMedium = TextStyle(
        fontFamily = UiFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = QuranFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 20.sp,
        lineHeight = 38.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = UiFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 22.sp
    ),
    labelMedium = TextStyle(
        fontFamily = UiFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)
