package com.klaudjoshkurta.hopwise.ui.navigation

import kotlinx.serialization.Serializable

/*
 * Type-safe navigation routes: each destination is a @Serializable type and its arguments are
 * properties, so `navigate(StopDetailRoute("400075"))` is checked by the compiler (no URL strings).
 */

@Serializable data object HomeRoute
@Serializable data object SearchRoute
@Serializable data object LinesRoute
@Serializable data object SettingsRoute
@Serializable data object OnboardingRoute
@Serializable data object MenuRoute
@Serializable data object EditProfileRoute
@Serializable data object AboutRoute
@Serializable data class StopDetailRoute(val stopCode: String)
@Serializable data class LineDetailRoute(val lineCode: String)

const val STOP_DEEP_LINK_BASE = "hopwise://stop"

/** Deep link used by the widget to open a stop. */
fun stopDeepLinkUri(stopCode: String) = "$STOP_DEEP_LINK_BASE/$stopCode"
