package pl.trailtracker.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Build
import android.os.Looper
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import pl.trailtracker.util.GeoPoint
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Źródło bieżącej pozycji. W trybie demo (symulacja GPS) pozycję ustawia [HikeTracker],
 * w przeciwnym razie pochodzi z FusedLocationProvider.
 */
class LocationRepository(private val context: Context) {

    private val client = LocationServices.getFusedLocationProviderClient(context)

    private val _gpsLocation = MutableStateFlow<GeoPoint?>(null)
    /** Ostatnia pozycja z prawdziwego GPS. */
    val gpsLocation: StateFlow<GeoPoint?> = _gpsLocation.asStateFlow()

    private val _simulatedLocation = MutableStateFlow<GeoPoint?>(null)
    /** Pozycja z symulacji (tryb demo). */
    val simulatedLocation: StateFlow<GeoPoint?> = _simulatedLocation.asStateFlow()

    private var updatesRunning = false

    private val callback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            result.lastLocation?.let {
                _gpsLocation.value = GeoPoint(it.latitude, it.longitude, if (it.hasAltitude()) it.altitude else null)
            }
        }
    }

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun startUpdates() {
        if (updatesRunning || !hasPermission()) return
        updatesRunning = true
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 2_000L)
            .setMinUpdateDistanceMeters(3f)
            .build()
        client.requestLocationUpdates(request, callback, Looper.getMainLooper())
        client.lastLocation.addOnSuccessListener { loc ->
            if (loc != null && _gpsLocation.value == null) {
                _gpsLocation.value = GeoPoint(loc.latitude, loc.longitude, if (loc.hasAltitude()) loc.altitude else null)
            }
        }
    }

    fun stopUpdates() {
        if (!updatesRunning) return
        client.removeLocationUpdates(callback)
        updatesRunning = false
    }

    fun setSimulated(point: GeoPoint?) {
        _simulatedLocation.value = point
    }

    /** Nazwa miejscowości dla współrzędnych (Geocoder), null gdy brak danych. */
    @Suppress("DEPRECATION")
    suspend fun placeName(point: GeoPoint): String? = withContext(Dispatchers.IO) {
        if (!Geocoder.isPresent()) return@withContext null
        val geocoder = Geocoder(context, Locale.forLanguageTag("pl-PL"))
        withTimeoutOrNull(3_000) {
          runCatching {
            if (Build.VERSION.SDK_INT >= 33) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(point.lat, point.lon, 1) { list ->
                        cont.resume(list.firstOrNull()?.let { it.locality ?: it.subAdminArea })
                    }
                }
            } else {
                geocoder.getFromLocation(point.lat, point.lon, 1)?.firstOrNull()?.let { it.locality ?: it.subAdminArea }
            }
          }.getOrNull()
        }
    }
}
