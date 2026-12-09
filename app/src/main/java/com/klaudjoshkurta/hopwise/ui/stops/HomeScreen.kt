package com.klaudjoshkurta.hopwise.ui.stops

import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.material3.SheetValue
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.animation.SizeTransform
import com.klaudjoshkurta.hopwise.ui.profile.AvatarImage
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.designsystem.component.AppButton
import com.klaudjoshkurta.hopwise.designsystem.component.AppOutlinedButton
import com.klaudjoshkurta.hopwise.designsystem.component.EmptyState
import com.klaudjoshkurta.hopwise.designsystem.component.ErrorState
import com.klaudjoshkurta.hopwise.designsystem.component.OfflineBanner
import com.klaudjoshkurta.hopwise.designsystem.component.SkeletonList
import com.klaudjoshkurta.hopwise.designsystem.icon.HopwiseIcons
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.MapBounds
import com.klaudjoshkurta.hopwise.domain.model.Stop
import com.klaudjoshkurta.hopwise.location.LocationPermissionStatus
import com.klaudjoshkurta.hopwise.location.openAppSettings
import com.klaudjoshkurta.hopwise.location.rememberLocationPermissionState
import com.klaudjoshkurta.hopwise.ui.common.distanceText
import com.klaudjoshkurta.hopwise.ui.common.errorMessage
import com.klaudjoshkurta.hopwise.ui.common.preferGreekNames
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Height of the sheet when collapsed: handle, header and about two stop rows. */
private val SheetPeekHeight = 240.dp

/** A bit taller while a stop's arrivals are shown, so a few of them fit without dragging. */
private val DetailSheetPeekHeight = 340.dp

private val LocateButtonSize = 40.dp
/** Gap between the stacked map buttons. */
private val MapButtonSpacing = 12.dp
private val LocateButtonMargin = 16.dp
private val AvatarButtonSize = 44.dp

@Composable
fun HomeScreen(
    onOpenLine: (lineCode: String) -> Unit,
    onOpenMenu: () -> Unit,
    onOpenSearch: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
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

    // Already granted earlier → center the map straight away (we never ask on screen open).
    LaunchedEffect(permission.status) {
        if (permission.status == LocationPermissionStatus.Granted && state.nearby is NearbyState.Idle) {
            viewModel.onLoadNearby()
        }
    }

    HomeContent(
        state = state,
        onOpenLine = onOpenLine,
        onOpenMenu = onOpenMenu,
        onOpenSearch = onOpenSearch,
        onVisibleBounds = viewModel::onVisibleBounds,
        onToggleFavorite = viewModel::onToggleFavorite,
        onMapStopOpened = viewModel::onMapStopOpened,
        onUseLocation = {
            val granted = permission.status == LocationPermissionStatus.Granted
            // Approximate-only grants are blurred by kilometres: offer the upgrade to precise once.
            if (granted && (permission.isPrecise || permission.hasRequested)) viewModel.onLoadNearby()
            else permission.request()
        },
        onOpenAppSettings = { context.openAppSettings() },
    )
}

