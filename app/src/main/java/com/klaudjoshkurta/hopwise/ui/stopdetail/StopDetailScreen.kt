package com.klaudjoshkurta.hopwise.ui.stopdetail

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import com.klaudjoshkurta.hopwise.designsystem.component.AppText
import com.klaudjoshkurta.hopwise.designsystem.component.AppTopBar
import com.klaudjoshkurta.hopwise.designsystem.component.ArrivalRow
import com.klaudjoshkurta.hopwise.designsystem.component.EmptyState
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.unit.dp

/** Stateful entry point: gets the ViewModel from Hilt and hands plain state to [StopDetailContent]. */
@Composable
fun StopDetailScreen(
    stopCode: String,
    onBack: () -> Unit,
    onOpenLine: (lineCode: String) -> Unit,
    viewModel: StopDetailViewModel = hiltViewModel<StopDetailViewModel, StopDetailViewModel.Factory>(
        key = stopCode,
        creationCallback = { factory -> factory.create(stopCode) },
    ),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    StopDetailContent(
        state = state,
        onBack = onBack,
        onToggleFavorite = viewModel::onToggleFavorite,
        onRetry = viewModel::onRetry,
        onOpenLine = onOpenLine,
    )
}

/** Stateless UI: easy to preview, screenshot and test, like a presentational component. */
@Composable
fun StopDetailContent(
    state: StopDetailUiState,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRetry: () -> Unit,
    onOpenLine: (lineCode: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val preferGreek = preferGreekNames()
    val title = (state as? StopDetailUiState.Content)?.stop?.localizedName(preferGreek)
        ?: stringResource(R.string.stop_fallback_title, state.stopCode)

    AppScreen(
        modifier = modifier,
        topBar = {
            AppTopBar(
                title = title,
                onBack = onBack,
                backContentDescription = stringResource(R.string.cd_back),
                actions = {
                    if (state is StopDetailUiState.Content) {
                        FavoriteToggle(
                            isFavorite = state.isFavorite,
                            onToggle = onToggleFavorite,
                            addDescription = stringResource(R.string.favorite_add),
                            removeDescription = stringResource(R.string.favorite_remove),
                        )
                    }
                },
            )
        },
    ) { padding ->
        StopDetailBody(
            state = state,
            onRetry = onRetry,
            onOpenLine = onOpenLine,
            modifier = Modifier.padding(padding),
        )
    }
}

/** Stop code, freshness and arrivals: shared by the full screen and the Home map's sheet. */
@Composable
fun StopDetailBody(
    state: StopDetailUiState,
    onRetry: () -> Unit,
    onOpenLine: (lineCode: String) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val preferGreek = preferGreekNames()
    Column(modifier.fillMaxSize()) {
            when (state) {
                is StopDetailUiState.Loading -> SkeletonList(loadingDescription = stringResource(R.string.loading))
                is StopDetailUiState.Error -> ErrorState(
                    title = stringResource(R.string.error_title),
                    message = errorMessage(state.error),
                    retryLabel = stringResource(R.string.retry),
                    onRetry = onRetry,
                )
                is StopDetailUiState.Content -> {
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
