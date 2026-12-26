package com.klaudjoshkurta.hopwise.ui.home.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.MarkerTodo
import com.klaudjoshkurta.hopwise.domain.model.SavedMarker
import com.klaudjoshkurta.hopwise.ui.common.components.DashedDivider
import com.klaudjoshkurta.hopwise.ui.common.components.HopwiseButton
import com.klaudjoshkurta.hopwise.ui.common.components.HopwiseDialog
import com.klaudjoshkurta.hopwise.ui.common.components.HopwiseEmptyState
import com.klaudjoshkurta.hopwise.ui.common.components.HopwisePill
import com.klaudjoshkurta.hopwise.ui.common.components.HopwiseStickerIcon
import com.klaudjoshkurta.hopwise.ui.theme.HopwiseTheme
import com.klaudjoshkurta.hopwise.utils.distanceText
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Details and location-based todos for a tapped [SavedMarker] inside the Home bottom sheet.
 * Keeps the sheet focused on the place identity and its checklist, tucking secondary place actions
 * (directions, arrival reminder, edit, delete) into a header overflow dropdown while keeping Add
 * todo directly accessible.
 */
@Composable
fun HomeMarkerSheet(
    marker: SavedMarker,
    userLocation: GeoPoint?,
    reminderEffectivelyActive: Boolean,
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
    val spacing = HopwiseTheme.spacing
    var confirmDelete by rememberSaveable(marker.id) { mutableStateOf(false) }
    val markerPoint = GeoPoint(marker.latitude, marker.longitude)
    val distanceMeters = userLocation?.distanceTo(markerPoint)?.roundToInt()

    Column(modifier.fillMaxSize()) {
        MarkerSheetHeader(
            marker = marker,
            distanceMeters = distanceMeters,
            reminderActive = reminderEffectivelyActive,
            onDirections = { onDirections(markerPoint) },
            onToggleReminder = onToggleReminder,
            onEdit = onEdit,
            onRequestDelete = { confirmDelete = true },
            onClose = onClose,
        )

        DashedDivider(
            inset = spacing.xl,
            modifier = Modifier.padding(top = spacing.xs, bottom = spacing.md),
        )

        if (marker.todos.isEmpty()) {
            HopwiseEmptyState(
                icon = R.drawable.ic_list_todo,
                title = stringResource(R.string.marker_todos_empty_title),
                message = stringResource(R.string.marker_todos_empty_body),
                action = {
                    HopwiseButton(
                        text = stringResource(R.string.marker_todos_add_first),
                        onClick = onAddTodo,
                        icon = R.drawable.ic_plus,
                        modifier = Modifier.padding(top = spacing.xs),
                    )
                },
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = spacing.xxl, end = spacing.lg, bottom = spacing.sm),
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
                    Icon(
                        painter = painterResource(R.drawable.ic_plus),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.marker_todos_add))
                }
            }
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(
                    bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + spacing.lg,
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
        HopwiseDialog(
            title = stringResource(R.string.marker_delete_title),
            body = body,
            confirmLabel = stringResource(R.string.marker_delete_confirm),
            dismissLabel = stringResource(R.string.marker_cancel),
            destructive = true,
            onConfirm = {
                confirmDelete = false
                onDelete()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun MarkerSheetHeader(
    marker: SavedMarker,
    distanceMeters: Int?,
    reminderActive: Boolean,
    onDirections: () -> Unit,
    onToggleReminder: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onRequestDelete: () -> Unit,
    onClose: () -> Unit,
) {
    val spacing = HopwiseTheme.spacing
    var menuExpanded by remember(marker.id) { mutableStateOf(false) }

    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = spacing.lg, top = spacing.sm, bottom = spacing.sm),
    ) {
        HopwiseStickerIcon(
            icon = marker.icon,
            stickerColor = Color(marker.color),
            iconSize = 26.dp,
            borderWidth = 4.5.dp,
            shadowBlur = 2.dp,
        )
        Spacer(Modifier.width(12.dp))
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
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                HopwisePill(
                    text = distanceMeters?.let { distanceText(it) }
                        ?: "%.4f, %.4f".format(Locale.ROOT, marker.latitude, marker.longitude),
                )
                if (reminderActive) {
                    ReminderActivePill(radiusMeters = marker.radiusMeters)
                }
            }
        }
        Spacer(Modifier.width(spacing.sm))
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
            Box {
                MarkerSheetHeaderAction(
                    icon = R.drawable.ic_more_vertical,
                    contentDescription = stringResource(R.string.cd_more_actions),
                    onClick = { menuExpanded = true },
                )
                MarkerActionsDropdownMenu(
                    expanded = menuExpanded,
                    reminderActive = reminderActive,
                    radiusMeters = marker.radiusMeters,
                    onDismiss = { menuExpanded = false },
                    onDirections = {
                        menuExpanded = false
                        onDirections()
                    },
                    onToggleReminder = { onToggleReminder(!reminderActive) },
                    onEdit = {
                        menuExpanded = false
                        onEdit()
                    },
                    onDelete = {
                        menuExpanded = false
                        onRequestDelete()
                    },
                )
            }
            MarkerSheetHeaderAction(
                icon = R.drawable.ic_x,
                contentDescription = stringResource(R.string.cd_close),
                onClick = onClose,
            )
        }
    }
}

