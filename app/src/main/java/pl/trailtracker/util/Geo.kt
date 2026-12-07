package pl.trailtracker.util

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class GeoPoint(val lat: Double, val lon: Double, val altitude: Double? = null)

object Geo {
    /** Domyślna lokalizacja (Kudowa-Zdrój), gdy GPS jest niedostępny. */
    val KUDOWA = GeoPoint(50.4436, 16.2425, 400.0)

    /** Odległość w metrach (wzór haversine). */
    fun distanceM(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2) * sin(dLon / 2)
        return 2 * r * atan2(sqrt(a), sqrt(1 - a))
    }

    fun distanceM(a: GeoPoint, b: GeoPoint) = distanceM(a.lat, a.lon, b.lat, b.lon)
}
