package com.klaudjoshkurta.hopwise.ui.navigation

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.ui.about.AboutScreen
import com.klaudjoshkurta.hopwise.ui.home.HomeScreen
import com.klaudjoshkurta.hopwise.ui.marker.AddMarkerScreen
import com.klaudjoshkurta.hopwise.ui.line.LineScreen
import com.klaudjoshkurta.hopwise.ui.lines.LinesScreen
import com.klaudjoshkurta.hopwise.ui.menu.MenuScreen
import com.klaudjoshkurta.hopwise.ui.onboarding.OnboardingScreen
import com.klaudjoshkurta.hopwise.ui.profile.ProfileScreen
import com.klaudjoshkurta.hopwise.ui.search.SearchScreen
import com.klaudjoshkurta.hopwise.ui.settings.SettingsScreen
import com.klaudjoshkurta.hopwise.ui.stop.StopScreen
import com.klaudjoshkurta.hopwise.ui.todo.AddTodoScreen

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
        // Forward: the new screen slides in from the right over the old one, which drifts a little
        // to the left. Back (button, gesture or predictive back) plays it in reverse.
        transitionSpec = { slideForward() },
        popTransitionSpec = { slideBack() },
        predictivePopTransitionSpec = { _ -> slideBack() },
        entryProvider = entryProvider {
            entry<HomeRoute> {
                HomeScreen(
                    onAddMarker = { point -> navigate(AddMarkerRoute(point?.latitude, point?.longitude)) },
                    onAddTodo = { markerId -> navigate(AddTodoRoute(markerId)) },
                    onOpenLine = openLine,
                    onOpenMenu = { navigate(MenuRoute) },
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
            entry<AddMarkerRoute> { route ->
                val initialPoint = if (route.latitude != null && route.longitude != null) {
                    GeoPoint(route.latitude, route.longitude)
                } else {
                    null
                }
                AddMarkerScreen(onBack = goBack, initialPoint = initialPoint)
            }
            entry<AddTodoRoute> { route ->
                AddTodoScreen(markerId = route.markerId, onBack = goBack)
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

/** How long a screen change takes. */
private const val TRANSITION_MILLIS = 350

/** How far the screen underneath moves, as a share of the width: a hint of depth, not a full slide. */
private const val PARALLAX = 4

private fun <T> slideSpec() = tween<T>(TRANSITION_MILLIS, easing = FastOutSlowInEasing)

/** The incoming screen slides in from the right; the outgoing one shifts left and fades a little. */
private fun slideForward(): ContentTransform =
    (slideInHorizontally(slideSpec()) { width -> width })
        .togetherWith(
            slideOutHorizontally(slideSpec()) { width -> -width / PARALLAX } +
                fadeOut(slideSpec(), targetAlpha = 0.6f),
        )

/** Back: the screen underneath slides back into place while the top one slides out to the right. */
private fun slideBack(): ContentTransform =
    (slideInHorizontally(slideSpec()) { width -> -width / PARALLAX } + fadeIn(slideSpec(), initialAlpha = 0.6f))
        .togetherWith(slideOutHorizontally(slideSpec()) { width -> width })
        // Keep the leaving screen on top, so it visibly slides off over the one returning.
        .apply { targetContentZIndex = -1f }
