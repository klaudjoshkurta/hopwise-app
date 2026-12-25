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
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.SavedMarker
import com.klaudjoshkurta.hopwise.ui.common.components.AppButton
import com.klaudjoshkurta.hopwise.ui.common.components.DashedDivider
import com.klaudjoshkurta.hopwise.ui.common.components.EmptyState
import com.klaudjoshkurta.hopwise.ui.common.components.Pill
import com.klaudjoshkurta.hopwise.ui.marker.MarkerStickerIcon
import com.klaudjoshkurta.hopwise.utils.distanceText
import kotlin.math.roundToInt

private data class MarkerWithDistance(
    val marker: SavedMarker,
    val distanceMeters: Int?,
)

/**
 * The Home sheet in list mode: a pinned header with the Places title, New Todo (`+`) button, and
 * Avatar (menu) button, followed by all saved places sorted nearest first when location is known.
 */
@Composable
fun HomeNearbySheet(
    markers: List<SavedMarker>,
    userLocation: GeoPoint?,
    avatarId: String?,
    onOpenMarker: (SavedMarker) -> Unit,
    onAddTodo: () -> Unit,
    onAddPlace: () -> Unit,
    onOpenMenu: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().fillMaxHeight()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 16.dp, top = 4.dp, bottom = 10.dp),
        ) {
            Text(
                text = stringResource(R.string.tab_places),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HomeAddButton(onClick = onAddTodo)
                HomeAvatarButton(avatarId = avatarId, onClick = onOpenMenu)
            }
        }
        LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
            placesSection(
                markers = markers,
                userLocation = userLocation,
                onOpenMarker = onOpenMarker,
                onAddPlace = onAddPlace,
            )
            item { Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars)) }
        }
    }
}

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
