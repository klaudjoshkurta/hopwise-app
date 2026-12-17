package com.klaudjoshkurta.hopwise.ui.stop.components

import androidx.compose.foundation.layout.Column
import com.klaudjoshkurta.hopwise.domain.model.DepartureSource
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.common.components.DashedDivider
import com.klaudjoshkurta.hopwise.ui.common.components.EmptyState
import com.klaudjoshkurta.hopwise.ui.common.components.ErrorState
import com.klaudjoshkurta.hopwise.ui.common.components.OfflineBanner
import com.klaudjoshkurta.hopwise.ui.common.components.SkeletonList
import com.klaudjoshkurta.hopwise.ui.common.components.WithCurrentTime
import com.klaudjoshkurta.hopwise.ui.stop.StopUiState
import com.klaudjoshkurta.hopwise.utils.agoText
import com.klaudjoshkurta.hopwise.utils.errorMessage

/**
 * A stop's upcoming arrivals as [StopArrivalRow]s with dashed dividers, or its loading, error and
 * empty states. An offline banner sits on top when the latest refresh had no connection. Shared by
 * the stop screen and the stop sheet on Home; [contentPadding] lets the list clear the navigation
 * bar.
 */
@Composable
fun StopArrivals(
    state: StopUiState,
    onRetry: () -> Unit,
    onOpenLine: (lineCode: String) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    header: (@Composable () -> Unit)? = null,
) {
    Column(modifier.fillMaxSize()) {
        when (state) {
            is StopUiState.Loading -> {
                header?.invoke()
                SkeletonList(stringResource(R.string.loading), rows = 3)
            }
            is StopUiState.Error -> {
                header?.invoke()
                ErrorState(
                    title = stringResource(R.string.error_title),
                    message = errorMessage(state.error),
                    retryLabel = stringResource(R.string.retry),
                    onRetry = onRetry,
                )
            }
            is StopUiState.Content -> {
                val offlineSince = state.lastUpdatedMillis
                if (state.isOffline && offlineSince != null) {
                    WithCurrentTime { now ->
                        OfflineBanner(stringResource(R.string.offline_updated_ago, agoText(offlineSince, now)))
                    }
                } else if (state.isOffline) {
                    OfflineBanner(stringResource(R.string.offline_no_data))
                }
                LazyColumn(Modifier.fillMaxSize(), contentPadding = contentPadding) {
                    if (header != null) {
                        item(key = "header") { header() }
                    }
                    state.refreshError?.let { error ->
                        item {
                            Text(
                                text = errorMessage(error),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                            )
                        }
                    }
                    if (state.isEmpty) {
                        item {
                            EmptyState(
                                title = stringResource(R.string.arrivals_empty_title),
                                message = stringResource(R.string.arrivals_empty_body),
                                icon = R.drawable.ic_bus,
                            )
                        }
                    }
                    if (state.arrivals.any { it.source == DepartureSource.SCHEDULED }) {
                        item {
                            val locale = LocalConfiguration.current.locales[0]
                            val month = state.validFrom?.let {
                                runCatching { LocalDate.parse(it).format(DateTimeFormatter.ofPattern("MMM yyyy", locale)) }
                                    .getOrNull()
                            }.orEmpty()
                            Text(
                                text = stringResource(R.string.schedule_info, month),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                            )
                        }
                    }
                    itemsIndexed(state.arrivals) { index, arrival ->
                        if (index > 0) DashedDivider(inset = 24.dp)
                        val lineCode = arrival.arrival.lineCode
                        StopArrivalRow(departure = arrival, onClick = lineCode?.let { { onOpenLine(it) } })
                    }
                }
            }
        }
    }
}
