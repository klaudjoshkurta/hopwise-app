package com.klaudjoshkurta.hopwise.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navDeepLink
import androidx.navigation.toRoute
import com.klaudjoshkurta.hopwise.ui.about.AboutScreen
import com.klaudjoshkurta.hopwise.ui.lines.LineDetailScreen
import com.klaudjoshkurta.hopwise.ui.lines.LinesScreen
import com.klaudjoshkurta.hopwise.ui.menu.MenuScreen
import com.klaudjoshkurta.hopwise.ui.onboarding.OnboardingScreen
import com.klaudjoshkurta.hopwise.ui.profile.EditProfileScreen
import com.klaudjoshkurta.hopwise.ui.settings.SettingsScreen
import com.klaudjoshkurta.hopwise.ui.stopdetail.StopDetailScreen
import com.klaudjoshkurta.hopwise.ui.stops.HomeScreen
import com.klaudjoshkurta.hopwise.ui.stops.SearchScreen

/**
 * The navigation graph. First launch opens onboarding; once a profile exists the home map is the
 * start destination and fills the window.
 */
@Composable
fun HopwiseApp(
    navController: NavHostController = rememberNavController(),
    startViewModel: StartViewModel = hiltViewModel(),
) {
    val hasProfile by startViewModel.hasProfile.collectAsStateWithLifecycle()
    // Blank for the moment it takes to read the profile, so Home never flashes before onboarding.
    val profileExists = hasProfile ?: run {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface))
        return
    }
    // Fixed once chosen: the start destination must not change while the graph is shown.
    val startDestination: Any = remember { if (profileExists) HomeRoute else OnboardingRoute }

    NavHost(
        navController = navController,
        startDestination = startDestination,
    ) {
        val openStop: (String) -> Unit = { navController.navigate(StopDetailRoute(it)) }
        val openLine: (String) -> Unit = { navController.navigate(LineDetailRoute(it)) }

        composable<HomeRoute> {
            HomeScreen(
                onOpenLine = openLine,
                onOpenMenu = { navController.navigate(MenuRoute) },
                onOpenSearch = { navController.navigate(SearchRoute) },
            )
        }
        composable<OnboardingRoute> {
            OnboardingScreen(
                onFinished = {
                    navController.navigate(HomeRoute) {
                        popUpTo<OnboardingRoute> { inclusive = true }
                    }
                },
            )
        }
        composable<MenuRoute> {
            MenuScreen(
                onBack = navController::navigateUp,
                onEditProfile = { navController.navigate(EditProfileRoute) },
                onOpenLines = { navController.navigate(LinesRoute) },
                onOpenSettings = { navController.navigate(SettingsRoute) },
                onOpenAbout = { navController.navigate(AboutRoute) },
            )
        }
        composable<EditProfileRoute> { EditProfileScreen(onBack = navController::navigateUp) }
        composable<SearchRoute> {
            SearchScreen(onOpenStop = openStop, onOpenLine = openLine, onBack = navController::navigateUp)
        }
        composable<LinesRoute> { LinesScreen(onOpenLine = openLine, onBack = navController::navigateUp) }
        composable<SettingsRoute> { SettingsScreen(onBack = navController::navigateUp) }
        composable<AboutRoute> { AboutScreen(onBack = navController::navigateUp) }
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
