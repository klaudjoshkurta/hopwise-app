package com.klaudjoshkurta.hopwise.ui.home.components

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.MarkerTodo
import com.klaudjoshkurta.hopwise.domain.model.SavedMarker
import com.klaudjoshkurta.hopwise.ui.common.components.DashedDivider
import com.klaudjoshkurta.hopwise.ui.common.components.HopwiseIconButton
import com.klaudjoshkurta.hopwise.ui.common.components.HopwiseOutlinedButton
import com.klaudjoshkurta.hopwise.ui.common.components.HopwisePill
import com.klaudjoshkurta.hopwise.ui.common.components.HopwiseStickerIcon
import com.klaudjoshkurta.hopwise.ui.theme.HopwiseTheme
import com.klaudjoshkurta.hopwise.ui.theme.StickerCoral
import com.klaudjoshkurta.hopwise.ui.theme.StickerGreen
import com.klaudjoshkurta.hopwise.ui.theme.StickerPink
import com.klaudjoshkurta.hopwise.ui.theme.StickerSkyBlue
import com.klaudjoshkurta.hopwise.ui.theme.StickerYellow
import com.klaudjoshkurta.hopwise.utils.distanceText
import kotlin.math.roundToInt

private data class MarkerWithDistance(
    val marker: SavedMarker,
    val distanceMeters: Int?,
)

private data class PlaceStarter(
    @param:StringRes val nameRes: Int,
    val icon: String,
    val color: Color,
)

private val placeStarters = listOf(
    PlaceStarter(R.string.starter_place_home, "house", StickerSkyBlue),
    PlaceStarter(R.string.starter_place_work, "briefcase", StickerYellow),
    PlaceStarter(R.string.starter_place_supermarket, "shopping-bag", StickerGreen),
    PlaceStarter(R.string.starter_place_pharmacy, "pill", StickerCoral),
    PlaceStarter(R.string.starter_place_coffee, "coffee", StickerPink),
)

/**
 * The Home sheet in list mode: a pinned pill-shaped header with the user's avatar and name on the
 * left (opens the menu) and the New Todo (`+`) button on the right, followed by all saved places
 * sorted nearest first when location is known.
 */
@Composable
fun HomePlacesSheet(
    markers: List<SavedMarker>,
    userLocation: GeoPoint?,
    hasLocationPermission: Boolean,
    locationPermanentlyDenied: Boolean,
    userName: String,
    avatarId: String?,
    activeTodoCount: Int,
    onOpenMarker: (SavedMarker) -> Unit,
    onAddTodo: () -> Unit,
    onAddPlace: () -> Unit,
    onAddStarterPlace: (name: String, icon: String, color: Int) -> Unit,
    onUseLocation: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenMenu: () -> Unit,
    unassignedTodos: List<MarkerTodo> = emptyList(),
    draggingTodoId: String? = null,
    hoveredDropMarkerId: String? = null,
    onToggleUnassignedTodo: (todoId: String) -> Unit = {},
    onStartDragTodo: (todo: MarkerTodo, startPositionInRoot: Offset) -> Unit = { _, _ -> },
    onDragTodo: (delta: Offset) -> Unit = {},
    onEndDragTodo: () -> Unit = {},
    onCancelDragTodo: () -> Unit = {},
    onPlaceRowBoundsChanged: (markerId: String, boundsInRoot: Rect?) -> Unit = { _, _ -> },
) {
    val spacing = HopwiseTheme.spacing
    Column(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
        HomePlacesHeaderPill(
            userName = userName,
            avatarId = avatarId,
            activeTodoCount = activeTodoCount,
            onOpenMenu = onOpenMenu,
            onAddTodo = onAddTodo,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(horizontal = spacing.xl, vertical = spacing.xs)
                .padding(bottom = spacing.sm),
        )
        LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
            if (unassignedTodos.isNotEmpty()) {
                item(key = "unassigned_todos") {
                    UnassignedTodosStrip(
                        todos = unassignedTodos,
                        canDragToPlace = markers.isNotEmpty(),
                        draggingTodoId = draggingTodoId,
                        onToggleTodo = onToggleUnassignedTodo,
                        onStartDragTodo = onStartDragTodo,
                        onDragTodo = onDragTodo,
                        onEndDragTodo = onEndDragTodo,
                        onCancelDragTodo = onCancelDragTodo,
                    )
                    if (markers.isNotEmpty()) DashedDivider()
                }
            }
            placesSection(
                markers = markers,
                userLocation = userLocation,
                hasLocationPermission = hasLocationPermission,
                locationPermanentlyDenied = locationPermanentlyDenied,
                hoveredDropMarkerId = hoveredDropMarkerId,
                onOpenMarker = onOpenMarker,
                onAddPlace = onAddPlace,
                onAddStarterPlace = onAddStarterPlace,
                onUseLocation = onUseLocation,
                onOpenAppSettings = onOpenAppSettings,
                onPlaceRowBoundsChanged = onPlaceRowBoundsChanged,
            )
            item { Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars)) }
        }
    }
}

