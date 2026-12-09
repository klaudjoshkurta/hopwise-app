package com.klaudjoshkurta.hopwise.ui.lines.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.domain.model.Line
import com.klaudjoshkurta.hopwise.ui.common.components.DashedDivider
import com.klaudjoshkurta.hopwise.ui.common.components.LineRow
import com.klaudjoshkurta.hopwise.ui.common.components.ListSectionHeader
import com.klaudjoshkurta.hopwise.ui.common.preferGreekNames

/**
 * All lines, in the nearby-list style: number pills in a column with the names beside them and
 * dashed dividers between rows. Lines are grouped (0–99, 100–199, …, then by letter for lines like
 * Α1 or Χ95) under sticky headers.
 */
@Composable
fun LinesList(lines: List<Line>, onOpenLine: (lineCode: String) -> Unit, modifier: Modifier = Modifier) {
    val preferGreek = preferGreekNames()
    val groups = remember(lines) { lines.groupBy { lineGroup(it.id) } }
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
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
