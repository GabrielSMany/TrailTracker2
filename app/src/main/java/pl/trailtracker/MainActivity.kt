package pl.trailtracker

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pl.trailtracker.data.db.SettingsEntity
import pl.trailtracker.ui.EventBanner
import pl.trailtracker.ui.navigation.TrailTrackerNavApp
import pl.trailtracker.ui.theme.TrailTrackerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as TrailTrackerApp).container

        setContent {
            val settings by container.settingsRepository.settings.collectAsStateWithLifecycle(SettingsEntity())

            // uprawnienie do lokalizacji – potrzebne do „Blisko”, mapy i odblokowywania kamieni
            val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
                if (result.values.any { it }) container.locationRepository.startUpdates()
            }
            LaunchedEffect(Unit) {
                if (container.locationRepository.hasPermission()) container.locationRepository.startUpdates()
                else locationPermission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
            }
            // bez „GPS w tle” zatrzymujemy aktualizacje, gdy aplikacja nie jest widoczna
            LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
                if (!settings.backgroundGps) container.locationRepository.stopUpdates()
            }
            LifecycleEventEffect(Lifecycle.Event.ON_START) {
                container.locationRepository.startUpdates()
            }

            TrailTrackerTheme(themeMode = settings.themeMode) {
                TrailTrackerNavApp(banner = { EventBanner(container.hikeTracker.events) })
            }
        }
    }
}
