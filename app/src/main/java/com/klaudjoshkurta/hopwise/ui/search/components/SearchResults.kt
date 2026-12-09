package com.klaudjoshkurta.hopwise.ui.search.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.designsystem.component.EmptyState
import com.klaudjoshkurta.hopwise.designsystem.component.SkeletonList
import com.klaudjoshkurta.hopwise.designsystem.icon.HopwiseIcons
import com.klaudjoshkurta.hopwise.domain.model.Stop
import com.klaudjoshkurta.hopwise.ui.common.FreshnessIndicator
import com.klaudjoshkurta.hopwise.ui.common.components.DashedDivider
import com.klaudjoshkurta.hopwise.ui.common.components.LineRow
import com.klaudjoshkurta.hopwise.ui.common.components.ListSectionHeader
import com.klaudjoshkurta.hopwise.ui.common.components.StopRow
import com.klaudjoshkurta.hopwise.ui.common.preferGreekNames
import com.klaudjoshkurta.hopwise.ui.search.SearchResultsState
import com.klaudjoshkurta.hopwise.ui.search.SearchUiState

private val ListPadding = PaddingValues(top = 4.dp, bottom = 16.dp)

/**
 * What sits under the search bar. With no query: the recent stops (with "Clear"), or a hint if
 * there are none. With a query: matching lines, then matching stops, or "no results".
 */
@Composable
fun SearchResults(
    state: SearchUiState,
    onOpenStop: (stopCode: String) -> Unit,
    onOpenLine: (lineCode: String) -> Unit,
    onClearRecent: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val preferGreek = preferGreekNames()
    Column(modifier.fillMaxSize().imePadding()) {
        if (state.isOffline) FreshnessIndicator(lastUpdatedMillis = null, isOffline = true)
        when (val results = state.results) {
            SearchResultsState.Idle -> if (state.recentStops.isEmpty()) {
                EmptyState(
                    title = stringResource(R.string.search_idle_title),
                    message = stringResource(R.string.search_idle_body),
                    icon = HopwiseIcons.Search,
                )
            } else {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = ListPadding) {
                    item(key = "recent-header") {
                        ListSectionHeader(
                            title = stringResource(R.string.search_recent),
                            actionLabel = stringResource(R.string.search_recent_clear),
                            onAction = onClearRecent,
                        )
                    }
                    stopRows(state.recentStops, preferGreek, onOpenStop, keyPrefix = "recent")
                }
            }
            SearchResultsState.Loading -> SkeletonList(stringResource(R.string.loading), rows = 4)
            is SearchResultsState.Empty -> EmptyState(
                title = stringResource(R.string.search_no_results, results.query),
                message = stringResource(R.string.search_no_results_body),
                icon = HopwiseIcons.Search,
            )
            is SearchResultsState.Content -> LazyColumn(Modifier.fillMaxSize(), contentPadding = ListPadding) {
                if (results.lines.isNotEmpty()) {
                    item(key = "lines-header") { ListSectionHeader(stringResource(R.string.search_lines)) }
                    itemsIndexed(results.lines, key = { _, line -> "line-${line.code}" }) { index, line ->
                        if (index > 0) DashedDivider()
                        LineRow(
                            lineId = line.id,
                            name = line.localizedName(preferGreek),
                            onClick = { onOpenLine(line.code) },
                        )
                    }
                }
                if (results.stops.isNotEmpty()) {
                    item(key = "stops-header") {
                        ListSectionHeader(
                            title = stringResource(R.string.search_stops),
                            modifier = Modifier.padding(top = if (results.lines.isNotEmpty()) 12.dp else 0.dp),
                        )
                    }
                    stopRows(results.stops, preferGreek, onOpenStop, keyPrefix = "stop")
                }
            }
        }
    }
}

/** [stops] as stop rows with dashed dividers; [keyPrefix] keeps keys unique across sections. */
private fun LazyListScope.stopRows(
    stops: List<Stop>,
    preferGreek: Boolean,
    onOpenStop: (String) -> Unit,
    keyPrefix: String,
) {
    itemsIndexed(stops, key = { _, stop -> "$keyPrefix-${stop.code}" }) { index, stop ->
        if (index > 0) DashedDivider()
        StopRow(
            name = stop.localizedName(preferGreek),
            code = stop.code,
            onClick = { onOpenStop(stop.code) },
        )
    }
}
