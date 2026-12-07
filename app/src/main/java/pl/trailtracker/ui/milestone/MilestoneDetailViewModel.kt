package pl.trailtracker.ui.milestone

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pl.trailtracker.AppContainer
import pl.trailtracker.data.db.BadgeEntity
import pl.trailtracker.data.db.MemoryEntity
import pl.trailtracker.data.db.MilestoneEntity
import pl.trailtracker.data.db.TrailEntity
import pl.trailtracker.data.location.HikeTracker
import pl.trailtracker.util.Geo
import pl.trailtracker.util.GeoPoint

data class MilestoneDetailUiState(
    val milestone: MilestoneEntity? = null,
    val trail: TrailEntity? = null,
    val totalOnTrail: Int = 0,
    val memories: List<MemoryEntity> = emptyList(),
    val badges: List<BadgeEntity> = emptyList(),
    val distanceM: Double? = null,
) {
    val canUnlock: Boolean
        get() = milestone?.unlockedAt == null && distanceM != null && distanceM <= HikeTracker.UNLOCK_RADIUS_M
}

@OptIn(ExperimentalCoroutinesApi::class)
class MilestoneDetailViewModel(savedState: SavedStateHandle, private val container: AppContainer) : ViewModel() {
    val milestoneId: Long = checkNotNull(savedState["milestoneId"])

    private val milestoneFlow = container.trailRepository.milestone(milestoneId)
    private val here = combine(
        container.locationRepository.gpsLocation,
        container.locationRepository.simulatedLocation,
    ) { gps, sim -> sim ?: gps }

    val uiState: StateFlow<MilestoneDetailUiState> = combine(
        milestoneFlow,
        milestoneFlow.filterNotNull().flatMapLatest { container.trailRepository.milestones(it.trailId) },
        container.memoryRepository.forMilestone(milestoneId),
        container.badgeRepository.badges(),
        here,
    ) { m, siblings, memories, badges, me ->
        val related = badges.filter { b -> b.rule.startsWith("MILESTONE:") && milestoneId.toString() in b.rule.removePrefix("MILESTONE:").split("|") }
        MilestoneDetailUiState(
            milestone = m,
            trail = m?.let { container.trailRepository.getTrail(it.trailId) },
            totalOnTrail = siblings.size,
            memories = memories,
            badges = related.ifEmpty { badges.filter { it.earnedAt != null }.take(4) },
            distanceM = if (m != null && me != null) Geo.distanceM(me, GeoPoint(m.lat, m.lon)) else null,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MilestoneDetailUiState())

    fun unlock() {
        val m = uiState.value.milestone ?: return
        viewModelScope.launch { container.hikeTracker.unlockManually(m) }
    }

    fun guideUri(name: String) = container.mediaStorage.playableUri(name)
    fun imageId(name: String) = container.mediaStorage.drawableId(name)
    fun memoryImage(m: MemoryEntity) = container.mediaStorage.imageModel(m)
}
