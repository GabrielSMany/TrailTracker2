package pl.trailtracker.ui

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import pl.trailtracker.AppContainer
import pl.trailtracker.TrailTrackerApp
import pl.trailtracker.ui.audio.AudioJournalViewModel
import pl.trailtracker.ui.camera.CameraViewModel
import pl.trailtracker.ui.discover.DiscoverViewModel
import pl.trailtracker.ui.hike.ActiveHikeViewModel
import pl.trailtracker.ui.map.TrailMapViewModel
import pl.trailtracker.ui.memories.MemoriesViewModel
import pl.trailtracker.ui.milestone.MilestoneDetailViewModel
import pl.trailtracker.ui.milestones.MilestonesViewModel
import pl.trailtracker.ui.profile.ProfileViewModel

/** Fabryka wszystkich ViewModeli (MVVM) – zależności bierze z [AppContainer]. */
object AppViewModelProvider {
    val Factory = viewModelFactory {
        initializer { DiscoverViewModel(container().trailRepository, container().settingsRepository, container().locationRepository) }
        initializer { TrailMapViewModel(container()) }
        initializer { MilestonesViewModel(createSavedStateHandle(), container()) }
        initializer { ActiveHikeViewModel(container()) }
        initializer { MilestoneDetailViewModel(createSavedStateHandle(), container()) }
        initializer { CameraViewModel(createSavedStateHandle(), container()) }
        initializer { AudioJournalViewModel(createSavedStateHandle(), container()) }
        initializer { MemoriesViewModel(createSavedStateHandle(), container()) }
        initializer { ProfileViewModel(container()) }
    }
}

fun CreationExtras.container(): AppContainer = (this[APPLICATION_KEY] as TrailTrackerApp).container
