package com.klaudjoshkurta.hopwise.ui.home.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.MarkerTodo
import com.klaudjoshkurta.hopwise.domain.model.SavedMarker
import com.klaudjoshkurta.hopwise.ui.common.components.AppButton
import com.klaudjoshkurta.hopwise.ui.common.components.DashedDivider
import com.klaudjoshkurta.hopwise.ui.common.components.EmptyState
import com.klaudjoshkurta.hopwise.ui.common.components.Pill
import com.klaudjoshkurta.hopwise.ui.marker.MarkerStickerIcon
import com.klaudjoshkurta.hopwise.utils.distanceText
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Details and location-based todos for a tapped [SavedMarker] inside the Home bottom sheet.
 * Shows the marker's sticker icon, name, distance/coordinates, quick actions (directions, edit,
 * delete), and its todos (or a button to add the first todo when none exist yet).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeMarkerSheet(
    marker: SavedMarker,
    userLocation: GeoPoint?,
    onClose: () -> Unit,
    onDirections: (GeoPoint) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAddTodo: () -> Unit,
    onToggleTodo: (todoId: String) -> Unit,
    onDeleteTodo: (todoId: String) -> Unit,
    onToggleReminder: (enabled: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var confirmDelete by rememberSaveable(marker.id) { mutableStateOf(false) }
    val markerPoint = GeoPoint(marker.latitude, marker.longitude)
    val distanceMeters = userLocation?.distanceTo(markerPoint)?.roundToInt()
    val doneCount = marker.todos.count { it.done }

    Column(modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 16.dp, top = 8.dp, bottom = 10.dp),
        ) {
            MarkerStickerIcon(
                icon = marker.icon,
                stickerColor = Color(marker.color),
                iconSize = 26.dp,
                borderWidth = 4.5.dp,
                shadowBlur = 2.dp,
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f).padding(top = 2.dp)) {
                Text(
                    text = marker.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Pill(
                        text = distanceMeters?.let { distanceText(it) }
                            ?: "%.4f, %.4f".format(Locale.ROOT, marker.latitude, marker.longitude),
                    )
                    if (marker.todos.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.marker_todos_progress, doneCount, marker.todos.size),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.align(Alignment.CenterVertically),
                        )
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            MarkerSheetHeaderAction(
                icon = R.drawable.ic_x,
                contentDescription = stringResource(R.string.cd_close),
                onClick = onClose,
            )
        }

        // Quick actions: walking directions, edit place, and delete place.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 16.dp, bottom = 14.dp),
        ) {
            MarkerActionChip(
                icon = R.drawable.ic_directions,
                label = stringResource(R.string.place_directions),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                onClick = { onDirections(markerPoint) },
            )
            MarkerActionChip(
                icon = R.drawable.ic_pencil,
                label = stringResource(R.string.marker_edit_action),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                onClick = onEdit,
            )
            MarkerActionChip(
                icon = R.drawable.ic_trash,
                label = stringResource(R.string.marker_delete_confirm),
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                onClick = { confirmDelete = true },
            )
        }

        // Arrival reminder opt-in toggle.
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = marker.remindOnArrival,
                        role = Role.Switch,
                        onValueChange = onToggleReminder,
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_bell),
                    contentDescription = null,
                    tint = if (marker.remindOnArrival) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.reminder_toggle_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.reminder_toggle_subtitle, marker.radiusMeters),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = marker.remindOnArrival,
                    onCheckedChange = null,
                )
            }
        }

        if (marker.todos.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.marker_todos_empty_title),
                message = stringResource(R.string.marker_todos_empty_body),
                action = {
                    AppButton(
                        text = stringResource(R.string.marker_todos_add_first),
                        onClick = onAddTodo,
                        icon = R.drawable.ic_plus,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                },
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 16.dp, bottom = 8.dp),
            ) {
                Text(
                    text = stringResource(R.string.marker_todos_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                FilledTonalButton(
                    onClick = onAddTodo,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Icon(painterResource(R.drawable.ic_plus), contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.marker_todos_add))
                }
            }
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(
                    bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 16.dp,
                ),
            ) {
                itemsIndexed(marker.todos, key = { _, todo -> todo.id }) { index, todo ->
                    if (index > 0) DashedDivider()
                    MarkerTodoRow(
                        todo = todo,
                        onToggle = { onToggleTodo(todo.id) },
                        onDelete = { onDeleteTodo(todo.id) },
                    )
                }
            }
        }
    }

    if (confirmDelete) {
        val body = if (marker.todos.isEmpty()) {
            stringResource(R.string.marker_delete_body)
        } else {
            pluralStringResource(R.plurals.marker_delete_body_with_todos, marker.todos.size, marker.todos.size)
        }
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.marker_delete_title)) },
            text = { Text(body) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) {
                    Text(stringResource(R.string.marker_delete_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(stringResource(R.string.marker_cancel))
                }
            },
        )
    }
}

@Composable
private fun MarkerActionChip(
    @DrawableRes icon: Int,
    label: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun MarkerSheetHeaderAction(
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun MarkerTodoRow(
    todo: MarkerTodo,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    onAssignLocation: (() -> Unit)? = null,
) {
    val inkColor = MaterialTheme.colorScheme.primary
    val checkColor = MaterialTheme.colorScheme.onPrimary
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
            .padding(start = 24.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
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
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
            Text(
                text = todo.title,
                color = inkColor,
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp,
                letterSpacing = (-0.3).sp,
                lineHeight = 22.sp,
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 1f - 0.45f * fill),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (onAssignLocation != null) {
            IconButton(onClick = onAssignLocation, modifier = Modifier.size(36.dp)) {
                Icon(
                    painter = painterResource(R.drawable.ic_marker_map_pin),
                    contentDescription = stringResource(R.string.cd_assign_location),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
            Icon(
                painter = painterResource(R.drawable.ic_x),
                contentDescription = stringResource(R.string.cd_delete_todo),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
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
