package com.klaudjoshkurta.hopwise.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navDeepLink
import androidx.navigation.toRoute
import com.klaudjoshkurta.hopwise.ui.lines.LineDetailScreen
import com.klaudjoshkurta.hopwise.ui.lines.LinesScreen
import com.klaudjoshkurta.hopwise.ui.settings.SettingsScreen
import com.klaudjoshkurta.hopwise.ui.stopdetail.StopDetailScreen
import com.klaudjoshkurta.hopwise.ui.stops.HomeScreen
import com.klaudjoshkurta.hopwise.ui.stops.SearchScreen

/** The navigation graph. The home map is the start destination and fills the window. */
@Composable
fun HopwiseApp(navController: NavHostController = rememberNavController()) {
    NavHost(
        navController = navController,
        startDestination = HomeRoute,
    ) {
        val openStop: (String) -> Unit = { navController.navigate(StopDetailRoute(it)) }
        val openLine: (String) -> Unit = { navController.navigate(LineDetailRoute(it)) }

        composable<HomeRoute> {
            HomeScreen(
                onOpenLine = openLine,
                onOpenSearch = { navController.navigate(SearchRoute) },
                onOpenLines = { navController.navigate(LinesRoute) },
                onOpenSettings = { navController.navigate(SettingsRoute) },
            )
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
