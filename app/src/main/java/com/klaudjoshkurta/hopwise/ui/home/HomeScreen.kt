package com.klaudjoshkurta.hopwise.ui.home

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberBottomSheetState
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
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.Stop
import com.klaudjoshkurta.hopwise.ui.common.LocationPermissionStatus
import com.klaudjoshkurta.hopwise.ui.common.openAppSettings
import com.klaudjoshkurta.hopwise.ui.common.rememberLocationPermissionState
import com.klaudjoshkurta.hopwise.ui.home.components.HomeAvatarButton
import com.klaudjoshkurta.hopwise.ui.home.components.HomeMap
import com.klaudjoshkurta.hopwise.ui.home.components.HomeMapFocus
import com.klaudjoshkurta.hopwise.ui.home.components.HomeNearbySheet
import com.klaudjoshkurta.hopwise.ui.home.components.HomeSheetHandle
import com.klaudjoshkurta.hopwise.ui.home.components.HomeSheetTab
import com.klaudjoshkurta.hopwise.ui.home.components.HomeStopSheet
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import androidx.core.net.toUri

/** Height of the sheet when collapsed: handle, header and about two stop rows. */
private val SheetPeekHeight = 240.dp

/** A bit taller while a stop's arrivals are shown, so a few of them fit without dragging. */
private val DetailSheetPeekHeight = 340.dp

private val MapButtonSize = 40.dp

/** Gap between the stacked map buttons. */
private val MapButtonSpacing = 12.dp

/** Distance of the map buttons from the screen edge and from the sheet's top. */
private val MapButtonMargin = 16.dp

