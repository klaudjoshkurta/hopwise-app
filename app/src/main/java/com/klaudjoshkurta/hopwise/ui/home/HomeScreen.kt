package com.klaudjoshkurta.hopwise.ui.home

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberStandardBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.SavedMarker
import com.klaudjoshkurta.hopwise.ui.common.LocationPermissionStatus
import com.klaudjoshkurta.hopwise.ui.common.openAppSettings
import com.klaudjoshkurta.hopwise.ui.common.rememberLocationPermissionState
import com.klaudjoshkurta.hopwise.ui.home.components.HomeMap
import com.klaudjoshkurta.hopwise.ui.home.components.HomeMapAttribution
import com.klaudjoshkurta.hopwise.ui.home.components.HomeMapFocus
import com.klaudjoshkurta.hopwise.ui.home.components.HomeMarkerSheet
import com.klaudjoshkurta.hopwise.ui.home.components.HomeNearbySheet
import com.klaudjoshkurta.hopwise.ui.home.components.HomeRecenterButton
import com.klaudjoshkurta.hopwise.ui.home.components.HomeRecenterButtonHeight
import com.klaudjoshkurta.hopwise.ui.home.components.HomeSheetHandle
import com.klaudjoshkurta.hopwise.utils.openWalkingDirections
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/** Height of the sheet when collapsed: handle, header and first items. */
private val SheetPeekHeight = 240.dp

/** Slightly taller while empty so the sticker hero, starter chips, and action buttons fit cleanly. */
private val EmptySheetPeekHeight = 310.dp

/** A bit taller while a marker's details and todos are shown. */
private val DetailSheetPeekHeight = 400.dp

/** Distance of floating map controls from the sheet's top edge. */
private val MapButtonMargin = 16.dp

