package com.klaudjoshkurta.hopwise.ui.home.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.designsystem.component.AppButton
import com.klaudjoshkurta.hopwise.designsystem.component.AppOutlinedButton
import com.klaudjoshkurta.hopwise.designsystem.component.EmptyState
import com.klaudjoshkurta.hopwise.designsystem.component.ErrorState
import com.klaudjoshkurta.hopwise.designsystem.component.OfflineBanner
import com.klaudjoshkurta.hopwise.designsystem.component.SkeletonList
import com.klaudjoshkurta.hopwise.designsystem.icon.HopwiseIcons
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.Stop
import com.klaudjoshkurta.hopwise.ui.common.components.DashedDivider
import com.klaudjoshkurta.hopwise.ui.common.distanceText
import com.klaudjoshkurta.hopwise.ui.common.errorMessage
import com.klaudjoshkurta.hopwise.ui.common.preferGreekNames
import com.klaudjoshkurta.hopwise.ui.home.FavoritesState
import com.klaudjoshkurta.hopwise.ui.home.HomeUiState
import com.klaudjoshkurta.hopwise.ui.home.NearbyState
import kotlin.math.roundToInt

/**
 * The Home sheet in list mode: the Nearby / Favorites tabs, then the selected tab's stops with
 * their next arrivals, or that tab's loading, empty, permission or error state.
 */
@Composable
fun HomeNearbySheet(
    state: HomeUiState,
    selectedTab: HomeSheetTab,
    onSelectTab: (HomeSheetTab) -> Unit,
    onOpenStop: (Stop) -> Unit,
    onToggleFavorite: (stopCode: String) -> Unit,
    onDirections: (GeoPoint) -> Unit,
    onUseLocation: () -> Unit,
    onOpenAppSettings: () -> Unit,
) {
    LazyColumn(Modifier.fillMaxWidth().fillMaxHeight()) {
        item {
            HomeSheetTabs(
                selected = selectedTab,
                onSelect = onSelectTab,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
            )
        }
        when (selectedTab) {
            HomeSheetTab.Nearby -> nearbySection(state, onOpenStop, onToggleFavorite, onDirections, onUseLocation, onOpenAppSettings)
            HomeSheetTab.Favorites -> favoritesSection(state, onOpenStop, onToggleFavorite, onDirections)
        }
        item { Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars)) }
    }
}

/** Favourite stops, with distance when the user's location is known. */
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
                HomeStopRow(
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

/** Stops around the user, or what to do first (grant location, open settings, retry). */
private fun LazyListScope.nearbySection(
    uiState: HomeUiState,
    onOpenStop: (Stop) -> Unit,
    onToggleFavorite: (stopCode: String) -> Unit,
    onDirections: (GeoPoint) -> Unit,
    onUseLocation: () -> Unit,
    onOpenAppSettings: () -> Unit,
) {
    when (val state = uiState.nearby) {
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
                HomeStopRow(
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
