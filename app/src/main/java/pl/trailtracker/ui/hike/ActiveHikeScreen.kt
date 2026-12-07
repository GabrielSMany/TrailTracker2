package pl.trailtracker.ui.hike

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Landscape
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.trailtracker.ui.AppViewModelProvider
import pl.trailtracker.ui.components.ActionCircle
import pl.trailtracker.ui.components.StatTile
import pl.trailtracker.ui.components.TopBar
import pl.trailtracker.ui.components.TrailCard
import pl.trailtracker.ui.components.TrailChip
import pl.trailtracker.ui.theme.TrailTheme
import pl.trailtracker.util.clock
import pl.trailtracker.util.oneDecimal
import pl.trailtracker.util.walkMinutes
import kotlin.math.roundToInt

@Composable
fun ActiveHikeScreen(
    onBack: () -> Unit,
    onPhoto: () -> Unit,
    onVideo: () -> Unit,
    onAudio: () -> Unit,
    onOpenMilestone: (Long) -> Unit,
    viewModel: ActiveHikeViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var confirmFinish by remember { mutableStateOf(false) }
    val hike = state.hike
    val trail = state.trail

    Column(Modifier.fillMaxSize()) {
        TopBar("Aktywna wędrówka", onBack)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(trail?.name ?: "", style = MaterialTheme.typography.bodySmall, color = TrailTheme.colors.muted)
            Spacer(Modifier.height(12.dp))
            ProgressRing(
                progress = state.progress,
                label = "${(state.progress * 100).roundToInt()}%",
                sub = "${(hike?.progressKm ?: 0.0).oneDecimal()} / ${(trail?.lengthKm ?: 0.0).oneDecimal()} km",
            )
            Spacer(Modifier.height(20.dp))

            if (hike == null) {
                Text(
                    "Nie masz aktywnej wędrówki. Rozpocznij szlak „${trail?.name ?: ""}”, a aplikacja będzie liczyć dystans, czas i odblokowywać kamienie milowe.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TrailTheme.colors.muted,
                )
                Spacer(Modifier.height(16.dp))
                Button(onClick = viewModel::startHike, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                    Text("Rozpocznij wędrówkę", fontWeight = FontWeight.Bold)
                }
                return@Column
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(Icons.Outlined.Schedule, clock(hike.movingTimeSec), "czas", Modifier.weight(1f))
                StatTile(Icons.Outlined.Landscape, "+${hike.elevationGainM.roundToInt()} m", "w górę", Modifier.weight(1f))
                StatTile(Icons.Outlined.Route, "${state.paceKmh.oneDecimal()} km/h", "tempo", Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))

            val next = state.next
            TrailCard(
                Modifier.fillMaxWidth(),
                onClick = next?.let { { onOpenMilestone(it.id) } },
                contentPadding = PaddingValues(14.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Flag, null, tint = TrailTheme.colors.accent)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        if (next != null) {
                            val left = (next.km - hike.progressKm).coerceAtLeast(0.0)
                            Text("Następny: ${next.name}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "za ${left.oneDecimal()} km · ok. ${walkMinutes(left)} min",
                                style = MaterialTheme.typography.bodySmall,
                                color = TrailTheme.colors.muted,
                            )
                        } else {
                            Text("Wszystkie kamienie zdobyte!", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Możesz zakończyć wędrówkę.", style = MaterialTheme.typography.bodySmall, color = TrailTheme.colors.muted)
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                ActionCircle(Icons.Outlined.CameraAlt, "Zdjęcie", onPhoto)
                ActionCircle(Icons.Outlined.Movie, "Wideo", onVideo)
                ActionCircle(Icons.Outlined.Mic, "Audio", onAudio)
                ActionCircle(
                    if (hike.isPaused) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                    if (hike.isPaused) "Wznów" else "Pauza",
                    viewModel::togglePause,
                    container = TrailTheme.colors.accent,
                )
            }

            if (state.settings.simulateGps) {
                Spacer(Modifier.height(20.dp))
                Text(
                    "Tryb demo – symulacja GPS (przyspieszenie)",
                    style = MaterialTheme.typography.bodySmall,
                    color = TrailTheme.colors.muted,
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(10, 60, 300).forEach { s ->
                        TrailChip("×$s", state.settings.simSpeed == s) { viewModel.setSimSpeed(s) }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            OutlinedButton(onClick = { confirmFinish = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Zakończ wędrówkę")
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (confirmFinish) {
        AlertDialog(
            onDismissRequest = { confirmFinish = false },
            title = { Text("Zakończyć wędrówkę?") },
            text = { Text("Dystans i czas zostaną zapisane w historii, a zdobyte kamienie zostaną na profilu.") },
            confirmButton = {
                TextButton(onClick = { confirmFinish = false; viewModel.finish(); onBack() }) { Text("Zakończ") }
            },
            dismissButton = { TextButton(onClick = { confirmFinish = false }) { Text("Anuluj") } },
        )
    }
}

/** Animowany pierścień postępu – wartość płynnie dochodzi do nowego procentu. */
@Composable
fun ProgressRing(progress: Float, label: String, sub: String, modifier: Modifier = Modifier) {
    val animated by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "ringProgress",
    )
    val track = TrailTheme.colors.track
    val ring = TrailTheme.colors.ring
    Box(modifier.size(200.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(8.dp)) {
            val stroke = 16.dp.toPx()
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(stroke / 2, stroke / 2)
            drawArc(track, 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke))
            drawArc(ring, -90f, 360f * animated, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AnimatedContent(
                targetState = label,
                transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(250)) },
                label = "ringLabel",
            ) { Text(it, fontSize = 40.sp, fontWeight = FontWeight.Bold) }
            Text(sub, style = MaterialTheme.typography.bodySmall, color = TrailTheme.colors.muted)
        }
    }
}
