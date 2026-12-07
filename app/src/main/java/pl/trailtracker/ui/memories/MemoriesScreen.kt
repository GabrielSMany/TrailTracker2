package pl.trailtracker.ui.memories

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Forward10
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Replay10
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import pl.trailtracker.data.db.MemoryEntity
import pl.trailtracker.data.db.MemoryType
import pl.trailtracker.ui.AppViewModelProvider
import pl.trailtracker.ui.components.PlayerController
import pl.trailtracker.ui.components.TrailChip
import pl.trailtracker.ui.components.VideoSurface
import pl.trailtracker.ui.components.rememberPlayerController
import pl.trailtracker.ui.theme.TrailTheme
import pl.trailtracker.util.dateLabel
import pl.trailtracker.util.mmss
import pl.trailtracker.util.oneDecimal

private val TileGradients = mapOf(
    MemoryType.VIDEO to listOf(Color(0xFF3D6FA8), Color(0xFF2A4C78)),
    MemoryType.PHOTO to listOf(Color(0xFF7FB069), Color(0xFF3F6E3F)),
    MemoryType.AUDIO to listOf(Color(0xFF9C7FE0), Color(0xFF6A4FB8)),
)

@Composable
fun MemoriesScreen(viewModel: MemoriesViewModel = viewModel(factory = AppViewModelProvider.Factory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val player = rememberPlayerController()
    var toDelete by remember { mutableStateOf<MemoryEntity?>(null) }
    var toRename by remember { mutableStateOf<MemoryEntity?>(null) }
    val selected = state.selected

    // wybór wspomnienia → załaduj plik do odtwarzacza (wideo / audio)
    LaunchedEffect(selected?.id) {
        if (selected != null && selected.type != MemoryType.PHOTO) player.load(viewModel.playableUri(selected))
        else player.stop()
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text("Wspomnienia", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(bottom = 8.dp))
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            if (selected == null) {
                Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                    Text("Nie masz jeszcze wspomnień. Zrób zdjęcie przyciskiem +.", color = TrailTheme.colors.muted)
                }
            } else {
                AnimatedContent(
                    targetState = selected,
                    contentKey = { it.id },
                    transitionSpec = { (fadeIn(tween(300)) + scaleIn(initialScale = 0.96f)) togetherWith fadeOut(tween(200)) },
                    label = "viewer",
                ) { m ->
                    Viewer(m, player, viewModel, onDelete = { toDelete = m }, onRename = { toRename = m })
                }
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MemoryFilter.entries.forEach { f -> TrailChip(f.label, f == state.filter) { viewModel.setFilter(f) } }
            }
        }
        items(state.items, key = { it.id }) { m ->
            MemoryTile(
                memory = m,
                model = viewModel.imageModel(m),
                selected = m.id == selected?.id,
                onClick = { viewModel.select(m) },
                onLongClick = { toDelete = m },
                modifier = Modifier.animateItem(),
            )
        }
    }

    toDelete?.let { m ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Usunąć wspomnienie?") },
            text = { Text("„${m.title}” zostanie usunięte. Pliki zapisane w telefonie też zostaną skasowane.") },
            confirmButton = { TextButton(onClick = { player.stop(); viewModel.delete(m); toDelete = null }) { Text("Usuń") } },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Anuluj") } },
        )
    }
    toRename?.let { m ->
        var text by remember(m.id) { mutableStateOf(m.title) }
        AlertDialog(
            onDismissRequest = { toRename = null },
            title = { Text("Zmień tytuł") },
            text = { OutlinedTextField(text, { text = it }, singleLine = true) },
            confirmButton = { TextButton(onClick = { viewModel.rename(m, text.trim().ifEmpty { m.title }); toRename = null }) { Text("Zapisz") } },
            dismissButton = { TextButton(onClick = { toRename = null }) { Text("Anuluj") } },
        )
    }
}

