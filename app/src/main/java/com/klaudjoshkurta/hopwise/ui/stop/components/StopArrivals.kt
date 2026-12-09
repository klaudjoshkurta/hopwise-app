package com.klaudjoshkurta.hopwise.ui.stop.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.designsystem.component.AppDivider
import com.klaudjoshkurta.hopwise.designsystem.component.AppText
import com.klaudjoshkurta.hopwise.designsystem.component.ArrivalRow
import com.klaudjoshkurta.hopwise.designsystem.component.EmptyState
import com.klaudjoshkurta.hopwise.designsystem.component.ErrorState
import com.klaudjoshkurta.hopwise.designsystem.component.SectionHeader
import com.klaudjoshkurta.hopwise.designsystem.component.SkeletonList
import com.klaudjoshkurta.hopwise.designsystem.component.TextEmphasis
import com.klaudjoshkurta.hopwise.designsystem.icon.HopwiseIcons
import com.klaudjoshkurta.hopwise.ui.common.FreshnessIndicator
import com.klaudjoshkurta.hopwise.ui.common.arrivalContentDescription
import com.klaudjoshkurta.hopwise.ui.common.errorMessage
import com.klaudjoshkurta.hopwise.ui.common.minutesText
import com.klaudjoshkurta.hopwise.ui.common.preferGreekNames
import com.klaudjoshkurta.hopwise.ui.stop.StopUiState

/**
 * A stop's code, freshness and upcoming arrivals, or its loading and error states. Shared by the
 * full stop screen and the stop sheet on Home; [contentPadding] lets the sheet clear the
 * navigation bar.
 */
@Composable
fun StopArrivals(
    state: StopUiState,
    onRetry: () -> Unit,
    onOpenLine: (lineCode: String) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val preferGreek = preferGreekNames()
    Column(modifier.fillMaxSize()) {
        when (state) {
            is StopUiState.Loading -> SkeletonList(loadingDescription = stringResource(R.string.loading))
            is StopUiState.Error -> ErrorState(
                title = stringResource(R.string.error_title),
                message = errorMessage(state.error),
                retryLabel = stringResource(R.string.retry),
                onRetry = onRetry,
            )
            is StopUiState.Content -> {
                FreshnessIndicator(lastUpdatedMillis = state.lastUpdatedMillis, isOffline = state.isOffline)
                LazyColumn(Modifier.fillMaxSize(), contentPadding = contentPadding) {
                    item {
                        AppText(
                            text = stringResource(R.string.stop_code, state.stopCode),
                            emphasis = TextEmphasis.Secondary,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        )
                    }
                    if (state.refreshError != null) {
                        item { AppText(errorMessage(state.refreshError), Modifier.padding(16.dp), TextEmphasis.Secondary) }
                    }
                    item { SectionHeader(stringResource(R.string.arrivals_header)) }
                    if (state.isEmpty) {
                        item {
                            EmptyState(
                                title = stringResource(R.string.arrivals_empty_title),
                                message = stringResource(R.string.arrivals_empty_body),
                                icon = HopwiseIcons.Lines,
                            )
                        }
                    }
                    items(state.arrivals) { arrival ->
                        val lineCode = arrival.lineCode
                        ArrivalRow(
                            lineId = arrival.lineId,
                            direction = arrival.localizedRouteName(preferGreek),
                            minutesText = minutesText(arrival.minutesUntilArrival),
                            contentDescription = arrivalContentDescription(arrival, preferGreek),
                            onClick = lineCode?.let { { onOpenLine(it) } },
                        )
                        AppDivider()
                    }
                }
            }
        }
    }
}