@Composable
private fun MarkerActionsDropdownMenu(
    expanded: Boolean,
    reminderActive: Boolean,
    radiusMeters: Int,
    onDismiss: () -> Unit,
    onDirections: () -> Unit,
    onToggleReminder: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        containerColor = colors.surfaceContainerHigh,
    ) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.place_directions)) },
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_directions),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            },
            onClick = onDirections,
        )
        DropdownMenuItem(
            text = {
                Column {
                    Text(
                        text = stringResource(R.string.reminder_toggle_title),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        text = stringResource(R.string.reminder_menu_subtitle, radiusMeters),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            },
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_bell),
                    contentDescription = null,
                    tint = if (reminderActive) colors.primary else colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            },
            trailingIcon = {
                Switch(
                    checked = reminderActive,
                    onCheckedChange = null,
                    modifier = Modifier.scale(0.8f),
                )
            },
            onClick = onToggleReminder,
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.marker_edit_action)) },
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_pencil),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            },
            onClick = onEdit,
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
            onClick = onDelete,
        )
    }
}

@Composable
private fun ReminderActivePill(
    radiusMeters: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape)
            .padding(horizontal = 7.dp, vertical = 2.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_bell),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(12.dp),
        )
        Text(
            text = stringResource(R.string.reminder_active_badge, radiusMeters),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            maxLines = 1,
        )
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

@Preview(name = "Marker Sheet With Todos Light")
@Composable
private fun HomeMarkerSheetLightPreview() {
    HopwiseTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            HomeMarkerSheet(
                marker = SavedMarker(
                    id = "1",
                    name = "Coffee Shop",
                    latitude = 51.5125,
                    longitude = -0.1245,
                    icon = "coffee",
                    color = 0xFFFFD84D.toInt(),
                    remindOnArrival = true,
                    radiusMeters = 250,
                    todos = listOf(
                        MarkerTodo(id = "t1", title = "Oat milk", notes = "Barista edition", done = false),
                        MarkerTodo(id = "t2", title = "Espresso beans", notes = "", done = true),
                        MarkerTodo(id = "t3", title = "Croissants", notes = "", done = false),
                    ),
                ),
                userLocation = GeoPoint(51.5119, -0.1245),
                reminderEffectivelyActive = true,
                onClose = {},
                onDirections = {},
                onEdit = {},
                onDelete = {},
                onAddTodo = {},
                onToggleTodo = {},
                onDeleteTodo = {},
                onToggleReminder = {},
            )
        }
    }
}

@Preview(name = "Marker Sheet Empty Dark")
@Composable
private fun HomeMarkerSheetEmptyDarkPreview() {
    HopwiseTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            HomeMarkerSheet(
                marker = SavedMarker(
                    id = "2",
                    name = "Corner Bakery",
                    latitude = 51.5125,
                    longitude = -0.1245,
                    icon = "cake",
                    color = 0xFFFF8F70.toInt(),
                    remindOnArrival = false,
                    radiusMeters = 250,
                    todos = emptyList(),
                ),
                userLocation = GeoPoint(51.5119, -0.1245),
                reminderEffectivelyActive = false,
                onClose = {},
                onDirections = {},
                onEdit = {},
                onDelete = {},
                onAddTodo = {},
                onToggleTodo = {},
                onDeleteTodo = {},
                onToggleReminder = {},
            )
        }
    }
}