private fun LazyListScope.placesSection(
    markers: List<SavedMarker>,
    userLocation: GeoPoint?,
    hasLocationPermission: Boolean,
    locationPermanentlyDenied: Boolean,
    hoveredDropMarkerId: String?,
    onOpenMarker: (SavedMarker) -> Unit,
    onAddPlace: () -> Unit,
    onAddStarterPlace: (name: String, icon: String, color: Int) -> Unit,
    onUseLocation: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onPlaceRowBoundsChanged: (markerId: String, boundsInRoot: Rect?) -> Unit,
) {
    if (markers.isEmpty()) {
        item(key = "empty_places") {
            EmptyPlacesContent(
                hasLocationPermission = hasLocationPermission,
                locationPermanentlyDenied = locationPermanentlyDenied,
                onAddPlace = onAddPlace,
                onAddStarterPlace = onAddStarterPlace,
                onUseLocation = onUseLocation,
                onOpenAppSettings = onOpenAppSettings,
            )
        }
        return
    }

    val ordered = markers
        .map { marker ->
            val meters = userLocation?.distanceTo(GeoPoint(marker.latitude, marker.longitude))?.roundToInt()
            MarkerWithDistance(marker, meters)
        }
        .let { list -> if (userLocation != null) list.sortedBy { it.distanceMeters ?: Int.MAX_VALUE } else list }

    itemsIndexed(ordered, key = { _, item -> "place-${item.marker.id}" }) { index, item ->
        if (index > 0) DashedDivider()
        DisposableEffect(item.marker.id) {
            onDispose { onPlaceRowBoundsChanged(item.marker.id, null) }
        }
        HomePlaceRow(
            marker = item.marker,
            distanceMeters = item.distanceMeters,
            isDropTarget = item.marker.id == hoveredDropMarkerId,
            onClick = { onOpenMarker(item.marker) },
            modifier = Modifier.onGloballyPositioned { coords ->
                onPlaceRowBoundsChanged(item.marker.id, coords.boundsInRoot())
            },
        )
    }
}

