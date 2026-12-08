package com.klaudjoshkurta.hopwise.ui.lines

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.designsystem.component.AppChoiceChip
import com.klaudjoshkurta.hopwise.designsystem.component.AppDivider
import com.klaudjoshkurta.hopwise.designsystem.component.AppScreen
import com.klaudjoshkurta.hopwise.designsystem.component.AppText
import com.klaudjoshkurta.hopwise.designsystem.component.AppTopBar
import com.klaudjoshkurta.hopwise.designsystem.component.EmptyState
import com.klaudjoshkurta.hopwise.designsystem.component.ErrorState
import com.klaudjoshkurta.hopwise.designsystem.component.SectionHeader
import com.klaudjoshkurta.hopwise.designsystem.component.SkeletonList
import com.klaudjoshkurta.hopwise.designsystem.component.StopListItem
import com.klaudjoshkurta.hopwise.designsystem.component.TextEmphasis
import com.klaudjoshkurta.hopwise.designsystem.icon.HopwiseIcons
import com.klaudjoshkurta.hopwise.ui.common.FreshnessIndicator
import com.klaudjoshkurta.hopwise.ui.common.errorMessage
import com.klaudjoshkurta.hopwise.ui.common.preferGreekNames

@Composable
fun LineDetailScreen(
    lineCode: String,
    onBack: () -> Unit,
    onOpenStop: (String) -> Unit,
    viewModel: LineDetailViewModel = hiltViewModel<LineDetailViewModel, LineDetailViewModel.Factory>(
        key = lineCode,
        creationCallback = { factory -> factory.create(lineCode) },
    ),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LineDetailContent(state, onBack, viewModel::onSelectRoute, onOpenStop, viewModel::onRetry)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LineDetailContent(
    state: LineDetailUiState,
    onBack: () -> Unit,
    onSelectRoute: (String) -> Unit,
    onOpenStop: (String) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val preferGreek = preferGreekNames()
    val line = (state as? LineDetailUiState.Content)?.line
    val title = line?.let { stringResource(R.string.line_title, it.id) } ?: stringResource(R.string.nav_lines)

    AppScreen(
        modifier = modifier,
        topBar = { AppTopBar(title, onBack = onBack, backContentDescription = stringResource(R.string.cd_back)) },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            when (state) {
                LineDetailUiState.Loading -> SkeletonList(stringResource(R.string.loading))
                is LineDetailUiState.Error -> ErrorState(
                    title = stringResource(R.string.error_title),
                    message = errorMessage(state.error),
                    retryLabel = stringResource(R.string.retry),
                    onRetry = onRetry,
                )
                is LineDetailUiState.Content -> {
                    FreshnessIndicator(state.lastUpdatedMillis, state.isOffline)
                    if (line != null) {
                        AppText(
                            line.localizedName(preferGreek),
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                            TextEmphasis.Secondary,
                        )
                    }
                    if (state.routes.isEmpty()) {
                        EmptyState(stringResource(R.string.line_routes_empty), icon = HopwiseIcons.Lines)
                        return@Column
                    }
                    SectionHeader(stringResource(R.string.line_directions))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 16.dp),
                    ) {
                        state.routes.forEach { route ->
                            AppChoiceChip(
                                text = route.localizedName(preferGreek),
                                selected = route.code == state.selectedRouteCode,
                                onClick = { onSelectRoute(route.code) },
                            )
                        }
                    }
                    when (val stops = state.stops) {
                        RouteStopsState.Loading -> SkeletonList(stringResource(R.string.loading))
                        is RouteStopsState.Error -> ErrorState(
                            title = stringResource(R.string.error_title),
                            message = errorMessage(stops.error),
                            retryLabel = stringResource(R.string.retry),
                            onRetry = onRetry,
                        )
                        RouteStopsState.Empty -> EmptyState(stringResource(R.string.line_stops_empty))
                        is RouteStopsState.Content -> LazyColumn(Modifier.fillMaxSize()) {
                            itemsIndexed(stops.stops, key = { index, stop -> "$index-${stop.code}" }) { index, stop ->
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
            }
        }
    }
}
