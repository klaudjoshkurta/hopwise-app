package com.klaudjoshkurta.hopwise.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.klaudjoshkurta.hopwise.ui.home.HomeScreen
import com.klaudjoshkurta.hopwise.ui.onboarding.OnboardingScreen
import com.klaudjoshkurta.hopwise.ui.profile.ProfileScreen

@Composable
fun AppNavigation(
    modifier: Modifier = Modifier
) {
    // Saved across rotation and process death, which is why the keys are @Serializable.
    val backStack = rememberNavBackStack(OnboardingRoute)

    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        onBack = { backStack.removeLastOrNull() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(), // rememberSaveable per screen
            rememberViewModelStoreNavEntryDecorator(),      // ViewModel per screen
        ),
        entryProvider = entryProvider {
            entry< OnboardingRoute> {
                OnboardingScreen()
            }
            entry<HomeRoute> {
                HomeScreen()
            }
            entry<ProfileRoute> {
                ProfileScreen()
            }
        }
    )
}