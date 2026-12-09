package com.klaudjoshkurta.hopwise.ui.navigation

import android.net.Uri
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/*
 * Navigation 3 keys: each destination is a @Serializable [NavKey] and its arguments are
 * properties, so `backStack.add(StopRoute("400075"))` is checked by the compiler (no URL strings).
 * Being serializable lets the back stack survive configuration changes and process death.
 */

@Serializable data object HomeRoute : NavKey
@Serializable data object SearchRoute : NavKey
@Serializable data object LinesRoute : NavKey
@Serializable data object SettingsRoute : NavKey
@Serializable data object OnboardingRoute : NavKey
@Serializable data object MenuRoute : NavKey
@Serializable data object ProfileRoute : NavKey
@Serializable data object AboutRoute : NavKey
@Serializable data class StopRoute(val stopCode: String) : NavKey
@Serializable data class LineRoute(val lineCode: String) : NavKey

const val STOP_DEEP_LINK_BASE = "hopwise://stop"

/** Deep link used by the widget to open a stop. */
fun stopDeepLinkUri(stopCode: String) = "$STOP_DEEP_LINK_BASE/$stopCode"

/**
 * The stop code in a `hopwise://stop/{stopCode}` link, or null for any other URI. Navigation 3
 * has no deep-link matching of its own, so MainActivity reads incoming intents with this.
 */
fun stopCodeFromDeepLink(uri: Uri?): String? {
    if (uri == null || uri.scheme != "hopwise" || uri.host != "stop") return null
    return uri.lastPathSegment?.takeIf { it.isNotBlank() }
}
