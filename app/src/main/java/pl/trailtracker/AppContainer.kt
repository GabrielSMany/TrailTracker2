package pl.trailtracker

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import pl.trailtracker.data.db.AppDatabase
import pl.trailtracker.data.db.DatabaseSeeder
import pl.trailtracker.data.location.HikeTracker
import pl.trailtracker.data.location.LocationRepository
import pl.trailtracker.data.media.MediaStorage
import pl.trailtracker.data.repository.BadgeRepository
import pl.trailtracker.data.repository.HikeRepository
import pl.trailtracker.data.repository.MemoryRepository
import pl.trailtracker.data.repository.SettingsRepository
import pl.trailtracker.data.repository.TrailRepository

/** Ręczne wstrzykiwanie zależności – jeden obiekt na całą aplikację. */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val database: AppDatabase = AppDatabase.build(context)
    val trailRepository = TrailRepository(database)
    val hikeRepository = HikeRepository(database)
    val memoryRepository = MemoryRepository(database)
    val settingsRepository = SettingsRepository(database)
    val badgeRepository = BadgeRepository(database)
    val locationRepository = LocationRepository(context)
    val mediaStorage = MediaStorage(context)

    val hikeTracker = HikeTracker(
        scope = appScope,
        trails = trailRepository,
        hikes = hikeRepository,
        settings = settingsRepository,
        badges = badgeRepository,
        location = locationRepository,
    )

    init {
        appScope.launch {
            DatabaseSeeder.seedIfEmpty(database)
            hikeTracker.start()
        }
    }
}
