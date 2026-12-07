package pl.trailtracker.ui.audio

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import pl.trailtracker.AppContainer
import pl.trailtracker.data.db.MemoryEntity
import pl.trailtracker.data.db.MemoryType
import pl.trailtracker.data.media.AudioRecorder
import pl.trailtracker.ui.camera.CaptureContext
import pl.trailtracker.ui.camera.captureContextFlow

enum class AudioFilter(val label: String) { ALL("Wszystkie"), MILESTONES("Przy kamieniach"), ON_THE_WAY("Po drodze") }

enum class RecState { IDLE, RECORDING, PAUSED }

data class RecorderState(val state: RecState = RecState.IDLE, val elapsedMs: Long = 0, val flags: Int = 0)

data class AudioJournalUiState(
    val recorder: RecorderState = RecorderState(),
    val capture: CaptureContext = CaptureContext(),
    val filter: AudioFilter = AudioFilter.ALL,
    val recordings: List<MemoryEntity> = emptyList(),
)

class AudioJournalViewModel(savedState: SavedStateHandle, private val container: AppContainer) : ViewModel() {
    private val pinnedMilestone: Long? = savedState.get<Long>("milestoneId")?.takeIf { it > 0 }
    private val recorder = AudioRecorder(container.appContext)
    private val recorderState = MutableStateFlow(RecorderState())
    private val filter = MutableStateFlow(AudioFilter.ALL)
    private var timerJob: Job? = null

    val uiState: StateFlow<AudioJournalUiState> = combine(
        recorderState,
        captureContextFlow(container, pinnedMilestone),
        filter,
        container.memoryRepository.byType(MemoryType.AUDIO),
    ) { rec, cap, f, all ->
        val list = when (f) {
            AudioFilter.ALL -> all
            AudioFilter.MILESTONES -> all.filter { it.milestoneId != null }
            AudioFilter.ON_THE_WAY -> all.filter { it.milestoneId == null }
        }
        AudioJournalUiState(rec, cap, f, list)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AudioJournalUiState())

    fun setFilter(f: AudioFilter) { filter.value = f }

    fun startRecording() {
        if (recorderState.value.state != RecState.IDLE) return
        runCatching { recorder.start(container.mediaStorage.newFile(MemoryType.AUDIO)) }
            .onSuccess {
                recorderState.value = RecorderState(RecState.RECORDING)
                startTimer()
            }
    }

    fun togglePause() {
        when (recorderState.value.state) {
            RecState.RECORDING -> { recorder.pause(); recorderState.update { it.copy(state = RecState.PAUSED) } }
            RecState.PAUSED -> { recorder.resume(); recorderState.update { it.copy(state = RecState.RECORDING) } }
            RecState.IDLE -> Unit
        }
    }

    /** Flaga „ważny moment” podczas nagrania. */
    fun addFlag() {
        if (recorderState.value.state != RecState.IDLE) recorderState.update { it.copy(flags = it.flags + 1) }
    }

    fun stopRecording() {
        val rec = recorderState.value
        if (rec.state == RecState.IDLE) return
        timerJob?.cancel()
        val file = recorder.stop()
        recorderState.value = RecorderState()
        if (file == null) return
        val c = uiState.value.capture
        // zapis w zasięgu aplikacji – działa także przy zamykaniu ekranu
        container.appScope.launch {
            container.memoryRepository.add(
                MemoryEntity(
                    type = MemoryType.AUDIO,
                    uri = file.absolutePath,
                    title = "Notatka – ${c.placeName}",
                    createdAt = System.currentTimeMillis(),
                    lat = c.location?.lat,
                    lon = c.location?.lon,
                    altitude = c.location?.altitude,
                    km = c.km,
                    milestoneId = c.milestone?.id,
                    trailId = c.hike?.trailId ?: c.milestone?.trailId,
                    placeName = c.placeName,
                    durationMs = rec.elapsedMs,
                    flagCount = rec.flags,
                )
            )
            container.badgeRepository.evaluate()
        }
    }

    fun delete(memory: MemoryEntity) {
        viewModelScope.launch { container.memoryRepository.delete(memory) }
    }

    fun playableUri(m: MemoryEntity) = container.mediaStorage.playableUri(m.uri)

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                delay(100)
                if (recorderState.value.state == RecState.RECORDING) {
                    recorderState.update { it.copy(elapsedMs = it.elapsedMs + 100) }
                }
            }
        }
    }

    override fun onCleared() {
        if (recorderState.value.state != RecState.IDLE) stopRecording()
        super.onCleared()
    }
}
