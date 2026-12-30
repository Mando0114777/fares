package com.noor.islamic.audio

import android.content.Context
import android.media.MediaPlayer
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * مشغل صوت عام واحد لمحراب: نفس المشغل للتلاوة الأونلاين والأوفلاين،
 * يكمل وانت بتتنقل بين الشاشات، ولا يُقفل بإغلاق شاشة.
 */
object GlobalAudio {

    /** ALERT = أذان أو ذكر ساعة: يوقفه زر الصوت أو قلب الهاتف. */
    enum class Kind { RECITATION, ALERT }

    var kind by mutableStateOf(Kind.RECITATION)
        private set

    /** صوت أذان/إشعار شغال أو بيجهز دلوقتي؟ */
    val alertActive: Boolean
        get() = kind == Kind.ALERT && visible

    private var player: MediaPlayer? = null
    private var queue: List<String> = emptyList()
    private var rawQueue: List<Int> = emptyList()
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
    private var saveListening = false
    private var listeningMode = ""
    private var volume = 1f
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
        surahId: Int,
        kind: Kind = Kind.RECITATION,
        saveListening: Boolean = false,
        listeningMode: String = "",
        volume: Float = 1f
    ) {
        this.kind = kind
        this.saveListening = saveListening && kind == Kind.RECITATION && surahId > 0
        this.listeningMode = listeningMode
        this.volume = volume.coerceIn(0f, 1f)
        queue = sources
        rawQueue = emptyList()
        this.labels = labels
        total = sources.size
        setTrackInfo(title, reciter, surahId)
        visible = true
        startService(context)
        playAt(context, startIndex)
    }

    /** تشغيل ملفات raw المضمّنة بمعرّفاتها مباشرة (أطفال: قصار السور والحروف). */
    fun playRawQueue(
        context: Context,
        resIds: List<Int>,
        labels: List<String>,
        title: String,
        reciter: String,
        surahId: Int = -1
    ) {
        kind = Kind.RECITATION
        saveListening = false
        listeningMode = ""
        volume = 1f
        queue = resIds.map { "" }
        rawQueue = resIds
        this.labels = labels
        total = resIds.size
        setTrackInfo(title, reciter, surahId)
        visible = true
        startService(context)
        playAt(context, 0)
    }

    fun playAt(context: Context, idx: Int) {
        if (idx !in queue.indices) {
            playing = false
            index = -1
            // الصوت خلص: اقفل المشغل والخدمة تمامًا حتى لا تبقى خدمة
            // أمامية صاحية تستهلك المعالج، ويرجع زر الصوت طبيعيًا
            close(context)
            return
        }
        index = idx
        // حفظ آخر موضع استماع للتلاوة فقط؛ الأذان وذكر الساعة والرقية
        // لا يمسحون موضع آخر تلاوة.
        if (saveListening) runCatching {
            context.getSharedPreferences("listening", Context.MODE_PRIVATE).edit()
                .putInt("surah", surahId)
                .putInt("ayah_index", idx)
                .putString("title", title)
                .putString("reciter", reciter)
                .putString("mode", listeningMode)
                .putLong("time", System.currentTimeMillis())
                .apply()
        }
        val p = ensurePlayer()
        runCatching {
            p.reset()
            // الأذان وذكر الساعة على مسار المنبه حتى لا يسكتهما وضع الصامت،
            // والتلاوة والرقية على مسار الوسائط العادي.
            p.setAudioAttributes(
                android.media.AudioAttributes.Builder()
                    .setUsage(
                        if (kind == Kind.ALERT)
                            android.media.AudioAttributes.USAGE_ALARM
                        else android.media.AudioAttributes.USAGE_MEDIA
                    )
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            val rawId = rawQueue.getOrNull(idx) ?: 0
            if (rawId != 0) {
                val afd = context.resources.openRawResourceFd(rawId)
                try {
                    p.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                } finally {
                    afd.close()
                }
            } else {
                val src = queue[idx]
                if (src.startsWith("android.resource://") || src.startsWith("content://") ||
                    src.startsWith("file://")
                ) {
                    p.setDataSource(context, android.net.Uri.parse(src))
                } else {
                    p.setDataSource(src)
                }
            }
            p.setVolume(volume, volume)
            p.setOnPreparedListener { it.start(); playing = true; retryCount = 0 }
            p.setOnCompletionListener { playAt(context, idx + 1) }
            p.setOnErrorListener { _, _, _ ->
                // إعادة محاولة واحدة تلقائيًا قبل إظهار الخطأ
                if (retryIdx != idx) { retryIdx = idx; retryCount = 0 }
                if (retryCount < 1) {
                    retryCount++
                    playAt(context, idx)
                } else if (queue.size > 1 && idx + 1 in queue.indices) {
                    // ملف واحد تالف (مثل تنزيل ناقص) لا يوقف الرقية أو
                    // التلاوة كلها: تجاوزه للذي بعده.
                    retryCount = 0
                    playAt(context, idx + 1)
                } else {
                    playing = false
                    Toast.makeText(
                        context,
                        if (kind == Kind.ALERT) "تعذر تشغيل صوت التنبيه"
                        else "تعذر تشغيل التلاوة — تأكد من الإنترنت واضغط تشغيل مرة أخرى",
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
                if (kind == Kind.ALERT) "تعذر تشغيل صوت التنبيه"
                else "تعذر تشغيل التلاوة — تأكد من الإنترنت واضغط تشغيل مرة أخرى",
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

    /**
     * إيقاف صوت الأذان/الإشعار فورًا (زر الصوت أو قلب الهاتف).
     * لا يمس التلاوة. يرجع true لو كان في صوت تنبيه فعلًا واتوقف.
     */
    fun stopAlert(context: Context): Boolean {
        if (!alertActive) return false
        close()
        runCatching {
            val intent = android.content.Intent(context, AudioPlaybackService::class.java)
                .setAction(AudioPlaybackService.ACTION_STOP)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
        return true
    }

    fun close() {
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        playing = false
        visible = false
        index = -1
    }

    /** إغلاق من الواجهة يوقف خدمة الصوت وإشعارها أيضًا. */
    fun close(context: Context) {
        close()
        runCatching {
            context.stopService(
                android.content.Intent(context, AudioPlaybackService::class.java)
            )
        }
    }

    fun currentLabel(): String = labels.getOrNull(index) ?: ""
}
