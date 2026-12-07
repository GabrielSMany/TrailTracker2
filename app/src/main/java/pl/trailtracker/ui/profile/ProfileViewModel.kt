package pl.trailtracker.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pl.trailtracker.AppContainer
import pl.trailtracker.data.db.BadgeEntity
import pl.trailtracker.data.db.MemoryType
import pl.trailtracker.data.db.SettingsEntity
import kotlin.math.roundToInt

data class ProfileUiState(
    val settings: SettingsEntity = SettingsEntity(),
    val totalKm: Double = 0.0,
    val summits: Int = 0,
    val milestones: Int = 0,
    val photos: Int = 0,
    val videos: Int = 0,
    val audios: Int = 0,
    val badges: List<BadgeEntity> = emptyList(),
    val usedBytes: Long = 0,
    val totalBytes: Long = 1,
) {
    /** Punkty: 10 za km, 25 za kamień, 50 za szczyt, 5 za wspomnienie. Poziom co 500 pkt. */
    val points: Int get() = (totalKm * 10).roundToInt() + milestones * 25 + summits * 50 + (photos + videos + audios) * 5
    val level: Int get() = points / POINTS_PER_LEVEL + 1
    val levelProgress: Float get() = (points % POINTS_PER_LEVEL) / POINTS_PER_LEVEL.toFloat()
    val pointsToNext: Int get() = POINTS_PER_LEVEL - points % POINTS_PER_LEVEL
    val earnedBadges: Int get() = badges.count { it.earnedAt != null }

    companion object { const val POINTS_PER_LEVEL = 500 }
}

class ProfileViewModel(private val container: AppContainer) : ViewModel() {

    private val storage = container.settingsRepository.settings.map {
        container.mediaStorage.usedBytes() to container.mediaStorage.totalBytes()
    }.flowOn(Dispatchers.IO)

    val uiState: StateFlow<ProfileUiState> = combine(
        container.settingsRepository.settings,
        container.hikeRepository.allHikes(),
        container.trailRepository.allMilestones(),
        container.memoryRepository.all(),
        combine(container.badgeRepository.badges(), storage) { b, s -> b to s },
    ) { settings, hikes, milestones, memories, (badges, store) ->
        val unlocked = milestones.filter { it.unlockedAt != null }
        ProfileUiState(
            settings = settings,
            totalKm = hikes.sumOf { it.distanceKm },
            summits = unlocked.count { it.isSummit },
            milestones = unlocked.size,
            photos = memories.count { it.type == MemoryType.PHOTO },
            videos = memories.count { it.type == MemoryType.VIDEO },
            audios = memories.count { it.type == MemoryType.AUDIO },
            badges = badges,
            usedBytes = store.first,
            totalBytes = store.second.coerceAtLeast(1),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    fun update(transform: (SettingsEntity) -> SettingsEntity) {
        viewModelScope.launch { container.settingsRepository.update(transform) }
    }

    fun cycleTheme() = update { it.copy(themeMode = (it.themeMode + 1) % 3) }

    fun resetProgress() {
        viewModelScope.launch { container.badgeRepository.resetProgress() }
    }
}
