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

/** Where the location permission (approximate or precise) stands, as far as the UI needs to know. */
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
    private val onRequest: () -> Unit,
    private val currentStatus: () -> LocationPermissionStatus,
) {
    var status by mutableStateOf(status)
        internal set

    /** Whether precise (fine) location is granted, not just approximate. */
    var isPrecise by mutableStateOf(false)
        internal set

    /** Whether we asked during this screen's lifetime, so an approximate grant isn't re-asked. */
    var hasRequested by mutableStateOf(false)
        internal set

    /** Shows the system dialog. Only ever called from a user action (never on screen open). */
    fun request() = onRequest()

    /** Re-reads the status, e.g. when returning from app settings. */
    fun refresh() {
        status = currentStatus()
        isPrecise = isPreciseNow()
    }

    internal var isPreciseNow: () -> Boolean = { false }
}

/**
 * Compose state for the location permission. We ask for precise location; Android lets the user
 * pick approximate instead, which is still enough to work (but blurred by up to a few kilometres). Android doesn't tell us directly whether a
 * denial is permanent, so we infer it: denied *and* no rationale to show *after* we've asked.
 */
@Composable
fun rememberLocationPermissionState(onResult: (LocationPermissionStatus) -> Unit = {}): LocationPermissionState {
    val context = LocalContext.current
    var hasRequested by rememberSaveable { mutableStateOf(false) }
    lateinit var state: LocationPermissionState
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
        hasRequested = true
        state.hasRequested = true
        state.isPrecise = context.hasPermission(Manifest.permission.ACCESS_FINE_LOCATION)
        val granted = results.values.any { it } || context.hasPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
        val status = when {
            granted -> LocationPermissionStatus.Granted
            context.findActivity()?.let {
                ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.ACCESS_COARSE_LOCATION)
            } == true -> LocationPermissionStatus.Denied
            else -> LocationPermissionStatus.PermanentlyDenied
        }
        state.status = status
        onResult(status)
    }
    state = remember(launcher) {
        LocationPermissionState(
            status = context.currentLocationPermissionStatus(hasRequested),
            onRequest = { launcher.launch(LOCATION_PERMISSIONS) },
            currentStatus = { context.currentLocationPermissionStatus(hasRequested) },
        ).apply {
            isPreciseNow = { context.hasPermission(Manifest.permission.ACCESS_FINE_LOCATION) }
            isPrecise = isPreciseNow()
            this.hasRequested = hasRequested
        }
    }
    return state
}

private val LOCATION_PERMISSIONS = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION,
)

private fun Context.hasPermission(permission: String): Boolean =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

private fun Context.currentLocationPermissionStatus(hasRequested: Boolean): LocationPermissionStatus {
    val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    return when {
        granted -> LocationPermissionStatus.Granted
        !hasRequested -> LocationPermissionStatus.NotRequested
        findActivity()?.let {
            ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.ACCESS_COARSE_LOCATION)
        } == true -> LocationPermissionStatus.Denied
        else -> LocationPermissionStatus.PermanentlyDenied
    }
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