/**
 * The start screen: the map edge to edge, with a permanent sheet that can be dragged up but not
 * hidden. The sheet lists nearby or favourite stops; tapping a pin or a stop shows that stop's
 * arrivals in its place. Search and "my location" buttons ride just above the sheet, and the
 * avatar in the top corner opens the menu.
 *
 * Location permission is never asked on open: only when the user taps "Use my location" (or the
 * locate button). If it was granted earlier, nearby stops load straight away.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenLine: (lineCode: String) -> Unit,
    onOpenMenu: () -> Unit,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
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

    // Already granted earlier → load nearby stops and centre the map straight away.
    LaunchedEffect(permission.status) {
        if (permission.status == LocationPermissionStatus.Granted && state.nearby is NearbyState.Idle) {
            viewModel.onLoadNearby()
        }
    }

    val useLocation: () -> Unit = {
        val granted = permission.status == LocationPermissionStatus.Granted
        // Approximate-only grants are blurred by kilometres: offer the upgrade to precise once.
        if (granted && (permission.isPrecise || permission.hasRequested)) viewModel.onLoadNearby()
        else permission.request()
    }
    val openAppSettings: () -> Unit = { context.openAppSettings() }

    // Bumped by the locate button so the map re-centres even if the location didn't change.
    var recenterSignal by rememberSaveable { mutableIntStateOf(0) }
    // The stop whose arrivals the sheet shows; null shows the nearby/favourites list.
    var selectedStopCode by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedTab by rememberSaveable { mutableStateOf(HomeSheetTab.Nearby) }
    // Where to fly the camera when a stop is picked from the list.
    var mapFocus by remember { mutableStateOf<HomeMapFocus?>(null) }

    val mapDescription = stringResource(R.string.map_bus_stops)
    val sheetState = rememberStandardBottomSheetState(skipHiddenState = true)
    val scaffoldState = rememberBottomSheetScaffoldState(bottomSheetState = sheetState)
    val scope = rememberCoroutineScope()
    val navBarHeight = with(LocalDensity.current) { WindowInsets.navigationBars.getBottom(this).toDp() }
    val targetPeekHeight = navBarHeight + if (selectedStopCode != null) DetailSheetPeekHeight else SheetPeekHeight
    val peekHeight by animateDpAsState(targetValue = targetPeekHeight, label = "sheetPeekHeight")

    val openStop: (String) -> Unit = { code ->
        selectedStopCode = code
        // Show the details at their peek height, even if the list was dragged all the way up.
        scope.launch { sheetState.partialExpand() }
    }
    val openStopFromList: (Stop) -> Unit = { stop ->
        openStop(stop.code)
        stop.location?.let { mapFocus = HomeMapFocus(it, id = System.nanoTime()) }
    }
    val closeStop = { selectedStopCode = null }
    BackHandler(enabled = selectedStopCode != null, onBack = closeStop)

    val recenter = {
        recenterSignal++
        val denied = state.nearby as? NearbyState.PermissionDenied
        if (denied?.permanently == true) openAppSettings() else useLocation()
    }

    BottomSheetScaffold(
        scaffoldState = scaffoldState,
        modifier = modifier,
        sheetPeekHeight = peekHeight,
        // Stop details stay at their peek height: no swiping them up, by drag or by scrolling.
        sheetSwipeEnabled = selectedStopCode == null,
        sheetDragHandle = if (selectedStopCode == null) {
            { HomeSheetHandle(fullyExpanded = sheetState.targetValue == SheetValue.Expanded) }
        } else {
            null
        },
        // White in the light theme, the regular dark surface in the dark theme.
        sheetContainerColor = MaterialTheme.colorScheme.surface,
        sheetContent = {
            AnimatedContent(
                targetState = selectedStopCode,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "sheetContent",
            ) { stopCode ->
                if (stopCode != null) {
                    HomeStopSheet(stopCode = stopCode, onBack = closeStop, onOpenLine = onOpenLine)
                } else {
                    HomeNearbySheet(
                        state = state,
                        selectedTab = selectedTab,
                        onSelectTab = { selectedTab = it },
                        onOpenStop = openStopFromList,
                        onToggleFavorite = viewModel::onToggleFavorite,
                        onDirections = { context.openWalkingDirections(it) },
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
                stops = state.mapStops,
                userLocation = state.userLocation,
                cameraTarget = state.nearby.cameraTarget(),
                recenterSignal = recenterSignal,
                focus = mapFocus,
                onOpenStop = { code ->
                    viewModel.onMapStopOpened(code)
                    openStop(code)
                },
                onVisibleBounds = viewModel::onVisibleBounds,
                // Centre the camera in the part of the map the collapsed sheet leaves visible.
                viewportInsets = PaddingValues(bottom = targetPeekHeight),
                modifier = Modifier
                    .fillMaxSize()
                    .semantics { contentDescription = mapDescription },
            )
            // Search sits directly above the locate button and rides with it.
            SmallFloatingActionButton(
                onClick = onOpenSearch,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset {
                        val sheetTop = runCatching { sheetState.requireOffset() }.getOrNull()
                            ?: (mapHeightPx - targetPeekHeight.toPx())
                        IntOffset(
                            x = -MapButtonMargin.roundToPx(),
                            y = (sheetTop - MapButtonSize.toPx() * 2 - MapButtonMargin.toPx() - MapButtonSpacing.toPx()).roundToInt(),
                        )
                    },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_search),
                    contentDescription = stringResource(R.string.nav_search),
                )
            }
            // Rides just above the sheet's top edge, following it as the sheet is dragged.
            SmallFloatingActionButton(
                onClick = recenter,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset {
                        val sheetTop = runCatching { sheetState.requireOffset() }.getOrNull()
                            ?: (mapHeightPx - targetPeekHeight.toPx())
                        IntOffset(
                            x = -MapButtonMargin.roundToPx(),
                            y = (sheetTop - MapButtonSize.toPx() - MapButtonMargin.toPx()).roundToInt(),
                        )
                    },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                contentColor = MaterialTheme.colorScheme.primary,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_locate_fixed),
                    contentDescription = stringResource(R.string.nearby_use_location),
                )
            }
            HomeAvatarButton(
                avatarId = state.avatarId,
                onClick = onOpenMenu,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(MapButtonMargin),
            )
        }
    }
}

/** Opens walking directions to [destination] in a maps app. */
private fun Context.openWalkingDirections(destination: GeoPoint) {
    val uri = "https://www.google.com/maps/dir/?api=1&destination=${destination.latitude},${destination.longitude}&travelmode=walking".toUri()
    try {
        startActivity(Intent(Intent.ACTION_VIEW, uri))
    } catch (_: ActivityNotFoundException) {
        // No browser or maps app to handle it; nothing useful to do.
    }
}

/** Where the camera should go once nearby stops are known: the user, else the closest stop. */
private fun NearbyState.cameraTarget(): GeoPoint? =
    (this as? NearbyState.Content)?.let { it.userLocation ?: it.stops.firstNotNullOfOrNull { s -> s.stop.location } }
