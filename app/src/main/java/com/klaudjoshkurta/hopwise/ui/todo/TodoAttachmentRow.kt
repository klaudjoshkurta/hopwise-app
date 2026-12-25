package com.klaudjoshkurta.hopwise.ui.todo

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.PlaceSearchResult
import com.klaudjoshkurta.hopwise.domain.model.SavedMarker
import com.klaudjoshkurta.hopwise.ui.common.components.HopwiseChip
import com.klaudjoshkurta.hopwise.ui.common.components.HopwiseStickerIcon
import com.klaudjoshkurta.hopwise.ui.theme.HopwiseTheme
import com.klaudjoshkurta.hopwise.utils.distanceText
import kotlin.math.roundToInt

internal sealed interface TodoAttachmentTarget {
    data object General : TodoAttachmentTarget
    data class ExistingPlace(val markerId: String) : TodoAttachmentTarget
    data object Here : TodoAttachmentTarget
    data object SearchPlace : TodoAttachmentTarget
    data class PickedSearchResult(val result: PlaceSearchResult) : TodoAttachmentTarget
}

/**
 * Horizontal location-attachment chip strip for [AddTodoScreen]:
 * General, Here (when permitted), Search place, and saved places sorted nearest first.
 */
@Composable
internal fun TodoAttachmentRow(
    target: TodoAttachmentTarget,
    sortedMarkers: List<SavedMarker>,
    userLocation: GeoPoint?,
    canUseCurrentLocation: Boolean,
    onSelectTarget: (TodoAttachmentTarget) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = HopwiseTheme.spacing
    LazyRow(
        contentPadding = PaddingValues(horizontal = spacing.xxl),
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        modifier = modifier.fillMaxWidth(),
    ) {
        item(key = "action_general") {
            HopwiseChip(
                icon = R.drawable.ic_list_todo,
                label = stringResource(R.string.quick_add_general),
                selected = target is TodoAttachmentTarget.General,
                onClick = { onSelectTarget(TodoAttachmentTarget.General) },
            )
        }
        if (canUseCurrentLocation) {
            item(key = "action_here") {
                HopwiseChip(
                    icon = R.drawable.ic_locate_fixed,
                    label = stringResource(R.string.quick_add_here),
                    selected = target is TodoAttachmentTarget.Here,
                    onClick = { onSelectTarget(TodoAttachmentTarget.Here) },
                )
            }
        }
        item(key = "action_search") {
            val pickedName = (target as? TodoAttachmentTarget.PickedSearchResult)?.result?.name
            HopwiseChip(
                icon = R.drawable.ic_search,
                label = pickedName ?: stringResource(R.string.quick_add_search_place),
                selected = target is TodoAttachmentTarget.SearchPlace ||
                    target is TodoAttachmentTarget.PickedSearchResult,
                onClick = { onSelectTarget(TodoAttachmentTarget.SearchPlace) },
            )
        }
        items(sortedMarkers, key = { it.id }) { marker ->
            val distanceMeters = userLocation
                ?.distanceTo(GeoPoint(marker.latitude, marker.longitude))
                ?.roundToInt()
            AttachmentPlaceChip(
                marker = marker,
                distanceMeters = distanceMeters,
                selected = (target as? TodoAttachmentTarget.ExistingPlace)?.markerId == marker.id,
                onClick = { onSelectTarget(TodoAttachmentTarget.ExistingPlace(marker.id)) },
            )
        }
    }
}

@Composable
private fun AttachmentPlaceChip(
    marker: SavedMarker,
    distanceMeters: Int?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val spacing = HopwiseTheme.spacing
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val border = if (selected) {
        BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        border = border,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 6.dp, end = spacing.md, top = spacing.xs, bottom = spacing.xs),
        ) {
            HopwiseStickerIcon(
                icon = marker.icon,
                stickerColor = Color(marker.color),
                iconSize = 18.dp,
                borderWidth = 3.dp,
                shadowBlur = 1.dp,
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = marker.name,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (distanceMeters != null) {
                Spacer(Modifier.width(spacing.xs))
                Text(
                    text = distanceText(distanceMeters),
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor.copy(alpha = 0.7f),
                    maxLines = 1,
                )
            }
        }
    }
}
