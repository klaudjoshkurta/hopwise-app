package com.klaudjoshkurta.hopwise.ui.home.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.domain.model.MarkerTodo
import com.klaudjoshkurta.hopwise.ui.theme.HopwiseTheme
import kotlin.math.roundToInt

/**
 * Coordinates drag-and-drop of unassigned (general) todos from the Home sheet onto either a
 * map [com.klaudjoshkurta.hopwise.ui.marker.MarkerPin] or a saved place row in the sheet.
 */
@Stable
class HomeTodoDragState {
    var draggingTodo by mutableStateOf<MarkerTodo?>(null)
        private set

    var pointerInRoot by mutableStateOf(Offset.Zero)
        private set

    var hoveredMarkerId by mutableStateOf<String?>(null)
        private set

    private val mapPinBounds = mutableStateMapOf<String, Rect>()
    private val sheetRowBounds = mutableStateMapOf<String, Rect>()

    val isDragging: Boolean get() = draggingTodo != null

    fun registerMapPinBounds(markerId: String, bounds: Rect?) {
        if (bounds == null) mapPinBounds.remove(markerId) else mapPinBounds[markerId] = bounds
    }

    fun registerSheetRowBounds(markerId: String, bounds: Rect?) {
        if (bounds == null) sheetRowBounds.remove(markerId) else sheetRowBounds[markerId] = bounds
    }

    fun isPointInsideAnyMapPin(pointInRoot: Offset): Boolean =
        mapPinBounds.values.any { it.contains(pointInRoot) }

    fun startDrag(todo: MarkerTodo, startPositionInRoot: Offset, mapHitSlopPx: Float) {
        draggingTodo = todo
        pointerInRoot = startPositionInRoot
        hoveredMarkerId = findHoveredMarker(startPositionInRoot, mapHitSlopPx)
    }

    /** Advances drag coordinates and returns the newly entered marker ID when the target changes. */
    fun updateDrag(delta: Offset, mapHitSlopPx: Float): String? {
        if (draggingTodo == null) return null
        val next = pointerInRoot + delta
        pointerInRoot = next
        val previous = hoveredMarkerId
        val current = findHoveredMarker(next, mapHitSlopPx)
        hoveredMarkerId = current
        return if (current != null && current != previous) current else null
    }

    /** Ends the drag and returns `(todo, targetMarkerId)` if dropped over a marker. */
    fun finishDrag(): Pair<MarkerTodo, String>? {
        val todo = draggingTodo
        val target = hoveredMarkerId
        draggingTodo = null
        hoveredMarkerId = null
        return if (todo != null && target != null) todo to target else null
    }

    fun cancelDrag() {
        draggingTodo = null
        hoveredMarkerId = null
    }

    private fun findHoveredMarker(point: Offset, mapHitSlopPx: Float): String? {
        // Check map pins first (with generous hit slop so aiming with a thumb feels effortless).
        val mapHit = mapPinBounds.entries
            .filter { (_, rect) -> rect.inflate(mapHitSlopPx).contains(point) }
            .minByOrNull { (_, rect) -> (rect.center - point).getDistanceSquared() }
            ?.key
        if (mapHit != null) return mapHit

        // Fallback to saved place rows inside the bottom sheet.
        return sheetRowBounds.entries
            .firstOrNull { (_, rect) -> rect.contains(point) }
            ?.key
    }
}

@Composable
fun rememberHomeTodoDragState(): HomeTodoDragState = remember { HomeTodoDragState() }

/**
 * Floating elevated todo pill rendered above the entire Home screen while dragging an unassigned
 * todo toward a map marker or place row.
 */
@Composable
fun DraggedTodoOverlay(
    dragState: HomeTodoDragState,
    rootOriginInRoot: Offset,
    modifier: Modifier = Modifier,
) {
    val todo = dragState.draggingTodo ?: return
    val isLockedOn = dragState.hoveredMarkerId != null
    val density = LocalDensity.current
    val spacing = HopwiseTheme.spacing
    var pillSize by remember { mutableStateOf(IntSize.Zero) }
    val scale by animateFloatAsState(
        targetValue = if (isLockedOn) 1.06f else 1.0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
        label = "dragPillScale",
    )
    // Lift the pill slightly above the fingertip so the target marker stays visible.
    val fingerLiftPx = with(density) { 48.dp.toPx() }
    val localPointer = dragState.pointerInRoot - rootOriginInRoot

    Box(modifier.fillMaxSize()) {
        Surface(
            shape = CircleShape,
            color = if (isLockedOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.inverseSurface,
            contentColor = if (isLockedOn) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.inverseOnSurface,
            shadowElevation = 12.dp,
            border = if (isLockedOn) BorderStroke(2.dp, MaterialTheme.colorScheme.surface) else null,
            modifier = Modifier
                .onSizeChanged { pillSize = it }
                .offset {
                    IntOffset(
                        x = (localPointer.x - pillSize.width / 2f).roundToInt(),
                        y = (localPointer.y - pillSize.height / 2f - fingerLiftPx).roundToInt(),
                    )
                }
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    rotationZ = if (isLockedOn) 0f else -2.5f
                },
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .widthIn(max = 240.dp)
                    .padding(horizontal = spacing.lg, vertical = 10.dp),
            ) {
                Icon(
                    painter = painterResource(if (isLockedOn) R.drawable.ic_check else R.drawable.ic_marker_map_pin),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(spacing.sm))
                Text(
                    text = todo.title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Top map banner displayed while dragging a todo or right after pinning one to a place. */
@Composable
fun HomeDragStatusPill(
    visible: Boolean,
    text: String,
    highlighted: Boolean,
    modifier: Modifier = Modifier,
) {
    val spacing = HopwiseTheme.spacing
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.92f),
        exit = fadeOut() + scaleOut(targetScale = 0.92f),
        modifier = modifier,
    ) {
        Surface(
            shape = CircleShape,
            color = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLowest,
            contentColor = if (highlighted) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            shadowElevation = 6.dp,
            border = if (highlighted) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            ) {
                Icon(
                    painter = painterResource(if (highlighted) R.drawable.ic_check else R.drawable.ic_marker_map_pin),
                    contentDescription = null,
                    tint = if (highlighted) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(spacing.sm))
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
