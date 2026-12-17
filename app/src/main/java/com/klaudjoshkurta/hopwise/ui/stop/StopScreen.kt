package com.klaudjoshkurta.hopwise.ui.stop

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.stop.components.StopArrivals
import com.klaudjoshkurta.hopwise.ui.stop.components.StopCommunitySection
import com.klaudjoshkurta.hopwise.ui.stop.components.StopHeader
import com.klaudjoshkurta.hopwise.ui.stop.components.StopHeaderActions
import com.klaudjoshkurta.hopwise.ui.stop.components.StopReportSheet
import com.klaudjoshkurta.hopwise.utils.openWalkingDirections
import com.klaudjoshkurta.hopwise.utils.preferGreekNames

/**
 * One stop full screen (opened from search, a line or a deep link). It looks like the stop sheet
 * on Home: a header with the stop's name, code, freshness, and directions and favourite buttons,
 * then community stop info and live arrivals. A plain bar above holds only the back button.
 * Tapping an arrival opens that line.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StopScreen(
    stopCode: String,
    onBack: () -> Unit,
    onOpenLine: (lineCode: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: StopViewModel = hiltViewModel<StopViewModel, StopViewModel.Factory>(
        key = stopCode,
        creationCallback = { factory -> factory.create(stopCode) },
    ),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val communityState by viewModel.communityState.collectAsStateWithLifecycle()
    val content = state as? StopUiState.Content
    val context = LocalContext.current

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
            StopHeader(
                title = content?.stop?.localizedName(preferGreekNames())
                    ?: stringResource(R.string.stop_fallback_title, state.stopCode),
                stopCode = state.stopCode,
                lastUpdatedMillis = content?.lastUpdatedMillis?.takeUnless { content.isOffline },
            ) {
                StopHeaderActions(
                    isFavorite = content?.isFavorite,
                    onToggleFavorite = viewModel::onToggleFavorite,
                    onDirections = content?.stop?.location?.let { location -> { context.openWalkingDirections(location) } },
                )
            }
            StopCommunitySection(
                state = communityState,
                isStopOffline = content?.isOffline == true,
                onOpenReportSheet = { viewModel.onOpenReportSheet() },
                onOpenAlerts = { viewModel.onOpenReportSheet(scrollToAlerts = true) },
                onRetry = viewModel::onRetryCommunity,
            )
            StopArrivals(
                state = state,
                onRetry = viewModel::onRetry,
                onOpenLine = onOpenLine,
                contentPadding = PaddingValues(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 16.dp),
            )
        }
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
