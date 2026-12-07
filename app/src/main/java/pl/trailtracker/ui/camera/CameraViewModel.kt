package pl.trailtracker.ui.camera

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pl.trailtracker.AppContainer
import pl.trailtracker.data.db.HikeEntity
import pl.trailtracker.data.db.MemoryEntity
import pl.trailtracker.data.db.MemoryType
import pl.trailtracker.data.db.MilestoneEntity
import pl.trailtracker.data.db.SettingsEntity
import pl.trailtracker.data.location.HikeTracker
import pl.trailtracker.util.Geo
import pl.trailtracker.util.GeoPoint
import java.io.File

/** Miejsce, w którym powstaje wspomnienie – nakładka na podglądzie aparatu / dyktafonu. */
data class CaptureContext(
    val placeName: String = "Po drodze",
    val location: GeoPoint? = null,
    val milestone: MilestoneEntity? = null,
    val hike: HikeEntity? = null,
    val km: Double? = null,
)

data class CameraUiState(
    val settings: SettingsEntity = SettingsEntity(),
    val capture: CaptureContext = CaptureContext(),
    val lastThumbnail: MemoryEntity? = null,
)

/**
 * Wspólna logika „gdzie jestem” dla aparatu i dziennika audio: przypięty kamień (z argumentu),
 * a jeśli go nie ma – najbliższy kamień aktywnego szlaku w promieniu 300 m.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun captureContextFlow(container: AppContainer, pinnedMilestoneId: Long?) = combine(
    container.locationRepository.gpsLocation,
    container.locationRepository.simulatedLocation,
    container.hikeRepository.activeHike(),
    container.settingsRepository.settings,
) { gps, sim, hike, settings -> Triple(sim ?: gps, hike, hike?.trailId ?: settings.selectedTrailId) }
    .flatMapLatest { (here, hike, trailId) ->
        combine(
            container.trailRepository.milestones(trailId),
            pinnedMilestoneId?.let { container.trailRepository.milestone(it) } ?: flowOf(null),
        ) { milestones, pinned ->
            val near = pinned ?: here?.let { p ->
                milestones.minByOrNull { Geo.distanceM(p, GeoPoint(it.lat, it.lon)) }
                    ?.takeIf { Geo.distanceM(p, GeoPoint(it.lat, it.lon)) <= 300 }
            }
            val km = when {
                hike != null && hike.trailId == trailId -> hike.progressKm
                near != null -> near.km
                else -> null
            }
            CaptureContext(
                placeName = near?.name ?: "Po drodze",
                location = here ?: near?.let { GeoPoint(it.lat, it.lon, it.elevationM.toDouble()) },
                milestone = near,
                hike = hike,
                km = km,
            )
        }
    }

class CameraViewModel(savedState: SavedStateHandle, private val container: AppContainer) : ViewModel() {
    private val pinnedMilestone: Long? = savedState.get<Long>("milestoneId")?.takeIf { it > 0 }
    val initialMode: String = savedState.get<String>("mode") ?: "photo"

    val uiState: StateFlow<CameraUiState> = combine(
        container.settingsRepository.settings,
        captureContextFlow(container, pinnedMilestone),
        container.memoryRepository.latestVisual(),
    ) { s, c, last -> CameraUiState(s, c, last) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CameraUiState())

    fun newFile(type: MemoryType): File = container.mediaStorage.newFile(type)

    fun thumbnailModel(m: MemoryEntity) = container.mediaStorage.imageModel(m)

    /** Zapis wspomnienia w bazie po zrobieniu zdjęcia / nagraniu filmu. */
    fun save(type: MemoryType, file: File, durationMs: Long? = null, panorama: Boolean = false) {
        val c = uiState.value.capture
        viewModelScope.launch {
            container.memoryRepository.add(
                MemoryEntity(
                    type = type,
                    uri = file.absolutePath,
                    title = when {
                        panorama -> "Panorama – ${c.placeName}"
                        type == MemoryType.VIDEO -> "Film – ${c.placeName}"
                        else -> "Zdjęcie – ${c.placeName}"
                    },
                    createdAt = System.currentTimeMillis(),
                    lat = c.location?.lat,
                    lon = c.location?.lon,
                    altitude = c.location?.altitude ?: c.milestone?.elevationM?.toDouble(),
                    km = c.km,
                    milestoneId = c.milestone?.id,
                    trailId = c.hike?.trailId ?: c.milestone?.trailId,
                    placeName = c.placeName,
                    durationMs = durationMs,
                    isPanorama = panorama,
                )
            )
            container.badgeRepository.evaluate()
        }
    }

    companion object {
        @Suppress("unused") const val RADIUS = HikeTracker.UNLOCK_RADIUS_M
    }
}
