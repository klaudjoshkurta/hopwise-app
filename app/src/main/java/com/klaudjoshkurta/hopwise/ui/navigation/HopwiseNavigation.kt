package com.klaudjoshkurta.hopwise.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.klaudjoshkurta.hopwise.ui.about.AboutScreen
import com.klaudjoshkurta.hopwise.ui.home.HomeScreen
import com.klaudjoshkurta.hopwise.ui.line.LineScreen
import com.klaudjoshkurta.hopwise.ui.lines.LinesScreen
import com.klaudjoshkurta.hopwise.ui.menu.MenuScreen
import com.klaudjoshkurta.hopwise.ui.onboarding.OnboardingScreen
import com.klaudjoshkurta.hopwise.ui.profile.ProfileScreen
import com.klaudjoshkurta.hopwise.ui.search.SearchScreen
import com.klaudjoshkurta.hopwise.ui.settings.SettingsScreen
import com.klaudjoshkurta.hopwise.ui.stop.StopScreen

/**
 * The navigation graph, on Navigation 3: [backStack] is a plain list of [NavKey]s that we own,
 * and [NavDisplay] shows its last entry. Navigating forward adds a key, going back removes one
 * (system back and predictive back are handled by [NavDisplay]).
 *
 * Each entry gets its own saveable state and its own ViewModelStore, so `hiltViewModel()` inside a
 * screen is scoped to that screen and cleared when the screen leaves the back stack.
 */
@Composable
fun HopwiseNavigation(backStack: NavBackStack<NavKey>, modifier: Modifier = Modifier) {
    val navigate: (NavKey) -> Unit = { backStack.add(it) }
    val goBack: () -> Unit = { backStack.removeLastOrNull() }
    val openStop: (String) -> Unit = { navigate(StopRoute(it)) }
    val openLine: (String) -> Unit = { navigate(LineRoute(it)) }

    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        onBack = goBack,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<HomeRoute> {
                HomeScreen(
                    onOpenLine = openLine,
                    onOpenMenu = { navigate(MenuRoute) },
                    onOpenSearch = { navigate(SearchRoute) },
                )
            }
            entry<OnboardingRoute> {
                OnboardingScreen(
                    // Onboarding is done for good: Home replaces it, so back leaves the app.
                    onFinished = {
                        backStack.clear()
                        backStack.add(HomeRoute)
                    },
                )
            }
            entry<MenuRoute> {
                MenuScreen(
                    onBack = goBack,
                    onEditProfile = { navigate(ProfileRoute) },
                    onOpenLines = { navigate(LinesRoute) },
                    onOpenSettings = { navigate(SettingsRoute) },
                    onOpenAbout = { navigate(AboutRoute) },
                )
            }
            entry<ProfileRoute> { ProfileScreen(onBack = goBack) }
            entry<SearchRoute> {
                SearchScreen(onOpenStop = openStop, onOpenLine = openLine, onBack = goBack)
            }
            entry<LinesRoute> { LinesScreen(onOpenLine = openLine, onBack = goBack) }
            entry<SettingsRoute> { SettingsScreen(onBack = goBack) }
            entry<AboutRoute> { AboutScreen(onBack = goBack) }
            entry<StopRoute> { route ->
                StopScreen(stopCode = route.stopCode, onBack = goBack, onOpenLine = openLine)
            }
            entry<LineRoute> { route ->
                LineScreen(lineCode = route.lineCode, onBack = goBack, onOpenStop = openStop)
            }
        },
    )
}
