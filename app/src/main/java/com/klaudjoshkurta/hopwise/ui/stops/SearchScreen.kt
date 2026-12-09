package com.klaudjoshkurta.hopwise.ui.stops

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.ExpandedFullScreenContainedSearchBar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SearchBarValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberContainedSearchBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.designsystem.component.EmptyState
import com.klaudjoshkurta.hopwise.designsystem.component.SkeletonList
import com.klaudjoshkurta.hopwise.designsystem.icon.HopwiseIcons
import com.klaudjoshkurta.hopwise.domain.model.Stop
import com.klaudjoshkurta.hopwise.ui.common.FreshnessIndicator
import com.klaudjoshkurta.hopwise.ui.common.preferGreekNames

/**
 * Focused search, Material 3 style: on phones it fills the screen. The contained search bar keeps
 * its pill shape at the top (back arrow, query, clear). Before typing it lists recent stops;
 * results then sit underneath, grouped into lines and stops. Back, either the arrow or the system
 * gesture, leaves the screen.
 */
@Composable
fun SearchScreen(
    onOpenStop: (String) -> Unit,
    onOpenLine: (String) -> Unit,
    onBack: () -> Unit,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SearchContent(
        initialQuery = viewModel.query.value,
        state = state,
        onQueryChange = viewModel::onQueryChange,
        onOpenStop = { code ->
            viewModel.onStopOpened(code)
            onOpenStop(code)
        },
        onOpenLine = onOpenLine,
        onClearRecent = viewModel::onClearRecentStops,
        onBack = onBack,
    )
}

@Composable
fun SearchContent(
    initialQuery: String,
    state: SearchUiState,
    onQueryChange: (String) -> Unit,
    onOpenStop: (String) -> Unit,
    onOpenLine: (String) -> Unit,
    onClearRecent: () -> Unit,
    onBack: () -> Unit,
) {
    val textFieldState = rememberTextFieldState(initialQuery)
    // Opens already expanded: this screen *is* the focused search.
    val searchBarState = rememberContainedSearchBarState(initialValue = SearchBarValue.Expanded)
    val focusManager = LocalFocusManager.current

    LaunchedEffect(textFieldState) {
        snapshotFlow { textFieldState.text.toString() }.collect(onQueryChange)
    }
    // The bar handles system back by collapsing; collapsed means we're done here.
    LaunchedEffect(searchBarState) {
        snapshotFlow { searchBarState.currentValue }.collect { value ->
            if (value == SearchBarValue.Collapsed) onBack()
        }
    }

    // White behind the search view, so nothing flashes while it opens or closes.
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface))

    val colors = SearchBarDefaults.containedColors(state = searchBarState)
    ExpandedFullScreenContainedSearchBar(
        state = searchBarState,
        colors = colors,
        inputField = {
            SearchBarDefaults.InputField(
                textFieldState = textFieldState,
                searchBarState = searchBarState,
                // Results already update as you type; Enter just hides the keyboard.
                onSearch = { focusManager.clearFocus() },
                colors = colors.inputFieldColors,
                placeholder = { Text(stringResource(R.string.search_hint)) },
                leadingIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(HopwiseIcons.ArrowLeft), contentDescription = stringResource(R.string.cd_back))
                    }
                },
                trailingIcon = {
                    if (textFieldState.text.isNotEmpty()) {
                        IconButton(onClick = { textFieldState.clearText() }) {
                            Icon(painterResource(HopwiseIcons.X), contentDescription = stringResource(R.string.search_clear))
                        }
                    }
                },
            )
        },
    ) {
        SearchResults(
            state = state,
            onOpenStop = onOpenStop,
            onOpenLine = onOpenLine,
            onClearRecent = onClearRecent,
        )
    }
}

@Composable
private fun SearchResults(
    state: SearchUiState,
    onOpenStop: (String) -> Unit,
    onOpenLine: (String) -> Unit,
    onClearRecent: () -> Unit,
) {
    val preferGreek = preferGreekNames()
    Column(Modifier.fillMaxSize().imePadding()) {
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

private val ListPadding = PaddingValues(top = 4.dp, bottom = 16.dp)
