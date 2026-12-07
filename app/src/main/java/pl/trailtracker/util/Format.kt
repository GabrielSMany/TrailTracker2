package pl.trailtracker.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val PL = Locale.forLanguageTag("pl-PL")

fun Double.km(decimals: Int = 1): String = String.format(PL, "%.${decimals}f km", this)

fun Double.oneDecimal(): String = String.format(PL, "%.1f", this)

fun durationLabel(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h == 0 -> "$m min"
        m == 0 -> "$h h"
        else -> "$h h $m min"
    }
}

/** 222 s → "3:42", 3725 s → "1:02:05". */
fun clock(seconds: Long): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (h > 0) String.format(PL, "%d:%02d:%02d", h, m, s) else String.format(PL, "%d:%02d", m, s)
}

/** 52 000 ms → "00:52". */
fun mmss(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    return String.format(PL, "%02d:%02d", total / 60, total % 60)
}

fun coordLabel(lat: Double, lon: Double): String =
    String.format(PL, "%.4f° %s · %.4f° %s", abs(lat), if (lat >= 0) "N" else "S", abs(lon), if (lon >= 0) "E" else "W")

fun timeLabel(epochMs: Long): String = SimpleDateFormat("HH:mm", PL).format(Date(epochMs))

fun dateLabel(epochMs: Long): String = SimpleDateFormat("d MMM yyyy, HH:mm", PL).format(Date(epochMs))

fun walkMinutes(km: Double, speedKmh: Double = 3.0): Int = (km / speedKmh * 60).roundToInt()
