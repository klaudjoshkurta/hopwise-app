package com.klaudjoshkurta.hopwise.ui.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.designsystem.component.AppButton
import com.klaudjoshkurta.hopwise.designsystem.component.AppDivider
import com.klaudjoshkurta.hopwise.designsystem.component.AppText
import com.klaudjoshkurta.hopwise.designsystem.component.ArrivalRow
import com.klaudjoshkurta.hopwise.designsystem.component.ErrorState
import com.klaudjoshkurta.hopwise.designsystem.component.FavoriteToggle
import com.klaudjoshkurta.hopwise.designsystem.component.SectionHeader
import com.klaudjoshkurta.hopwise.designsystem.component.SkeletonList
import com.klaudjoshkurta.hopwise.designsystem.component.TextEmphasis
import com.klaudjoshkurta.hopwise.designsystem.icon.HopwiseIcons
import com.klaudjoshkurta.hopwise.ui.common.FreshnessIndicator
import com.klaudjoshkurta.hopwise.ui.common.arrivalContentDescription
import com.klaudjoshkurta.hopwise.ui.common.errorMessage
import com.klaudjoshkurta.hopwise.ui.common.minutesText
import com.klaudjoshkurta.hopwise.ui.common.preferGreekNames
import com.klaudjoshkurta.hopwise.ui.stopdetail.StopDetailUiState

/** How many arrivals the sheet lists; the stop screen has the full list. */
const val STOP_SHEET_MAX_ARRIVALS = 4

/**
 * Content of the sheet for a tapped stop. While the OASA stop is being looked up it shows the
 * OpenStreetMap name; once matched: OASA name, code, favorite toggle, the next few arrivals
 * (refreshed live while the sheet is open) and a button to the full stop screen.
 */
@Composable
fun StopSheetContent(
    state: StopSheetState,
    onToggleFavorite: () -> Unit,
    onRetry: () -> Unit,
    onOpenStop: (stopCode: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val preferGreek = preferGreekNames()
    val stop = (state as? StopSheetState.Found)?.stop
    val title = (stop as? StopDetailUiState.Content)?.stop?.localizedName(preferGreek)
        ?: state.mapStop.localizedName(preferGreek)
        ?: stop?.let { stringResource(R.string.stop_fallback_title, it.stopCode) }
        ?: stringResource(R.string.stop_sheet_unnamed)

    Column(modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 16.dp, end = 4.dp)) {
            Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                AppText(title, Modifier.semantics { heading() }, TextEmphasis.Title)
                if (stop != null) {
                    AppText(stringResource(R.string.stop_code, stop.stopCode), emphasis = TextEmphasis.Secondary)
                }
            }
            if (stop is StopDetailUiState.Content) {
                FavoriteToggle(
                    isFavorite = stop.isFavorite,
                    onToggle = onToggleFavorite,
                    addDescription = stringResource(R.string.favorite_add),
                    removeDescription = stringResource(R.string.favorite_remove),
                )
            }
        }

        when (state) {
            is StopSheetState.Resolving -> SkeletonList(stringResource(R.string.loading), rows = 3)
            is StopSheetState.NotFound -> AppText(
                stringResource(R.string.stop_sheet_not_found),
                Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                TextEmphasis.Secondary,
            )
            is StopSheetState.Failed -> ErrorState(
                title = stringResource(R.string.error_title),
                message = errorMessage(state.error),
                retryLabel = stringResource(R.string.retry),
                onRetry = onRetry,
            )
            is StopSheetState.Found -> StopArrivals(state.stop, onRetry)
        }

        if (stop != null) {
            AppButton(
                text = stringResource(R.string.stop_sheet_open),
                onClick = { onOpenStop(stop.stopCode) },
                icon = HopwiseIcons.Lines,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 16.dp),
            )
        }
    }
}

@Composable
private fun StopArrivals(state: StopDetailUiState, onRetry: () -> Unit) {
    val preferGreek = preferGreekNames()
    when (state) {
        is StopDetailUiState.Loading -> SkeletonList(stringResource(R.string.loading), rows = 3)
        is StopDetailUiState.Error -> ErrorState(
            title = stringResource(R.string.error_title),
            message = errorMessage(state.error),
            retryLabel = stringResource(R.string.retry),
            onRetry = onRetry,
        )
        is StopDetailUiState.Content -> {
            FreshnessIndicator(state.lastUpdatedMillis, isOffline = state.isOffline)
            if (state.refreshError != null) {
                AppText(errorMessage(state.refreshError), Modifier.padding(horizontal = 16.dp), TextEmphasis.Secondary)
            }
            SectionHeader(stringResource(R.string.arrivals_header))
            if (state.isEmpty) {
                AppText(
                    stringResource(R.string.arrivals_empty_body),
                    Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    TextEmphasis.Secondary,
                )
            }
            state.arrivals.take(STOP_SHEET_MAX_ARRIVALS).forEach { arrival ->
                ArrivalRow(
                    lineId = arrival.lineId,
                    direction = arrival.localizedRouteName(preferGreek),
                    minutesText = minutesText(arrival.minutesUntilArrival),
                    contentDescription = arrivalContentDescription(arrival, preferGreek),
                )
                AppDivider()
            }
        }
    }
}
