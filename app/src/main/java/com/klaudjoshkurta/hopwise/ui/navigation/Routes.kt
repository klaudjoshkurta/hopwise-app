package com.klaudjoshkurta.hopwise.ui.navigation

import androidx.navigation3.runtime.NavKey
import com.klaudjoshkurta.hopwise.domain.model.TelemetryScreen
import kotlinx.serialization.Serializable

/*
 * Navigation 3 keys: each destination is a @Serializable [NavKey] and its arguments are
 * properties, checked by the compiler (no URL strings). Being serializable lets the back stack
 * survive configuration changes and process death.
 */

@Serializable data class AddMarkerRoute(
    val latitude: Double? = null,
    val longitude: Double? = null,
    val editMarkerId: String? = null,
    val initialName: String? = null,
    val initialIcon: String? = null,
    val initialColor: Int? = null,
    val initialTodoTitle: String? = null,
    val initialTodoNotes: String = "",
    val moveGeneralTodoId: String? = null,
) : NavKey
@Serializable data class AddTodoRoute(
    val markerId: String? = null,
    val biasLatitude: Double? = null,
    val biasLongitude: Double? = null,
) : NavKey
@Serializable data class AssignTodoLocationRoute(val todoId: String) : NavKey
@Serializable data object GeneralTodosRoute : NavKey
@Serializable data object HomeRoute : NavKey
@Serializable data object SettingsRoute : NavKey
@Serializable data class OnboardingRoute(val includeConsent: Boolean = true) : NavKey
@Serializable data object MenuRoute : NavKey
@Serializable data object ProfileRoute : NavKey
@Serializable data object TipsTricksRoute : NavKey
@Serializable data object AboutRoute : NavKey

/** The generic name a destination is reported under. */
fun NavKey.telemetryScreen(): TelemetryScreen? = when (this) {
    HomeRoute -> TelemetryScreen.Home
    SettingsRoute -> TelemetryScreen.Settings
    is OnboardingRoute -> TelemetryScreen.Onboarding
    MenuRoute -> TelemetryScreen.Menu
    ProfileRoute -> TelemetryScreen.Profile
    TipsTricksRoute -> TelemetryScreen.TipsTricks
    AboutRoute -> TelemetryScreen.About
    else -> null
}