/**
 * The map edge to edge, with a permanent sheet that can be dragged up but not hidden. The sheet
 * lists nearby stops; tapping a pin or a stop shows that stop's arrivals in its place.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeContent(
    state: HomeUiState,
    onOpenLine: (String) -> Unit,
    onOpenMenu: () -> Unit,
    onOpenSearch: () -> Unit,
    onVisibleBounds: (MapBounds) -> Unit,
    onToggleFavorite: (stopCode: String) -> Unit,
    onMapStopOpened: (stopCode: String) -> Unit,
    onUseLocation: () -> Unit,
    onOpenAppSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var recenterSignal by rememberSaveable { mutableIntStateOf(0) }
    var selectedStopCode by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedTab by rememberSaveable { mutableStateOf(SheetTab.Nearby) }
    val mapDescription = stringResource(R.string.map_bus_stops)
    val sheetState = rememberStandardBottomSheetState(skipHiddenState = true)
    val scaffoldState = rememberBottomSheetScaffoldState(bottomSheetState = sheetState)
    val scope = rememberCoroutineScope()
    val navBarHeight = with(LocalDensity.current) { WindowInsets.navigationBars.getBottom(this).toDp() }
    var mapFocus by remember { mutableStateOf<MapFocus?>(null) }
    val targetPeekHeight = navBarHeight + if (selectedStopCode != null) DetailSheetPeekHeight else SheetPeekHeight
    val peekHeight by animateDpAsState(
        targetValue = targetPeekHeight,
        label = "sheetPeekHeight",
    )

    val openStop: (String) -> Unit = { code ->
        selectedStopCode = code
        // Show the details at their peek height, even if the list was dragged all the way up.
        scope.launch { sheetState.partialExpand() }
    }
    val openStopFromList: (Stop) -> Unit = { stop ->
        openStop(stop.code)
        stop.location?.let { mapFocus = MapFocus(it, id = System.nanoTime()) }
    }
    val context = LocalContext.current
    val openDirections: (GeoPoint) -> Unit = { context.openWalkingDirections(it) }
    val closeStop = { selectedStopCode = null }
    BackHandler(enabled = selectedStopCode != null, onBack = closeStop)

    val recenter = {
        recenterSignal++
        val denied = state.nearby as? NearbyState.PermissionDenied
        if (denied?.permanently == true) onOpenAppSettings() else onUseLocation()
    }

    BottomSheetScaffold(
        scaffoldState = scaffoldState,
        modifier = modifier,
        sheetPeekHeight = peekHeight,
        // Stop details stay at their peek height: no swiping them up, by drag or by scrolling.
        sheetSwipeEnabled = selectedStopCode == null,
        sheetDragHandle = { SheetHandle(fullyExpanded = sheetState.targetValue == SheetValue.Expanded) },
        // White in the light theme, the regular dark surface in the dark theme.
        sheetContainerColor = MaterialTheme.colorScheme.surface,
        sheetContent = {
            AnimatedContent(
                targetState = selectedStopCode,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "sheetContent",
            ) { stopCode ->
                if (stopCode != null) {
                    StopDetailSheet(stopCode = stopCode, onBack = closeStop, onOpenLine = onOpenLine)
                } else {
                    NearbySheet(
                        state = state,
                        selectedTab = selectedTab,
                        onSelectTab = { selectedTab = it },
                        onOpenStop = openStopFromList,
                        onToggleFavorite = onToggleFavorite,
                        onDirections = openDirections,
                        onUseLocation = onUseLocation,
                        onOpenAppSettings = onOpenAppSettings,
                    )
                }
            }
        },
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val mapHeightPx = constraints.maxHeight
            StopsMap(
                stops = state.mapStops,
                userLocation = state.userLocation,
                cameraTarget = state.nearby.cameraTarget(),
                recenterSignal = recenterSignal,
                focus = mapFocus,
                onOpenStop = { code ->
                    onMapStopOpened(code)
                    openStop(code)
                },
                onVisibleBounds = onVisibleBounds,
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
                            x = -LocateButtonMargin.roundToPx(),
                            y = (sheetTop - LocateButtonSize.toPx() * 2 - LocateButtonMargin.toPx() - MapButtonSpacing.toPx()).roundToInt(),
                        )
                    },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ) {
                Icon(
                    painter = painterResource(HopwiseIcons.Search),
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
                            x = -LocateButtonMargin.roundToPx(),
                            y = (sheetTop - LocateButtonSize.toPx() - LocateButtonMargin.toPx()).roundToInt(),
                        )
                    },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                contentColor = MaterialTheme.colorScheme.primary,
            ) {
                Icon(
                    painter = painterResource(HopwiseIcons.LocateFixed),
                    contentDescription = stringResource(R.string.nearby_use_location),
                )
            }
            AvatarMenuButton(
                avatarId = state.avatarId,
                onClick = onOpenMenu,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(LocateButtonMargin),
            )
        }
    }
}

/**
 * The drag handle, hidden once the sheet is (or is settling) fully open. In its place sits a
 * status-bar-tall gap, so the list never slides under the clock and icons.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SheetHandle(fullyExpanded: Boolean) {
    AnimatedContent(
        targetState = fullyExpanded,
        transitionSpec = { fadeIn() togetherWith fadeOut() using SizeTransform(clip = false) },
        label = "sheetHandle",
    ) { expanded ->
        if (expanded) {
            Spacer(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars))
        } else {
            BottomSheetDefaults.DragHandle()
        }
    }
}

/** The user's avatar in a white ring with a soft shadow; opens the menu (profile, lines, settings). */
@Composable
private fun AvatarMenuButton(avatarId: String?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.cd_menu)
    AvatarImage(
        avatarId = avatarId,
        size = AvatarButtonSize,
        modifier = modifier
            .shadow(4.dp, CircleShape)
            .background(Color.White, CircleShape)
            .padding(2.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick, role = Role.Button)
            .semantics { contentDescription = description },
    )
}

@Composable
private fun NearbySheet(
    state: HomeUiState,
    selectedTab: SheetTab,
    onSelectTab: (SheetTab) -> Unit,
    onOpenStop: (Stop) -> Unit,
    onToggleFavorite: (stopCode: String) -> Unit,
    onDirections: (GeoPoint) -> Unit,
    onUseLocation: () -> Unit,
    onOpenAppSettings: () -> Unit,
) {
    LazyColumn(Modifier.fillMaxWidth().fillMaxHeight()) {
        item {
            SheetTabs(
                selected = selectedTab,
                onSelect = onSelectTab,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
            )
        }
        when (selectedTab) {
            SheetTab.Nearby -> nearbySection(state, onOpenStop, onToggleFavorite, onDirections, onUseLocation, onOpenAppSettings)
            SheetTab.Favorites -> favoritesSection(state, onOpenStop, onToggleFavorite, onDirections)
        }
        item { Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars)) }
    }
}

