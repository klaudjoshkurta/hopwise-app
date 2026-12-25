package com.klaudjoshkurta.hopwise.ui.common.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.theme.HopwiseTheme

/** Centered empty-state layout with an optional icon, supporting copy, and primary action. */
@Composable
fun HopwiseEmptyState(
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    @DrawableRes icon: Int? = null,
    action: (@Composable () -> Unit)? = null,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(HopwiseTheme.spacing.sm),
        modifier = modifier
            .fillMaxWidth()
            .padding(HopwiseTheme.spacing.xxl),
    ) {
        if (icon != null) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        if (message != null) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        action?.invoke()
    }
}

/** Pulsing placeholder rows shown while initial screen settings load. */
@Composable
fun SkeletonList(loadingDescription: String, modifier: Modifier = Modifier, rows: Int = 6) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "skeletonAlpha",
    )
    val spacing = HopwiseTheme.spacing
    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = loadingDescription },
    ) {
        repeat(rows) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = spacing.lg, vertical = spacing.md),
            ) {
                Box(
                    Modifier
                        .size(width = 48.dp, height = 28.dp)
                        .alpha(alpha)
                        .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.extraSmall),
                )
                Spacer(Modifier.width(spacing.md))
                Box(
                    Modifier
                        .weight(1f)
                        .height(16.dp)
                        .alpha(alpha)
                        .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.extraSmall),
                )
            }
        }
    }
}

@Preview(name = "Empty State Light")
@Composable
private fun HopwiseEmptyStateLightPreview() {
    HopwiseTheme(darkTheme = false) {
        HopwiseEmptyState(
            title = "No todos yet",
            message = "Add a todo to remember when you're at this place.",
            icon = R.drawable.ic_list_todo,
            action = { HopwiseButton(text = "Add first todo", onClick = {}, icon = R.drawable.ic_plus) },
        )
    }
}

@Preview(name = "Empty State Dark")
@Composable
private fun HopwiseEmptyStateDarkPreview() {
    HopwiseTheme(darkTheme = true) {
        HopwiseEmptyState(
            title = "No todos yet",
            message = "Add a todo to remember when you're at this place.",
            icon = R.drawable.ic_list_todo,
            action = { HopwiseButton(text = "Add first todo", onClick = {}, icon = R.drawable.ic_plus) },
        )
    }
}
