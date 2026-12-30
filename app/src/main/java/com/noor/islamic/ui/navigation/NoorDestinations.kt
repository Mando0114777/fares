package com.noor.islamic.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Book
import androidx.compose.ui.graphics.vector.ImageVector

enum class NoorTab(
    val route: String,
    val label: String,
    val title: String,
    val icon: ImageVector
) {
    HOME("home", "الرئيسية", "محراب", Icons.Rounded.Home),
    QURAN("quran", "المصحف", "المصحف الشريف", Icons.Rounded.AutoStories),
    TAFSIR("tafsir", "التفسير", "التفسير الميسر", Icons.Rounded.Book),
    PRAYER("prayer", "المؤذن", "المؤذن ومواقيت الصلاة", Icons.Rounded.Mosque),
    QIBLA("qibla", "القبلة", "اتجاه القبلة", Icons.Rounded.Explore),
    HADITH("hadith", "الأحاديث", "الأحاديث الشريفة المؤكدة", Icons.Rounded.MenuBook),
    ADHKAR("adhkar", "الأذكار", "الأذكار والأدعية", Icons.Rounded.SelfImprovement)
}