@Composable
private fun EmptyPlacesContent(
    hasLocationPermission: Boolean,
    locationPermanentlyDenied: Boolean,
    onAddPlace: () -> Unit,
    onAddStarterPlace: (name: String, icon: String, color: Int) -> Unit,
    onUseLocation: () -> Unit,
    onOpenAppSettings: () -> Unit,
) {
    val spacing = HopwiseTheme.spacing
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = spacing.md, bottom = spacing.xl),
    ) {
        StickerCluster()
        Spacer(Modifier.height(spacing.md))
        Text(
            text = stringResource(R.string.places_empty_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = spacing.xl),
        )
        Spacer(Modifier.height(spacing.xs))
        Text(
            text = stringResource(R.string.places_empty_body),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = spacing.xxl),
        )

        Spacer(Modifier.height(spacing.lg))

        LazyRow(
            contentPadding = PaddingValues(horizontal = spacing.xl),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            item(key = "new_place") {
                NewPlaceChip(onClick = onAddPlace)
            }
            items(placeStarters, key = { it.icon }) { starter ->
                val name = stringResource(starter.nameRes)
                PlaceStarterChip(
                    name = name,
                    icon = starter.icon,
                    color = starter.color,
                    onClick = { onAddStarterPlace(name, starter.icon, starter.color.toArgb()) },
                )
            }
        }

        if (!hasLocationPermission) {
            Spacer(Modifier.height(spacing.lg))
            HopwiseOutlinedButton(
                text = stringResource(
                    if (locationPermanentlyDenied) R.string.location_open_settings else R.string.location_use_my_location,
                ),
                onClick = if (locationPermanentlyDenied) onOpenAppSettings else onUseLocation,
            )
        }
    }
}

@Composable
private fun StickerCluster(modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.width(104.dp).height(54.dp),
    ) {
        HopwiseStickerIcon(
            icon = "star",
            stickerColor = StickerYellow,
            iconSize = 22.dp,
            borderWidth = 4.dp,
            shadowBlur = 1.5.dp,
            modifier = Modifier
                .offset(x = (-28).dp, y = 4.dp)
                .graphicsLayer { rotationZ = -12f },
        )
        HopwiseStickerIcon(
            icon = "heart",
            stickerColor = StickerPink,
            iconSize = 22.dp,
            borderWidth = 4.dp,
            shadowBlur = 1.5.dp,
            modifier = Modifier
                .offset(x = 28.dp, y = 4.dp)
                .graphicsLayer { rotationZ = 12f },
        )
        HopwiseStickerIcon(
            icon = "map-pin",
            stickerColor = StickerSkyBlue,
            iconSize = 26.dp,
            borderWidth = 4.5.dp,
            shadowBlur = 2.dp,
            modifier = Modifier.offset(y = (-3).dp),
        )
    }
}

