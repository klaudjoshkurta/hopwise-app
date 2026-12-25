package com.klaudjoshkurta.hopwise.ui.common.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.theme.HopwiseTheme

/** A small tinted pill, used for distances and tags. */
@Composable
fun HopwisePill(text: String, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), CircleShape)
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
 * Shared rounded-pill chip used for quick actions (Directions, Edit, Delete) and selectable
 * attachment choices (General, Here, Search place).
 */
@Composable
fun HopwiseChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    selected: Boolean = false,
    containerColor: Color = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    },
    contentColor: Color = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    },
    border: BorderStroke? = if (selected) {
        BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
    } else {
        null
    },
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        border = border,
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = HopwiseTheme.spacing.md, vertical = HopwiseTheme.spacing.sm),
        ) {
            if (icon != null) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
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

@Preview(name = "Chips, Pill & Divider Light")
@Composable
private fun ListRowsLightPreview() {
    HopwiseTheme(darkTheme = false) {
        Column(
            verticalArrangement = Arrangement.spacedBy(HopwiseTheme.spacing.md),
            modifier = Modifier.padding(HopwiseTheme.spacing.lg),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(HopwiseTheme.spacing.sm)) {
                HopwisePill("250 m")
                HopwiseChip(label = "General", icon = R.drawable.ic_list_todo, selected = true, onClick = {})
                HopwiseChip(label = "Here", icon = R.drawable.ic_locate_fixed, onClick = {})
            }
            DashedDivider(inset = 0.dp)
        }
    }
}

@Preview(name = "Chips, Pill & Divider Dark")
@Composable
private fun ListRowsDarkPreview() {
    HopwiseTheme(darkTheme = true) {
        Column(
            verticalArrangement = Arrangement.spacedBy(HopwiseTheme.spacing.md),
            modifier = Modifier.padding(HopwiseTheme.spacing.lg),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(HopwiseTheme.spacing.sm)) {
                HopwisePill("250 m")
                HopwiseChip(label = "General", icon = R.drawable.ic_list_todo, selected = true, onClick = {})
                HopwiseChip(label = "Here", icon = R.drawable.ic_locate_fixed, onClick = {})
            }
            DashedDivider(inset = 0.dp)
        }
    }
}
