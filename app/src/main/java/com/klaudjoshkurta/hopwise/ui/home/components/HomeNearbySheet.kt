package com.klaudjoshkurta.hopwise.ui.home.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.SavedMarker
import com.klaudjoshkurta.hopwise.ui.common.components.AppButton
import com.klaudjoshkurta.hopwise.ui.common.components.AppOutlinedButton
import com.klaudjoshkurta.hopwise.ui.common.components.DashedDivider
import com.klaudjoshkurta.hopwise.ui.common.components.EmptyState
import com.klaudjoshkurta.hopwise.ui.common.components.ErrorState
import com.klaudjoshkurta.hopwise.ui.common.components.Pill
import com.klaudjoshkurta.hopwise.ui.common.components.SkeletonList
import com.klaudjoshkurta.hopwise.ui.home.HomeUiState
import com.klaudjoshkurta.hopwise.ui.home.NearbyState
import com.klaudjoshkurta.hopwise.ui.marker.MarkerStickerIcon
import com.klaudjoshkurta.hopwise.utils.distanceText
import kotlin.math.roundToInt

/** Maximum distance from the user for a marker's todos to appear in the Nearby tab. */
internal const val NEARBY_TODO_RADIUS_METERS = 500.0

private data class MarkerWithDistance(
    val marker: SavedMarker,
    val distanceMeters: Int?,
)

/**
 * The Home sheet in list mode: Nearby (todos grouped by place within 500 m) and Places (all saved
 * markers on the map).
 */
@Composable
fun HomeNearbySheet(
    state: HomeUiState,
    markers: List<SavedMarker>,
    selectedTab: HomeSheetTab,
    onSelectTab: (HomeSheetTab) -> Unit,
    onOpenMarker: (SavedMarker) -> Unit,
    onToggleTodo: (markerId: String, todoId: String) -> Unit,
    onDeleteTodo: (markerId: String, todoId: String) -> Unit,
    onAddPlace: () -> Unit,
    onUseLocation: () -> Unit,
    onOpenAppSettings: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().fillMaxHeight()) {
        // Outside the list, so the tabs stay pinned at the top while items scroll under them.
        HomeSheetTabs(
            selected = selectedTab,
            onSelect = onSelectTab,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
        )
        LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
            when (selectedTab) {
                HomeSheetTab.Nearby -> nearbyTodosSection(
                    uiState = state,
                    markers = markers,
                    onOpenMarker = onOpenMarker,
                    onToggleTodo = onToggleTodo,
                    onDeleteTodo = onDeleteTodo,
                    onAddPlace = onAddPlace,
                    onUseLocation = onUseLocation,
                    onOpenAppSettings = onOpenAppSettings,
                )
                HomeSheetTab.Places -> placesSection(
                    markers = markers,
                    userLocation = state.userLocation,
                    onOpenMarker = onOpenMarker,
                    onAddPlace = onAddPlace,
                )
            }
            item { Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars)) }
        }
    }
}

