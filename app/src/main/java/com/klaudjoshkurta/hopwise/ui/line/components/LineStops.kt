package com.klaudjoshkurta.hopwise.ui.line.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.common.components.AppDivider
import com.klaudjoshkurta.hopwise.ui.common.components.AppText
import com.klaudjoshkurta.hopwise.ui.common.components.EmptyState
import com.klaudjoshkurta.hopwise.ui.common.components.ErrorState
import com.klaudjoshkurta.hopwise.ui.common.components.SkeletonList
import com.klaudjoshkurta.hopwise.ui.common.components.StopListItem
import com.klaudjoshkurta.hopwise.ui.common.components.TextEmphasis
import com.klaudjoshkurta.hopwise.ui.common.errorMessage
import com.klaudjoshkurta.hopwise.ui.common.preferGreekNames
import com.klaudjoshkurta.hopwise.ui.line.RouteStopsState

/** The selected direction's stops, numbered in travel order, or their loading, empty or error state. */
@Composable
fun LineStops(
    state: RouteStopsState,
    onOpenStop: (stopCode: String) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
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
        is RouteStopsState.Content -> LazyColumn(modifier.fillMaxSize()) {
            // A stop can appear twice on a loop route, so the index is part of the key.
            itemsIndexed(state.stops, key = { index, stop -> "$index-${stop.code}" }) { index, stop ->
                StopListItem(
                    title = stop.localizedName(preferGreek),
                    leading = { AppText("${index + 1}", emphasis = TextEmphasis.Secondary) },
                    onClick = { onOpenStop(stop.code) },
                )
                AppDivider()
            }
        }
    }
}
