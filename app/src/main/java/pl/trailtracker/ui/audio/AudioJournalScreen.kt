package pl.trailtracker.ui.audio

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.trailtracker.data.db.MemoryEntity
import pl.trailtracker.ui.AppViewModelProvider
import pl.trailtracker.ui.components.PlayerController
import pl.trailtracker.ui.components.TopBar
import pl.trailtracker.ui.components.TrailCard
import pl.trailtracker.ui.components.TrailChip
import pl.trailtracker.ui.components.rememberPlayerController
import pl.trailtracker.ui.theme.TrailTheme
import pl.trailtracker.util.mmss
import pl.trailtracker.util.oneDecimal

@Composable
fun AudioJournalScreen(
    onBack: () -> Unit,
    viewModel: AudioJournalViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val player = rememberPlayerController()
    var toDelete by remember { mutableStateOf<MemoryEntity?>(null) }
    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) viewModel.startRecording()
    }
    val rec = state.recorder

    Column(Modifier.fillMaxSize()) {
        TopBar("Dziennik audio", onBack)
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                TrailCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 28.dp, horizontal = 16.dp)) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(mmss(rec.elapsedMs), fontSize = 44.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Place, null, Modifier.size(14.dp), tint = TrailTheme.colors.muted)
                            Spacer(Modifier.width(4.dp))
                            val elev = state.capture.milestone?.elevationM?.let { " · $it m" }.orEmpty()
                            Text("${state.capture.placeName}$elev", style = MaterialTheme.typography.bodySmall, color = TrailTheme.colors.muted)
                        }
                        if (rec.flags > 0) {
                            Text("Flagi: ${rec.flags}", style = MaterialTheme.typography.labelMedium, color = TrailTheme.colors.accent)
                        }
                        Spacer(Modifier.height(20.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                            IconButton(onClick = viewModel::togglePause, enabled = rec.state != RecState.IDLE) {
                                Icon(if (rec.state == RecState.PAUSED) Icons.Outlined.PlayArrow else Icons.Outlined.Pause, "Pauza")
                            }
                            RecordButton(rec.state) {
                                if (rec.state == RecState.IDLE) {
                                    val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                    if (ok) { player.stop(); viewModel.startRecording() } else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                } else viewModel.stopRecording()
                            }
                            IconButton(onClick = viewModel::addFlag, enabled = rec.state != RecState.IDLE) {
                                Icon(Icons.Outlined.Flag, "Ważny moment")
                            }
                        }
                    }
                }
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AudioFilter.entries) { f -> TrailChip(f.label, f == state.filter) { viewModel.setFilter(f) } }
                }
            }
            if (state.recordings.isEmpty()) {
                item { Text("Brak nagrań.", color = TrailTheme.colors.muted, modifier = Modifier.padding(16.dp)) }
            }
            items(state.recordings, key = { it.id }) { m ->
                RecordingRow(
                    memory = m,
                    player = player,
                    uri = viewModel.playableUri(m),
                    onDelete = { toDelete = m },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }

    toDelete?.let { m ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Usunąć nagranie?") },
            text = { Text("„${m.title}” zostanie usunięte z dziennika i z pamięci telefonu.") },
            confirmButton = { TextButton(onClick = { player.stop(); viewModel.delete(m); toDelete = null }) { Text("Usuń") } },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Anuluj") } },
        )
    }
}

/** Duży pomarańczowy przycisk nagrywania – podczas nagrania pulsuje (animacja). */
@Composable
private fun RecordButton(state: RecState, onClick: () -> Unit) {
    val transition = rememberInfiniteTransition(label = "rec")
    val pulse by transition.animateFloat(1f, 1.12f, infiniteRepeatable(tween(650), RepeatMode.Reverse), label = "recPulse")
    Box(
        Modifier
            .size(76.dp)
            .scale(if (state == RecState.RECORDING) pulse else 1f)
            .clip(CircleShape)
            .background(TrailTheme.colors.accent)
            .combinedClickableCompat(onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            if (state == RecState.IDLE) Icons.Outlined.Mic else Icons.Outlined.Stop,
            if (state == RecState.IDLE) "Nagrywaj" else "Zatrzymaj",
            tint = Color.White,
            modifier = Modifier.size(32.dp),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
private fun Modifier.combinedClickableCompat(onClick: () -> Unit, onLongClick: (() -> Unit)? = null) =
    this.combinedClickable(onClick = onClick, onLongClick = onLongClick)

@Composable
private fun RecordingRow(
    memory: MemoryEntity,
    player: PlayerController,
    uri: android.net.Uri,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val active = player.currentUri == uri
    TrailCard(modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .combinedClickableCompat({ player.toggle(uri) }),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (active && player.isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                        "Odtwórz", tint = MaterialTheme.colorScheme.onPrimary,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(memory.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    val dur = if (active && player.durationMs > 0) "${mmss(player.positionMs)} / ${mmss(player.durationMs)}" else mmss(memory.durationMs ?: 0)
                    val km = memory.km?.let { " · km ${it.oneDecimal()}" }.orEmpty()
                    val flags = if (memory.flagCount > 0) " · ⚑${memory.flagCount}" else ""
                    Text("$dur$km$flags", style = MaterialTheme.typography.bodySmall, color = TrailTheme.colors.muted)
                }
                if (memory.milestoneId != null) Icon(Icons.Outlined.Place, "Przy kamieniu", tint = TrailTheme.colors.accent, modifier = Modifier.size(18.dp))
                IconButton(onClick = onDelete) { Icon(Icons.Outlined.Delete, "Usuń", tint = TrailTheme.colors.muted) }
            }
            if (active && player.durationMs > 0) {
                LinearProgressIndicator(
                    progress = { player.positionMs.toFloat() / player.durationMs },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    trackColor = TrailTheme.colors.track,
                )
            }
        }
    }
}
