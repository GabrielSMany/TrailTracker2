package pl.trailtracker.ui.discover

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pl.trailtracker.data.db.Difficulty
import pl.trailtracker.data.db.TrailWithCount
import pl.trailtracker.data.location.LocationRepository
import pl.trailtracker.data.repository.SettingsRepository
import pl.trailtracker.data.repository.TrailRepository
import pl.trailtracker.util.Geo
import pl.trailtracker.util.GeoPoint
import java.util.Calendar

enum class TrailFilter(val label: String) { NEAR("Blisko"), EASY("Łatwe"), VIEWS("Widoki"), WATERFALLS("Wodospady") }

data class DiscoverUiState(
    val featured: TrailWithCount? = null,
    val trails: List<TrailWithCount> = emptyList(),
    val nearbyCount: Int = 0,
    val placeName: String = "Kudowa-Zdrój",
    val temperature: Int = 14,
    val filters: Set<TrailFilter> = setOf(TrailFilter.NEAR),
    val usingGps: Boolean = false,
)

class DiscoverViewModel(
    private val trails: TrailRepository,
    private val settings: SettingsRepository,
    private val location: LocationRepository,
) : ViewModel() {

    private val filters = MutableStateFlow(setOf(TrailFilter.NEAR))
    private val placeName = MutableStateFlow("Kudowa-Zdrój")

    private val here = combine(location.gpsLocation, location.simulatedLocation) { gps, sim -> sim ?: gps }

    val uiState: StateFlow<DiscoverUiState> = combine(
        trails.trailsWithCount(), filters, here, placeName,
    ) { all, active, point, place ->
        val origin = point ?: Geo.KUDOWA
        fun distKm(t: TrailWithCount) = Geo.distanceM(origin.lat, origin.lon, t.startLat, t.startLon) / 1000.0
        val nearby = all.filter { distKm(it) <= NEAR_RADIUS_KM }
        val featured = all.firstOrNull { it.isFeatured }
        val filtered = all
            .filter { it.id != featured?.id }
            .filter { t ->
                active.all { f ->
                    when (f) {
                        TrailFilter.NEAR -> distKm(t) <= NEAR_RADIUS_KM
                        TrailFilter.EASY -> t.difficulty == Difficulty.EASY
                        TrailFilter.VIEWS -> t.hasViews
                        TrailFilter.WATERFALLS -> t.hasWaterfalls
                    }
                }
            }
            .sortedBy { distKm(it) }
        DiscoverUiState(
            featured = featured,
            trails = filtered,
            nearbyCount = nearby.size,
            placeName = place,
            temperature = typicalTemperature(),
            filters = active,
            usingGps = point != null,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DiscoverUiState())

    init {
        // nazwa miejscowości dla bieżącej pozycji (Geocoder), domyślnie Kudowa-Zdrój
        viewModelScope.launch {
            here.map { it?.let { p -> GeoPoint(Math.round(p.lat * 100) / 100.0, Math.round(p.lon * 100) / 100.0) } }
                .distinctUntilChanged()
                .collect { p -> if (p != null) location.placeName(p)?.let { placeName.value = it } }
        }
    }

    fun toggleFilter(filter: TrailFilter) {
        filters.value = filters.value.let { if (filter in it) it - filter else it + filter }
    }

    fun selectTrail(trailId: Long) {
        viewModelScope.launch { settings.update { it.copy(selectedTrailId = trailId) } }
    }

    /** Średnia temperatura dzienna dla miesiąca w Sudetach (bez internetu nie mamy prognozy). */
    private fun typicalTemperature(): Int =
        intArrayOf(-1, 0, 4, 10, 15, 18, 20, 20, 15, 10, 5, 1)[Calendar.getInstance().get(Calendar.MONTH)]

    companion object {
        const val NEAR_RADIUS_KM = 30.0
    }
}
