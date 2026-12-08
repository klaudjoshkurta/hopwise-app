package com.klaudjoshkurta.hopwise.ui.stops

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.designsystem.component.AppDivider
import com.klaudjoshkurta.hopwise.designsystem.component.AppScreen
import com.klaudjoshkurta.hopwise.designsystem.component.AppSearchField
import com.klaudjoshkurta.hopwise.designsystem.component.AppTopBar
import com.klaudjoshkurta.hopwise.designsystem.component.EmptyState
import com.klaudjoshkurta.hopwise.designsystem.component.LineBadge
import com.klaudjoshkurta.hopwise.designsystem.component.SectionHeader
import com.klaudjoshkurta.hopwise.designsystem.component.SkeletonList
import com.klaudjoshkurta.hopwise.designsystem.component.StopListItem
import com.klaudjoshkurta.hopwise.designsystem.icon.HopwiseIcons
import com.klaudjoshkurta.hopwise.ui.common.FreshnessIndicator
import com.klaudjoshkurta.hopwise.ui.common.preferGreekNames

@Composable
fun SearchScreen(
    onOpenStop: (String) -> Unit,
    onOpenLine: (String) -> Unit,
    onBack: () -> Unit,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SearchContent(query, state, viewModel::onQueryChange, onOpenStop, onOpenLine, onBack)
}

@Composable
fun SearchContent(
    query: String,
    state: SearchUiState,
    onQueryChange: (String) -> Unit,
    onOpenStop: (String) -> Unit,
    onOpenLine: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val preferGreek = preferGreekNames()
    AppScreen(
        modifier = modifier,
        topBar = { AppTopBar(stringResource(R.string.nav_search), onBack = onBack, backContentDescription = stringResource(R.string.cd_back)) },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            AppSearchField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = stringResource(R.string.search_placeholder),
                clearDescription = stringResource(R.string.search_clear),
            )
            if (state.isOffline) FreshnessIndicator(lastUpdatedMillis = null, isOffline = true)
            when (val results = state.results) {
                SearchResultsState.Idle -> EmptyState(
                    title = stringResource(R.string.search_idle_title),
                    message = stringResource(R.string.search_idle_body),
                    icon = HopwiseIcons.Search,
                )
                SearchResultsState.Loading -> SkeletonList(stringResource(R.string.loading), rows = 4)
                is SearchResultsState.Empty -> EmptyState(
                    title = stringResource(R.string.search_no_results, results.query),
                    message = stringResource(R.string.search_no_results_body),
                    icon = HopwiseIcons.Search,
                )
                is SearchResultsState.Content -> LazyColumn(Modifier.fillMaxSize()) {
                    if (results.lines.isNotEmpty()) {
                        item { SectionHeader(stringResource(R.string.search_lines)) }
                        items(results.lines, key = { "line-${it.code}" }) { line ->
                            StopListItem(
                                title = line.localizedName(preferGreek),
                                leading = { LineBadge(line.id) },
                                onClick = { onOpenLine(line.code) },
                            )
                            AppDivider()
                        }
                    }
                    if (results.stops.isNotEmpty()) {
                        item { SectionHeader(stringResource(R.string.search_stops)) }
                        items(results.stops, key = { "stop-${it.code}" }) { stop ->
                            StopListItem(
                                title = stop.localizedName(preferGreek),
                                subtitle = stringResource(R.string.stop_code, stop.code),
                                onClick = { onOpenStop(stop.code) },
                            )
                            AppDivider()
                        }
                    }
                }
            }
        }
    }
}
