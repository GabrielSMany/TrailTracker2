package pl.trailtracker.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import pl.trailtracker.data.location.HikeEvent
import pl.trailtracker.ui.components.badgeIcon

/** Animowany baner „Zdobyto kamień / odznakę” wysuwany z góry ekranu. */
@Composable
fun EventBanner(events: Flow<HikeEvent>) {
    var current by remember { mutableStateOf<HikeEvent?>(null) }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(events) {
        events.collect { e ->
            current = e
            visible = true
            delay(3_200)
            visible = false
            delay(400)
        }
    }
    Box(Modifier.fillMaxWidth().statusBarsPadding().padding(12.dp), contentAlignment = Alignment.TopCenter) {
        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) { -it } +
                scaleIn(initialScale = 0.8f),
            exit = slideOutVertically { -it } + fadeOut(),
        ) {
            val e = current
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.primary, shadowElevation = 8.dp) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(36.dp).background(Color.White.copy(alpha = 0.2f), CircleShape), contentAlignment = Alignment.Center) {
                        Icon(
                            when (e) {
                                is HikeEvent.BadgeEarned -> badgeIcon(e.badge.iconName)
                                else -> Icons.Outlined.Flag
                            },
                            null, tint = Color.White,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            when (e) {
                                is HikeEvent.BadgeEarned -> "Nowa odznaka!"
                                is HikeEvent.MilestoneUnlocked -> "Kamień milowy zdobyty!"
                                null -> ""
                            },
                            color = Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.labelMedium,
                        )
                        Text(
                            when (e) {
                                is HikeEvent.BadgeEarned -> e.badge.name
                                is HikeEvent.MilestoneUnlocked -> e.milestone.name
                                null -> ""
                            },
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}
