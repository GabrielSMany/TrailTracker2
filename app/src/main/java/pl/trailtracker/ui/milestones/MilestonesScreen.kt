package pl.trailtracker.ui.milestones

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.trailtracker.data.db.MilestoneEntity
import pl.trailtracker.ui.AppViewModelProvider
import pl.trailtracker.ui.components.TopBar
import pl.trailtracker.ui.components.TrailCard
import pl.trailtracker.ui.theme.TrailTheme
import pl.trailtracker.util.km
import pl.trailtracker.util.oneDecimal
import pl.trailtracker.util.timeLabel

@Composable
fun MilestonesScreen(
    onBack: () -> Unit,
    onOpenMilestone: (Long) -> Unit,
    onOpenHike: () -> Unit,
    viewModel: MilestonesViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val trail = state.trail

    Column(Modifier.fillMaxSize()) {
        TopBar("Kamienie milowe", onBack)
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        ) {
            item {
                TrailCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        Stat(trail?.lengthKm?.km() ?: "–", "dystans")
                        Stat("+${trail?.elevationGainM ?: 0} m", "przewyższenie")
                        Stat("${state.unlocked} / ${state.milestones.size}", "zdobyte")
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            itemsIndexed(state.milestones, key = { _, m -> m.id }) { index, m ->
                TimelineRow(
                    milestone = m,
                    isNext = m.id == state.nextId,
                    isFirst = index == 0,
                    isLast = index == state.milestones.lastIndex,
                    onClick = { onOpenMilestone(m.id) },
                )
            }
        }
        Button(
            onClick = {
                if (!state.hikeOnThisTrail) viewModel.startHike()
                onOpenHike()
            },
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp).height(52.dp),
        ) {
            Text(if (state.hikeOnThisTrail) "Wróć do wędrówki" else "Rozpocznij wędrówkę", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun Stat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.bodySmall, color = TrailTheme.colors.muted)
    }
}

@Composable
private fun TimelineRow(milestone: MilestoneEntity, isNext: Boolean, isFirst: Boolean, isLast: Boolean, onClick: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    val accent = TrailTheme.colors.accent
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        // oś czasu: linia + kółko
        Box(Modifier.width(36.dp).fillMaxHeight(), contentAlignment = Alignment.Center) {
            Column(Modifier.fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.width(2.dp).weight(1f).background(if (isFirst) androidx.compose.ui.graphics.Color.Transparent else MaterialTheme.colorScheme.outline))
                Box(Modifier.width(2.dp).weight(1f).background(if (isLast) androidx.compose.ui.graphics.Color.Transparent else MaterialTheme.colorScheme.outline))
            }
            when {
                milestone.unlockedAt != null -> Box(
                    Modifier.size(26.dp).background(primary, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Filled.Check, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp)) }
                else -> Box(
                    Modifier
                        .size(26.dp)
                        .background(MaterialTheme.colorScheme.background, CircleShape)
                        .border(1.5.dp, if (isNext) accent else MaterialTheme.colorScheme.onSurfaceVariant, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { Text("${milestone.orderIndex}", style = MaterialTheme.typography.labelMedium) }
            }
        }
        Spacer(Modifier.width(8.dp))
        TrailCard(
            modifier = Modifier.weight(1f).padding(vertical = 5.dp),
            onClick = onClick,
            borderColor = if (isNext) accent else null,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Column {
                Text(milestone.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                val status = when {
                    milestone.unlockedAt != null -> "zdobyty ${timeLabel(milestone.unlockedAt)}"
                    isNext -> "następny"
                    else -> null
                }
                Text(
                    "km ${milestone.km.oneDecimal()} · ${milestone.elevationM} m" + (status?.let { " · $it" } ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = TrailTheme.colors.muted,
                )
            }
        }
    }
}

@Suppress("unused")
private val PillShape = RoundedCornerShape(50)
