package pl.trailtracker.data.media

import android.annotation.SuppressLint
import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.os.StatFs
import pl.trailtracker.data.db.MemoryEntity
import pl.trailtracker.data.db.MemoryType
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Pliki multimediów: zdjęcia, filmy i nagrania leżą w pamięci aplikacji (`files/media`),
 * a w bazie zapisujemy tylko ich ścieżkę. Pliki wbudowane mają schemat `raw:` lub `drawable:`.
 */
class MediaStorage(private val context: Context) {

    val mediaDir: File = File(context.filesDir, "media").apply { mkdirs() }

    fun newFile(type: MemoryType): File {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val (prefix, ext) = when (type) {
            MemoryType.PHOTO -> "IMG" to "jpg"
            MemoryType.VIDEO -> "VID" to "mp4"
            MemoryType.AUDIO -> "AUD" to "m4a"
        }
        return File(mediaDir, "${prefix}_$stamp.$ext")
    }

    /** Identyfikator zasobu dla nazwy z `res/drawable(-nodpi)` lub `res/raw`. */
    @SuppressLint("DiscouragedApi")
    fun resId(name: String, type: String): Int =
        context.resources.getIdentifier(name, type, context.packageName)

    fun drawableId(name: String?): Int = name?.let { resId(it, "drawable") } ?: 0

    /** Uri do odtworzenia (ExoPlayer / MediaPlayer). */
    fun playableUri(uri: String): Uri = when {
        uri.startsWith("raw:") -> Uri.Builder()
            .scheme(ContentResolver.SCHEME_ANDROID_RESOURCE)
            .authority(context.packageName)
            .appendPath(resId(uri.removePrefix("raw:"), "raw").toString())
            .build()
        uri.startsWith("drawable:") -> Uri.Builder()
            .scheme(ContentResolver.SCHEME_ANDROID_RESOURCE)
            .authority(context.packageName)
            .appendPath(drawableId(uri.removePrefix("drawable:")).toString())
            .build()
        else -> Uri.fromFile(File(uri))
    }

    /** Model obrazu dla Coil: Int (zasób) albo File. */
    fun imageModel(memory: MemoryEntity): Any? = when {
        memory.type == MemoryType.AUDIO -> null
        memory.uri.startsWith("drawable:") -> drawableId(memory.uri.removePrefix("drawable:"))
        memory.uri.startsWith("raw:") -> memory.thumbnailName?.let { drawableId(it) }
        else -> File(memory.uri)
    }

    fun usedBytes(): Long = mediaDir.listFiles()?.sumOf { it.length() } ?: 0L

    fun totalBytes(): Long = StatFs(context.filesDir.absolutePath).totalBytes
}
