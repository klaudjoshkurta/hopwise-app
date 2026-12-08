package com.klaudjoshkurta.hopwise.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navDeepLink
import androidx.navigation.toRoute
import com.klaudjoshkurta.hopwise.ui.home.HomeScreen
import com.klaudjoshkurta.hopwise.ui.lines.LineDetailScreen
import com.klaudjoshkurta.hopwise.ui.lines.LinesScreen
import com.klaudjoshkurta.hopwise.ui.settings.SettingsScreen
import com.klaudjoshkurta.hopwise.ui.stopdetail.StopDetailScreen
import com.klaudjoshkurta.hopwise.ui.stops.SearchScreen

/**
 * The app shell: one navigation graph hosted by a single Activity. Home (the map) is the root;
 * every other screen is pushed on top of it and has a back arrow. There is no bottom bar.
 */
@Composable
fun HopwiseApp(navController: NavHostController = rememberNavController()) {
    NavHost(navController = navController, startDestination = HomeRoute) {
        val openStop: (String) -> Unit = { navController.navigate(StopDetailRoute(it)) }
        val openLine: (String) -> Unit = { navController.navigate(LineDetailRoute(it)) }
        val back: () -> Unit = { navController.navigateUp() }

        composable<HomeRoute> {
            HomeScreen(
                onOpenSearch = { navController.navigate(SearchRoute) { launchSingleTop = true } },
                onOpenLines = { navController.navigate(LinesRoute) { launchSingleTop = true } },
                onOpenSettings = { navController.navigate(SettingsRoute) { launchSingleTop = true } },
                onOpenStop = openStop,
            )
        }
        composable<SearchRoute> { SearchScreen(onOpenStop = openStop, onOpenLine = openLine, onBack = back) }
        composable<LinesRoute> { LinesScreen(onOpenLine = openLine, onBack = back) }
        composable<SettingsRoute> { SettingsScreen(onBack = back) }
        composable<StopDetailRoute>(
            deepLinks = listOf(navDeepLink<StopDetailRoute>(basePath = STOP_DEEP_LINK_BASE)),
        ) { entry ->
            StopDetailScreen(
                stopCode = entry.toRoute<StopDetailRoute>().stopCode,
                onBack = back,
                onOpenLine = openLine,
            )
        }
        composable<LineDetailRoute> { entry ->
            LineDetailScreen(
                lineCode = entry.toRoute<LineDetailRoute>().lineCode,
                onBack = back,
                onOpenStop = openStop,
            )
        }
    }
}
