package com.klaudjoshkurta.hopwise.ui.stop

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.designsystem.component.AppScreen
import com.klaudjoshkurta.hopwise.designsystem.component.AppTopBar
import com.klaudjoshkurta.hopwise.designsystem.component.FavoriteToggle
import com.klaudjoshkurta.hopwise.ui.common.preferGreekNames
import com.klaudjoshkurta.hopwise.ui.stop.components.StopArrivals

/**
 * One stop full screen (opened from search, a line or a deep link): its name with a favourite
 * toggle in the top bar, then its live arrivals. Tapping an arrival opens that line.
 */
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
    // The stop's name once known, else "Stop <code>".
    val title = (state as? StopUiState.Content)?.stop?.localizedName(preferGreekNames())
        ?: stringResource(R.string.stop_fallback_title, state.stopCode)

    AppScreen(
        modifier = modifier,
        topBar = {
            AppTopBar(
                title = title,
                onBack = onBack,
                backContentDescription = stringResource(R.string.cd_back),
                actions = {
                    (state as? StopUiState.Content)?.let { content ->
                        FavoriteToggle(
                            isFavorite = content.isFavorite,
                            onToggle = viewModel::onToggleFavorite,
                            addDescription = stringResource(R.string.favorite_add),
                            removeDescription = stringResource(R.string.favorite_remove),
                        )
                    }
                },
            )
        },
    ) { padding ->
        StopArrivals(
            state = state,
            onRetry = viewModel::onRetry,
            onOpenLine = onOpenLine,
            modifier = Modifier.padding(padding),
        )
    }
}
