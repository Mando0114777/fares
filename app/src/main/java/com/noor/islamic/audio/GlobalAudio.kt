package com.noor.islamic.audio

import android.content.Context
import android.media.MediaPlayer
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * مشغل صوت عام واحد لفارس: نفس المشغل للتلاوة الأونلاين والأوفلاين،
 * يكمل وانت بتتنقل بين الشاشات، ولا يُقفل بإغلاق شاشة.
 */
object GlobalAudio {
    private var player: MediaPlayer? = null
    private var queue: List<String> = emptyList()
    private var labels: List<String> = emptyList()

    var title by mutableStateOf("")
        private set
    var reciter by mutableStateOf("")
        private set
    var surahId by mutableIntStateOf(-1)
        private set
    var index by mutableIntStateOf(-1)
        private set
    var total by mutableIntStateOf(0)
        private set
    var playing by mutableStateOf(false)
        private set
    var visible by mutableStateOf(false)
        private set
    private var retryIdx = -1
    private var retryCount = 0

    private fun ensurePlayer(): MediaPlayer {
if (player == null) player = MediaPlayer()
        return player!!
    }

    fun setTrackInfo(title: String, reciter: String, surahId: Int) {
        this.title = title
        this.reciter = reciter
        this.surahId = surahId
    }

    fun playQueue(
        context: Context,
        sources: List<String>,
        labels: List<String>,
        startIndex: Int,
        title: String,
        reciter: String,
        surahId: Int
    ) {
        queue = sources
        this.labels = labels
        total = sources.size
        setTrackInfo(title, reciter, surahId)
        visible = true
        startService(context)
        playAt(context, startIndex)
    }

    fun playAt(context: Context, idx: Int) {
        if (idx !in queue.indices) {
            playing = false
            index = -1
            return
        }
        index = idx
        // حفظ آخر موضع استماع عند تغير الآية فقط
        runCatching {
            context.getSharedPreferences("listening", Context.MODE_PRIVATE).edit()
                .putInt("surah", surahId)
                .putInt("ayah_index", idx)
                .putString("title", title)
                .putString("reciter", reciter)
                .putLong("time", System.currentTimeMillis())
                .apply()
        }
        val p = ensurePlayer()
        runCatching {
            p.reset()
            val src = queue[idx]
            if (src.startsWith("android.resource://") || src.startsWith("content://") ||
                src.startsWith("file://")
            ) {
                p.setDataSource(context, android.net.Uri.parse(src))
            } else {
                p.setDataSource(src)
            }
            p.setOnPreparedListener { it.start(); playing = true; retryCount = 0 }
            p.setOnCompletionListener { playAt(context, idx + 1) }
            p.setOnErrorListener { _, _, _ ->
                // إعادة محاولة واحدة تلقائيًا قبل إظهار الخطأ
                if (retryIdx != idx) { retryIdx = idx; retryCount = 0 }
                if (retryCount < 1) {
                    retryCount++
                    playAt(context, idx)
                } else {
                    playing = false
                    Toast.makeText(
                        context,
                        "تعذر تشغيل التلاوة — تأكد من الإنترنت واضغط تشغيل مرة أخرى",
                        Toast.LENGTH_LONG
                    ).show()
                }
                true
            }
            p.prepareAsync()
        }.onFailure {
            playing = false
            Toast.makeText(
                context,
                "تعذر تشغيل التلاوة — تأكد من الإنترنت واضغط تشغيل مرة أخرى",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun toggle() {
        val p = player ?: return
        runCatching {
            if (playing) {
                p.pause(); playing = false
            } else {
                p.start(); playing = true
            }
        }
    }

    fun next(context: Context) = playAt(context, index + 1)
    fun previous(context: Context) = playAt(context, (index - 1).coerceAtLeast(0))

    private fun startService(context: Context) {
        runCatching {
            val intent = android.content.Intent(context, AudioPlaybackService::class.java)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }

    fun close() {
        runCatching { player?.stop() }
        playing = false
        visible = false
        index = -1
    }

    fun currentLabel(): String = labels.getOrNull(index) ?: ""
}
