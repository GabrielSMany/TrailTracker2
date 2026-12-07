package pl.trailtracker.ui.profile

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.Landscape
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Satellite
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.trailtracker.data.db.BadgeEntity
import pl.trailtracker.ui.AppViewModelProvider
import pl.trailtracker.ui.components.RoundIconButton
import pl.trailtracker.ui.components.SectionTitle
import pl.trailtracker.ui.components.StatTile
import pl.trailtracker.ui.components.TrailCard
import pl.trailtracker.ui.components.TrailChip
import pl.trailtracker.ui.components.badgeIcon
import pl.trailtracker.ui.theme.TrailTheme
import pl.trailtracker.util.dateLabel
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ProfileScreen(viewModel: ProfileViewModel = viewModel(factory = AppViewModelProvider.Factory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var editName by remember { mutableStateOf(false) }
    var badgeInfo by remember { mutableStateOf<BadgeEntity?>(null) }
    var confirmReset by remember { mutableStateOf(false) }
    val s = state.settings

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Mój profil", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            RoundIconButton(
                when (s.themeMode) { 1 -> Icons.Outlined.LightMode; 2 -> Icons.Outlined.DarkMode; else -> Icons.Outlined.BrightnessAuto },
                "Motyw: " + when (s.themeMode) { 1 -> "jasny"; 2 -> "ciemny"; else -> "systemowy" },
                viewModel::cycleTheme,
                size = 44.dp,
            )
        }

        TrailCard(Modifier.fillMaxWidth(), onClick = { editName = true }) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(56.dp).background(MaterialTheme.colorScheme.primary, CircleShape), contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Person, null, tint = MaterialTheme.colorScheme.onPrimary)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(s.userName, style = MaterialTheme.typography.titleMedium)
                        Text("Wędrowiec · poziom ${state.level}", style = MaterialTheme.typography.bodySmall, color = TrailTheme.colors.muted)
                    }
                }
                Spacer(Modifier.height(14.dp))
                val animatedLevel by animateFloatAsState(state.levelProgress, tween(900), label = "level")
                LinearProgressIndicator(
                    progress = { animatedLevel },
                    modifier = Modifier.fillMaxWidth().height(6.dp),
                    trackColor = TrailTheme.colors.track,
                    drawStopIndicator = {},
                )
                Spacer(Modifier.height(6.dp))
                Text("${state.pointsToNext} pkt do poziomu ${state.level + 1}", style = MaterialTheme.typography.bodySmall, color = TrailTheme.colors.muted)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(Icons.Outlined.Route, "${state.totalKm.roundToInt()} km", "przeszłam", Modifier.weight(1f), big = true)
            StatTile(Icons.Outlined.Landscape, "${state.summits}", "szczytów", Modifier.weight(1f), big = true)
            StatTile(Icons.Outlined.Flag, "${state.milestones}", "kamieni", Modifier.weight(1f), big = true)
        }

        SectionTitle("Odznaki", trailing = "${state.earnedBadges} z ${state.badges.size}")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(state.badges, key = { it.id }) { b ->
                TrailCard(Modifier.size(64.dp), onClick = { badgeInfo = b }, contentPadding = PaddingValues(0.dp)) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            badgeIcon(b.iconName), b.name,
                            tint = when {
                                b.earnedAt == null -> MaterialTheme.colorScheme.outline
                                b.iconName == "star" -> TrailTheme.colors.accent
                                else -> MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            }
        }

        TrailCard(Modifier.fillMaxWidth()) {
            Column {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    MediaCount(Icons.Outlined.CameraAlt, "${state.photos} zdjęć")
                    MediaCount(Icons.Outlined.Movie, "${state.videos} filmów")
                    MediaCount(Icons.Outlined.Mic, "${state.audios} nagrań")
                }
                Spacer(Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { (state.usedBytes.toFloat() / state.totalBytes).coerceIn(0.01f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(6.dp),
                    trackColor = TrailTheme.colors.track,
                    drawStopIndicator = {},
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "${formatBytes(state.usedBytes)} z ${formatBytes(state.totalBytes)} na wspomnienia",
                    style = MaterialTheme.typography.bodySmall,
                    color = TrailTheme.colors.muted,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
        }

        TrailCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
            Column {
                SettingRow(Icons.Outlined.GpsFixed, "GPS w tle podczas wędrówki", s.backgroundGps) { v -> viewModel.update { it.copy(backgroundGps = v) } }
                SettingRow(Icons.Outlined.Download, "Mapy offline", s.offlineMaps) { v -> viewModel.update { it.copy(offlineMaps = v) } }
                SettingRow(Icons.Outlined.Videocam, "Wideo w jakości HD", s.hdVideo) { v -> viewModel.update { it.copy(hdVideo = v) } }
                SettingRow(Icons.Outlined.Satellite, "Mapa satelitarna", s.satelliteMap) { v -> viewModel.update { it.copy(satelliteMap = v) } }
                SettingRow(Icons.Outlined.Route, "Tryb demo (symulacja GPS)", s.simulateGps) { v -> viewModel.update { it.copy(simulateGps = v) } }
                if (s.simulateGps) {
                    Row(Modifier.padding(start = 34.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(10, 60, 300).forEach { sp -> TrailChip("×$sp", s.simSpeed == sp) { viewModel.update { it.copy(simSpeed = sp) } } }
                    }
                }
            }
        }

        TextButton(onClick = { confirmReset = true }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Icon(Icons.Outlined.RestartAlt, null)
            Spacer(Modifier.width(6.dp))
            Text("Resetuj postępy")
        }
        Spacer(Modifier.height(8.dp))
    }

    if (editName) {
        var name by remember { mutableStateOf(s.userName) }
        AlertDialog(
            onDismissRequest = { editName = false },
            title = { Text("Twoje imię") },
            text = { OutlinedTextField(name, { name = it }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    val n = name.trim()
                    if (n.isNotEmpty()) viewModel.update { it.copy(userName = n) }
                    editName = false
                }) { Text("Zapisz") }
            },
            dismissButton = { TextButton(onClick = { editName = false }) { Text("Anuluj") } },
        )
    }
    badgeInfo?.let { b ->
        AlertDialog(
            onDismissRequest = { badgeInfo = null },
            icon = { Icon(badgeIcon(b.iconName), null) },
            title = { Text(b.name) },
            text = { Text(b.description + "\n\n" + (b.earnedAt?.let { "Zdobyta: ${dateLabel(it)}" } ?: "Jeszcze niezdobyta")) },
            confirmButton = { TextButton(onClick = { badgeInfo = null }) { Text("OK") } },
        )
    }
    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Zresetować postępy?") },
            text = { Text("Zostaną usunięte wędrówki, zdobyte kamienie i odznaki. Wspomnienia zostają.") },
            confirmButton = { TextButton(onClick = { viewModel.resetProgress(); confirmReset = false }) { Text("Resetuj") } },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Anuluj") } },
        )
    }
}

@Composable
private fun MediaCount(icon: ImageVector, text: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, Modifier.size(18.dp))
        Spacer(Modifier.height(4.dp))
        Text(text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SettingRow(icon: ImageVector, label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(20.dp))
        Spacer(Modifier.width(14.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

private fun formatBytes(bytes: Long): String {
    val pl = Locale.forLanguageTag("pl-PL")
    return when {
        bytes >= 1L shl 30 -> String.format(pl, "%.1f GB", bytes / (1L shl 30).toDouble())
        bytes >= 1L shl 20 -> String.format(pl, "%.1f MB", bytes / (1L shl 20).toDouble())
        else -> String.format(pl, "%d kB", bytes / 1024)
    }
}
