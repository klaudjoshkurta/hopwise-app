package com.klaudjoshkurta.hopwise.ui.home.components

import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.SavedMarker
import com.klaudjoshkurta.hopwise.ui.common.components.DashedDivider
import com.klaudjoshkurta.hopwise.ui.common.components.HopwiseButton
import com.klaudjoshkurta.hopwise.ui.common.components.HopwiseChip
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
 * Shows the marker's sticker icon, name, distance/coordinates, quick actions (directions, edit,
 * delete), arrival reminder toggle (reflecting real runtime permission state), and todos.
 */
@OptIn(ExperimentalLayoutApi::class)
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
    val doneCount = marker.todos.count { it.done }

    Column(modifier.fillMaxSize()) {
        MarkerSheetHeader(
            marker = marker,
            distanceMeters = distanceMeters,
            doneCount = doneCount,
            onClose = onClose,
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = spacing.xl, end = spacing.lg, bottom = 14.dp),
        ) {
            HopwiseChip(
                icon = R.drawable.ic_directions,
                label = stringResource(R.string.place_directions),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                onClick = { onDirections(markerPoint) },
            )
            HopwiseChip(
                icon = R.drawable.ic_pencil,
                label = stringResource(R.string.marker_edit_action),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                onClick = onEdit,
            )
            HopwiseChip(
                icon = R.drawable.ic_trash,
                label = stringResource(R.string.marker_delete_confirm),
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                onClick = { confirmDelete = true },
            )
        }

        ArrivalReminderRow(
            checked = reminderEffectivelyActive,
            radiusMeters = marker.radiusMeters,
            onToggle = onToggleReminder,
        )

        if (marker.todos.isEmpty()) {
            HopwiseEmptyState(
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
                    Icon(painterResource(R.drawable.ic_plus), contentDescription = null, modifier = Modifier.size(16.dp))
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MarkerSheetHeader(
    marker: SavedMarker,
    distanceMeters: Int?,
    doneCount: Int,
    onClose: () -> Unit,
) {
    val spacing = HopwiseTheme.spacing
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = spacing.lg, top = spacing.sm, bottom = 10.dp),
    ) {
        HopwiseStickerIcon(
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
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                HopwisePill(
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
        Spacer(Modifier.width(spacing.sm))
        MarkerSheetHeaderAction(
            icon = R.drawable.ic_x,
            contentDescription = stringResource(R.string.cd_close),
            onClick = onClose,
        )
    }
}

@Composable
private fun ArrivalReminderRow(
    checked: Boolean,
    radiusMeters: Int,
    onToggle: (Boolean) -> Unit,
) {
    val spacing = HopwiseTheme.spacing
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.xl)
            .padding(bottom = 14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(
                    value = checked,
                    role = Role.Switch,
                    onValueChange = onToggle,
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_bell),
                contentDescription = null,
                tint = if (checked) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(spacing.md))
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.reminder_toggle_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.reminder_toggle_subtitle, radiusMeters),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(spacing.md))
            Switch(
                checked = checked,
                onCheckedChange = null,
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
