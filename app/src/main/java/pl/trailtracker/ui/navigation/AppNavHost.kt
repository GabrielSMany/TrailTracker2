package pl.trailtracker.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import pl.trailtracker.ui.audio.AudioJournalScreen
import pl.trailtracker.ui.camera.CameraScreen
import pl.trailtracker.ui.discover.DiscoverScreen
import pl.trailtracker.ui.hike.ActiveHikeScreen
import pl.trailtracker.ui.map.TrailMapScreen
import pl.trailtracker.ui.memories.MemoriesScreen
import pl.trailtracker.ui.milestone.MilestoneDetailScreen
import pl.trailtracker.ui.milestones.MilestonesScreen
import pl.trailtracker.ui.profile.ProfileScreen

object Routes {
    const val DISCOVER = "discover"
    const val MAP = "map"
    const val MEMORIES = "memories?memoryId={memoryId}"
    const val PROFILE = "profile"
    const val MILESTONES = "milestones/{trailId}"
    const val HIKE = "hike"
    const val MILESTONE = "milestone/{milestoneId}"
    const val CAMERA = "camera?mode={mode}&milestoneId={milestoneId}"
    const val AUDIO = "audio?milestoneId={milestoneId}"

    fun memories(memoryId: Long = -1) = "memories?memoryId=$memoryId"
    fun milestones(trailId: Long) = "milestones/$trailId"
    fun milestone(id: Long) = "milestone/$id"
    fun camera(mode: String = "photo", milestoneId: Long = -1) = "camera?mode=$mode&milestoneId=$milestoneId"
    fun audio(milestoneId: Long = -1) = "audio?milestoneId=$milestoneId"
}

private data class Tab(val route: String, val navRoute: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab(Routes.DISCOVER, Routes.DISCOVER, "Odkrywaj", Icons.Outlined.Explore),
    Tab(Routes.MAP, Routes.MAP, "Mapa", Icons.Outlined.Place),
    Tab(Routes.MEMORIES, Routes.memories(), "Wspomnienia", Icons.Outlined.Collections),
    Tab(Routes.PROFILE, Routes.PROFILE, "Profil", Icons.Outlined.Person),
)

@Composable
fun TrailTrackerNavApp(banner: @Composable () -> Unit = {}) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination?.route
    val showBar = tabs.any { it.route == current }

    Scaffold(
        bottomBar = {
            AnimatedVisibility(
                visible = showBar,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
            ) { BottomBar(nav, current) }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(bottom = padding.calculateBottomPadding())) {
            NavHost(
                navController = nav,
                startDestination = Routes.DISCOVER,
                enterTransition = { fadeIn(tween(220)) + slideInHorizontally(tween(220)) { it / 12 } },
                exitTransition = { fadeOut(tween(180)) },
                popEnterTransition = { fadeIn(tween(220)) },
                popExitTransition = { fadeOut(tween(180)) + slideOutHorizontally(tween(220)) { it / 12 } },
            ) {
                composable(Routes.DISCOVER) {
                    DiscoverScreen(onOpenTrail = { nav.navigateTab(Routes.MAP) })
                }
                composable(Routes.MAP) {
                    TrailMapScreen(
                        onOpenMilestones = { nav.navigate(Routes.milestones(it)) },
                        onOpenMilestone = { nav.navigate(Routes.milestone(it)) },
                        onOpenHike = { nav.navigate(Routes.HIKE) },
                    )
                }
                composable(
                    Routes.MEMORIES,
                    arguments = listOf(navArgument("memoryId") { type = NavType.LongType; defaultValue = -1L }),
                ) { MemoriesScreen() }
                composable(Routes.PROFILE) { ProfileScreen() }
                composable(
                    Routes.MILESTONES,
                    arguments = listOf(navArgument("trailId") { type = NavType.LongType }),
                ) {
                    MilestonesScreen(
                        onBack = { nav.popBackStack() },
                        onOpenMilestone = { nav.navigate(Routes.milestone(it)) },
                        onOpenHike = { nav.navigate(Routes.HIKE) },
                    )
                }
                composable(Routes.HIKE) {
                    ActiveHikeScreen(
                        onBack = { nav.popBackStack() },
                        onPhoto = { nav.navigate(Routes.camera("photo")) },
                        onVideo = { nav.navigate(Routes.camera("video")) },
                        onAudio = { nav.navigate(Routes.audio()) },
                        onOpenMilestone = { nav.navigate(Routes.milestone(it)) },
                    )
                }
                composable(
                    Routes.MILESTONE,
                    arguments = listOf(navArgument("milestoneId") { type = NavType.LongType }),
                ) {
                    MilestoneDetailScreen(
                        onBack = { nav.popBackStack() },
                        onAddPhoto = { nav.navigate(Routes.camera("photo", it)) },
                        onAddVideo = { nav.navigate(Routes.camera("video", it)) },
                        onAddAudio = { nav.navigate(Routes.audio(it)) },
                        onOpenMemory = { nav.navigateTab(Routes.memories(it)) },
                    )
                }
                composable(
                    Routes.CAMERA,
                    arguments = listOf(
                        navArgument("mode") { type = NavType.StringType; defaultValue = "photo" },
                        navArgument("milestoneId") { type = NavType.LongType; defaultValue = -1L },
                    ),
                ) { entry ->
                    val milestoneId = entry.arguments?.getLong("milestoneId") ?: -1L
                    CameraScreen(
                        onBack = { nav.popBackStack() },
                        onOpenAudio = {
                            nav.navigate(Routes.audio(milestoneId)) { popUpTo(Routes.CAMERA) { inclusive = true } }
                        },
                        onOpenMemories = { nav.navigateTab(Routes.memories()) },
                    )
                }
                composable(
                    Routes.AUDIO,
                    arguments = listOf(navArgument("milestoneId") { type = NavType.LongType; defaultValue = -1L }),
                ) { AudioJournalScreen(onBack = { nav.popBackStack() }) }
            }
            banner()
        }
    }
}

/** Przejście do zakładki dolnego paska z zachowaniem stanu (jak w Material 3). */
private fun NavHostController.navigateTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = !route.startsWith("memories?memoryId=") || route == Routes.memories()
    }
}

@Composable
private fun BottomBar(nav: NavHostController, current: String?) {
    Box {
        NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 0.dp) {
            tabs.take(2).forEach { TabItem(it, current, nav) }
            // miejsce na środkowy przycisk „+”
            NavigationBarItem(selected = false, onClick = {}, enabled = false, icon = {}, label = null)
            tabs.drop(2).forEach { TabItem(it, current, nav) }
        }
        FloatingActionButton(
            onClick = { nav.navigate(Routes.camera()) },
            modifier = Modifier.align(androidx.compose.ui.Alignment.TopCenter).padding(top = 10.dp),
            shape = androidx.compose.foundation.shape.CircleShape,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            elevation = FloatingActionButtonDefaults.elevation(2.dp),
        ) { Icon(Icons.Filled.Add, "Dodaj wspomnienie") }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.TabItem(tab: Tab, current: String?, nav: NavHostController) {
    NavigationBarItem(
        selected = current == tab.route,
        onClick = { nav.navigateTab(tab.navRoute) },
        icon = { Icon(tab.icon, tab.label) },
        label = { Text(tab.label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
        colors = NavigationBarItemDefaults.colors(
            selectedIconColor = MaterialTheme.colorScheme.primary,
            selectedTextColor = MaterialTheme.colorScheme.primary,
            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
        ),
    )
}
