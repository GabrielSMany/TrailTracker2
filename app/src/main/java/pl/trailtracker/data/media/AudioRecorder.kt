package pl.trailtracker.data.media

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import java.io.File

/** Prosty dyktafon (MediaRecorder → AAC/M4A) z pauzą. */
class AudioRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    var file: File? = null
        private set

    fun start(output: File) {
        val r = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(context) else @Suppress("DEPRECATION") MediaRecorder()
        r.setAudioSource(MediaRecorder.AudioSource.MIC)
        r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        r.setAudioEncodingBitRate(128_000)
        r.setAudioSamplingRate(44_100)
        r.setOutputFile(output.absolutePath)
        r.prepare()
        r.start()
        recorder = r
        file = output
    }

    fun pause() = recorder?.pause()
    fun resume() = recorder?.resume()

    /** Zatrzymuje nagrywanie i zwraca plik (null, jeśli nagranie się nie udało). */
    fun stop(): File? {
        val r = recorder ?: return null
        val result = runCatching { r.stop() }.isSuccess
        r.release()
        recorder = null
        val f = file
        file = null
        if (!result) f?.delete()
        return if (result) f else null
    }
}
