package com.klaudjoshkurta.hopwise.ui.home

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.SavedMarker
import com.klaudjoshkurta.hopwise.ui.common.LocationPermissionStatus
import com.klaudjoshkurta.hopwise.ui.common.openAppSettings
import com.klaudjoshkurta.hopwise.ui.common.rememberLocationPermissionState
import com.klaudjoshkurta.hopwise.ui.home.components.DraggedTodoOverlay
import com.klaudjoshkurta.hopwise.ui.home.components.HomeDragStatusPill
import com.klaudjoshkurta.hopwise.ui.home.components.HomeMap
import com.klaudjoshkurta.hopwise.ui.home.components.HomeMapAttribution
import com.klaudjoshkurta.hopwise.ui.home.components.HomeMapFocus
import com.klaudjoshkurta.hopwise.ui.home.components.HomeMarkerSheet
import com.klaudjoshkurta.hopwise.ui.home.components.HomePlacesSheet
import com.klaudjoshkurta.hopwise.ui.home.components.HomeRecenterButton
import com.klaudjoshkurta.hopwise.ui.home.components.HomeRecenterButtonHeight
import com.klaudjoshkurta.hopwise.ui.home.components.HomeSheetHandle
import com.klaudjoshkurta.hopwise.ui.home.components.rememberArrivalReminderPermissionController
import com.klaudjoshkurta.hopwise.ui.home.components.rememberHomeTodoDragState
import com.klaudjoshkurta.hopwise.ui.theme.HopwiseTheme
import com.klaudjoshkurta.hopwise.utils.openWalkingDirections
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Distance of floating map controls from the sheet's top edge. */
private val MapButtonMargin = 16.dp

