package com.noor.islamic.audio

import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * تنزيل صوت موثّق: لا يُحفظ ملف «محفوظ دون إنترنت» إلا إن رجع الخادم
 * بنجاح وكان المحتوى MP3 حقيقيًا. قبل ذلك كان رد خطأ HTML يُحفظ كأنه
 * MP3 فيفشل التشغيل دائمًا ولا يُعاد تنزيله.
 */
object AudioDownload {

    /** فحص ترويسة MP3: وسم ID3 أو إطار MPEG صالح. */
    fun isMp3(file: File): Boolean {
        if (!file.exists() || file.length() < 1024L) return false
        return runCatching {
            file.inputStream().use { input ->
                val head = ByteArray(4)
                val read = input.read(head)
                if (read < 3) return false
                if (head[0] == 'I'.code.toByte() &&
                    head[1] == 'D'.code.toByte() &&
                    head[2] == '3'.code.toByte()
                ) return true
                // إطار MP3: 11 بت تزامن ثم طبقة MPEG صالحة.
                val b0 = head[0].toInt() and 0xFF
                val b1 = head[1].toInt() and 0xFF
                b0 == 0xFF && (b1 and 0xE0) == 0xE0 && (b1 and 0x06) != 0
            }
        }.getOrDefault(false)
    }

    /** ملف محلي صالح للتشغيل أوفلاين؟ الفاسد يُحذف ليعاد تنزيله/بثه. */
    fun validLocal(file: File): Boolean {
        if (!file.exists()) return false
        if (isMp3(file)) return true
        runCatching { file.delete() }
        return false
    }

    /**
     * تنزيل إلى dest عبر ملف مؤقت مع فحص الحالة والنوع والترويسة.
     * onProgress يتلقى نسبة 0..1 إن عُرف الحجم. يرجع true عند النجاح فقط.
     */
    fun download(
        url: String,
        dest: File,
        cancelled: () -> Boolean = { false },
        onProgress: (Float) -> Unit = {}
    ): Boolean {
        val part = File(dest.parentFile, dest.name + ".part")
        return runCatching {
            dest.parentFile?.mkdirs()
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.connectTimeout = 20_000
            conn.readTimeout = 60_000
            conn.instanceFollowRedirects = true
            if (conn.responseCode !in 200..299) {
                conn.disconnect()
                return false
            }
            val type = conn.contentType ?: ""
            if (type.isNotBlank() &&
                !type.contains("audio", ignoreCase = true) &&
                !type.contains("octet-stream", ignoreCase = true)
            ) {
                conn.disconnect()
                return false
            }
            val total = conn.contentLengthLong
            var doneBytes = 0L
            conn.inputStream.use { input ->
                part.outputStream().use { out ->
                    val buf = ByteArray(65_536)
                    while (true) {
                        if (cancelled()) break
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        doneBytes += n
                        if (total > 0) onProgress(doneBytes.toFloat() / total)
                    }
                }
            }
            conn.disconnect()
            if (cancelled() || !isMp3(part)) {
                part.delete()
                return false
            }
            if (dest.exists()) dest.delete()
            if (!part.renameTo(dest)) {
                part.copyTo(dest, overwrite = true)
                part.delete()
            }
            isMp3(dest)
        }.getOrElse {
            runCatching { part.delete() }
            false
        }
    }
}
