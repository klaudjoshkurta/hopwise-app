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
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.SavedMarker
import com.klaudjoshkurta.hopwise.ui.common.components.DashedDivider
import com.klaudjoshkurta.hopwise.ui.common.components.HopwiseButton
import com.klaudjoshkurta.hopwise.ui.common.components.HopwiseIconButton
import com.klaudjoshkurta.hopwise.ui.common.components.HopwiseOutlinedButton
import com.klaudjoshkurta.hopwise.ui.common.components.HopwisePill
import com.klaudjoshkurta.hopwise.ui.common.components.HopwiseStickerIcon
import com.klaudjoshkurta.hopwise.ui.theme.HopwiseTheme
import com.klaudjoshkurta.hopwise.ui.theme.StickerCoral
import com.klaudjoshkurta.hopwise.ui.theme.StickerGreen
import com.klaudjoshkurta.hopwise.ui.theme.StickerPink
import com.klaudjoshkurta.hopwise.ui.theme.StickerSkyBlue
import com.klaudjoshkurta.hopwise.ui.theme.StickerYellow
import com.klaudjoshkurta.hopwise.utils.distanceText
import kotlin.math.roundToInt

private data class MarkerWithDistance(
    val marker: SavedMarker,
    val distanceMeters: Int?,
)

private data class PlaceStarter(
    @param:StringRes val nameRes: Int,
    val icon: String,
    val color: Color,
)

private val placeStarters = listOf(
    PlaceStarter(R.string.starter_place_home, "house", StickerSkyBlue),
    PlaceStarter(R.string.starter_place_work, "briefcase", StickerYellow),
    PlaceStarter(R.string.starter_place_supermarket, "shopping-bag", StickerGreen),
    PlaceStarter(R.string.starter_place_pharmacy, "pill", StickerCoral),
    PlaceStarter(R.string.starter_place_coffee, "coffee", StickerPink),
)

/**
 * The Home sheet in list mode: a pinned header with the New Todo (`+`) and Avatar (menu) buttons,
 * followed by all saved places sorted nearest first when location is known.
 */
@Composable
fun HomePlacesSheet(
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
    val spacing = HopwiseTheme.spacing
    Column(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = spacing.xl, end = spacing.lg, top = spacing.xs, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            Spacer(modifier = Modifier.weight(1f))
            HopwiseIconButton(
                icon = R.drawable.ic_plus,
                contentDescription = stringResource(R.string.marker_todos_add),
                onClick = onAddTodo,
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
            )
            HomeAvatarButton(avatarId = avatarId, onClick = onOpenMenu)
        }
        LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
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
    val spacing = HopwiseTheme.spacing
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = spacing.xl),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.xl),
        ) {
            StickerCluster()
            Spacer(Modifier.width(spacing.md))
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

        LazyRow(
            contentPadding = PaddingValues(horizontal = spacing.xl),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(placeStarters, key = { it.icon }) { starter ->
                val name = stringResource(starter.nameRes)
                PlaceStarterChip(
                    name = name,
                    icon = starter.icon,
                    color = starter.color,
                    onClick = { onAddStarterPlace(name, starter.icon, starter.color.toArgb()) },
                )
            }
        }

        Spacer(Modifier.height(spacing.lg))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.xl),
        ) {
            HopwiseButton(
                text = stringResource(R.string.marker_add),
                onClick = onAddPlace,
                icon = R.drawable.ic_plus,
            )
            if (!hasLocationPermission) {
                HopwiseOutlinedButton(
                    text = stringResource(
                        if (locationPermanentlyDenied) R.string.location_open_settings else R.string.location_use_my_location,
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
        HopwiseStickerIcon(
            icon = "star",
            stickerColor = StickerYellow,
            iconSize = 18.dp,
            borderWidth = 3.5.dp,
            shadowBlur = 1.5.dp,
            modifier = Modifier
                .offset(x = (-22).dp, y = 2.dp)
                .graphicsLayer { rotationZ = -12f },
        )
        HopwiseStickerIcon(
            icon = "heart",
            stickerColor = StickerPink,
            iconSize = 18.dp,
            borderWidth = 3.5.dp,
            shadowBlur = 1.5.dp,
            modifier = Modifier
                .offset(x = 22.dp, y = 2.dp)
                .graphicsLayer { rotationZ = 12f },
        )
        HopwiseStickerIcon(
            icon = "map-pin",
            stickerColor = StickerSkyBlue,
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
    val spacing = HopwiseTheme.spacing
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 6.dp, end = spacing.md, top = spacing.xs, bottom = spacing.xs),
        ) {
            HopwiseStickerIcon(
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
    val spacing = HopwiseTheme.spacing
    val openCount = marker.todos.count { !it.done }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 18.dp, end = spacing.lg, top = spacing.md, bottom = spacing.md),
    ) {
        HopwiseStickerIcon(
            icon = marker.icon,
            stickerColor = Color(marker.color),
            iconSize = 24.dp,
            borderWidth = 4.dp,
            shadowBlur = 1.5.dp,
        )
        Spacer(Modifier.width(spacing.md))
        Column(Modifier.weight(1f)) {
            Text(
                text = marker.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(spacing.xs))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                if (distanceMeters != null) {
                    HopwisePill(text = distanceText(distanceMeters))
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
        Spacer(Modifier.width(spacing.sm))
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}
