package com.klaudjoshkurta.hopwise.ui.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.rememberNavBackStack
import com.klaudjoshkurta.hopwise.ui.consent.ConsentScreen
import com.klaudjoshkurta.hopwise.ui.navigation.HomeRoute
import com.klaudjoshkurta.hopwise.ui.navigation.HopwiseNavigation
import com.klaudjoshkurta.hopwise.ui.navigation.OnboardingRoute
import com.klaudjoshkurta.hopwise.ui.navigation.telemetryScreen

/**
 * The app's root: picks the first screen (onboarding until a profile exists, then the Home map),
 * owns the back stack, and hands it to [HopwiseNavigation].
 */
@Composable
fun HopwiseApp(
    modifier: Modifier = Modifier,
    pendingMarkerId: String? = null,
    onPendingMarkerHandled: () -> Unit = {},
    viewModel: HopwiseViewModel = hiltViewModel(),
) {
    val hasProfile by viewModel.hasProfile.collectAsStateWithLifecycle()
    val consentNeeded by viewModel.consentNeeded.collectAsStateWithLifecycle()
    // Blank for the moment it takes to read the profile, so Home never flashes before onboarding.
    val profileExists = hasProfile
    if (profileExists == null || consentNeeded == null) {
        Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface))
        return
    }
    // Existing users see standalone consent if the privacy policy version changed. On a fresh
    // install (no profile yet), onboarding runs first and includes the consent step before profile
    // creation; Firebase remains disabled in the manifest until consent is saved.
    if (profileExists && consentNeeded == true) {
        ConsentScreen(modifier)
        return
    }
    // Created once with the right first screen, then saved across rotation and process death.
    val backStack = rememberNavBackStack(
        if (profileExists) HomeRoute else OnboardingRoute(includeConsent = consentNeeded == true),
    )

    // When opened from an arrival reminder notification, return to Home so it can open that place.
    LaunchedEffect(pendingMarkerId, profileExists) {
        if (pendingMarkerId != null && profileExists && backStack.lastOrNull() != HomeRoute) {
            while (backStack.size > 1 && backStack.lastOrNull() != HomeRoute) {
                backStack.removeLastOrNull()
            }
            if (backStack.lastOrNull() != HomeRoute) {
                backStack.add(HomeRoute)
            }
        }
    }

    val currentScreen = backStack.lastOrNull()?.telemetryScreen()
    LaunchedEffect(currentScreen, backStack.size) {
        currentScreen?.let(viewModel::onScreenShown)
    }

    HopwiseNavigation(
        backStack = backStack,
        pendingMarkerId = pendingMarkerId,
        onPendingMarkerHandled = onPendingMarkerHandled,
        modifier = modifier,
    )
}
