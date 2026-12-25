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
import com.klaudjoshkurta.hopwise.ui.menu.MenuScreen
import com.klaudjoshkurta.hopwise.ui.onboarding.OnboardingScreen
import com.klaudjoshkurta.hopwise.ui.profile.ProfileScreen
import com.klaudjoshkurta.hopwise.ui.settings.SettingsScreen
import com.klaudjoshkurta.hopwise.ui.tips.TipsTricksScreen
import com.klaudjoshkurta.hopwise.ui.todo.AddTodoScreen
import com.klaudjoshkurta.hopwise.ui.todo.AssignTodoLocationScreen
import com.klaudjoshkurta.hopwise.ui.todo.GeneralTodosScreen

/**
 * The navigation graph, on Navigation 3: [backStack] is a plain list of [NavKey]s that we own,
 * and [NavDisplay] shows its last entry. Navigating forward adds a key, going back removes one
 * (system back and predictive back are handled by [NavDisplay]).
 *
 * Each entry gets its own saveable state and its own ViewModelStore, so `hiltViewModel()` inside a
 * screen is scoped to that screen and cleared when the screen leaves the back stack.
 */
@Composable
fun HopwiseNavigation(
    backStack: NavBackStack<NavKey>,
    modifier: Modifier = Modifier,
    pendingMarkerId: String? = null,
    onPendingMarkerHandled: () -> Unit = {},
) {
    val navigate: (NavKey) -> Unit = { backStack.add(it) }
    val goBack: () -> Unit = { backStack.removeLastOrNull() }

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
                    onAddMarker = { point ->
                        navigate(AddMarkerRoute(latitude = point?.latitude, longitude = point?.longitude))
                    },
                    onAddStarterPlace = { name, icon, color ->
                        navigate(
                            AddMarkerRoute(
                                initialName = name,
                                initialIcon = icon,
                                initialColor = color,
                            ),
                        )
                    },
                    onEditMarker = { markerId -> navigate(AddMarkerRoute(editMarkerId = markerId)) },
                    onQuickAddTodo = { bias ->
                        navigate(
                            AddTodoRoute(
                                biasLatitude = bias?.latitude,
                                biasLongitude = bias?.longitude,
                            ),
                        )
                    },
                    onAddTodo = { markerId -> navigate(AddTodoRoute(markerId = markerId)) },
                    onOpenMenu = { navigate(MenuRoute) },
                    pendingMarkerId = pendingMarkerId,
                    onPendingMarkerHandled = onPendingMarkerHandled,
                )
            }
            entry<OnboardingRoute> { route ->
                OnboardingScreen(
                    includeConsent = route.includeConsent,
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
                AddMarkerScreen(
                    onBack = goBack,
                    onSaved = {
                        goBack()
                        if (
                            (route.initialTodoTitle != null && backStack.lastOrNull() is AddTodoRoute) ||
                            (route.moveGeneralTodoId != null && backStack.lastOrNull() is AssignTodoLocationRoute)
                        ) {
                            goBack()
                        }
                    },
                    initialPoint = initialPoint,
                    editMarkerId = route.editMarkerId,
                    initialName = route.initialName,
                    initialIcon = route.initialIcon,
                    initialColor = route.initialColor,
                    initialTodoTitle = route.initialTodoTitle,
                    initialTodoNotes = route.initialTodoNotes,
                    moveGeneralTodoId = route.moveGeneralTodoId,
                )
            }
            entry<AddTodoRoute> { route ->
                val searchBias = if (route.biasLatitude != null && route.biasLongitude != null) {
                    GeoPoint(route.biasLatitude, route.biasLongitude)
                } else {
                    null
                }
                AddTodoScreen(
                    markerId = route.markerId,
                    searchBias = searchBias,
                    onBack = goBack,
                    onConfirmNewPlace = { todoTitle, todoNotes, point, suggestedName ->
                        navigate(
                            AddMarkerRoute(
                                latitude = point?.latitude,
                                longitude = point?.longitude,
                                initialName = suggestedName,
                                initialTodoTitle = todoTitle,
                                initialTodoNotes = todoNotes,
                            ),
                        )
                    },
                )
            }
            entry<GeneralTodosRoute> {
                GeneralTodosScreen(
                    onBack = goBack,
                    onAddTodo = { navigate(AddTodoRoute()) },
                    onAssignLocation = { todoId -> navigate(AssignTodoLocationRoute(todoId)) },
                )
            }
            entry<AssignTodoLocationRoute> { route ->
                AssignTodoLocationScreen(
                    todoId = route.todoId,
                    onBack = goBack,
                    onCreatePlaceForTodo = { todoId, todoTitle, point, suggestedName ->
                        navigate(
                            AddMarkerRoute(
                                latitude = point?.latitude,
                                longitude = point?.longitude,
                                initialName = suggestedName,
                                initialTodoTitle = todoTitle,
                                moveGeneralTodoId = todoId,
                            ),
                        )
                    },
                )
            }
            entry<MenuRoute> {
                MenuScreen(
                    onBack = goBack,
                    onEditProfile = { navigate(ProfileRoute) },
                    onOpenTodos = { navigate(GeneralTodosRoute) },
                    onOpenTips = { navigate(TipsTricksRoute) },
                    onOpenSettings = { navigate(SettingsRoute) },
                    onOpenAbout = { navigate(AboutRoute) },
                )
            }
            entry<ProfileRoute> { ProfileScreen(onBack = goBack) }
            entry<TipsTricksRoute> { TipsTricksScreen(onBack = goBack) }
            entry<SettingsRoute> { SettingsScreen(onBack = goBack) }
            entry<AboutRoute> { AboutScreen(onBack = goBack) }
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
