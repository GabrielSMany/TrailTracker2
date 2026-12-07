package pl.trailtracker.ui.milestone

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import pl.trailtracker.data.db.MemoryType
import pl.trailtracker.ui.AppViewModelProvider
import pl.trailtracker.ui.components.AddMemoryTile
import pl.trailtracker.ui.components.RoundIconButton
import pl.trailtracker.ui.components.SectionTitle
import pl.trailtracker.ui.components.TrailCard
import pl.trailtracker.ui.components.badgeIcon
import pl.trailtracker.ui.components.rememberPlayerController
import pl.trailtracker.ui.theme.TrailTheme
import pl.trailtracker.util.coordLabel
import pl.trailtracker.util.km
import pl.trailtracker.util.mmss
import pl.trailtracker.util.timeLabel
import kotlin.math.roundToInt

@Composable
fun MilestoneDetailScreen(
    onBack: () -> Unit,
    onAddPhoto: (Long) -> Unit,
    onAddVideo: (Long) -> Unit,
    onAddAudio: (Long) -> Unit,
    onOpenMemory: (Long) -> Unit,
    viewModel: MilestoneDetailViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val m = state.milestone ?: return
    val context = LocalContext.current
    val player = rememberPlayerController()

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        // zdjęcie miejsca z gradientem
        Box(Modifier.fillMaxWidth().height(280.dp)) {
            val img = viewModel.imageId(m.imageName)
            if (img != 0) Image(painterResource(img), m.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color(0xCC0E1A14))
                )
            )
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                RoundIconButton(Icons.AutoMirrored.Filled.ArrowBack, "Wstecz", onBack)
                RoundIconButton(Icons.Outlined.Share, "Udostępnij", {
                    val text = "${m.name} (${m.elevationM} m n.p.m.) – https://www.openstreetmap.org/?mlat=${m.lat}&mlon=${m.lon}#map=15/${m.lat}/${m.lon}"
                    context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, text)
                    }, "Udostępnij kamień"))
                })
            }
            Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                val status = m.unlockedAt?.let { "ODBLOKOWANY ${timeLabel(it)}" } ?: "NIEZDOBYTY"
                Text(
                    "KAMIEŃ MILOWY ${m.orderIndex} Z ${state.totalOnTrail} · $status",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.9f),
                )
                Text(m.name, style = MaterialTheme.typography.headlineSmall, color = Color.White)
            }
        }

        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TrailCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Place, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("${m.elevationM} m n.p.m.", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(coordLabel(m.lat, m.lon), style = MaterialTheme.typography.bodySmall, color = TrailTheme.colors.muted)
                    }
                    state.distanceM?.let {
                        Text(
                            if (it < 1000) "${it.roundToInt()} m" else (it / 1000).km(),
                            style = MaterialTheme.typography.labelMedium,
                            color = TrailTheme.colors.muted,
                        )
                    }
                }
            }

            if (state.canUnlock) {
                Button(onClick = viewModel::unlock, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.LockOpen, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Jesteś na miejscu – odblokuj kamień")
                }
            }

            Text(m.description, style = MaterialTheme.typography.bodyMedium)

            m.guideAudio?.let { guide ->
                val uri = viewModel.guideUri(guide)
                val active = player.currentUri == uri
                TrailCard(Modifier.fillMaxWidth(), onClick = { player.toggle(uri) }, contentPadding = PaddingValues(14.dp)) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Headphones, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Posłuchaj przewodnika", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    if (active) "${mmss(player.positionMs)} / ${mmss(player.durationMs)}" else "Nagranie audio o tym miejscu",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TrailTheme.colors.muted,
                                )
                            }
                            Icon(if (active && player.isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, "Odtwórz")
                        }
                        if (active && player.durationMs > 0) {
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { player.positionMs.toFloat() / player.durationMs },
                                modifier = Modifier.fillMaxWidth(),
                                trackColor = TrailTheme.colors.track,
                            )
                        }
                    }
                }
            }

            SectionTitle("Dodaj wspomnienie")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AddMemoryTile(Icons.Outlined.CameraAlt, "Zdjęcie", { onAddPhoto(m.id) }, Modifier.weight(1f))
                AddMemoryTile(Icons.Outlined.Movie, "Wideo", { onAddVideo(m.id) }, Modifier.weight(1f))
                AddMemoryTile(Icons.Outlined.Mic, "Audio", { onAddAudio(m.id) }, Modifier.weight(1f))
            }

            if (state.memories.isNotEmpty()) {
                SectionTitle("Wspomnienia stąd", trailing = "${state.memories.size}")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.memories, key = { it.id }) { mem ->
                        val model = viewModel.memoryImage(mem)
                        Box(
                            Modifier
                                .size(84.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primary)
                                .clickable { onOpenMemory(mem.id) },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (model != null) {
                                AsyncImage(model, mem.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            }
                            if (mem.type != MemoryType.PHOTO) {
                                Icon(
                                    if (mem.type == MemoryType.VIDEO) Icons.Outlined.PlayArrow else Icons.Outlined.Mic,
                                    null, tint = Color.White,
                                )
                            }
                        }
                    }
                }
            }

            SectionTitle("Odznaki")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                state.badges.take(4).forEach { b ->
                    TrailCard(Modifier.size(56.dp), contentPadding = PaddingValues(0.dp)) {
                        Box(Modifier.fillMaxSize().aspectRatio(1f), contentAlignment = Alignment.Center) {
                            Icon(
                                badgeIcon(b.iconName), b.name,
                                tint = if (b.earnedAt != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.navigationBarsPadding().height(16.dp))
        }
    }
}
