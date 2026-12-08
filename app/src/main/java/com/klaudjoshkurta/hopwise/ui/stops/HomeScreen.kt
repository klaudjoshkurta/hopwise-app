package com.klaudjoshkurta.hopwise.ui.stops

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.designsystem.component.AppButton
import com.klaudjoshkurta.hopwise.designsystem.component.AppCard
import com.klaudjoshkurta.hopwise.designsystem.component.AppDivider
import com.klaudjoshkurta.hopwise.designsystem.component.AppIconButton
import com.klaudjoshkurta.hopwise.designsystem.component.AppOutlinedButton
import com.klaudjoshkurta.hopwise.designsystem.component.AppScreen
import com.klaudjoshkurta.hopwise.designsystem.component.AppText
import com.klaudjoshkurta.hopwise.designsystem.component.AppTopBar
import com.klaudjoshkurta.hopwise.designsystem.component.ArrivalRow
import com.klaudjoshkurta.hopwise.designsystem.component.EmptyState
import com.klaudjoshkurta.hopwise.designsystem.component.ErrorState
import com.klaudjoshkurta.hopwise.designsystem.component.OfflineBanner
import com.klaudjoshkurta.hopwise.designsystem.component.SectionHeader
import com.klaudjoshkurta.hopwise.designsystem.component.SkeletonList
import com.klaudjoshkurta.hopwise.designsystem.component.StopListItem
import com.klaudjoshkurta.hopwise.designsystem.component.TextEmphasis
import com.klaudjoshkurta.hopwise.designsystem.icon.HopwiseIcons
import com.klaudjoshkurta.hopwise.location.LocationPermissionStatus
import com.klaudjoshkurta.hopwise.location.openAppSettings
import com.klaudjoshkurta.hopwise.location.rememberLocationPermissionState
import com.klaudjoshkurta.hopwise.ui.common.FreshnessIndicator
import com.klaudjoshkurta.hopwise.ui.common.arrivalContentDescription
import com.klaudjoshkurta.hopwise.ui.common.distanceText
import com.klaudjoshkurta.hopwise.ui.common.errorMessage
import com.klaudjoshkurta.hopwise.ui.common.minutesText
import com.klaudjoshkurta.hopwise.ui.common.preferGreekNames

@Composable
fun HomeScreen(
    onOpenStop: (stopCode: String) -> Unit,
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

    // Already granted earlier → show nearby stops straight away (we never ask on screen open).
    LaunchedEffect(permission.status) {
        if (permission.status == LocationPermissionStatus.Granted && state.nearby is NearbyState.Idle) {
            viewModel.onLoadNearby()
        }
    }

    HomeContent(
        state = state,
        onOpenStop = onOpenStop,
        onOpenSearch = onOpenSearch,
        onUseLocation = {
            if (permission.status == LocationPermissionStatus.Granted) viewModel.onLoadNearby() else permission.request()
        },
        onOpenAppSettings = { context.openAppSettings() },
    )
}

@Composable
fun HomeContent(
    state: HomeUiState,
    onOpenStop: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onUseLocation: () -> Unit,
    onOpenAppSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppScreen(
        modifier = modifier,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.app_name),
                actions = {
                    AppIconButton(HopwiseIcons.Search, stringResource(R.string.nav_search), onOpenSearch)
                },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (state.isOffline) FreshnessIndicator(state.lastUpdatedMillis, isOffline = true)
            LazyColumn(Modifier.fillMaxSize()) {
                item { SectionHeader(stringResource(R.string.home_favorites)) }
                favoritesSection(state.favorites, onOpenStop)
                item { Spacer(Modifier.height(8.dp)) }
                item { SectionHeader(stringResource(R.string.home_nearby)) }
                nearbySection(state.nearby, onOpenStop, onUseLocation, onOpenAppSettings)
            }
        }
    }
}

private fun LazyListScope.favoritesSection(
    state: FavoritesState,
    onOpenStop: (String) -> Unit
) {
    when (state) {
        FavoritesState.Loading -> item { SkeletonList(stringResource(R.string.loading), rows = 2) }
        FavoritesState.Empty -> item {
            EmptyState(
                title = stringResource(R.string.home_favorites_empty_title),
                message = stringResource(R.string.home_favorites_empty_body),
                icon = HopwiseIcons.StarOutline,
            )
        }
        is FavoritesState.Content -> items(state.favorites, key = { it.stop.code }) { favorite ->
            val preferGreek = preferGreekNames()
            AppCard(
                onClick = { onOpenStop(favorite.stop.code) },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                AppText(favorite.stop.localizedName(preferGreek), emphasis = TextEmphasis.Title)
                if (favorite.nextArrivals.isEmpty()) {
                    AppText(stringResource(R.string.home_no_arrivals_short), emphasis = TextEmphasis.Secondary)
                }
                favorite.nextArrivals.forEach { arrival ->
                    ArrivalRow(
                        lineId = arrival.lineId,
                        direction = arrival.localizedRouteName(preferGreek),
                        minutesText = minutesText(arrival.minutesUntilArrival),
                        contentDescription = arrivalContentDescription(arrival, preferGreek),
                        modifier = Modifier.padding(vertical = 0.dp),
                    )
                }
                FreshnessIndicator(favorite.lastUpdatedMillis, isOffline = false)
            }
        }
    }
}

private fun LazyListScope.nearbySection(
    state: NearbyState,
    onOpenStop: (String) -> Unit,
    onUseLocation: () -> Unit,
    onOpenAppSettings: () -> Unit,
) {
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
            items(state.stops, key = { "nearby-${it.stop.code}" }) { nearby ->
                StopListItem(
                    title = nearby.stop.localizedName(preferGreekNames()),
                    subtitle = stringResource(R.string.stop_code, nearby.stop.code),
                    trailing = if (nearby.distanceMeters != Int.MAX_VALUE) distanceText(nearby.distanceMeters) else null,
                    onClick = { onOpenStop(nearby.stop.code) },
                )
                AppDivider()
            }
        }
    }
}
