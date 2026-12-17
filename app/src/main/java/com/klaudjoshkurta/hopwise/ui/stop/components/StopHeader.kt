package com.klaudjoshkurta.hopwise.ui.stop.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.common.components.Pill
import com.klaudjoshkurta.hopwise.ui.common.components.WithCurrentTime

/**
 * A stop's name, its code in a pill and how fresh the arrivals are, with round [actions] (see
 * [StopHeaderAction]) on the right. Used by the stop screen and the stop sheet on Home.
 * [lastUpdatedMillis] is null to hide the freshness line (nothing loaded yet, or offline, where
 * the offline banner says it instead).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StopHeader(
    title: String,
    stopCode: String,
    lastUpdatedMillis: Long?,
    modifier: Modifier = Modifier,
    topPadding: Dp = 24.dp,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        verticalAlignment = Alignment.Top,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 16.dp, top = topPadding, bottom = 16.dp),
    ) {
        Column(Modifier.weight(1f).padding(top = 2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(6.dp))
            // Wraps the freshness text under the code when both don't fit (longer Greek labels, big fonts).
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Pill(text = stringResource(R.string.stop_code, stopCode))
                if (lastUpdatedMillis != null) {
                    WithCurrentTime { now ->
                        Text(
                            text = stringResource(R.string.live_age, (now - lastUpdatedMillis).coerceAtLeast(0) / 1000),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.align(Alignment.CenterVertically),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.size(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), content = actions)
    }
}

/** A 40dp round button on a soft grey disc, for [StopHeader]'s actions. */
@Composable
fun StopHeaderAction(
    @DrawableRes icon: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.size(40.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(icon),
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** The directions and favourite actions every stop header shows (when the stop is known). */
@Composable
fun StopHeaderActions(
    isFavorite: Boolean?,
    onToggleFavorite: () -> Unit,
    onDirections: (() -> Unit)?,
) {
    if (onDirections != null) {
        StopHeaderAction(
            icon = R.drawable.ic_directions,
            contentDescription = stringResource(R.string.stop_directions),
            tint = MaterialTheme.colorScheme.primary,
            onClick = onDirections,
        )
    }
    if (isFavorite != null) {
        StopHeaderAction(
            icon = if (isFavorite) R.drawable.ic_favorite else R.drawable.ic_favorite_outline,
            contentDescription = stringResource(if (isFavorite) R.string.favorite_remove else R.string.favorite_add),
            tint = if (isFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface,
            onClick = onToggleFavorite,
        )
    }
}
