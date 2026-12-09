package com.klaudjoshkurta.hopwise.ui.line

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.common.components.EmptyState
import com.klaudjoshkurta.hopwise.ui.common.components.ErrorState
import com.klaudjoshkurta.hopwise.ui.common.components.FreshnessIndicator
import com.klaudjoshkurta.hopwise.ui.common.components.SkeletonList
import com.klaudjoshkurta.hopwise.ui.line.components.LineDirection
import com.klaudjoshkurta.hopwise.ui.line.components.LineHeader
import com.klaudjoshkurta.hopwise.ui.line.components.LineStops
import com.klaudjoshkurta.hopwise.utils.errorMessage
import com.klaudjoshkurta.hopwise.utils.preferGreekNames

/**
 * One line: a header with the line number on a large block and the line's name, a card with the
 * direction being shown and a button to switch it, then that direction's stops as a timeline.
 * Tapping a stop opens it. A plain bar above holds only the back button, like the stop screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LineScreen(
    lineCode: String,
    onBack: () -> Unit,
    onOpenStop: (stopCode: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LineViewModel = hiltViewModel<LineViewModel, LineViewModel.Factory>(
        key = lineCode,
        creationCallback = { factory -> factory.create(lineCode) },
    ),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = { Text("") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_left), contentDescription = stringResource(R.string.cd_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(top = padding.calculateTopPadding())
                .fillMaxSize(),
        ) {
            when (val current = state) {
                LineUiState.Loading -> SkeletonList(stringResource(R.string.loading))
                is LineUiState.Error -> ErrorState(
                    title = stringResource(R.string.error_title),
                    message = errorMessage(current.error),
                    retryLabel = stringResource(R.string.retry),
                    onRetry = viewModel::onRetry,
                )
                is LineUiState.Content -> {
                    val preferGreek = preferGreekNames()
                    val line = current.line
                    val stopsCount = (current.stops as? RouteStopsState.Content)?.stops?.size
                    LineHeader(
                        // Until the line itself is cached, leave the number out and name it after the
                        // selected direction: the internal line code means nothing to riders.
                        lineId = line?.id,
                        name = line?.localizedName(preferGreek)
                            ?: current.routes.firstOrNull { it.code == current.selectedRouteCode }?.localizedName(preferGreek)
                            ?: stringResource(R.string.line_title),
                        stopsCount = stopsCount?.let { pluralStringResource(R.plurals.line_stops_count, it, it) },
                    )
                    FreshnessIndicator(current.lastUpdatedMillis, current.isOffline)
                    if (current.routes.isEmpty()) {
                        EmptyState(stringResource(R.string.line_routes_empty), icon = R.drawable.ic_bus)
                    } else {
                        LineDirection(
                            routes = current.routes,
                            selectedRouteCode = current.selectedRouteCode,
                            onSelectRoute = viewModel::onSelectRoute,
                        )
                        Spacer(Modifier.height(8.dp))
                        LineStops(
                            state = current.stops,
                            onOpenStop = onOpenStop,
                            onRetry = viewModel::onRetry,
                            contentPadding = PaddingValues(
                                top = 8.dp,
                                bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 16.dp,
                            ),
                        )
                    }
                }
            }
        }
    }
}
