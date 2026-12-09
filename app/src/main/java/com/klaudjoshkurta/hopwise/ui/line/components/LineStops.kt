package com.klaudjoshkurta.hopwise.ui.line.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.common.components.EmptyState
import com.klaudjoshkurta.hopwise.ui.common.components.ErrorState
import com.klaudjoshkurta.hopwise.ui.common.components.SkeletonList
import com.klaudjoshkurta.hopwise.ui.line.RouteStopsState
import com.klaudjoshkurta.hopwise.utils.errorMessage
import com.klaudjoshkurta.hopwise.utils.preferGreekNames

/** Width of the timeline track: the line running down the left with a dot per stop. */
private val TrackWidth = 24.dp
private val DotSize = 12.dp

/**
 * The selected direction's stops in travel order as a timeline: a line runs down the left with a
 * dot at every stop, filled in for the first and last. Or the stops' loading, empty or error state.
 */
@Composable
fun LineStops(
    state: RouteStopsState,
    onOpenStop: (stopCode: String) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val preferGreek = preferGreekNames()
    when (state) {
        RouteStopsState.Loading -> SkeletonList(stringResource(R.string.loading), modifier = modifier)
        is RouteStopsState.Error -> ErrorState(
            title = stringResource(R.string.error_title),
            message = errorMessage(state.error),
            retryLabel = stringResource(R.string.retry),
            onRetry = onRetry,
            modifier = modifier,
        )
        RouteStopsState.Empty -> EmptyState(stringResource(R.string.line_stops_empty), modifier = modifier)
        is RouteStopsState.Content -> LazyColumn(modifier.fillMaxSize(), contentPadding = contentPadding) {
            // A stop can appear twice on a loop route, so the index is part of the key.
            itemsIndexed(state.stops, key = { index, stop -> "$index-${stop.code}" }) { index, stop ->
                LineStopRow(
                    name = stop.localizedName(preferGreek),
                    isFirst = index == 0,
                    isLast = index == state.stops.lastIndex,
                    onClick = { onOpenStop(stop.code) },
                )
            }
        }
    }
}

/** One stop on the timeline. The ends of the route are bold, with filled dots. */
@Composable
private fun LineStopRow(name: String, isFirst: Boolean, isLast: Boolean, onClick: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
    val isEnd = isFirst || isLast
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick, role = Role.Button)
            .padding(start = 24.dp, end = 16.dp),
    ) {
        Box(Modifier.width(TrackWidth).fillMaxHeight(), contentAlignment = Alignment.Center) {
            // The track: above the dot unless this is the first stop, below it unless the last.
            Column(Modifier.fillMaxHeight().width(2.dp)) {
                Box(Modifier.weight(1f).fillMaxWidth().background(if (isFirst) Color.Transparent else track))
                Box(Modifier.weight(1f).fillMaxWidth().background(if (isLast) Color.Transparent else track))
            }
            Box(
                Modifier
                    .size(DotSize)
                    .background(if (isEnd) accent else MaterialTheme.colorScheme.surface, CircleShape)
                    .border(2.dp, accent, CircleShape),
            )
        }
        Spacer(Modifier.width(16.dp))
        Text(
            text = name,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (isEnd) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(vertical = 12.dp),
        )
        Spacer(Modifier.width(8.dp))
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}
