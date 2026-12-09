package com.klaudjoshkurta.hopwise.ui.common.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.designsystem.icon.HopwiseIcons

/*
 * List rows in the same style as the nearby list: a muted icon in a 24dp column on the left, the
 * name in titleMedium, small light-blue pills for codes and numbers, and dashed dividers between
 * rows (see [DashedDivider]). Shared by Home, Search, Lines, Menu and About.
 */

/** A stop: bus icon, name, and the stop code in a pill. */
@Composable
fun StopRow(
    name: String,
    code: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ListRow(onClick = onClick, modifier = modifier, leading = { RowIcon(HopwiseIcons.Lines) }) {
        Text(
            text = name,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        Spacer(Modifier.width(8.dp))
        Pill(text = code)
    }
}

/** A line: its number in a pill, aligned in a fixed column, then the line's name. */
@Composable
fun LineRow(
    lineId: String,
    name: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ListRow(onClick = onClick, modifier = modifier, leading = null) {
        Box(Modifier.widthIn(min = LineColumnWidth), contentAlignment = Alignment.CenterStart) {
            Pill(text = lineId)
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = name,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

/** A small section heading with an optional action on the right, e.g. "Recent · Clear". */
@Composable
fun ListSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp)
            .padding(start = 16.dp, end = 4.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) { Text(actionLabel) }
        }
    }
}

@Composable
private fun ListRow(
    onClick: () -> Unit,
    leading: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick, role = Role.Button)
            .heightIn(min = 56.dp)
            .padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
    ) {
        if (leading != null) {
            Box(Modifier.width(24.dp), contentAlignment = Alignment.Center) { leading() }
            Spacer(Modifier.width(12.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f), content = content)
        Spacer(Modifier.width(8.dp))
        Icon(
            painter = painterResource(HopwiseIcons.ChevronRight),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun RowIcon(icon: Int) {
    Icon(
        painter = painterResource(icon),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(22.dp),
    )
}

/** Wide enough for the longest line numbers ("A10", "X95", "040") so names line up. */
private val LineColumnWidth = 48.dp

/** A small light-blue pill, used for the distance and the line number. */
@Composable
fun Pill(text: String, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), RoundedCornerShape(50))
            .padding(horizontal = 7.dp, vertical = 2.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
        )
    }
}

/**
 * A dashed line between list rows. By default it is 1dp and inset 16dp from both edges; pass
 * [inset] = 0.dp for an edge-to-edge line.
 */
@Composable
fun DashedDivider(
    modifier: Modifier = Modifier,
    thickness: Dp = 1.dp,
    inset: Dp = 16.dp,
) {
    val color = MaterialTheme.colorScheme.outlineVariant
    Canvas(
        modifier
            .fillMaxWidth()
            .padding(horizontal = inset)
            .height(thickness),
    ) {
        // Dashes grow with the line: 4dp at 1dp thick, 6dp at 2dp.
        val dash = maxOf(4.dp.toPx(), thickness.toPx() * 3)
        drawLine(
            color = color,
            start = Offset(0f, size.height / 2),
            end = Offset(size.width, size.height / 2),
            strokeWidth = thickness.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash)),
        )
    }
}
