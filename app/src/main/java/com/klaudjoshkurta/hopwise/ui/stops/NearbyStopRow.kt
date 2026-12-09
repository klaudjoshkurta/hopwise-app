package com.klaudjoshkurta.hopwise.ui.stops

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.designsystem.icon.HopwiseIcons
import com.klaudjoshkurta.hopwise.domain.model.Arrival
import com.klaudjoshkurta.hopwise.ui.common.arrivalContentDescription
import com.klaudjoshkurta.hopwise.ui.common.minutesText
import com.klaudjoshkurta.hopwise.ui.common.preferGreekNames

/** How many upcoming arrivals each nearby stop shows. */
private const val ARRIVALS_PER_ROW = 2

/**
 * A nearby stop: bus icon, name, distance, favourite and directions buttons, then its next
 * arrivals. [arrivals] is null while the stop's first refresh is still on its way.
 */
@Composable
fun NearbyStopRow(
    name: String,
    distance: String?,
    arrivals: List<Arrival>?,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDirections: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick, role = Role.Button)
            .height(IntrinsicSize.Min)
            .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 12.dp),
    ) {
        // Bus icon with a thin line running down beside the arrivals.
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .width(24.dp)
                .fillMaxHeight(),
        ) {
            Box(Modifier.height(48.dp), contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(HopwiseIcons.Lines),
                    contentDescription = null,
                    tint = muted,
                    modifier = Modifier.size(22.dp),
                )
            }
            Box(
                Modifier
                    .width(1.dp)
                    .weight(1f)
                    .background(MaterialTheme.colorScheme.outlineVariant),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(48.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (distance != null) {
                        Spacer(Modifier.width(8.dp))
                        Pill(text = distance)
                    }
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        painter = painterResource(if (isFavorite) HopwiseIcons.Heart else HopwiseIcons.HeartOutline),
                        contentDescription = stringResource(
                            if (isFavorite) R.string.favorite_remove else R.string.favorite_add,
                        ),
                        tint = if (isFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (onDirections != null) {
                    IconButton(onClick = onDirections) {
                        Icon(
                            painter = painterResource(HopwiseIcons.Directions),
                            contentDescription = stringResource(R.string.stop_directions),
                            tint = accent,
                        )
                    }
                }
            }
            NearbyArrivals(arrivals)
        }
    }
}

@Composable
private fun NearbyArrivals(arrivals: List<Arrival>?) {
    if (arrivals == null) return
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    if (arrivals.isEmpty()) {
        Text(
            text = stringResource(R.string.arrivals_empty_title),
            style = MaterialTheme.typography.bodyMedium,
            color = muted,
        )
        return
    }
    val preferGreek = preferGreekNames()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(end = 12.dp)) {
        arrivals.sortedBy { it.minutesUntilArrival }.take(ARRIVALS_PER_ROW).forEach { arrival ->
            val description = arrivalContentDescription(arrival, preferGreek)
            Row(Modifier.clearAndSetSemantics { contentDescription = description }) {
                RouteWithLineBadge(
                    route = arrival.localizedRouteName(preferGreek).orEmpty(),
                    lineId = arrival.lineId,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = minutesText(arrival.minutesUntilArrival),
                    style = MaterialTheme.typography.bodyMedium,
                    color = muted,
                )
            }
        }
    }
}

/** The route name with the line number in a small pill at the end, wrapping with the text. */
@Composable
private fun RouteWithLineBadge(route: String, lineId: String?, modifier: Modifier = Modifier) {
    val badgeStyle = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
    val measurer = rememberTextMeasurer()
    val text = buildAnnotatedString {
        append(route)
        if (lineId != null) {
            append("  ")
            appendInlineContent(LINE_BADGE_ID, lineId)
        }
    }
    val inline = if (lineId == null) {
        emptyMap()
    } else {
        val textWidth = measurer.measure(lineId, badgeStyle).size.width
        val density = LocalDensity.current
        val badgeWidth = with(density) { (textWidth.toDp() + 14.dp).toSp() }
        val badgeHeight = with(density) { 20.dp.toSp() }
        mapOf(
            LINE_BADGE_ID to InlineTextContent(
                Placeholder(badgeWidth, badgeHeight, PlaceholderVerticalAlign.TextCenter),
            ) { Pill(text = lineId, modifier = Modifier.fillMaxSize()) },
        )
    }
    Text(
        text = text,
        inlineContent = inline,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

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

private const val LINE_BADGE_ID = "lineBadge"
