package com.klaudjoshkurta.hopwise.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.klaudjoshkurta.hopwise.domain.model.SessionStatus
import com.klaudjoshkurta.hopwise.ui.home.HomeScreen
import com.klaudjoshkurta.hopwise.ui.onboarding.OnboardingScreen
import com.klaudjoshkurta.hopwise.ui.profile.ProfileScreen

@Composable
fun AppNavigation(
    modifier: Modifier = Modifier,
    startRoute: NavKey,
    sessionStatus: SessionStatus
) {
    // startRoute is only used the first time; after rotation or process death the saved stack wins.
    val backStack = rememberNavBackStack(startRoute)

    // Make "route" the only entry, so system back exits the app.
    // Add first, then trim, so the stack is never empty.
    fun resetTo(route: NavKey) {
        backStack.add(route)
        while (backStack.size > 1) backStack.removeAt(0)
    }

    // Signed out (the Sign-out button, or the session was revoked): back to onboarding.
    LaunchedEffect(sessionStatus) {
        if (sessionStatus == SessionStatus.SignedOut && backStack.lastOrNull() !is OnboardingRoute) {
            resetTo(OnboardingRoute)
        }
    }

    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        onBack = { backStack.removeLastOrNull() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(), // rememberSaveable per screen
            rememberViewModelStoreNavEntryDecorator(),      // ViewModel per screen
        ),
        entryProvider = entryProvider {
            entry<OnboardingRoute> {
                OnboardingScreen(onFinished = { resetTo(HomeRoute) })
            }
            entry<HomeRoute> {
                HomeScreen(

                )
            }
            entry<ProfileRoute> {
                ProfileScreen()
            }
        }
    )
}