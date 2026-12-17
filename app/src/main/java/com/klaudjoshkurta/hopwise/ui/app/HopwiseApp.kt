package com.klaudjoshkurta.hopwise.ui.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.rememberNavBackStack
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.repository.TransitState
import com.klaudjoshkurta.hopwise.ui.common.components.ErrorState
import com.klaudjoshkurta.hopwise.ui.common.components.SkeletonList
import com.klaudjoshkurta.hopwise.ui.consent.ConsentScreen
import com.klaudjoshkurta.hopwise.ui.navigation.HomeRoute
import com.klaudjoshkurta.hopwise.ui.navigation.HopwiseNavigation
import com.klaudjoshkurta.hopwise.ui.navigation.OnboardingRoute
import com.klaudjoshkurta.hopwise.ui.navigation.StopRoute
import com.klaudjoshkurta.hopwise.ui.navigation.telemetryScreen

/**
 * The app's root: picks the first screen (onboarding until a profile exists, then the Home map),
 * owns the back stack, and hands it to [HopwiseNavigation].
 *
 * [pendingStopCode] is a stop the widget asked to open (`hopwise://stop/{code}`); it is pushed on
 * top of the back stack, so back returns to where the user was, then [onPendingStopHandled] is
 * called so it is opened only once.
 */
@Composable
fun HopwiseApp(
    pendingStopCode: String?,
    onPendingStopHandled: () -> Unit,
    modifier: Modifier = Modifier,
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
    // Privacy choices come first (first launch, or the policy changed). Once saved, this flips and
    // the app carries on where it would have opened. A pending widget link waits until then.
    if (consentNeeded == true) {
        ConsentScreen(modifier)
        return
    }
    // Created once with the right first screen, then saved across rotation and process death.
    val backStack = rememberNavBackStack(if (profileExists) HomeRoute else OnboardingRoute)

    LaunchedEffect(pendingStopCode) {
        val stopCode = pendingStopCode ?: return@LaunchedEffect
        // A stop link means nothing before onboarding is finished: drop it.
        if (backStack.lastOrNull() != OnboardingRoute) backStack.add(StopRoute(stopCode))
        onPendingStopHandled()
    }

    // One generic screen view per destination shown (never its stop or line code).
    val currentScreen = backStack.lastOrNull()?.telemetryScreen()
    LaunchedEffect(currentScreen, backStack.size) {
        currentScreen?.let(viewModel::onScreenShown)
    }

    if (profileExists && backStack.lastOrNull() != OnboardingRoute) {
        LaunchedEffect(viewModel) { viewModel.startSync() }
        val state by viewModel.transit.collectAsStateWithLifecycle()
        when (val current = state) {
            TransitState.NotSynced, TransitState.Syncing -> {
                SkeletonList(stringResource(R.string.network_loading), modifier.fillMaxSize())
                return
            }
            is TransitState.Failed -> if (!current.hasLocalData) {
                ErrorState(
                    stringResource(R.string.error_title),
                    if (current.error == DataError.MissingTransitConfiguration) {
                        stringResource(R.string.transit_config_missing)
                    } else stringResource(R.string.network_failed),
                    stringResource(R.string.retry),
                    viewModel::retrySync,
                    modifier.fillMaxSize(),
                )
                return
            }
            is TransitState.Ready -> Unit
        }
    }
    HopwiseNavigation(backStack = backStack, modifier = modifier)
}