@Composable
private fun NewPlaceChip(onClick: () -> Unit) {
    val spacing = HopwiseTheme.spacing
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .heightIn(min = 38.dp)
                .padding(start = 12.dp, end = spacing.lg, top = spacing.xs, bottom = spacing.xs),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_plus),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.marker_add),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PlaceStarterChip(
    name: String,
    icon: String,
    color: Color,
    onClick: () -> Unit,
) {
    val spacing = HopwiseTheme.spacing
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .heightIn(min = 38.dp)
                .padding(start = 6.dp, end = spacing.md, top = spacing.xs, bottom = spacing.xs),
        ) {
            HopwiseStickerIcon(
                icon = icon,
                stickerColor = color,
                iconSize = 18.dp,
                borderWidth = 3.dp,
                shadowBlur = 1.dp,
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = name,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun UnassignedTodosStrip(
    todos: List<MarkerTodo>,
    canDragToPlace: Boolean,
    draggingTodoId: String?,
    onToggleTodo: (todoId: String) -> Unit,
    onStartDragTodo: (todo: MarkerTodo, startPositionInRoot: Offset) -> Unit,
    onDragTodo: (delta: Offset) -> Unit,
    onEndDragTodo: () -> Unit,
    onCancelDragTodo: () -> Unit,
) {
    val spacing = HopwiseTheme.spacing
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = spacing.xs, bottom = spacing.md),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.xl, vertical = spacing.xs),
        ) {
            Text(
                text = stringResource(R.string.home_unassigned_todos_title),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (canDragToPlace) {
                Text(
                    text = stringResource(R.string.home_unassigned_todos_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        Spacer(Modifier.height(spacing.xs))
        LazyRow(
            contentPadding = PaddingValues(horizontal = spacing.xl),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(todos, key = { it.id }) { todo ->
                DraggableGeneralTodoChip(
                    todo = todo,
                    canDragToPlace = canDragToPlace,
                    isBeingDragged = todo.id == draggingTodoId,
                    onToggle = { onToggleTodo(todo.id) },
                    onStartDrag = { startPos -> onStartDragTodo(todo, startPos) },
                    onDrag = onDragTodo,
                    onEndDrag = onEndDragTodo,
                    onCancelDrag = onCancelDragTodo,
                )
            }
        }
    }
}

@Composable
private fun DraggableGeneralTodoChip(
    todo: MarkerTodo,
    canDragToPlace: Boolean,
    isBeingDragged: Boolean,
    onToggle: () -> Unit,
    onStartDrag: (startPositionInRoot: Offset) -> Unit,
    onDrag: (delta: Offset) -> Unit,
    onEndDrag: () -> Unit,
    onCancelDrag: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val spacing = HopwiseTheme.spacing
    var chipOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    val dragModifier = if (canDragToPlace) {
        Modifier.pointerInput(todo.id) {
            detectDragGesturesAfterLongPress(
                onDragStart = { localOffset -> onStartDrag(chipOriginInRoot + localOffset) },
                onDrag = { change, dragAmount ->
                    change.consume()
                    onDrag(dragAmount)
                },
                onDragEnd = onEndDrag,
                onDragCancel = onCancelDrag,
            )
        }
    } else {
        Modifier
    }

    Surface(
        shape = CircleShape,
        color = colors.surfaceContainerLow,
        contentColor = colors.onSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isBeingDragged) colors.primary else colors.outlineVariant,
        ),
        modifier = Modifier
            .alpha(if (isBeingDragged) 0.35f else 1f)
            .onGloballyPositioned { coords -> chipOriginInRoot = coords.positionInRoot() }
            .then(dragModifier),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .heightIn(min = 38.dp)
                .padding(start = 8.dp, end = spacing.md, top = spacing.xs, bottom = spacing.xs),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Checkbox, onClick = onToggle),
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .border(1.8.dp, colors.primary, CircleShape),
                )
            }
            Spacer(Modifier.width(6.dp))
            Text(
                text = todo.title,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 180.dp),
            )
            if (canDragToPlace) {
                Spacer(Modifier.width(6.dp))
                Icon(
                    painter = painterResource(R.drawable.ic_marker_map_pin),
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomePlaceRow(
    marker: SavedMarker,
    distanceMeters: Int?,
    isDropTarget: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val spacing = HopwiseTheme.spacing
    val openCount = marker.todos.count { !it.done }
    val dropModifier = if (isDropTarget) {
        Modifier
            .padding(horizontal = spacing.sm, vertical = 2.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(colors.primaryContainer.copy(alpha = 0.48f))
            .border(1.5.dp, colors.primary, MaterialTheme.shapes.medium)
    } else {
        Modifier
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .then(dropModifier)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 18.dp, end = spacing.lg, top = spacing.md, bottom = spacing.md),
    ) {
        HopwiseStickerIcon(
            icon = marker.icon,
            stickerColor = Color(marker.color),
            iconSize = 24.dp,
            borderWidth = 4.dp,
            shadowBlur = 1.5.dp,
        )
        Spacer(Modifier.width(spacing.md))
        Column(Modifier.weight(1f)) {
            Text(
                text = marker.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(spacing.xs))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                if (distanceMeters != null) {
                    HopwisePill(text = distanceText(distanceMeters))
                }
                val summary = when {
                    openCount > 0 -> pluralStringResource(R.plurals.marker_open_todos, openCount, openCount)
                    marker.todos.isNotEmpty() -> stringResource(R.string.marker_todos_all_done)
                    else -> stringResource(R.string.marker_todos_empty_title)
                }
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (openCount > 0) FontWeight.Medium else FontWeight.Normal,
                    color = if (openCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterVertically),
                )
            }
        }
        Spacer(Modifier.width(spacing.sm))
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun HomePlacesHeaderPill(
    userName: String,
    avatarId: String?,
    activeTodoCount: Int,
    onOpenMenu: () -> Unit,
    onAddTodo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val spacing = HopwiseTheme.spacing
    val menuDescription = stringResource(R.string.cd_menu)
    val todoSummary = if (activeTodoCount > 0) {
        pluralStringResource(R.plurals.home_active_todos, activeTodoCount, activeTodoCount)
    } else {
        stringResource(R.string.home_no_active_todos)
    }
    val borderColor = colors.outlineVariant

    Surface(
        shape = CircleShape,
        color = colors.surfaceContainerLow,
        contentColor = colors.onSurface,
        modifier = modifier
            .widthIn(min = 236.dp, max = 288.dp)
            .drawWithContent {
                drawContent()
                val strokeWidth = 2.dp.toPx()
                val halfStroke = strokeWidth / 2f
                val dash = 6.dp.toPx()
                val gap = 6.dp.toPx()
                val radius = (size.height - strokeWidth) / 2f
                drawRoundRect(
                    color = borderColor,
                    topLeft = Offset(halfStroke, halfStroke),
                    size = Size(size.width - strokeWidth, size.height - strokeWidth),
                    cornerRadius = CornerRadius(radius, radius),
                    style = Stroke(
                        width = strokeWidth,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, gap)),
                    ),
                )
            },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onOpenMenu)
                    .semantics(mergeDescendants = true) { contentDescription = menuDescription }
                    .padding(top = 2.dp, bottom = 2.dp, end = spacing.md),
            ) {
                HomeAvatarButton(avatarId = avatarId)
                Spacer(Modifier.width(spacing.md))
                Column {
                    Text(
                        text = userName.ifBlank { menuDescription },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = todoSummary,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (activeTodoCount > 0) FontWeight.Medium else FontWeight.Normal,
                        color = if (activeTodoCount > 0) colors.primary else colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            HopwiseIconButton(
                icon = R.drawable.ic_plus,
                contentDescription = stringResource(R.string.marker_todos_add),
                onClick = onAddTodo,
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = colors.primaryContainer,
                    contentColor = colors.onPrimaryContainer,
                ),
            )
        }
    }
}

