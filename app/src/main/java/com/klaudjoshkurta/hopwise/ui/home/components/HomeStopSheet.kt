package com.klaudjoshkurta.hopwise.ui.home.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.ui.stop.StopUiState
import com.klaudjoshkurta.hopwise.ui.stop.StopViewModel
import com.klaudjoshkurta.hopwise.ui.stop.components.StopArrivals
import com.klaudjoshkurta.hopwise.ui.stop.components.StopCommunitySection
import com.klaudjoshkurta.hopwise.ui.stop.components.StopHeader
import com.klaudjoshkurta.hopwise.ui.stop.components.StopHeaderAction
import com.klaudjoshkurta.hopwise.ui.stop.components.StopHeaderActions
import com.klaudjoshkurta.hopwise.ui.stop.components.StopReportSheet
import com.klaudjoshkurta.hopwise.utils.preferGreekNames

/**
 * A stop's arrivals inside the Home sheet, in place of the nearby list: the same header,
 * community info and arrivals as the full stop screen, with a close button added to the header.
 */
@Composable
fun HomeStopSheet(
    stopCode: String,
    onClose: () -> Unit,
    onOpenLine: (lineCode: String) -> Unit,
    onDirections: (GeoPoint) -> Unit,
    modifier: Modifier = Modifier,
    // Keyed apart from the full stop screen's ViewModel for the same stop.
    viewModel: StopViewModel = hiltViewModel<StopViewModel, StopViewModel.Factory>(
        key = "sheet-$stopCode",
        creationCallback = { factory -> factory.create(stopCode) },
    ),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val communityState by viewModel.communityState.collectAsStateWithLifecycle()
    val content = state as? StopUiState.Content

    Column(modifier.fillMaxSize()) {
        StopHeader(
            title = content?.stop?.localizedName(preferGreekNames()) ?: stringResource(R.string.stop_fallback_title, stopCode),
            stopCode = stopCode,
            lastUpdatedMillis = content?.lastUpdatedMillis?.takeUnless { content.isOffline },
            topPadding = 8.dp,
        ) {
            StopHeaderActions(
                isFavorite = content?.isFavorite,
                onToggleFavorite = viewModel::onToggleFavorite,
                onDirections = content?.stop?.location?.let { location -> { onDirections(location) } },
            )
            StopHeaderAction(
                icon = R.drawable.ic_x,
                contentDescription = stringResource(R.string.cd_close),
                onClick = onClose,
            )
        }
        StopArrivals(
            state = state,
            onRetry = viewModel::onRetry,
            onOpenLine = onOpenLine,
            contentPadding = PaddingValues(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 16.dp),
            header = {
                StopCommunitySection(
                    state = communityState,
                    isStopOffline = content?.isOffline == true,
                    onOpenReportSheet = { viewModel.onOpenReportSheet() },
                    onOpenAlerts = { viewModel.onOpenReportSheet(scrollToAlerts = true) },
                    onRetry = viewModel::onRetryCommunity,
                )
            },
        )
    }

    if (communityState.sheetOpen) {
        StopReportSheet(
            state = communityState,
            onDismiss = viewModel::onDismissReportSheet,
            onVoteAmenity = viewModel::onVoteAmenity,
            onSubmitIssue = viewModel::onSubmitIssue,
            onReactToAlert = viewModel::onReactToAlert,
            onMessageShown = viewModel::onCommunityMessageShown,
        )
    }
}
