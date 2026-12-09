package com.klaudjoshkurta.hopwise.ui.lines.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.domain.model.Line
import com.klaudjoshkurta.hopwise.ui.common.components.DashedDivider
import com.klaudjoshkurta.hopwise.ui.common.components.EmptyState
import com.klaudjoshkurta.hopwise.ui.common.components.LineRow
import com.klaudjoshkurta.hopwise.utils.SearchNormalizer
import com.klaudjoshkurta.hopwise.utils.preferGreekNames
import kotlinx.coroutines.launch

/**
 * All lines, grouped (0–99, 100–199, …, then by letter for lines like Α1 or Χ95) under sticky
 * headers. A row of chips above jumps to a group; typing a [query] narrows the list to lines whose
 * number starts with it or whose name contains it, in Greek or Latin letters.
 */
@Composable
fun LinesList(
    lines: List<Line>,
    query: String,
    onOpenLine: (lineCode: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val preferGreek = preferGreekNames()
    val filtered = remember(lines, query) { lines.matching(query) }
    val groups = remember(filtered) { filtered.groupBy { lineGroup(it.id) } }
    // Each group is one header followed by its rows: where each header sits in the list.
    val headerIndices = remember(groups) {
        var index = 0
        groups.mapValues { (_, groupLines) -> index.also { index += 1 + groupLines.size } }
    }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val currentGroup by remember(headerIndices) {
        derivedStateOf {
            headerIndices.entries.lastOrNull { it.value <= listState.firstVisibleItemIndex }?.key
        }
    }

    Column(modifier.fillMaxSize()) {
        if (groups.size > 1) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                modifier = Modifier.padding(vertical = 8.dp),
            ) {
                items(groups.keys.toList(), key = { it }) { group ->
                    FilterChip(
                        selected = group == currentGroup,
                        onClick = { scope.launch { listState.animateScrollToItem(headerIndices.getValue(group)) } },
                        label = { Text(group) },
                    )
                }
            }
        }
        if (filtered.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.search_no_results, query),
                icon = R.drawable.ic_bus,
            )
            return@Column
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            groups.forEach { (group, groupLines) ->
                stickyHeader(key = "header-$group") {
                    Text(
                        text = group,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                            .semantics { heading() },
                    )
                }
                itemsIndexed(groupLines, key = { _, line -> line.code }) { index, line ->
                    if (index > 0) DashedDivider(inset = 20.dp)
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
}

/** Lines whose number starts with [query] or whose Greek or English name contains it. */
private fun List<Line>.matching(query: String): List<Line> {
    if (query.isBlank()) return this
    val lineQuery = SearchNormalizer.normalizeLineId(query)
    val nameQuery = SearchNormalizer.normalize(query)
    return filter { line ->
        (lineQuery.isNotEmpty() && SearchNormalizer.normalizeLineId(line.id).startsWith(lineQuery)) ||
            (nameQuery.isNotEmpty() && SearchNormalizer.searchKey(line.nameGreek, line.nameEnglish).contains(nameQuery))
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
