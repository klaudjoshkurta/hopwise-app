package com.klaudjoshkurta.hopwise.ui.lines

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.designsystem.component.EmptyState
import com.klaudjoshkurta.hopwise.designsystem.component.ErrorState
import com.klaudjoshkurta.hopwise.designsystem.component.SkeletonList
import com.klaudjoshkurta.hopwise.designsystem.icon.HopwiseIcons
import com.klaudjoshkurta.hopwise.domain.model.Line
import com.klaudjoshkurta.hopwise.ui.common.FreshnessIndicator
import com.klaudjoshkurta.hopwise.ui.common.errorMessage
import com.klaudjoshkurta.hopwise.ui.common.preferGreekNames
import com.klaudjoshkurta.hopwise.ui.stops.DashedDivider
import com.klaudjoshkurta.hopwise.ui.stops.LineRow
import com.klaudjoshkurta.hopwise.ui.stops.ListSectionHeader

@Composable
fun LinesScreen(
    onOpenLine: (String) -> Unit,
    onBack: (() -> Unit)? = null,
    viewModel: LinesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LinesContent(state, onOpenLine, viewModel::onRetry, onBack = onBack)
}

/**
 * All lines, in the nearby-list style: number pills in a column with the names beside them and
 * dashed dividers between rows. Lines are grouped (0–99, 100–199, …, then by letter for lines like
 * Α1 or Χ95) under sticky headers, and the large title shrinks into the bar as you scroll.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinesContent(
    state: LinesUiState,
    onOpenLine: (String) -> Unit,
    onRetry: () -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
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
                        if (state is LinesUiState.Content) {
                            Text(
                                text = pluralStringResource(R.plurals.lines_count, state.lines.size, state.lines.size),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(painterResource(HopwiseIcons.ArrowLeft), contentDescription = stringResource(R.string.cd_back))
                        }
                    }
                },
                colors = white,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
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
                    LinesList(state.lines, onOpenLine)
                }
            }
        }
    }
}

@Composable
private fun LinesList(lines: List<Line>, onOpenLine: (String) -> Unit) {
    val preferGreek = preferGreekNames()
    val groups = remember(lines) { lines.groupBy { lineGroup(it.id) } }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        groups.forEach { (group, groupLines) ->
            stickyHeader(key = "header-$group") {
                ListSectionHeader(
                    title = group,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface),
                )
            }
            itemsIndexed(groupLines, key = { _, line -> line.code }) { index, line ->
                if (index > 0) DashedDivider()
                val name = line.localizedName(preferGreek)
                val description = stringResource(R.string.cd_line, line.id, name)
                LineRow(
                    lineId = line.id,
                    name = name,
                    onClick = { onOpenLine(line.code) },
                    modifier = Modifier.clearAndSetSemantics { contentDescription = description },
                )
            }
        }
    }
}

/**
 * The header a line sits under: its hundred for numbered lines ("040" → "0–99", "224" →
 * "200–299"), otherwise its leading letters ("Χ95" → "Χ", "Α1" → "Α").
 */
private fun lineGroup(lineId: String): String {
    val number = lineId.toIntOrNull()
    if (number != null) {
        val start = number / 100 * 100
        return "$start–${start + 99}"
    }
    return lineId.takeWhile { !it.isDigit() }.ifEmpty { lineId.take(1) }.uppercase()
}
