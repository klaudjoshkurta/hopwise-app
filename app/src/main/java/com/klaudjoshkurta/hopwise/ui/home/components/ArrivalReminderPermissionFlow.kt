package com.klaudjoshkurta.hopwise.ui.home.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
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
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.common.components.HopwiseDialog
import com.klaudjoshkurta.hopwise.ui.common.openAppSettings

/**
 * Pure check for whether arrival reminders can actively fire given the current runtime permissions.
 */
internal fun hasArrivalReminderPermissions(
    hasPreciseLocation: Boolean,
    hasBackgroundLocation: Boolean,
    hasNotifications: Boolean,
): Boolean = hasPreciseLocation && hasBackgroundLocation && hasNotifications

/**
 * Reusable state holder & dialog host for the arrival-reminder opt-in permission chain:
 * 1. Precise foreground location (`ACCESS_FINE_LOCATION`) — guides the user if only approximate is granted.
 * 2. Notifications (`POST_NOTIFICATIONS` on Android 13+).
 * 3. Prominent in-app disclosure dialog before requesting `ACCESS_BACKGROUND_LOCATION` (Android 10+).
 *
 * Refreshes live permission state on `ON_RESUME` so the toggle reflects revocations or settings grants.
 */
@Stable
class ArrivalReminderPermissionController internal constructor(
    hasAllPermissionsInitial: Boolean,
    private val onToggleInternal: (markerId: String, enabled: Boolean) -> Unit,
    private val refreshInternal: () -> Unit,
) {
    var hasAllPermissions by mutableStateOf(hasAllPermissionsInitial)
        internal set

    fun toggle(markerId: String, enabled: Boolean) = onToggleInternal(markerId, enabled)

    fun refresh() = refreshInternal()
}

@Composable
fun rememberArrivalReminderPermissionController(
    onForegroundGranted: () -> Unit,
    onSetMarkerReminder: (markerId: String, enabled: Boolean) -> Unit,
): ArrivalReminderPermissionController {
    val context = LocalContext.current

    var pendingMarkerId by rememberSaveable { mutableStateOf<String?>(null) }
    var showPreciseGuidance by rememberSaveable { mutableStateOf(false) }
    var showBackgroundDisclosure by rememberSaveable { mutableStateOf(false) }
    var askedPreciseUpgrade by rememberSaveable { mutableStateOf(false) }

    lateinit var controller: ArrivalReminderPermissionController

    val refreshPermissions: () -> Unit = {
        controller.hasAllPermissions = context.hasAllArrivalReminderPermissions()
    }

    val backgroundLocationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        refreshPermissions()
        val markerId = pendingMarkerId
        pendingMarkerId = null
        if (markerId != null && (granted || context.hasBackgroundLocationPermission()) && context.hasPreciseLocationPermission()) {
            onSetMarkerReminder(markerId, true)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        refreshPermissions()
        val markerId = pendingMarkerId ?: return@rememberLauncherForActivityResult
        if (granted || context.hasNotificationPermission()) {
            if (context.hasBackgroundLocationPermission()) {
                pendingMarkerId = null
                onSetMarkerReminder(markerId, true)
            } else {
                showBackgroundDisclosure = true
            }
        } else {
            pendingMarkerId = null
        }
    }

    val foregroundLocationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        refreshPermissions()
        onForegroundGranted()
        val markerId = pendingMarkerId ?: return@rememberLauncherForActivityResult
        when {
            !context.hasPreciseLocationPermission() -> {
                if (context.hasApproximateLocationPermission()) {
                    // User picked approximate only; guide them to enable Precise location.
                    showPreciseGuidance = true
                } else {
                    pendingMarkerId = null
                }
            }
            !context.hasNotificationPermission() -> {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            !context.hasBackgroundLocationPermission() -> {
                showBackgroundDisclosure = true
            }
            else -> {
                pendingMarkerId = null
                onSetMarkerReminder(markerId, true)
            }
        }
    }

    controller = remember(context) {
        ArrivalReminderPermissionController(
            hasAllPermissionsInitial = context.hasAllArrivalReminderPermissions(),
            onToggleInternal = { markerId, enabled ->
                if (!enabled) {
                    pendingMarkerId = null
                    showPreciseGuidance = false
                    showBackgroundDisclosure = false
                    onSetMarkerReminder(markerId, false)
                } else {
                    when {
                        !context.hasApproximateLocationPermission() -> {
                            pendingMarkerId = markerId
                            foregroundLocationLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                ),
                            )
                        }
                        !context.hasPreciseLocationPermission() -> {
                            pendingMarkerId = markerId
                            showPreciseGuidance = true
                        }
                        !context.hasNotificationPermission() -> {
                            pendingMarkerId = markerId
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        !context.hasBackgroundLocationPermission() -> {
                            pendingMarkerId = markerId
                            showBackgroundDisclosure = true
                        }
                        else -> {
                            pendingMarkerId = null
                            onSetMarkerReminder(markerId, true)
                        }
                    }
                }
            },
            refreshInternal = {
                controller.hasAllPermissions = context.hasAllArrivalReminderPermissions()
            },
        )
    }

    LifecycleResumeEffect(controller) {
        controller.refresh()
        val markerId = pendingMarkerId
        if (markerId != null && !showPreciseGuidance && !showBackgroundDisclosure) {
            if (context.hasAllArrivalReminderPermissions()) {
                pendingMarkerId = null
                onSetMarkerReminder(markerId, true)
            }
        }
        onPauseOrDispose { }
    }

    if (showPreciseGuidance) {
        HopwiseDialog(
            title = stringResource(R.string.reminder_precise_title),
            body = stringResource(R.string.reminder_precise_body),
            confirmLabel = stringResource(
                if (askedPreciseUpgrade) R.string.location_open_settings else R.string.onboarding_continue,
            ),
            dismissLabel = stringResource(R.string.onboarding_location_skip),
            onConfirm = {
                showPreciseGuidance = false
                if (!askedPreciseUpgrade) {
                    askedPreciseUpgrade = true
                    foregroundLocationLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                        ),
                    )
                } else {
                    context.openAppSettings()
                }
            },
            onDismiss = {
                showPreciseGuidance = false
                pendingMarkerId = null
            },
        )
    }

    if (showBackgroundDisclosure) {
        HopwiseDialog(
            title = stringResource(R.string.reminder_disclosure_title),
            body = stringResource(R.string.reminder_disclosure_body),
            confirmLabel = stringResource(R.string.onboarding_continue),
            dismissLabel = stringResource(R.string.onboarding_location_skip),
            onConfirm = {
                showBackgroundDisclosure = false
                backgroundLocationLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
            },
            onDismiss = {
                showBackgroundDisclosure = false
                pendingMarkerId = null
            },
        )
    }

    return controller
}

private fun Context.hasPreciseLocationPermission(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED

private fun Context.hasApproximateLocationPermission(): Boolean =
    hasPreciseLocationPermission() ||
        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED

private fun Context.hasNotificationPermission(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED

private fun Context.hasBackgroundLocationPermission(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_BACKGROUND_LOCATION) ==
        PackageManager.PERMISSION_GRANTED

private fun Context.hasAllArrivalReminderPermissions(): Boolean =
    hasArrivalReminderPermissions(
        hasPreciseLocation = hasPreciseLocationPermission(),
        hasBackgroundLocation = hasBackgroundLocationPermission(),
        hasNotifications = hasNotificationPermission(),
    )
