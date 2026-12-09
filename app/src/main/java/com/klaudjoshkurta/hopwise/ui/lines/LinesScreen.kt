package com.klaudjoshkurta.hopwise.ui.lines

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.designsystem.component.AppDivider
import com.klaudjoshkurta.hopwise.designsystem.component.AppScreen
import com.klaudjoshkurta.hopwise.designsystem.component.AppTopBar
import com.klaudjoshkurta.hopwise.designsystem.component.EmptyState
import com.klaudjoshkurta.hopwise.designsystem.component.ErrorState
import com.klaudjoshkurta.hopwise.designsystem.component.LineBadge
import com.klaudjoshkurta.hopwise.designsystem.component.SkeletonList
import com.klaudjoshkurta.hopwise.designsystem.component.StopListItem
import com.klaudjoshkurta.hopwise.designsystem.icon.HopwiseIcons
import com.klaudjoshkurta.hopwise.ui.common.FreshnessIndicator
import com.klaudjoshkurta.hopwise.ui.common.errorMessage
import com.klaudjoshkurta.hopwise.ui.common.preferGreekNames

@Composable
fun LinesScreen(
    onOpenLine: (String) -> Unit,
    onBack: (() -> Unit)? = null,
    viewModel: LinesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LinesContent(state, onOpenLine, viewModel::onRetry, onBack = onBack)
}

@Composable
fun LinesContent(
    state: LinesUiState,
    onOpenLine: (String) -> Unit,
    onRetry: () -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val preferGreek = preferGreekNames()
    AppScreen(modifier = modifier, topBar = {
        AppTopBar(stringResource(R.string.nav_lines), onBack = onBack, backContentDescription = stringResource(R.string.cd_back))
    }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            when (state) {
                LinesUiState.Loading -> SkeletonList(stringResource(R.string.loading))
                is LinesUiState.Error -> ErrorState(
                    title = stringResource(R.string.error_title),
                    message = errorMessage(state.error),
                    retryLabel = stringResource(R.string.retry),
                    onRetry = onRetry,
                )
                LinesUiState.Empty -> EmptyState(stringResource(R.string.lines_empty), icon = HopwiseIcons.Lines)
                is LinesUiState.Content -> {
                    FreshnessIndicator(state.lastUpdatedMillis, state.isOffline)
                    LazyColumn(Modifier.fillMaxSize()) {
                        items(state.lines, key = { it.code }) { line ->
                            val name = line.localizedName(preferGreek)
                            val description = stringResource(R.string.cd_line, line.id, name)
                            StopListItem(
                                title = name,
                                leading = { LineBadge(line.id) },
                                onClick = { onOpenLine(line.code) },
                                modifier = Modifier.clearAndSetSemantics { contentDescription = description },
                            )
                            AppDivider()
                        }
                    }
                }
            }
        }
    }
}
