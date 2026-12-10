package com.klaudjoshkurta.hopwise.ui.common

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

/**
 * Where the location permission stands, as far as the UI needs to know. Precise or approximate
 * both count as granted: the user chooses which in the system dialog.
 */
enum class LocationPermissionStatus {
    /** Granted: we can ask for a location. */
    Granted,

    /** Not asked yet (or the user dismissed the dialog without deciding). */
    NotRequested,

    /** Denied once; Android will still show the dialog again. */
    Denied,

    /** Denied with "don't ask again": only app settings can change it now. */
    PermanentlyDenied,
}

@Stable
class LocationPermissionState internal constructor(
    status: LocationPermissionStatus,
    isPrecise: Boolean,
    private val onRequest: () -> Unit,
    private val currentStatus: () -> LocationPermissionStatus,
    private val currentPrecise: () -> Boolean,
) {
    var status by mutableStateOf(status)
        internal set

    /**
     * True only if *precise* location is granted. A user who allowed approximate only (or granted
     * it before Hopwise asked for precise) is [LocationPermissionStatus.Granted] but not precise:
     * calling [request] again then shows Android's "change to precise location" dialog.
     */
    var isPrecise by mutableStateOf(isPrecise)
        internal set

    /** Shows the system dialog. Only ever called from a user action (never on screen open). */
    fun request() = onRequest()

    /** Re-reads the status, e.g. when returning from app settings. */
    fun refresh() {
        status = currentStatus()
        isPrecise = currentPrecise()
    }
}

/**
 * Compose state for the location permission. Precise and approximate location are requested
 * together (Android 12+ requires both), so the system dialog lets the user pick either; precise
 * is preferred because approximate can be off by a couple of kilometres. Android doesn't tell us
 * directly whether a denial is permanent, so we infer it: denied *and* no rationale to show
 * *after* we've asked.
 */
@Composable
fun rememberLocationPermissionState(onResult: (LocationPermissionStatus) -> Unit = {}): LocationPermissionState {
    val context = LocalContext.current
    var hasRequested by rememberSaveable { mutableStateOf(false) }
    lateinit var state: LocationPermissionState
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
        hasRequested = true
        val granted = results.values.any { it } || context.hasLocationPermission()
        val status = when {
            granted -> LocationPermissionStatus.Granted
            context.findActivity()?.shouldShowLocationRationale() == true -> LocationPermissionStatus.Denied
            else -> LocationPermissionStatus.PermanentlyDenied
        }
        state.status = status
        state.isPrecise = context.hasPreciseLocationPermission()
        onResult(status)
    }
    state = remember(launcher) {
        LocationPermissionState(
            status = context.currentLocationPermissionStatus(hasRequested),
            isPrecise = context.hasPreciseLocationPermission(),
            onRequest = { launcher.launch(LOCATION_PERMISSIONS) },
            currentStatus = { context.currentLocationPermissionStatus(hasRequested) },
            currentPrecise = { context.hasPreciseLocationPermission() },
        )
    }
    return state
}

private val LOCATION_PERMISSIONS = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION,
)

/** True if either precise or approximate location is granted. */
private fun Context.hasLocationPermission(): Boolean = LOCATION_PERMISSIONS.any {
    ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
}

private fun Context.hasPreciseLocationPermission(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED

private fun Activity.shouldShowLocationRationale(): Boolean = LOCATION_PERMISSIONS.any {
    ActivityCompat.shouldShowRequestPermissionRationale(this, it)
}

private fun Context.currentLocationPermissionStatus(hasRequested: Boolean): LocationPermissionStatus = when {
    hasLocationPermission() -> LocationPermissionStatus.Granted
    !hasRequested -> LocationPermissionStatus.NotRequested
    findActivity()?.shouldShowLocationRationale() == true -> LocationPermissionStatus.Denied
    else -> LocationPermissionStatus.PermanentlyDenied
}

/** Opens this app's page in system settings, where a permanently denied permission can be granted. */
fun Context.openAppSettings() {
    startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
