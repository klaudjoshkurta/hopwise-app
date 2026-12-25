package com.klaudjoshkurta.hopwise.ui.marker

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.domain.model.DEFAULT_MARKER_COLOR
import com.klaudjoshkurta.hopwise.ui.theme.HopwiseTheme
import com.klaudjoshkurta.hopwise.ui.theme.InkBlack

@Composable
internal fun MarkerPin(
    name: String,
    icon: String,
    modifier: Modifier = Modifier,
    color: Color = Color(DEFAULT_MARKER_COLOR),
    openTodoCount: Int = 0,
    isDropTarget: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val openSummary = if (openTodoCount > 0) {
        pluralStringResource(R.plurals.marker_open_todos, openTodoCount, openTodoCount)
    } else {
        null
    }
    val pinScale by animateFloatAsState(
        targetValue = if (isDropTarget) 1.18f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 450f),
        label = "markerDropScale",
    )
    val dropRingColor = MaterialTheme.colorScheme.primary
    val clickModifier = if (onClick != null) {
        Modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {
                contentDescription = if (openSummary != null) "$name, $openSummary" else name
            }
    } else {
        Modifier
    }
    Column(
        modifier
            .then(clickModifier)
            .graphicsLayer {
                scaleX = pinScale
                scaleY = pinScale
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            color = if (isDropTarget) dropRingColor else Color.White,
            shape = MaterialTheme.shapes.small,
            shadowElevation = if (isDropTarget) 6.dp else 3.dp,
        ) {
            Text(
                text = name,
                modifier = Modifier
                    .widthIn(max = 180.dp)
                    .padding(horizontal = 10.dp, vertical = HopwiseTheme.spacing.xs),
                color = if (isDropTarget) MaterialTheme.colorScheme.onPrimary else InkBlack,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(1.dp))
        Box(contentAlignment = Alignment.Center) {
            if (isDropTarget) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .background(dropRingColor.copy(alpha = 0.22f), CircleShape)
                        .border(2.5.dp, dropRingColor, CircleShape),
                )
            }
            MarkerStickerIcon(
                icon = icon,
                stickerColor = color,
                iconSize = 30.dp,
                borderWidth = 5.5.dp,
                shadowBlur = 2.dp,
            )
            if (openTodoCount > 0) {
                OpenTodoBadge(
                    count = openTodoCount,
                    modifier = Modifier.align(Alignment.TopEnd),
                )
            }
        }
    }
}

@Composable
private fun OpenTodoBadge(count: Int, modifier: Modifier = Modifier) {
    val label = if (count > 99) "99+" else count.toString()
    Surface(
        color = InkBlack,
        shape = CircleShape,
        shadowElevation = 2.dp,
        modifier = modifier
            .defaultMinSize(minWidth = 20.dp, minHeight = 20.dp)
            .border(1.5.dp, Color.White, CircleShape)
            .clearAndSetSemantics {},
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
        ) {
            Text(
                text = label,
                color = Color.White,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
        }
    }
}