@Composable
private fun Viewer(
    m: MemoryEntity,
    player: PlayerController,
    viewModel: MemoriesViewModel,
    onDelete: () -> Unit,
    onRename: () -> Unit,
) {
    Column {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(if (m.isPanorama) 2f else 16f / 10f)
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.linearGradient(TileGradients.getValue(m.type)))
        ) {
            when (m.type) {
                MemoryType.VIDEO -> {
                    VideoSurface(player, Modifier.fillMaxSize())
                    // miniatura, dopóki film nie ruszy
                    val thumb = viewModel.imageModel(m)
                    if (thumb != null && !player.isPlaying && player.positionMs == 0L) {
                        AsyncImage(thumb, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }
                    if (!player.isPlaying) {
                        Box(
                            Modifier.align(Alignment.Center).size(56.dp).clip(CircleShape).background(Color(0x99000000))
                                .combinedClickableCompat { player.toggle(viewModel.playableUri(m)) },
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Outlined.PlayArrow, "Odtwórz", tint = Color.White, modifier = Modifier.size(32.dp)) }
                    }
                }
                MemoryType.PHOTO -> AsyncImage(viewModel.imageModel(m), m.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                MemoryType.AUDIO -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.GraphicEq, null, tint = Color.White, modifier = Modifier.size(72.dp))
                }
            }
            Row(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0x99000000))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Place, null, tint = Color.White, modifier = Modifier.size(12.dp))
                Spacer(Modifier.width(4.dp))
                val km = m.km?.let { " · km ${it.oneDecimal()}" }.orEmpty()
                Text("${m.placeName ?: "Po drodze"}$km", color = Color.White, style = MaterialTheme.typography.labelSmall)
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(m.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(dateLabel(m.createdAt), style = MaterialTheme.typography.bodySmall, color = TrailTheme.colors.muted)
            }
            IconButton(onClick = onRename) { Icon(Icons.Outlined.Edit, "Zmień tytuł", tint = TrailTheme.colors.muted) }
            IconButton(onClick = onDelete) { Icon(Icons.Outlined.Delete, "Usuń", tint = TrailTheme.colors.muted) }
        }
        player.error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
        if (m.type != MemoryType.PHOTO) {
            val duration = player.durationMs.takeIf { it > 0 } ?: (m.durationMs ?: 0)
            Slider(
                value = if (duration > 0) player.positionMs.toFloat() / duration else 0f,
                onValueChange = { player.seekTo((it * duration).toLong()) },
                colors = SliderDefaults.colors(inactiveTrackColor = TrailTheme.colors.track),
            )
            Row(Modifier.fillMaxWidth()) {
                Text(mmss(player.positionMs), style = MaterialTheme.typography.bodySmall, color = TrailTheme.colors.muted)
                Spacer(Modifier.weight(1f))
                Text(mmss(duration), style = MaterialTheme.typography.bodySmall, color = TrailTheme.colors.muted)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { player.seekBy(-10_000) }) { Icon(Icons.Outlined.Replay10, "Cofnij 10 s") }
                Spacer(Modifier.width(24.dp))
                Box(
                    Modifier.size(56.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary)
                        .combinedClickableCompat { player.toggle(viewModel.playableUri(m)) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (player.isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                        if (player.isPlaying) "Pauza" else "Odtwórz",
                        tint = MaterialTheme.colorScheme.onPrimary,
                    )
                }
                Spacer(Modifier.width(24.dp))
                IconButton(onClick = { player.seekBy(10_000) }) { Icon(Icons.Outlined.Forward10, "Do przodu 10 s") }
            }
        }
    }
}

@Composable
private fun MemoryTile(
    memory: MemoryEntity,
    model: Any?,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .aspectRatio(0.8f)
            .clip(RoundedCornerShape(12.dp))
            .background(Brush.linearGradient(TileGradients.getValue(memory.type)))
            .then(if (selected) Modifier.border(3.dp, TrailTheme.colors.accent, RoundedCornerShape(12.dp)) else Modifier)
            .combinedClickableCompat(onLongClick = onLongClick, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (model != null) AsyncImage(model, memory.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        val icon = when (memory.type) {
            MemoryType.VIDEO -> Icons.Outlined.Movie
            MemoryType.PHOTO -> Icons.Outlined.Image
            MemoryType.AUDIO -> Icons.Outlined.Mic
        }
        if (model == null || memory.type != MemoryType.PHOTO) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(22.dp))
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
private fun Modifier.combinedClickableCompat(onLongClick: (() -> Unit)? = null, onClick: () -> Unit) =
    this.combinedClickable(onClick = onClick, onLongClick = onLongClick)
