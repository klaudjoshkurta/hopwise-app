package com.klaudjoshkurta.hopwise.ui.home.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.domain.model.MarkerTodo
import com.klaudjoshkurta.hopwise.ui.theme.HopwiseTheme

/** Interactive scribble-checklist todo row shared by [HomeMarkerSheet] and General Todos. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun MarkerTodoRow(
    todo: MarkerTodo,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    onAssignLocation: (() -> Unit)? = null,
) {
    val spacing = HopwiseTheme.spacing
    val colors = MaterialTheme.colorScheme
    val inkColor = colors.primary
    val checkColor = colors.onPrimary
    val target = if (todo.done) 1f else 0f
    val fill by animateFloatAsState(target, MaterialTheme.motionScheme.fastEffectsSpec(), label = "Box fill")
    val tick by animateFloatAsState(target, MaterialTheme.motionScheme.slowEffectsSpec(), label = "Check mark")
    val ink by animateFloatAsState(
        target,
        tween(if (todo.done) 730 else 420, easing = FastOutSlowInEasing),
        label = "Scribble",
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .toggleable(value = todo.done, role = Role.Checkbox, onValueChange = { onToggle() })
            .padding(start = spacing.xxl, end = spacing.md, top = spacing.md, bottom = spacing.md),
    ) {
        Spacer(
            Modifier.size(24.dp).drawWithCache {
                val radius = CornerRadius(7.dp.toPx())
                val outline = Stroke(2.dp.toPx())
                val mark = InkPath(
                    Path().apply {
                        moveTo(size.width * .29f, size.height * .51f)
                        lineTo(size.width * .45f, size.height * .67f)
                        lineTo(size.width * .71f, size.height * .37f)
                    },
                    2.4.dp.toPx(),
                )
                onDrawBehind {
                    drawRoundRect(inkColor, cornerRadius = radius, alpha = fill)
                    drawRoundRect(inkColor, cornerRadius = radius, style = outline)
                    mark.paint(this, checkColor, tick)
                }
            },
        )
        Spacer(Modifier.width(spacing.md))
        Column(Modifier.weight(1f)) {
            var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
            Text(
                text = todo.title,
                color = inkColor,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                onTextLayout = { layout = it },
                modifier = Modifier.drawWithCache {
                    val paths = layout?.let { text ->
                        List(text.lineCount) { line ->
                            InkPath(scribble(text, line), 3.dp.toPx())
                        }
                    }.orEmpty()
                    onDrawWithContent {
                        drawContent()
                        paths.forEachIndexed { index, path ->
                            path.paint(this, inkColor, (ink * paths.size - index).coerceIn(0f, 1f))
                        }
                    }
                },
            )
            if (todo.notes.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = todo.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant.copy(alpha = 1f - 0.45f * fill),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (onAssignLocation != null) {
            var menuExpanded by remember(todo.id) { mutableStateOf(false) }
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_more_vertical),
                        contentDescription = stringResource(R.string.cd_more_actions),
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    shape = MaterialTheme.shapes.large,
                    containerColor = colors.surfaceContainerHigh,
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.assign_location_title)) },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_marker_map_pin),
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onAssignLocation()
                        },
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = colors.outlineVariant,
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.marker_delete_confirm),
                                color = colors.error,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_trash),
                                contentDescription = null,
                                tint = colors.error,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        },
                    )
                }
            }
        } else {
            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                Icon(
                    painter = painterResource(R.drawable.ic_trash),
                    contentDescription = stringResource(R.string.cd_delete_todo),
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

// Size each scribble pass to the actual line bounds, even when the todo title wraps across lines.
private fun scribble(text: TextLayoutResult, line: Int): Path {
    val left = text.getLineLeft(line)
    val width = text.getLineRight(line) - left
    val top = text.getLineTop(line)
    val height = text.getLineBottom(line) - top
    fun x(fraction: Float) = left + fraction * width
    fun y(fraction: Float) = top + fraction * height
    return Path().apply {
        moveTo(x(0f), y(.45f))
        cubicTo(x(.24f), y(.06f), x(.42f), y(-.12f), x(.25f), y(.51f))
        cubicTo(x(.02f), y(1.34f), x(.68f), y(-.26f), x(.62f), y(.31f))
        cubicTo(x(.59f), y(.8f), x(.45f), y(1.25f), x(1f), y(.43f))
    }
}

private class InkPath(path: Path, width: Float) {
    private val measure = PathMeasure().apply { setPath(path, false) }
    private val segment = Path()
    private val pen = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round)

    fun paint(scope: DrawScope, color: Color, progress: Float) {
        if (progress <= 0f) return
        segment.reset()
        measure.getSegment(0f, measure.length * progress, segment, true)
        scope.drawPath(segment, color, style = pen)
    }
}

@Preview(name = "Todo Rows Light")
@Composable
private fun MarkerTodoRowLightPreview() {
    HopwiseTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            Column {
                MarkerTodoRow(
                    todo = MarkerTodo(id = "1", title = "Buy birthday card", notes = "For Maya's dinner on Friday"),
                    onToggle = {},
                    onDelete = {},
                    onAssignLocation = {},
                )
                MarkerTodoRow(
                    todo = MarkerTodo(id = "2", title = "Espresso beans", done = true),
                    onToggle = {},
                    onDelete = {},
                )
            }
        }
    }
}