@Preview(name = "Empty Sheet Light")
@Composable
private fun HomePlacesSheetEmptyLightPreview() {
    HopwiseTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            HomePlacesSheet(
                markers = emptyList(),
                userLocation = null,
                hasLocationPermission = false,
                locationPermanentlyDenied = false,
                userName = "Klaudjo",
                avatarId = "seed1",
                activeTodoCount = 0,
                onOpenMarker = {},
                onAddTodo = {},
                onAddPlace = {},
                onAddStarterPlace = { _, _, _ -> },
                onUseLocation = {},
                onOpenAppSettings = {},
                onOpenMenu = {},
            )
        }
    }
}

@Preview(name = "Header Pill Light")
@Composable
private fun HomePlacesHeaderPillLightPreview() {
    HopwiseTheme(darkTheme = false) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxWidth().padding(16.dp),
        ) {
            HomePlacesHeaderPill(
                userName = "Klaudjo",
                avatarId = "seed1",
                activeTodoCount = 4,
                onOpenMenu = {},
                onAddTodo = {},
            )
        }
    }
}

@Preview(name = "Header Pill Dark")
@Composable
private fun HomePlacesHeaderPillDarkPreview() {
    HopwiseTheme(darkTheme = true) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxWidth().padding(16.dp),
        ) {
            HomePlacesHeaderPill(
                userName = "Klaudjo",
                avatarId = "seed1",
                activeTodoCount = 0,
                onOpenMenu = {},
                onAddTodo = {},
            )
        }
    }
}