/**
 * The start screen: the map edge to edge, with a permanent sheet that can be dragged up but not
 * hidden. The sheet lists nearby todos (within 500 m) or all saved places; tapping a marker opens
 * its details and todos in place. The `+` button opens task-first Quick Add, long-pressing the map
 * drops a new place pin, and the avatar opens the menu.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onAddMarker: (GeoPoint?) -> Unit,
    onAddStarterPlace: (name: String, icon: String, color: Int) -> Unit,
    onEditMarker: (markerId: String) -> Unit,
    onQuickAddTodo: (searchBias: GeoPoint?) -> Unit,
    onAddTodo: (markerId: String) -> Unit,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier,
    pendingMarkerId: String? = null,
    onPendingMarkerHandled: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val markers by viewModel.markers.collectAsStateWithLifecycle(emptyList())
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Forwards the system permission dialog's result to the ViewModel.
    val permission = rememberLocationPermissionState { status ->
        when (status) {
            LocationPermissionStatus.Granted -> viewModel.onLoadNearby()
            LocationPermissionStatus.Denied -> viewModel.onLocationPermissionDenied(permanently = false)
            LocationPermissionStatus.PermanentlyDenied -> viewModel.onLocationPermissionDenied(permanently = true)
            LocationPermissionStatus.NotRequested -> Unit
        }
    }

    // Permission may change in system settings while we're in the background.
    LifecycleResumeEffect(permission) {
        permission.refresh()
        onPauseOrDispose { }
    }

    // Already granted earlier → start locating and centre the map straight away.
    LaunchedEffect(permission.status) {
        if (permission.status == LocationPermissionStatus.Granted && state.nearby is NearbyState.Idle) {
            viewModel.onLoadNearby()
        }
    }

    var askedForPrecise by rememberSaveable { mutableStateOf(false) }
    val useLocation: () -> Unit = {
        when {
            permission.status != LocationPermissionStatus.Granted -> permission.request()
            !permission.isPrecise && !askedForPrecise -> {
                askedForPrecise = true
                permission.request()
            }
            else -> viewModel.onLoadNearby()
        }
    }
    val openAppSettings: () -> Unit = { context.openAppSettings() }

    // Arrival reminder permission chain: foreground -> POST_NOTIFICATIONS -> prominent disclosure -> background.
    var pendingReminderMarkerId by rememberSaveable { mutableStateOf<String?>(null) }
    var showBackgroundDisclosure by rememberSaveable { mutableStateOf(false) }

    val backgroundLocationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val markerId = pendingReminderMarkerId
        pendingReminderMarkerId = null
        if (markerId != null && (granted || context.hasBackgroundLocationPermission())) {
            viewModel.onSetMarkerReminder(markerId, enabled = true)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val markerId = pendingReminderMarkerId ?: return@rememberLauncherForActivityResult
        if (granted || context.hasNotificationPermission()) {
            if (context.hasBackgroundLocationPermission()) {
                pendingReminderMarkerId = null
                viewModel.onSetMarkerReminder(markerId, enabled = true)
            } else {
                showBackgroundDisclosure = true
            }
        } else {
            pendingReminderMarkerId = null
        }
    }

    val reminderForegroundLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        permission.refresh()
        val markerId = pendingReminderMarkerId ?: return@rememberLauncherForActivityResult
        val granted = results.values.any { it } || context.hasForegroundLocationPermission()
        if (!granted) {
            pendingReminderMarkerId = null
            return@rememberLauncherForActivityResult
        }
        viewModel.onLoadNearby()
        when {
            !context.hasNotificationPermission() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            !context.hasBackgroundLocationPermission() -> {
                showBackgroundDisclosure = true
            }
            else -> {
                pendingReminderMarkerId = null
                viewModel.onSetMarkerReminder(markerId, enabled = true)
            }
        }
    }

    val onToggleReminder: (markerId: String, enabled: Boolean) -> Unit = { markerId, enabled ->
        if (!enabled) {
            pendingReminderMarkerId = null
            showBackgroundDisclosure = false
            viewModel.onSetMarkerReminder(markerId, enabled = false)
        } else {
            when {
                !context.hasForegroundLocationPermission() -> {
                    pendingReminderMarkerId = markerId
                    reminderForegroundLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                        ),
                    )
                }
                !context.hasNotificationPermission() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                    pendingReminderMarkerId = markerId
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                !context.hasBackgroundLocationPermission() -> {
                    pendingReminderMarkerId = markerId
                    showBackgroundDisclosure = true
                }
                else -> {
                    pendingReminderMarkerId = null
                    viewModel.onSetMarkerReminder(markerId, enabled = true)
                }
            }
        }
    }

    // Bumped by the locate button so the map re-centres even if the location didn't change.
    var recenterSignal by rememberSaveable { mutableIntStateOf(0) }
    // The marker whose details the sheet shows; null shows the Places list.
    var selectedMarkerId by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedMarker = selectedMarkerId?.let { id -> markers.firstOrNull { it.id == id } }
    // Where to fly the camera when a place is picked from the list.
    var mapFocus by remember { mutableStateOf<HomeMapFocus?>(null) }
    // Current camera center, used as Photon search bias when adding a todo or place.
    var mapCenter by remember { mutableStateOf<GeoPoint?>(null) }
    // True while the camera has drifted away from the user pin; shows "back to my location".
    var awayFromUser by remember { mutableStateOf(false) }
    var mapHintDismissed by rememberSaveable { mutableStateOf(false) }

    val mapDescription = stringResource(R.string.map_places)
    val sheetState = rememberStandardBottomSheetState(skipHiddenState = true)
    val scaffoldState = rememberBottomSheetScaffoldState(bottomSheetState = sheetState)
    val scope = rememberCoroutineScope()
    val navBarHeight = with(LocalDensity.current) { WindowInsets.navigationBars.getBottom(this).toDp() }
    val showingDetails = selectedMarker != null
    val targetPeekHeight = navBarHeight + when {
        showingDetails -> DetailSheetPeekHeight
        markers.isEmpty() -> EmptySheetPeekHeight
        else -> SheetPeekHeight
    }
    val peekHeight by animateDpAsState(targetValue = targetPeekHeight, label = "sheetPeekHeight")

    val openMarker: (String) -> Unit = { markerId ->
        selectedMarkerId = markerId
        scope.launch { sheetState.partialExpand() }
    }
    val openMarkerFromList: (SavedMarker) -> Unit = { marker ->
        openMarker(marker.id)
        mapFocus = HomeMapFocus(GeoPoint(marker.latitude, marker.longitude), id = System.nanoTime())
    }
    val closeDetails = { selectedMarkerId = null }
    BackHandler(enabled = showingDetails, onBack = closeDetails)

    // Deep-link from an arrival reminder notification: fly to and open that place's checklist.
    LaunchedEffect(pendingMarkerId, markers) {
        val targetId = pendingMarkerId ?: return@LaunchedEffect
        val target = markers.firstOrNull { it.id == targetId } ?: return@LaunchedEffect
        openMarkerFromList(target)
        onPendingMarkerHandled()
    }

    val recenter = {
        recenterSignal++
        val denied = state.nearby as? NearbyState.PermissionDenied
        if (denied?.permanently == true) openAppSettings() else useLocation()
    }

    BottomSheetScaffold(
        scaffoldState = scaffoldState,
        modifier = modifier,
        sheetPeekHeight = peekHeight,
        sheetDragHandle = { HomeSheetHandle(fullyExpanded = sheetState.targetValue == SheetValue.Expanded) },
        // White in the light theme, the regular dark surface in the dark theme.
        sheetContainerColor = MaterialTheme.colorScheme.surface,
        sheetContent = {
            AnimatedContent(
                targetState = selectedMarker?.id,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "sheetContent",
            ) { markerId ->
                val marker = markerId?.let { id -> markers.firstOrNull { it.id == id } }
                if (marker != null) {
                    HomeMarkerSheet(
                        marker = marker,
                        userLocation = state.userLocation,
                        onClose = closeDetails,
                        onDirections = { context.openWalkingDirections(it) },
                        onEdit = { onEditMarker(marker.id) },
                        onDelete = {
                            viewModel.onDeleteMarker(marker.id)
                            closeDetails()
                        },
                        onAddTodo = { onAddTodo(marker.id) },
                        onToggleTodo = { todoId -> viewModel.onToggleMarkerTodo(marker.id, todoId) },
                        onDeleteTodo = { todoId -> viewModel.onDeleteMarkerTodo(marker.id, todoId) },
                        onToggleReminder = { enabled -> onToggleReminder(marker.id, enabled) },
                    )
                } else {
                    HomeNearbySheet(
                        markers = markers,
                        userLocation = state.userLocation,
                        hasLocationPermission = permission.status == LocationPermissionStatus.Granted,
                        locationPermanentlyDenied = permission.status == LocationPermissionStatus.PermanentlyDenied,
                        avatarId = state.avatarId,
                        onOpenMarker = openMarkerFromList,
                        onAddTodo = { onQuickAddTodo(mapCenter ?: state.userLocation) },
                        onAddPlace = { onAddMarker(null) },
                        onAddStarterPlace = onAddStarterPlace,
                        onUseLocation = useLocation,
                        onOpenAppSettings = openAppSettings,
                        onOpenMenu = onOpenMenu,
                    )
                }
            }
        },
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize()
        ) {
            val mapHeightPx = constraints.maxHeight
            HomeMap(
                markers = markers,
                userLocation = state.userLocation,
                cameraTarget = state.userLocation ?: state.nearby.cameraTarget(),
                recenterSignal = recenterSignal,
                focus = mapFocus,
                onOpenMarker = openMarker,
                onAwayFromUserChange = { awayFromUser = it },
                onLongPress = { point -> onAddMarker(point) },
                onCameraCenterChange = { mapCenter = it },
                // Centre the camera in the part of the map the collapsed sheet leaves visible.
                viewportInsets = PaddingValues(bottom = targetPeekHeight),
                modifier = Modifier
                    .fillMaxSize()
                    .semantics { contentDescription = mapDescription },
            )
            // Subtle first-run hint pill surfacing the map long-press gesture while no places exist.
            AnimatedVisibility(
                visible = markers.isEmpty() && !mapHintDismissed,
                enter = fadeIn() + scaleIn(initialScale = 0.92f),
                exit = fadeOut() + scaleOut(targetScale = 0.92f),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 14.dp, start = 20.dp, end = 20.dp),
            ) {
                MapEmptyHintPill(onDismiss = { mapHintDismissed = true })
            }
            // Centred just above the sheet's top edge, following it as the sheet is dragged. Only
            // there once the user has panned away from their own pin.
            AnimatedVisibility(
                visible = awayFromUser,
                enter = fadeIn() + scaleIn(initialScale = 0.8f),
                exit = fadeOut() + scaleOut(targetScale = 0.8f),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset {
                        val sheetTop = runCatching { sheetState.requireOffset() }.getOrNull()
                            ?: (mapHeightPx - targetPeekHeight.toPx())
                        IntOffset(
                            x = 0,
                            // Leaves room for the map attribution between the button and the sheet.
                            y = (sheetTop - HomeRecenterButtonHeight.toPx() - MapButtonMargin.toPx() - 8.dp.toPx()).roundToInt(),
                        )
                    },
            ) {
                HomeRecenterButton(onClick = recenter)
            }
            // The tiles' licences ask for this on screen: bottom-left of the visible map, just above the sheet.
            HomeMapAttribution(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset {
                        val sheetTop = runCatching { sheetState.requireOffset() }.getOrNull()
                            ?: (mapHeightPx - targetPeekHeight.toPx())
                        IntOffset(x = 8.dp.roundToPx(), y = (sheetTop - 20.dp.toPx()).roundToInt())
                    },
            )
        }
    }

    if (showBackgroundDisclosure) {
        AlertDialog(
            onDismissRequest = {
                showBackgroundDisclosure = false
                pendingReminderMarkerId = null
            },
            title = { Text(stringResource(R.string.reminder_disclosure_title)) },
            text = { Text(stringResource(R.string.reminder_disclosure_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        showBackgroundDisclosure = false
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            backgroundLocationLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                        } else {
                            val markerId = pendingReminderMarkerId
                            pendingReminderMarkerId = null
                            if (markerId != null) {
                                viewModel.onSetMarkerReminder(markerId, enabled = true)
                            }
                        }
                    },
                ) {
                    Text(stringResource(R.string.onboarding_continue))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showBackgroundDisclosure = false
                        pendingReminderMarkerId = null
                    },
                ) {
                    Text(stringResource(R.string.onboarding_location_skip))
                }
            },
        )
    }
}

/** Where the camera should go once nearby location is known. */
private fun NearbyState.cameraTarget(): GeoPoint? =
    (this as? NearbyState.Content)?.userLocation

@Composable
private fun MapEmptyHintPill(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onDismiss,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 14.dp, end = 12.dp, top = 9.dp, bottom = 9.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_marker_map_pin),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.map_empty_long_press_hint),
                style = MaterialTheme.typography.labelLarge,
            )
            Spacer(Modifier.width(8.dp))
            Icon(
                painter = painterResource(R.drawable.ic_x),
                contentDescription = stringResource(R.string.cd_close),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

private fun Context.hasForegroundLocationPermission(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED

private fun Context.hasNotificationPermission(): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED

private fun Context.hasBackgroundLocationPermission(): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_BACKGROUND_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
