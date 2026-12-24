package com.klaudjoshkurta.hopwise.ui.home.components

import androidx.compose.foundation.layout.Column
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
import com.klaudjoshkurta.hopwise.ui.common.components.AppButton
import com.klaudjoshkurta.hopwise.ui.common.components.AppOutlinedButton
import com.klaudjoshkurta.hopwise.ui.common.components.EmptyState
import com.klaudjoshkurta.hopwise.ui.common.components.ErrorState
import com.klaudjoshkurta.hopwise.ui.common.components.ErrorBanner
import com.klaudjoshkurta.hopwise.ui.common.components.OfflineBanner
import com.klaudjoshkurta.hopwise.domain.model.isOffline
import com.klaudjoshkurta.hopwise.ui.common.components.SkeletonList
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.Stop
import com.klaudjoshkurta.hopwise.ui.common.components.DashedDivider
import com.klaudjoshkurta.hopwise.utils.distanceText
import com.klaudjoshkurta.hopwise.utils.errorMessage
import com.klaudjoshkurta.hopwise.utils.preferGreekNames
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
    Column(Modifier.fillMaxWidth().fillMaxHeight()) {
        // Outside the list, so the tabs stay pinned at the top while the stops scroll under them
        // (which only happens once the sheet is dragged full screen).
        HomeSheetTabs(
            selected = selectedTab,
            onSelect = onSelectTab,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
        )
        LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
            when (selectedTab) {
                HomeSheetTab.Nearby -> nearbySection(state, onOpenStop, onToggleFavorite, onDirections, onUseLocation, onOpenAppSettings)
                HomeSheetTab.Favorites -> favoritesSection(state, onOpenStop, onToggleFavorite, onDirections)
            }
            item { Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars)) }
        }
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
                icon = R.drawable.ic_favorite_outline,
            )
        }
        is FavoritesState.Content -> {
            if (uiState.isOffline) item { OfflineBanner(stringResource(R.string.offline_no_data)) }
            else if (uiState.favoritesRefreshError != null) item { ErrorBanner(stringResource(R.string.arrivals_refresh_failed)) }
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
                icon = R.drawable.ic_location,
                action = { AppButton(stringResource(R.string.nearby_use_location), onUseLocation, icon = R.drawable.ic_location) },
            )
        }
        NearbyState.Loading -> item { SkeletonList(stringResource(R.string.loading), rows = 3) }
        is NearbyState.PermissionDenied -> item {
            EmptyState(
                title = stringResource(R.string.nearby_denied_title),
                message = stringResource(
                    if (state.permanently) R.string.nearby_permanently_denied_body else R.string.nearby_denied_body,
                ),
                icon = R.drawable.ic_location,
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
        is NearbyState.Content -> {
            if (state.stops.isEmpty()) {
                item { EmptyState(title = stringResource(R.string.nearby_empty), icon = R.drawable.ic_location) }
            }
            val refreshError = uiState.nearbyRefreshError
            when {
                state.isFromCache -> item { OfflineBanner(stringResource(R.string.nearby_cached)) }
                refreshError?.isOffline == true -> item { OfflineBanner(stringResource(R.string.offline_no_data)) }
                refreshError != null -> item { ErrorBanner(stringResource(R.string.arrivals_refresh_failed)) }
            }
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
