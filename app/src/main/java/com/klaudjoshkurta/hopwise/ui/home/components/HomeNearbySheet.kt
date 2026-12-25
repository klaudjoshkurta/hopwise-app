package com.klaudjoshkurta.hopwise.ui.home.components

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import com.klaudjoshkurta.hopwise.ui.common.components.AppOutlinedButton
import com.klaudjoshkurta.hopwise.ui.common.components.DashedDivider
import com.klaudjoshkurta.hopwise.ui.common.components.Pill
import com.klaudjoshkurta.hopwise.ui.marker.MarkerStickerIcon
import com.klaudjoshkurta.hopwise.utils.distanceText
import kotlin.math.roundToInt

private data class MarkerWithDistance(
    val marker: SavedMarker,
    val distanceMeters: Int?,
)

private data class PlaceStarter(
    @param:StringRes val nameRes: Int,
    val icon: String,
    val color: Int,
)

private val placeStarters = listOf(
    PlaceStarter(R.string.starter_place_home, "house", 0xFF75CCF4.toInt()),
    PlaceStarter(R.string.starter_place_work, "briefcase", 0xFFFFDF73.toInt()),
    PlaceStarter(R.string.starter_place_supermarket, "shopping-bag", 0xFF8BE28B.toInt()),
    PlaceStarter(R.string.starter_place_pharmacy, "pill", 0xFFFFA585.toInt()),
    PlaceStarter(R.string.starter_place_coffee, "coffee", 0xFFFF8DB8.toInt()),
)

/**
 * The Home sheet in list mode: a pinned header with the Places title, New Todo (`+`) button, and
 * Avatar (menu) button, followed by all saved places sorted nearest first when location is known.
 */
@Composable
fun HomeNearbySheet(
    markers: List<SavedMarker>,
    userLocation: GeoPoint?,
    hasLocationPermission: Boolean,
    locationPermanentlyDenied: Boolean,
    avatarId: String?,
    onOpenMarker: (SavedMarker) -> Unit,
    onAddTodo: () -> Unit,
    onAddPlace: () -> Unit,
    onAddStarterPlace: (name: String, icon: String, color: Int) -> Unit,
    onUseLocation: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenMenu: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().fillMaxHeight()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 16.dp, top = 4.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(modifier = Modifier.weight(1f))
            IconButton(
                onClick = onAddTodo,
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_plus),
                    contentDescription = null
                )
            }
            HomeAvatarButton(avatarId = avatarId, onClick = onOpenMenu)
        }
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f)
        ) {
            placesSection(
                markers = markers,
                userLocation = userLocation,
                hasLocationPermission = hasLocationPermission,
                locationPermanentlyDenied = locationPermanentlyDenied,
                onOpenMarker = onOpenMarker,
                onAddPlace = onAddPlace,
                onAddStarterPlace = onAddStarterPlace,
                onUseLocation = onUseLocation,
                onOpenAppSettings = onOpenAppSettings,
            )
            item { Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars)) }
        }
    }
}

private fun LazyListScope.placesSection(
    markers: List<SavedMarker>,
    userLocation: GeoPoint?,
    hasLocationPermission: Boolean,
    locationPermanentlyDenied: Boolean,
    onOpenMarker: (SavedMarker) -> Unit,
    onAddPlace: () -> Unit,
    onAddStarterPlace: (name: String, icon: String, color: Int) -> Unit,
    onUseLocation: () -> Unit,
    onOpenAppSettings: () -> Unit,
) {
    if (markers.isEmpty()) {
        item(key = "empty_places") {
            EmptyPlacesContent(
                hasLocationPermission = hasLocationPermission,
                locationPermanentlyDenied = locationPermanentlyDenied,
                onAddPlace = onAddPlace,
                onAddStarterPlace = onAddStarterPlace,
                onUseLocation = onUseLocation,
                onOpenAppSettings = onOpenAppSettings,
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
private fun EmptyPlacesContent(
    hasLocationPermission: Boolean,
    locationPermanentlyDenied: Boolean,
    onAddPlace: () -> Unit,
    onAddStarterPlace: (name: String, icon: String, color: Int) -> Unit,
    onUseLocation: () -> Unit,
    onOpenAppSettings: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 20.dp),
    ) {
        // Compact sticker cluster + headline designed to fit cleanly inside the collapsed sheet.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
        ) {
            StickerCluster()
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.places_empty_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.places_empty_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // One-tap place starters with pre-filled name, icon, and pastel sticker color.
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(placeStarters, key = { it.icon }) { starter ->
                val name = stringResource(starter.nameRes)
                PlaceStarterChip(
                    name = name,
                    icon = starter.icon,
                    color = Color(starter.color),
                    onClick = { onAddStarterPlace(name, starter.icon, starter.color) },
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
        ) {
            AppButton(
                text = stringResource(R.string.marker_add),
                onClick = onAddPlace,
                icon = R.drawable.ic_plus,
            )
            if (!hasLocationPermission) {
                AppOutlinedButton(
                    text = stringResource(
                        if (locationPermanentlyDenied) R.string.nearby_open_settings else R.string.nearby_use_location,
                    ),
                    onClick = if (locationPermanentlyDenied) onOpenAppSettings else onUseLocation,
                )
            }
        }
    }
}

@Composable
private fun StickerCluster(modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.width(78.dp).height(44.dp),
    ) {
        MarkerStickerIcon(
            icon = "star",
            stickerColor = Color(0xFFFFDF73),
            iconSize = 18.dp,
            borderWidth = 3.5.dp,
            shadowBlur = 1.5.dp,
            modifier = Modifier
                .offset(x = (-22).dp, y = 2.dp)
                .graphicsLayer { rotationZ = -12f },
        )
        MarkerStickerIcon(
            icon = "heart",
            stickerColor = Color(0xFFFF8DB8),
            iconSize = 18.dp,
            borderWidth = 3.5.dp,
            shadowBlur = 1.5.dp,
            modifier = Modifier
                .offset(x = 22.dp, y = 2.dp)
                .graphicsLayer { rotationZ = 12f },
        )
        MarkerStickerIcon(
            icon = "map-pin",
            stickerColor = Color(0xFF75CCF4),
            iconSize = 20.dp,
            borderWidth = 4.dp,
            shadowBlur = 2.dp,
            modifier = Modifier.offset(y = (-2).dp),
        )
    }
}

@Composable
private fun PlaceStarterChip(
    name: String,
    icon: String,
    color: Color,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 6.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
        ) {
            MarkerStickerIcon(
                icon = icon,
                stickerColor = color,
                iconSize = 18.dp,
                borderWidth = 3.dp,
                shadowBlur = 1.dp,
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = name,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
            )
        }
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
