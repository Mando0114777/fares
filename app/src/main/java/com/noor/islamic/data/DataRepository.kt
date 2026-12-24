package com.noor.islamic.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Offline full data bundled in assets: 114 surahs (Uthmani, diacritized), the 604 Madani
 *  Mushaf page images and 345 adhkar in 135 categories. */
object DataRepository {
    private var quranCache: List<SurahData>? = null
    private var adhkarCache: List<DhikrCategory>? = null
    private val hadithCache = mutableMapOf<String, List<HadithItem>>()

    /** Confirmed hadith only: Sahih al-Bukhari, Sahih Muslim, Nawawi 40, Qudsi. */
    val hadithCollections = listOf(
        HadithCollection("bukhari", "صحيح البخاري", 7580),
        HadithCollection("muslim", "صحيح مسلم", 7360),
        HadithCollection("nawawi", "الأربعون النووية", 42),
        HadithCollection("qudsi", "الأحاديث القدسية", 40)
    )
    val totalHadiths: Int get() = hadithCollections.sumOf { it.count }

    fun hadiths(context: Context, collectionId: String): List<HadithItem> {
        hadithCache[collectionId]?.let { return it }
        val col = hadithCollections.firstOrNull { it.id == collectionId }
            ?: hadithCollections[0]
        val text = context.assets.open("hadith/${col.id}.json")
            .bufferedReader().use { it.readText() }
        val arr = JSONArray(text)
        val out = ArrayList<HadithItem>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val n = o.optInt("n", i + 1)
            out.add(HadithItem(
                id = "${col.id}_$n",
                text = o.getString("t"),
                category = "حديث رقم $n",
                collection = col.title,
                source = col.title
            ))
        }
        hadithCache[col.id] = out
        return out
    }
    /** البسملة كما هي في نص المصحف المدمج، تُعرض سطرًا لوحدها قبل آيات السورة. */
    const val BASMALA = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"

    /**
     * نص الآية للعرض: أول آية في كل سورة (عدا الفاتحة فبسملتها آية، والتوبة بلا بسملة)
     * مدمجة فيها البسملة في البيانات، فنفصلها للعرض فقط دون تغيير حرف من النص الأصلي.
     */
    fun ayahDisplayText(surahId: Int, ayah: AyahData): String {
        if (ayah.number != 1 || surahId == 1 || surahId == 9) return ayah.text
        return ayah.text
            .removePrefix(BASMALA)
            .removePrefix("بِّسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ")
            .trimStart()
    }

    fun quran(context: Context): List<SurahData> {
        quranCache?.let { return it }
        val text = context.assets.open("quran.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(text)
        val out = ArrayList<SurahData>(arr.length())
        for (i in 0 until arr.length()) {
            val s = arr.getJSONObject(i)
            val ayahsArr = s.getJSONArray("ayahs")
            val ayahs = ArrayList<AyahData>(ayahsArr.length())
            for (j in 0 until ayahsArr.length()) {
                val a = ayahsArr.getJSONObject(j)
                ayahs.add(AyahData(a.getInt("n"), a.getString("t"), a.optInt("p", 1)))
            }
            val id = s.getInt("id")
            out.add(SurahData(id, s.getString("name"), s.getString("rev"),
                showBasmalaHeader = id != 1 && id != 9, ayahs = ayahs))
        }
        quranCache = out
        return out
    }

    /** First Mushaf page of each surah (Madani 604-page layout), index 0 = Al-Fatiha. */
    val surahStartPages = listOf(
        1, 2, 50, 77, 106, 128, 151, 177, 187, 208, 221, 235, 249, 255, 262, 267, 282, 293,
        305, 312, 322, 332, 342, 350, 359, 367, 377, 385, 396, 404, 411, 415, 418, 428, 434,
        440, 446, 453, 458, 467, 477, 483, 489, 496, 499, 502, 507, 511, 515, 518, 520, 523,
        526, 528, 531, 534, 537, 542, 545, 549, 551, 553, 554, 556, 558, 560, 562, 564, 566,
        568, 570, 572, 574, 575, 577, 578, 580, 582, 583, 585, 586, 587, 587, 589, 590, 591,
        591, 592, 593, 594, 595, 595, 596, 596, 597, 597, 598, 598, 599, 599, 600, 600, 601,
        601, 601, 602, 602, 602, 603, 603, 603, 604, 604, 604
    )

    /** First Mushaf page of each juz (1..30). */
    val juzStartPages = listOf(
        1, 22, 42, 62, 82, 102, 121, 142, 162, 182, 201, 222, 242, 262, 282,
        302, 322, 342, 362, 382, 402, 422, 442, 462, 482, 502, 522, 542, 562, 582
    )

    fun juzOfPage(page: Int): Int = juzStartPages.count { it <= page }.coerceIn(1, 30)

    fun adhkar(context: Context): List<DhikrCategory> {
        adhkarCache?.let { return it }
        val text = context.assets.open("adhkar.json").bufferedReader().use { it.readText() }
        val obj = JSONObject(text)
        val out = mutableListOf<DhikrCategory>()
        val keys = obj.keys()
        var ci = 0
        while (keys.hasNext()) {
            val cat = keys.next(); ci++
            val arr = obj.getJSONArray(cat)
            val items = (0 until arr.length()).map { j ->
                val o = arr.getJSONObject(j)
                DhikrItem("c${ci}_$j", o.getString("t"), o.optString("d"),
                    o.optInt("c", 1).coerceAtLeast(1))
            }
            out.add(DhikrCategory("cat$ci", cat.trim(), items))
        }
        adhkarCache = out
        return out
    }

}
