package com.klaudjoshkurta.hopwise.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.designsystem.component.AppBottomSheet
import com.klaudjoshkurta.hopwise.designsystem.component.AppMapButton
import com.klaudjoshkurta.hopwise.designsystem.component.AppMapHint
import com.klaudjoshkurta.hopwise.designsystem.icon.HopwiseIcons
import com.klaudjoshkurta.hopwise.ui.map.HopwiseMap

/** The start screen: an edge-to-edge map of bus stops with the app's entry points in the bottom-right corner. */
@Composable
fun HomeScreen(
    onOpenSearch: () -> Unit,
    onOpenLines: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenStop: (stopCode: String) -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HomeContent(
        state = state,
        onOpenSearch = onOpenSearch,
        onOpenLines = onOpenLines,
        onOpenSettings = onOpenSettings,
        onOpenStop = onOpenStop,
        onDismissStop = viewModel::onSheetDismissed,
        onToggleFavorite = viewModel::onToggleFavorite,
        onRetry = viewModel::onRetry,
        map = {
            HopwiseMap(
                selectedStop = state.stopSheet?.mapStop,
                onBusStopClick = viewModel::onBusStopClick,
                onZoomChanged = viewModel::onZoomChanged,
                modifier = Modifier.fillMaxSize(),
            )
        },
    )
}

/** [map] is a slot so tests and screenshots can swap the native MapView for a placeholder. */
@Composable
fun HomeContent(
    state: HomeUiState,
    onOpenSearch: () -> Unit,
    onOpenLines: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenStop: (stopCode: String) -> Unit,
    onDismissStop: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    map: @Composable () -> Unit,
) {
    Box(modifier.fillMaxSize()) {
        map()

        if (state.zoomInToSeeStops) {
            AppMapHint(
                text = stringResource(R.string.map_zoom_in_hint),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(16.dp),
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AppMapButton(HopwiseIcons.Search, stringResource(R.string.nav_search), onOpenSearch)
            AppMapButton(HopwiseIcons.Lines, stringResource(R.string.nav_lines), onOpenLines)
            AppMapButton(HopwiseIcons.Settings, stringResource(R.string.nav_settings), onOpenSettings)
        }

        state.stopSheet?.let { sheet ->
            AppBottomSheet(onDismiss = onDismissStop) {
                StopSheetContent(
                    state = sheet,
                    onToggleFavorite = onToggleFavorite,
                    onRetry = onRetry,
                    onOpenStop = onOpenStop,
                )
            }
        }
    }
}
