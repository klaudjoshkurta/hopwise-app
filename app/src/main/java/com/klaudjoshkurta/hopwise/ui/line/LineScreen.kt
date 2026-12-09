package com.klaudjoshkurta.hopwise.ui.line

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.designsystem.component.AppScreen
import com.klaudjoshkurta.hopwise.designsystem.component.AppText
import com.klaudjoshkurta.hopwise.designsystem.component.AppTopBar
import com.klaudjoshkurta.hopwise.designsystem.component.EmptyState
import com.klaudjoshkurta.hopwise.designsystem.component.ErrorState
import com.klaudjoshkurta.hopwise.designsystem.component.SectionHeader
import com.klaudjoshkurta.hopwise.designsystem.component.SkeletonList
import com.klaudjoshkurta.hopwise.designsystem.component.TextEmphasis
import com.klaudjoshkurta.hopwise.designsystem.icon.HopwiseIcons
import com.klaudjoshkurta.hopwise.ui.common.FreshnessIndicator
import com.klaudjoshkurta.hopwise.ui.common.errorMessage
import com.klaudjoshkurta.hopwise.ui.common.preferGreekNames
import com.klaudjoshkurta.hopwise.ui.line.components.LineRoutes
import com.klaudjoshkurta.hopwise.ui.line.components.LineStops

/**
 * One line: its number in the title and its full name underneath, a chip for each direction, and
 * the selected direction's stops in order. Tapping a stop opens it.
 */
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
    val line = (state as? LineUiState.Content)?.line
    // "Line 040" once the line is known, else the generic "Lines".
    val title = line?.let { stringResource(R.string.line_title, it.id) } ?: stringResource(R.string.nav_lines)

    AppScreen(
        modifier = modifier,
        topBar = { AppTopBar(title, onBack = onBack, backContentDescription = stringResource(R.string.cd_back)) },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            when (val current = state) {
                LineUiState.Loading -> SkeletonList(stringResource(R.string.loading))
                is LineUiState.Error -> ErrorState(
                    title = stringResource(R.string.error_title),
                    message = errorMessage(current.error),
                    retryLabel = stringResource(R.string.retry),
                    onRetry = viewModel::onRetry,
                )
                is LineUiState.Content -> {
                    FreshnessIndicator(current.lastUpdatedMillis, current.isOffline)
                    if (line != null) {
                        AppText(
                            line.localizedName(preferGreekNames()),
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                            TextEmphasis.Secondary,
                        )
                    }
                    if (current.routes.isEmpty()) {
                        EmptyState(stringResource(R.string.line_routes_empty), icon = HopwiseIcons.Lines)
                    } else {
                        SectionHeader(stringResource(R.string.line_directions))
                        LineRoutes(
                            routes = current.routes,
                            selectedRouteCode = current.selectedRouteCode,
                            onSelectRoute = viewModel::onSelectRoute,
                        )
                        LineStops(
                            state = current.stops,
                            onOpenStop = onOpenStop,
                            onRetry = viewModel::onRetry,
                        )
                    }
                }
            }
        }
    }
}
