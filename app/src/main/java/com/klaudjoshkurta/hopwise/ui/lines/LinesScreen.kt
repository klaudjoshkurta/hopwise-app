package com.klaudjoshkurta.hopwise.ui.lines

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.common.components.EmptyState
import com.klaudjoshkurta.hopwise.ui.common.components.ErrorState
import com.klaudjoshkurta.hopwise.ui.common.components.SkeletonList
import com.klaudjoshkurta.hopwise.ui.common.components.FreshnessIndicator
import com.klaudjoshkurta.hopwise.utils.errorMessage
import com.klaudjoshkurta.hopwise.ui.lines.components.LinesFilterField
import com.klaudjoshkurta.hopwise.ui.lines.components.LinesList

/**
 * Every OASA line: a large title with the line count that shrinks into the bar as you scroll, a
 * filter field, then the grouped list with its jump-to-group chips (see [LinesList]).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinesScreen(
    onOpenLine: (lineCode: String) -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    viewModel: LinesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    // The bar stays the same white whether or not the list is scrolled under it.
    val white = TopAppBarDefaults.largeTopAppBarColors(
        containerColor = MaterialTheme.colorScheme.surface,
        scrolledContainerColor = MaterialTheme.colorScheme.surface,
    )

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            LargeTopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.nav_lines),
                            modifier = Modifier.semantics { heading() },
                        )
                        (state as? LinesUiState.Content)?.let { content ->
                            Text(
                                text = pluralStringResource(R.plurals.lines_count, content.lines.size, content.lines.size),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(painterResource(R.drawable.ic_arrow_left), contentDescription = stringResource(R.string.cd_back))
                        }
                    }
                },
                colors = white,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            when (val current = state) {
                LinesUiState.Loading -> SkeletonList(stringResource(R.string.loading))
                is LinesUiState.Error -> ErrorState(
                    title = stringResource(R.string.error_title),
                    message = errorMessage(current.error),
                    retryLabel = stringResource(R.string.retry),
                    onRetry = viewModel::onRetry,
                )
                LinesUiState.Empty -> EmptyState(stringResource(R.string.lines_empty), icon = R.drawable.ic_bus)
                is LinesUiState.Content -> {
                    FreshnessIndicator(current.lastUpdatedMillis, current.isOffline)
                    LinesFilterField(
                        query = query,
                        onQueryChange = { query = it },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                    LinesList(lines = current.lines, query = query, onOpenLine = onOpenLine)
                }
            }
        }
    }
}
