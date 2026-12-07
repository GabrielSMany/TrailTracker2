package pl.trailtracker.ui.map

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.trailtracker.ui.AppViewModelProvider
import pl.trailtracker.ui.components.RoundIconButton
import pl.trailtracker.ui.components.TrailCard
import pl.trailtracker.ui.theme.TrailTheme
import pl.trailtracker.util.oneDecimal

@Composable
fun TrailMapScreen(
    onOpenMilestones: (Long) -> Unit,
    onOpenMilestone: (Long) -> Unit,
    onOpenHike: () -> Unit,
    viewModel: TrailMapViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var recenter by remember { mutableIntStateOf(0) }
    val trail = state.trail

    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(trail?.name ?: "Mapa", style = MaterialTheme.typography.titleLarge)
            val sub = when {
                trail == null -> ""
                state.hikeOnThisTrail -> "Kamień ${state.unlockedCount} z ${state.milestones.size} · jesteś na trasie"
                else -> "${state.milestones.size} kamieni · ${trail.lengthKm.oneDecimal()} km · ${trail.region}"
            }
            Text(sub, style = MaterialTheme.typography.bodySmall, color = TrailTheme.colors.muted)
        }

        Box(Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
            OsmTrailMap(
                milestones = state.milestones,
                nextMilestoneId = state.nextMilestone?.id,
                myLocation = state.myLocation,
                satellite = state.settings.satelliteMap,
                offline = state.settings.offlineMaps,
                recenterKey = recenter,
                onMilestoneClick = onOpenMilestone,
                modifier = Modifier.fillMaxSize(),
            )
            Column(
                Modifier.align(Alignment.TopEnd).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                RoundIconButton(Icons.Outlined.GpsFixed, "Moja pozycja", { recenter++ })
                RoundIconButton(Icons.AutoMirrored.Outlined.FormatListBulleted, "Lista kamieni", { trail?.let { onOpenMilestones(it.id) } })
                RoundIconButton(Icons.Outlined.Layers, "Satelita / mapa turystyczna", viewModel::toggleSatellite)
            }
            if (state.settings.offlineMaps) {
                Text(
                    "Tryb offline – tylko zapisane kafelki",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                        .background(TrailTheme.colors.card, MaterialTheme.shapes.small)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }

            // karta następnego kamienia
            TrailCard(
                modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp).fillMaxWidth(),
                onClick = { state.nextMilestone?.let { onOpenMilestone(it.id) } },
                contentPadding = PaddingValues(14.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Flag, null, tint = TrailTheme.colors.accent)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        val next = state.nextMilestone
                        Text(
                            next?.name ?: "Wszystkie kamienie zdobyte!",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        val dist = state.distanceToNextKm
                        if (next != null) {
                            Text(
                                buildString {
                                    if (dist != null) append("do kamienia: ${dist.oneDecimal()} km · ")
                                    append("${next.elevationM} m n.p.m.")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TrailTheme.colors.muted,
                            )
                        }
                    }
                    if (trail != null) {
                        RoundIconButton(
                            icon = if (state.hikeOnThisTrail) Icons.Outlined.Explore else Icons.Outlined.PlayArrow,
                            contentDescription = if (state.hikeOnThisTrail) "Aktywna wędrówka" else "Rozpocznij wędrówkę",
                            onClick = {
                                if (!state.hikeOnThisTrail) viewModel.startHike(trail.id)
                                onOpenHike()
                            },
                            container = MaterialTheme.colorScheme.primary,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            size = 44.dp,
                        )
                    }
                }
            }
        }
    }
}