/**
 * The start screen: the map edge to edge, with a permanent sheet that can be dragged up but not
 * hidden. The sheet lists all saved places (with `+` and avatar buttons in the sheet header);
 * tapping a marker opens its details, arrival reminder toggle, and todos in place.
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
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val markers = state.markers
    val context = LocalContext.current

    val permission = rememberLocationPermissionState { status ->
        when (status) {
            LocationPermissionStatus.Granted -> viewModel.onLoadLocation()
            LocationPermissionStatus.Denied -> viewModel.onLocationPermissionDenied(permanently = false)
            LocationPermissionStatus.PermanentlyDenied -> viewModel.onLocationPermissionDenied(permanently = true)
            LocationPermissionStatus.NotRequested -> Unit
        }
    }

    LifecycleResumeEffect(permission) {
        permission.refresh()
        onPauseOrDispose { }
    }

    LaunchedEffect(permission.status) {
        if (permission.status == LocationPermissionStatus.Granted && state.locationState is HomeLocationState.Idle) {
            viewModel.onLoadLocation()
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
            else -> viewModel.onLoadLocation()
        }
    }
    val openAppSettings: () -> Unit = { context.openAppSettings() }

    val reminderPermissions = rememberArrivalReminderPermissionController(
        onForegroundGranted = {
            permission.refresh()
            if (permission.status == LocationPermissionStatus.Granted) viewModel.onLoadLocation()
        },
        onSetMarkerReminder = viewModel::onSetMarkerReminder,
    )

    var recenterSignal by rememberSaveable { mutableIntStateOf(0) }
    var selectedMarkerId by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedMarker = selectedMarkerId?.let { id -> markers.firstOrNull { it.id == id } }
    var mapFocus by remember { mutableStateOf<HomeMapFocus?>(null) }
    var mapCenter by remember { mutableStateOf<GeoPoint?>(null) }
    var awayFromUser by remember { mutableStateOf(false) }
    var mapHintDismissed by rememberSaveable { mutableStateOf(false) }

    val mapDescription = stringResource(R.string.map_places)
    val sheetState = rememberStandardBottomSheetState(skipHiddenState = true)
    val scaffoldState = rememberBottomSheetScaffoldState(bottomSheetState = sheetState)
    val scope = rememberCoroutineScope()
    val showingDetails = selectedMarker != null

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

    // Deep-link from an arrival reminder notification: open if present, or clear if deleted.
    LaunchedEffect(pendingMarkerId, state.markers, state.markersLoaded) {
        when (val resolution = resolvePendingMarker(pendingMarkerId, state.markers, state.markersLoaded)) {
            PendingMarkerResolution.Waiting -> Unit
            is PendingMarkerResolution.Open -> {
                openMarkerFromList(resolution.marker)
                onPendingMarkerHandled()
            }
            PendingMarkerResolution.NotFound -> onPendingMarkerHandled()
        }
    }

    val recenter = {
        recenterSignal++
        val denied = state.locationState as? HomeLocationState.PermissionDenied
        if (denied?.permanently == true) openAppSettings() else useLocation()
    }

    val dragState = rememberHomeTodoDragState()
    var rootOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var pinnedBannerMarkerName by remember { mutableStateOf<String?>(null) }
    val haptic = LocalHapticFeedback.current
    val mapDropHitSlopPx = with(LocalDensity.current) { 24.dp.toPx() }

    LaunchedEffect(pinnedBannerMarkerName) {
        if (pinnedBannerMarkerName != null) {
            delay(2200.milliseconds)
            pinnedBannerMarkerName = null
        }
    }

    val hoveredMarkerName = dragState.hoveredMarkerId?.let { id ->
        markers.firstOrNull { it.id == id }?.name
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords -> rootOriginInRoot = coords.positionInRoot() },
    ) {
        val targetPeekHeight = maxHeight / 2
        val peekHeight by animateDpAsState(targetValue = targetPeekHeight, label = "sheetPeekHeight")

        BottomSheetScaffold(
            scaffoldState = scaffoldState,
            modifier = Modifier.fillMaxSize(),
            sheetPeekHeight = peekHeight,
            sheetDragHandle = {
                HomeSheetHandle(
                    fullyExpanded = sheetState.targetValue == SheetValue.Expanded,
                )
            },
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
                            reminderEffectivelyActive = marker.remindOnArrival && reminderPermissions.hasAllPermissions,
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
                            onToggleReminder = { enabled -> reminderPermissions.toggle(marker.id, enabled) },
                        )
                    } else {
                        HomePlacesSheet(
                            markers = markers,
                            userLocation = state.userLocation,
                            hasLocationPermission = permission.status == LocationPermissionStatus.Granted,
                            locationPermanentlyDenied = permission.status == LocationPermissionStatus.PermanentlyDenied,
                            userName = state.userName,
                            avatarId = state.avatarId,
                            activeTodoCount = state.activeTodoCount,
                            unassignedTodos = state.unassignedTodos,
                            draggingTodoId = dragState.draggingTodo?.id,
                            hoveredDropMarkerId = dragState.hoveredMarkerId,
                            onOpenMarker = openMarkerFromList,
                            onAddTodo = { onQuickAddTodo(mapCenter ?: state.userLocation) },
                            onAddPlace = { onAddMarker(null) },
                            onAddStarterPlace = onAddStarterPlace,
                            onUseLocation = useLocation,
                            onOpenAppSettings = openAppSettings,
                            onOpenMenu = onOpenMenu,
                            onToggleUnassignedTodo = viewModel::onToggleGeneralTodo,
                            onStartDragTodo = { todo, startPos ->
                                pinnedBannerMarkerName = null
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                dragState.startDrag(todo, startPos, mapDropHitSlopPx)
                            },
                            onDragTodo = { delta ->
                                val enteredMarkerId = dragState.updateDrag(delta, mapDropHitSlopPx)
                                if (enteredMarkerId != null) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            },
                            onEndDragTodo = {
                                val drop = dragState.finishDrag()
                                if (drop != null) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.onAssignGeneralTodoToMarker(drop.first.id, drop.second)
                                    pinnedBannerMarkerName = markers.firstOrNull { it.id == drop.second }?.name
                                }
                            },
                            onCancelDragTodo = { dragState.cancelDrag() },
                            onPlaceRowBoundsChanged = dragState::registerSheetRowBounds,
                        )
                    }
                }
            },
        ) {
            val spacing = HopwiseTheme.spacing
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val mapHeightPx = constraints.maxHeight
                HomeMap(
                    markers = markers,
                    userLocation = state.userLocation,
                    cameraTarget = state.userLocation ?: state.locationState.cameraTarget(),
                    recenterSignal = recenterSignal,
                    focus = mapFocus,
                    onOpenMarker = openMarker,
                    onAwayFromUserChange = { awayFromUser = it },
                    onLongPress = { point -> onAddMarker(point) },
                    onCameraCenterChange = { mapCenter = it },
                    viewportInsets = PaddingValues(bottom = targetPeekHeight),
                    hoveredDropMarkerId = dragState.hoveredMarkerId,
                    isDraggingTodo = dragState.isDragging,
                    onMarkerBoundsChanged = dragState::registerMapPinBounds,
                    isPointOnMarker = dragState::isPointInsideAnyMapPin,
                    modifier = Modifier
                        .fillMaxSize()
                        .semantics { contentDescription = mapDescription },
                )
                AnimatedVisibility(
                    visible = markers.isEmpty() && !mapHintDismissed && !dragState.isDragging && pinnedBannerMarkerName == null,
                    enter = fadeIn() + scaleIn(initialScale = 0.92f),
                    exit = fadeOut() + scaleOut(targetScale = 0.92f),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 14.dp, start = spacing.xl, end = spacing.xl),
                ) {
                    MapEmptyHintPill(onDismiss = { mapHintDismissed = true })
                }
                val dragStatusText = when {
                    dragState.isDragging && hoveredMarkerName != null ->
                        stringResource(R.string.home_drag_drop_target, hoveredMarkerName)
                    dragState.isDragging ->
                        stringResource(R.string.home_drag_drop_prompt)
                    pinnedBannerMarkerName != null ->
                        stringResource(R.string.home_drag_drop_pinned, pinnedBannerMarkerName!!)
                    else -> ""
                }
                HomeDragStatusPill(
                    visible = dragState.isDragging || pinnedBannerMarkerName != null,
                    text = dragStatusText,
                    highlighted = hoveredMarkerName != null || pinnedBannerMarkerName != null,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 14.dp, start = spacing.xl, end = spacing.xl),
                )
                AnimatedVisibility(
                    visible = awayFromUser && !dragState.isDragging,
                    enter = fadeIn() + scaleIn(initialScale = 0.8f),
                    exit = fadeOut() + scaleOut(targetScale = 0.8f),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset {
                            val sheetTop = runCatching { sheetState.requireOffset() }.getOrNull()
                                ?: (mapHeightPx - targetPeekHeight.toPx())
                            IntOffset(
                                x = 0,
                                y = (sheetTop - HomeRecenterButtonHeight.toPx() - MapButtonMargin.toPx() - spacing.sm.toPx()).roundToInt(),
                            )
                        },
                ) {
                    HomeRecenterButton(onClick = recenter)
                }
                HomeMapAttribution(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset {
                            val sheetTop = runCatching { sheetState.requireOffset() }.getOrNull()
                                ?: (mapHeightPx - targetPeekHeight.toPx())
                            IntOffset(x = spacing.sm.roundToPx(), y = (sheetTop - spacing.xl.toPx()).roundToInt())
                        },
                )
            }
        }

        DraggedTodoOverlay(
            dragState = dragState,
            rootOriginInRoot = rootOriginInRoot,
        )
    }
}

/** Where the camera should go once initial location is known. */
private fun HomeLocationState.cameraTarget(): GeoPoint? =
    (this as? HomeLocationState.Content)?.userLocation

@Composable
private fun MapEmptyHintPill(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = HopwiseTheme.spacing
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
            modifier = Modifier.padding(start = 14.dp, end = spacing.md, top = 9.dp, bottom = 9.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_marker_map_pin),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(spacing.sm))
            Text(
                text = stringResource(R.string.map_empty_long_press_hint),
                style = MaterialTheme.typography.labelLarge,
            )
            Spacer(Modifier.width(spacing.sm))
            Icon(
                painter = painterResource(R.drawable.ic_x),
                contentDescription = stringResource(R.string.cd_close),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}
