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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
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
import com.klaudjoshkurta.hopwise.ui.home.components.HomeAddButton
import com.klaudjoshkurta.hopwise.ui.home.components.HomeAvatarButton
import com.klaudjoshkurta.hopwise.ui.home.components.HomeMap
import com.klaudjoshkurta.hopwise.ui.home.components.HomeMapAttribution
import com.klaudjoshkurta.hopwise.ui.home.components.HomeMapFocus
import com.klaudjoshkurta.hopwise.ui.home.components.HomeMarkerSheet
import com.klaudjoshkurta.hopwise.ui.home.components.HomeNearbySheet
import com.klaudjoshkurta.hopwise.ui.home.components.HomeRecenterButton
import com.klaudjoshkurta.hopwise.ui.home.components.HomeRecenterButtonHeight
import com.klaudjoshkurta.hopwise.ui.home.components.HomeSheetHandle
import com.klaudjoshkurta.hopwise.ui.home.components.HomeSheetTab
import com.klaudjoshkurta.hopwise.utils.openWalkingDirections
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/** Height of the sheet when collapsed: handle, header and first items. */
private val SheetPeekHeight = 240.dp

/** A bit taller while a marker's details and todos are shown. */
private val DetailSheetPeekHeight = 400.dp

/** Gap between the add and avatar buttons. */
private val MapButtonSpacing = 12.dp

/** Distance of the map buttons from the screen edges and from the sheet's top. */
private val MapButtonMargin = 16.dp

/**
 * The start screen: the map edge to edge, with a permanent sheet that can be dragged up but not
 * hidden. The sheet lists nearby todos (within 500 m) or all saved places; tapping a marker opens
 * its details and todos in place. The add button and the avatar (which opens the menu) sit in the
 * top corner, and a "back to my location" pill rides just above the sheet once the user pans away
 * from their pin.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onAddMarker: (GeoPoint?) -> Unit,
    onEditMarker: (markerId: String) -> Unit,
    onAddTodo: (markerId: String) -> Unit,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier,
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

    // Bumped by the locate button so the map re-centres even if the location didn't change.
    var recenterSignal by rememberSaveable { mutableIntStateOf(0) }
    // The marker whose details the sheet shows; null shows the Nearby / Places list.
    var selectedMarkerId by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedMarker = selectedMarkerId?.let { id -> markers.firstOrNull { it.id == id } }
    var selectedTab by rememberSaveable { mutableStateOf(HomeSheetTab.Nearby) }
    // Where to fly the camera when a place is picked from the list.
    var mapFocus by remember { mutableStateOf<HomeMapFocus?>(null) }
    // True while the camera has drifted away from the user pin; shows "back to my location".
    var awayFromUser by remember { mutableStateOf(false) }

    val mapDescription = stringResource(R.string.map_places)
    val sheetState = rememberStandardBottomSheetState(skipHiddenState = true)
    val scaffoldState = rememberBottomSheetScaffoldState(bottomSheetState = sheetState)
    val scope = rememberCoroutineScope()
    val navBarHeight = with(LocalDensity.current) { WindowInsets.navigationBars.getBottom(this).toDp() }
    val showingDetails = selectedMarker != null
    val targetPeekHeight = navBarHeight + if (showingDetails) DetailSheetPeekHeight else SheetPeekHeight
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
                    )
                } else {
                    HomeNearbySheet(
                        state = state,
                        markers = markers,
                        selectedTab = selectedTab,
                        onSelectTab = { selectedTab = it },
                        onOpenMarker = openMarkerFromList,
                        onToggleTodo = viewModel::onToggleMarkerTodo,
                        onDeleteTodo = viewModel::onDeleteMarkerTodo,
                        onAddPlace = { onAddMarker(null) },
                        onUseLocation = useLocation,
                        onOpenAppSettings = openAppSettings,
                    )
                }
            }
        },
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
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
                // Centre the camera in the part of the map the collapsed sheet leaves visible.
                viewportInsets = PaddingValues(bottom = targetPeekHeight),
                modifier = Modifier
                    .fillMaxSize()
                    .semantics { contentDescription = mapDescription },
            )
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
            // Add, then the avatar, in the top corner.
            Row(
                horizontalArrangement = Arrangement.spacedBy(MapButtonSpacing),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(MapButtonMargin),
            ) {
                HomeAddButton(onClick = { onAddMarker(null) })
                HomeAvatarButton(avatarId = state.avatarId, onClick = onOpenMenu)
            }
        }
    }
}

/** Where the camera should go once nearby location is known. */
private fun NearbyState.cameraTarget(): GeoPoint? =
    (this as? NearbyState.Content)?.userLocation