private fun LazyListScope.favoritesSection(
    uiState: HomeUiState,
    onOpenStop: (Stop) -> Unit,
    onToggleFavorite: (stopCode: String) -> Unit,
    onDirections: (GeoPoint) -> Unit,
) {
    when (val state = uiState.favorites) {
        FavoritesState.Loading -> item { SkeletonList(stringResource(R.string.loading), rows = 3) }
        FavoritesState.Empty -> item {
            EmptyState(
                title = stringResource(R.string.home_favorites_empty_title),
                message = stringResource(R.string.home_favorites_empty_body),
                icon = HopwiseIcons.HeartOutline,
            )
        }
        is FavoritesState.Content -> {
            if (uiState.isOffline) item { OfflineBanner(stringResource(R.string.offline_no_data)) }
            itemsIndexed(state.favorites, key = { _, it -> "favorite-${it.stop.code}" }) { index, favorite ->
                val stop = favorite.stop
                if (index > 0) DashedDivider()
                val meters = uiState.userLocation?.let { from -> stop.location?.let { from.distanceTo(it).roundToInt() } }
                NearbyStopRow(
                    name = stop.localizedName(preferGreekNames()),
                    distance = meters?.let { distanceText(it) },
                    arrivals = favorite.nextArrivals.takeIf { favorite.lastUpdatedMillis != null },
                    isFavorite = true,
                    onClick = { onOpenStop(stop) },
                    onToggleFavorite = { onToggleFavorite(stop.code) },
                    onDirections = stop.location?.let { location -> { onDirections(location) } },
                )
            }
        }
    }
}

private fun LazyListScope.nearbySection(
    uiState: HomeUiState,
    onOpenStop: (Stop) -> Unit,
    onToggleFavorite: (stopCode: String) -> Unit,
    onDirections: (GeoPoint) -> Unit,
    onUseLocation: () -> Unit,
    onOpenAppSettings: () -> Unit,
) {
    val state = uiState.nearby
    when (state) {
        NearbyState.Idle -> item {
            EmptyState(
                title = stringResource(R.string.nearby_use_location),
                message = stringResource(R.string.nearby_explanation),
                icon = HopwiseIcons.Location,
                action = { AppButton(stringResource(R.string.nearby_use_location), onUseLocation, icon = HopwiseIcons.Location) },
            )
        }
        NearbyState.Loading -> item { SkeletonList(stringResource(R.string.loading), rows = 3) }
        is NearbyState.PermissionDenied -> item {
            EmptyState(
                title = stringResource(R.string.nearby_denied_title),
                message = stringResource(
                    if (state.permanently) R.string.nearby_permanently_denied_body else R.string.nearby_denied_body,
                ),
                icon = HopwiseIcons.Location,
                action = {
                    if (state.permanently) AppOutlinedButton(stringResource(R.string.nearby_open_settings), onOpenAppSettings)
                    else AppOutlinedButton(stringResource(R.string.nearby_use_location), onUseLocation)
                },
            )
        }
        is NearbyState.Error -> item {
            ErrorState(
                title = stringResource(R.string.error_title),
                message = errorMessage(state.error),
                retryLabel = stringResource(R.string.retry),
                onRetry = onUseLocation,
            )
        }
        NearbyState.Empty -> item { EmptyState(title = stringResource(R.string.nearby_empty), icon = HopwiseIcons.Location) }
        is NearbyState.Content -> {
            if (state.isFromCache) item { OfflineBanner(stringResource(R.string.nearby_cached)) }
            itemsIndexed(state.stops, key = { _, it -> "nearby-${it.stop.code}" }) { index, nearby ->
                val stop = nearby.stop
                if (index > 0) DashedDivider()
                NearbyStopRow(
                    name = stop.localizedName(preferGreekNames()),
                    distance = if (nearby.distanceMeters != Int.MAX_VALUE) distanceText(nearby.distanceMeters) else null,
                    arrivals = uiState.nearbyArrivals[stop.code]?.takeIf { it.lastUpdatedMillis != null }?.data,
                    isFavorite = stop.code in uiState.favoriteStopCodes,
                    onClick = { onOpenStop(stop) },
                    onToggleFavorite = { onToggleFavorite(stop.code) },
                    onDirections = stop.location?.let { location -> { onDirections(location) } },
                )
            }
        }
    }
}

/** Opens walking directions to [destination] in a maps app. */
private fun Context.openWalkingDirections(destination: GeoPoint) {
    val uri = Uri.parse(
        "https://www.google.com/maps/dir/?api=1&destination=${destination.latitude},${destination.longitude}&travelmode=walking",
    )
    try {
        startActivity(Intent(Intent.ACTION_VIEW, uri))
    } catch (_: ActivityNotFoundException) {
        // No browser or maps app to handle it; nothing useful to do.
    }
}

private fun NearbyState.cameraTarget(): GeoPoint? =
    (this as? NearbyState.Content)?.let { it.userLocation ?: it.stops.firstNotNullOfOrNull { s -> s.stop.location } }
