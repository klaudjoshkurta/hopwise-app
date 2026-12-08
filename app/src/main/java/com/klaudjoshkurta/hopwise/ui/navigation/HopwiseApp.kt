package com.klaudjoshkurta.hopwise.ui.navigation

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navDeepLink
import androidx.navigation.toRoute
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.designsystem.component.AppNavItem
import com.klaudjoshkurta.hopwise.designsystem.component.AppNavigationBar
import com.klaudjoshkurta.hopwise.designsystem.component.AppRootScaffold
import com.klaudjoshkurta.hopwise.designsystem.icon.HopwiseIcons
import com.klaudjoshkurta.hopwise.ui.lines.LineDetailScreen
import com.klaudjoshkurta.hopwise.ui.lines.LinesScreen
import com.klaudjoshkurta.hopwise.ui.settings.SettingsScreen
import com.klaudjoshkurta.hopwise.ui.stopdetail.StopDetailScreen
import com.klaudjoshkurta.hopwise.ui.stops.HomeScreen
import com.klaudjoshkurta.hopwise.ui.stops.SearchScreen
import kotlin.reflect.KClass

private data class TopLevelDestination(
    val route: Any,
    val routeClass: KClass<*>,
    val labelRes: Int,
    val icon: Int,
)

private val topLevelDestinations = listOf(
    TopLevelDestination(HomeRoute, HomeRoute::class, R.string.nav_home, HopwiseIcons.Home),
    TopLevelDestination(SearchRoute, SearchRoute::class, R.string.nav_search, HopwiseIcons.Search),
    TopLevelDestination(LinesRoute, LinesRoute::class, R.string.nav_lines, HopwiseIcons.Lines),
    TopLevelDestination(SettingsRoute, SettingsRoute::class, R.string.nav_settings, HopwiseIcons.Settings),
)

/** The app shell: bottom navigation + the navigation graph (a single Activity hosts every screen). */
@Composable
fun HopwiseApp(navController: NavHostController = rememberNavController()) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    // Detail screens sit on top of the tab they were opened from, so the current tab only changes
    // when a tab destination itself becomes current. Home is the start destination.
    var currentTabIndex by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(backStackEntry) {
        val index = topLevelDestinations.indexOfFirst { backStackEntry?.destination?.hasRoute(it.routeClass) == true }
        if (index >= 0) currentTabIndex = index
    }
    val currentTab = topLevelDestinations[currentTabIndex]

    AppRootScaffold(
        bottomBar = {
            AppNavigationBar(
                items = topLevelDestinations.map { destination ->
                    val selected = destination == currentTab
                    AppNavItem(
                        label = stringResource(destination.labelRes),
                        icon = destination.icon,
                        selected = selected,
                        onClick = {
                            // Re-tapping the current tab goes back to its root; another tab restores its own stack.
                            if (selected) navController.popBackStack(destination.route, inclusive = false)
                            else navController.navigateToTopLevel(destination.route)
                        },
                    )
                },
            )
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = HomeRoute,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
        ) {
            val openStop: (String) -> Unit = { navController.navigate(StopDetailRoute(it)) }
            val openLine: (String) -> Unit = { navController.navigate(LineDetailRoute(it)) }

            composable<HomeRoute> {
                HomeScreen(onOpenStop = openStop, onOpenSearch = { navController.navigateToTopLevel(SearchRoute) })
            }
            composable<SearchRoute> { SearchScreen(onOpenStop = openStop, onOpenLine = openLine) }
            composable<LinesRoute> { LinesScreen(onOpenLine = openLine) }
            composable<SettingsRoute> { SettingsScreen() }
            composable<StopDetailRoute>(
                deepLinks = listOf(navDeepLink<StopDetailRoute>(basePath = STOP_DEEP_LINK_BASE)),
            ) { entry ->
                StopDetailScreen(
                    stopCode = entry.toRoute<StopDetailRoute>().stopCode,
                    onBack = navController::navigateUp,
                    onOpenLine = openLine,
                )
            }
            composable<LineDetailRoute> { entry ->
                LineDetailScreen(
                    lineCode = entry.toRoute<LineDetailRoute>().lineCode,
                    onBack = navController::navigateUp,
                    onOpenStop = openStop,
                )
            }
        }
    }
}

/** Switches tabs like a bottom bar should: one copy of each tab, state saved and restored. */
private fun NavHostController.navigateToTopLevel(route: Any) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
