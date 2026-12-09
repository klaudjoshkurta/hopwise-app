package com.klaudjoshkurta.hopwise.ui.stops

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.designsystem.component.AppIconButton
import com.klaudjoshkurta.hopwise.designsystem.component.FavoriteToggle
import com.klaudjoshkurta.hopwise.designsystem.icon.HopwiseIcons
import com.klaudjoshkurta.hopwise.ui.common.preferGreekNames
import com.klaudjoshkurta.hopwise.ui.stopdetail.StopDetailBody
import com.klaudjoshkurta.hopwise.ui.stopdetail.StopDetailUiState
import com.klaudjoshkurta.hopwise.ui.stopdetail.StopDetailViewModel

/** A stop's arrivals inside the Home sheet, in place of the nearby list. */
@Composable
fun StopDetailSheet(
    stopCode: String,
    onBack: () -> Unit,
    onOpenLine: (lineCode: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: StopDetailViewModel = hiltViewModel<StopDetailViewModel, StopDetailViewModel.Factory>(
        key = "sheet-$stopCode",
        creationCallback = { factory -> factory.create(stopCode) },
    ),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val title = (state as? StopDetailUiState.Content)?.stop?.localizedName(preferGreekNames())
        ?: stringResource(R.string.stop_fallback_title, stopCode)

    Column(modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
        ) {
            AppIconButton(
                icon = HopwiseIcons.Back,
                contentDescription = stringResource(R.string.cd_back),
                onClick = onBack,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            (state as? StopDetailUiState.Content)?.let { content ->
                FavoriteToggle(
                    isFavorite = content.isFavorite,
                    onToggle = viewModel::onToggleFavorite,
                    addDescription = stringResource(R.string.favorite_add),
                    removeDescription = stringResource(R.string.favorite_remove),
                )
            }
        }
        StopDetailBody(
            state = state,
            onRetry = viewModel::onRetry,
            onOpenLine = onOpenLine,
            contentPadding = WindowInsets.navigationBars.asPaddingValues(),
        )
    }
}