/** Todos grouped by saved marker within [NEARBY_TODO_RADIUS_METERS] of the user's location. */
private fun LazyListScope.nearbyTodosSection(
    uiState: HomeUiState,
    markers: List<SavedMarker>,
    onOpenMarker: (SavedMarker) -> Unit,
    onToggleTodo: (markerId: String, todoId: String) -> Unit,
    onDeleteTodo: (markerId: String, todoId: String) -> Unit,
    onAddPlace: () -> Unit,
    onUseLocation: () -> Unit,
    onOpenAppSettings: () -> Unit,
) {
    val userLocation = uiState.userLocation
    if (userLocation == null) {
        when (val nearby = uiState.nearby) {
            NearbyState.Loading -> item { SkeletonList(stringResource(R.string.loading), rows = 3) }
            is NearbyState.PermissionDenied -> item {
                EmptyState(
                    title = stringResource(R.string.nearby_denied_title),
                    message = stringResource(
                        if (nearby.permanently) R.string.nearby_permanently_denied_body else R.string.nearby_denied_body,
                    ),
                    icon = R.drawable.ic_marker_map_pin,
                    action = {
                        if (nearby.permanently) AppOutlinedButton(stringResource(R.string.nearby_open_settings), onOpenAppSettings)
                        else AppOutlinedButton(stringResource(R.string.nearby_use_location), onUseLocation)
                    },
                )
            }
            is NearbyState.Error -> item {
                val messageRes = when (nearby.error) {
                    DataError.LocationUnavailable -> R.string.nearby_location_unavailable
                    DataError.Network -> R.string.error_network
                    else -> R.string.error_unknown
                }
                ErrorState(
                    title = stringResource(R.string.error_title),
                    message = stringResource(messageRes),
                    retryLabel = stringResource(R.string.retry),
                    onRetry = onUseLocation,
                )
            }
            else -> item {
                EmptyState(
                    title = stringResource(R.string.nearby_use_location),
                    message = stringResource(R.string.nearby_explanation),
                    icon = R.drawable.ic_marker_map_pin,
                    action = { AppButton(stringResource(R.string.nearby_use_location), onUseLocation, icon = R.drawable.ic_marker_map_pin) },
                )
            }
        }
        return
    }

    val nearbyGroups = markers
        .mapNotNull { marker ->
            if (marker.todos.isEmpty()) return@mapNotNull null
            val meters = userLocation.distanceTo(GeoPoint(marker.latitude, marker.longitude))
            if (meters <= NEARBY_TODO_RADIUS_METERS) {
                MarkerWithDistance(marker, meters.roundToInt())
            } else {
                null
            }
        }
        .sortedBy { it.distanceMeters ?: Int.MAX_VALUE }

    if (nearbyGroups.isEmpty()) {
        item {
            EmptyState(
                title = stringResource(R.string.nearby_todos_empty_title),
                message = stringResource(R.string.nearby_todos_empty_body),
                icon = R.drawable.ic_marker_map_pin,
                action = { AppButton(stringResource(R.string.marker_add), onAddPlace, icon = R.drawable.ic_plus) },
            )
        }
        return
    }

    nearbyGroups.forEachIndexed { groupIndex, group ->
        val marker = group.marker
        if (groupIndex > 0) {
            item(key = "group-gap-${marker.id}") {
                Spacer(Modifier.height(8.dp))
                DashedDivider()
            }
        }
        item(key = "group-header-${marker.id}") {
            NearbyMarkerGroupHeader(
                marker = marker,
                distanceMeters = group.distanceMeters,
                onClick = { onOpenMarker(marker) },
            )
        }
        itemsIndexed(marker.todos, key = { _, todo -> "nearby-${marker.id}-${todo.id}" }) { index, todo ->
            if (index > 0) DashedDivider()
            MarkerTodoRow(
                todo = todo,
                onToggle = { onToggleTodo(marker.id, todo.id) },
                onDelete = { onDeleteTodo(marker.id, todo.id) },
            )
        }
    }
}

/** All saved places on the map, sorted closest-first when user location is known. */
private fun LazyListScope.placesSection(
    markers: List<SavedMarker>,
    userLocation: GeoPoint?,
    onOpenMarker: (SavedMarker) -> Unit,
    onAddPlace: () -> Unit,
) {
    if (markers.isEmpty()) {
        item {
            EmptyState(
                title = stringResource(R.string.places_empty_title),
                message = stringResource(R.string.places_empty_body),
                icon = R.drawable.ic_marker_map_pin,
                action = { AppButton(stringResource(R.string.marker_add), onAddPlace, icon = R.drawable.ic_plus) },
            )
        }
        return
    }

    val ordered = markers
        .map { marker ->
            val meters = userLocation?.distanceTo(GeoPoint(marker.latitude, marker.longitude))?.roundToInt()
            MarkerWithDistance(marker, meters)
        }
        .let { list -> if (userLocation != null) list.sortedBy { it.distanceMeters ?: Int.MAX_VALUE } else list }

    itemsIndexed(ordered, key = { _, item -> "place-${item.marker.id}" }) { index, item ->
        if (index > 0) DashedDivider()
        HomePlaceRow(
            marker = item.marker,
            distanceMeters = item.distanceMeters,
            onClick = { onOpenMarker(item.marker) },
        )
    }
}

@Composable
private fun NearbyMarkerGroupHeader(
    marker: SavedMarker,
    distanceMeters: Int?,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 18.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
    ) {
        MarkerStickerIcon(
            icon = marker.icon,
            stickerColor = Color(marker.color),
            iconSize = 20.dp,
            borderWidth = 3.5.dp,
            shadowBlur = 1.dp,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = marker.name,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        if (distanceMeters != null) {
            Spacer(Modifier.width(8.dp))
            Pill(text = distanceText(distanceMeters))
        }
        Spacer(Modifier.width(4.dp))
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomePlaceRow(
    marker: SavedMarker,
    distanceMeters: Int?,
    onClick: () -> Unit,
) {
    val openCount = marker.todos.count { !it.done }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 18.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
    ) {
        MarkerStickerIcon(
            icon = marker.icon,
            stickerColor = Color(marker.color),
            iconSize = 24.dp,
            borderWidth = 4.dp,
            shadowBlur = 1.5.dp,
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = marker.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (distanceMeters != null) {
                    Pill(text = distanceText(distanceMeters))
                }
                val summary = when {
                    openCount > 0 -> pluralStringResource(R.plurals.marker_open_todos, openCount, openCount)
                    marker.todos.isNotEmpty() -> stringResource(R.string.marker_todos_all_done)
                    else -> stringResource(R.string.marker_todos_empty_title)
                }
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (openCount > 0) FontWeight.Medium else FontWeight.Normal,
                    color = if (openCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterVertically),
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}
