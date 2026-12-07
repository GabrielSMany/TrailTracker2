package pl.trailtracker.ui.discover

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.Landscape
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.trailtracker.TrailTrackerApp
import pl.trailtracker.data.db.Difficulty
import pl.trailtracker.data.db.TrailWithCount
import pl.trailtracker.ui.AppViewModelProvider
import pl.trailtracker.ui.components.TrailCard
import pl.trailtracker.ui.components.TrailChip
import pl.trailtracker.ui.theme.TrailTheme
import pl.trailtracker.util.durationLabel
import pl.trailtracker.util.km
import pl.trailtracker.util.oneDecimal

@Composable
fun DiscoverScreen(
    onOpenTrail: (Long) -> Unit,
    viewModel: DiscoverViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column {
                Text("Dzień dobry, wędrowcze", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "W pobliżu: ${state.nearbyCount} ${trailsWord(state.nearbyCount)} w promieniu 30 km",
                    style = MaterialTheme.typography.bodySmall,
                    color = TrailTheme.colors.muted,
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                InfoPill(Icons.Outlined.GpsFixed, state.placeName, Modifier.weight(1f))
                InfoPill(Icons.Outlined.Thermostat, "${state.temperature}°")
            }
        }
        state.featured?.let { featured ->
            item { FeaturedCard(featured) { viewModel.selectTrail(featured.id); onOpenTrail(featured.id) } }
        }
        item {
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TrailFilter.entries.forEach { f ->
                    TrailChip(f.label, f in state.filters) { viewModel.toggleFilter(f) }
                }
            }
        }
        if (state.trails.isEmpty()) {
            item {
                Text(
                    "Brak szlaków dla wybranych filtrów.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TrailTheme.colors.muted,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            }
        }
        items(state.trails, key = { it.id }) { trail ->
            TrailRow(trail, Modifier.animateItem()) { viewModel.selectTrail(trail.id); onOpenTrail(trail.id) }
        }
    }
}

private fun trailsWord(n: Int) = when {
    n == 1 -> "szlak"
    n % 10 in 2..4 && n % 100 !in 12..14 -> "szlaki"
    else -> "szlaków"
}

@Composable
private fun InfoPill(icon: ImageVector, text: String, modifier: Modifier = Modifier) {
    TrailCard(modifier = modifier, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun FeaturedCard(trail: TrailWithCount, onClick: () -> Unit) {
    val context = LocalContext.current
    val storage = (context.applicationContext as TrailTrackerApp).container.mediaStorage
    val imageId = storage.drawableId(trail.imageName)
    Box(
        Modifier
            .fillMaxWidth()
            .height(190.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        if (imageId != 0) {
            Image(painterResource(imageId), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.linearGradient(listOf(Color(0xE62F6B55), Color(0xF01B3A2F)))
            )
        )
        Icon(
            Icons.Outlined.Landscape, null,
            tint = Color.White.copy(alpha = 0.8f),
            modifier = Modifier.align(Alignment.TopEnd).padding(18.dp).size(40.dp),
        )
        Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
            Text("SZLAK TYGODNIA", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
            Text(trail.name, style = MaterialTheme.typography.titleLarge, color = Color.White)
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Meta(Icons.Outlined.Route, trail.lengthKm.km())
                Meta(Icons.Outlined.Schedule, "${trail.durationMin / 60} h")
                Meta(Icons.Outlined.Flag, "${trail.milestoneCount} kamieni")
            }
        }
    }
}

@Composable
private fun Meta(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = Color.White)
    }
}

@Composable
private fun TrailRow(trail: TrailWithCount, modifier: Modifier, onClick: () -> Unit) {
    val context = LocalContext.current
    val storage = (context.applicationContext as TrailTrackerApp).container.mediaStorage
    val imageId = storage.drawableId(trail.imageName)
    TrailCard(modifier = modifier.fillMaxWidth().animateContentSize(), onClick = onClick, contentPadding = PaddingValues(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primary)) {
                if (imageId != 0) {
                    Image(painterResource(imageId), trail.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(trail.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                val diff = when (trail.difficulty) {
                    Difficulty.EASY -> "łatwy"
                    Difficulty.MEDIUM -> "średni"
                    Difficulty.HARD -> "trudny"
                }
                Text(
                    "${trail.lengthKm.oneDecimal()} km · ${trail.routeType} · $diff · ${durationLabel(trail.durationMin)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TrailTheme.colors.muted,
                )
                Text(trail.region, style = MaterialTheme.typography.bodySmall, color = TrailTheme.colors.muted)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null)
        }
    }
}
