package com.klaudjoshkurta.hopwise.ui.marker

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.ui.common.LocationPermissionState
import com.klaudjoshkurta.hopwise.ui.common.LocationPermissionStatus
import com.klaudjoshkurta.hopwise.ui.common.components.HopwiseButton
import com.klaudjoshkurta.hopwise.ui.home.components.DARK_STYLE
import com.klaudjoshkurta.hopwise.ui.home.components.POSITRON_STYLE
import com.klaudjoshkurta.hopwise.ui.theme.HopwiseTheme
import java.util.Locale
import kotlin.math.roundToInt
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.interaction.MapInteractions
import org.maplibre.compose.map.MapState
import org.maplibre.compose.map.MaplibreMap
import org.maplibre.compose.map.StyleLoadState
import org.maplibre.compose.map.rememberMapState
import org.maplibre.compose.overlay.MapOverlay
import org.maplibre.compose.overlay.include
import org.maplibre.compose.style.BaseStyle
import org.maplibre.spatialk.geojson.Position

/**
 * Map preview pane for Step 2 of Add/Edit Place. Locked while adding a new place; interactive with
 * a directly draggable [DraggableEditMarkerPin] while editing an existing place.
 */
@Composable
internal fun MarkerPreviewMap(
    point: GeoPoint?,
    positionResult: DataResult<GeoPoint>?,
    name: String,
    icon: String,
    color: Int,
    isEditing: Boolean,
    hasMovedPin: Boolean,
    hasExplicitPoint: Boolean,
    permission: LocationPermissionState,
    onOpenSettings: () -> Unit,
    onRetryLocate: () -> Unit,
    onPinMoved: (GeoPoint) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = HopwiseTheme.spacing
    val granted = permission.status == LocationPermissionStatus.Granted

    Box(modifier, contentAlignment = Alignment.Center) {
        when {
            !hasExplicitPoint && !granted -> {
                val settings = permission.status == LocationPermissionStatus.PermanentlyDenied
                HopwiseButton(
                    text = stringResource(
                        if (settings) R.string.location_open_settings else R.string.location_use_my_location,
                    ),
                    onClick = { if (settings) onOpenSettings() else permission.request() },
                )
            }
            point != null -> {
                val initialCenter = remember(isEditing) {
                    Position(latitude = point.latitude, longitude = point.longitude)
                }
                val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
                val map = rememberMapState(
                    baseStyle = BaseStyle.Uri(if (dark) DARK_STYLE else POSITRON_STYLE),
                    initialCameraPosition = CameraPosition(center = initialCenter, zoom = 16.0),
                ) {}
                val pinName = name.trim().ifEmpty { stringResource(R.string.marker_name) }
                MaplibreMap(
                    modifier = Modifier.fillMaxSize(),
                    state = map,
                    interactions = if (isEditing) MapInteractions.Standard else MapInteractions.None,
                    overlay = {
                        include(MapOverlay.AttributionOnly)
                        if (isEditing) {
                            DraggableEditMarkerPin(
                                point = point,
                                name = pinName,
                                icon = icon,
                                color = Color(color),
                                mapState = map,
                                onMoved = onPinMoved,
                                modifier = Modifier.placedAt(
                                    Position(latitude = point.latitude, longitude = point.longitude),
                                    Alignment.BottomCenter,
                                ),
                            )
                        }
                    },
                )
                if (map.style.loadState != StyleLoadState.Ready) {
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primaryContainer)) {
                        Text(
                            text = "%.5f, %.5f".format(Locale.ROOT, point.latitude, point.longitude),
                            modifier = Modifier.align(Alignment.BottomCenter).padding(10.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
                if (!isEditing || map.viewport == null) {
                    MarkerPin(
                        name = pinName,
                        icon = icon,
                        color = Color(color),
                        modifier = Modifier.layout { measurable, constraints ->
                            val pin = measurable.measure(constraints)
                            layout(pin.width, pin.height) {
                                pin.place(0, -minOf(pin.height / 2, (constraints.maxHeight - pin.height) / 2))
                            }
                        },
                    )
                }
                if (isEditing) {
                    AnimatedVisibility(
                        visible = !hasMovedPin,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            shadowElevation = 3.dp,
                        ) {
                            Text(
                                text = stringResource(R.string.marker_drag_to_move),
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = spacing.md, vertical = 6.dp),
                            )
                        }
                    }
                }
                if (!hasExplicitPoint && !permission.isPrecise) {
                    Surface(Modifier.align(Alignment.TopStart).padding(10.dp), shape = CircleShape) {
                        Text(
                            text = stringResource(R.string.marker_approximate),
                            modifier = Modifier.padding(spacing.sm),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
            positionResult is DataResult.Failure -> Column(
                modifier = Modifier.padding(spacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(stringResource(R.string.location_unavailable))
                TextButton(onClick = onRetryLocate) { Text(stringResource(R.string.retry)) }
            }
            else -> CircularProgressIndicator()
        }
    }
}

/**
 * Directly draggable marker pin used on the Edit Place map preview.
 * Keeps its geographic [placedAt] anchor fixed while dragging and translates visually via [offset]
 * to avoid pointer-input coordinate feedback loops, then unprojects the final screen drop point
 * into geographic coordinates on release.
 */
@Composable
private fun DraggableEditMarkerPin(
    point: GeoPoint,
    name: String,
    icon: String,
    color: Color,
    mapState: MapState,
    onMoved: (GeoPoint) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val latestPoint by rememberUpdatedState(point)
    val latestOnMoved by rememberUpdatedState(onMoved)

    var isDragging by remember { mutableStateOf(false) }
    var dragStartAnchor by remember { mutableStateOf<DpOffset?>(null) }
    var dragDeltaPx by remember { mutableStateOf(Offset.Zero) }
    val liftOffset by animateDpAsState(
        targetValue = if (isDragging) (-10).dp else 0.dp,
        label = "markerDragLift",
    )

    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = modifier
            .pointerInput(mapState, density) {
                detectDragGestures(
                    onDragStart = {
                        val viewport = mapState.viewport ?: return@detectDragGestures
                        val start = viewport.screenLocationFromPosition(
                            Position(latitude = latestPoint.latitude, longitude = latestPoint.longitude),
                        ) ?: return@detectDragGestures
                        dragStartAnchor = start
                        dragDeltaPx = Offset.Zero
                        isDragging = true
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                    onDrag = { change, dragAmount ->
                        val viewport = mapState.viewport
                        val start = dragStartAnchor
                        if (!isDragging || viewport == null || start == null) return@detectDragGestures
                        change.consume()
                        val nextDelta = dragDeltaPx + dragAmount
                        val margin = 8.dp
                        val clampedX = with(density) {
                            (start.x + nextDelta.x.toDp())
                                .coerceIn(margin, (viewport.size.width - margin).coerceAtLeast(margin))
                                .minus(start.x)
                                .toPx()
                        }
                        val clampedY = with(density) {
                            (start.y + nextDelta.y.toDp())
                                .coerceIn(margin, (viewport.size.height - margin).coerceAtLeast(margin))
                                .minus(start.y)
                                .toPx()
                        }
                        dragDeltaPx = Offset(clampedX, clampedY)
                    },
                    onDragEnd = {
                        val viewport = mapState.viewport
                        val start = dragStartAnchor
                        if (isDragging && viewport != null && start != null) {
                            val dropScreen = with(density) {
                                DpOffset(
                                    x = start.x + dragDeltaPx.x.toDp(),
                                    y = start.y + dragDeltaPx.y.toDp(),
                                )
                            }
                            viewport.positionFromScreenLocation(dropScreen)?.let { pos ->
                                val normalizedLon = ((pos.longitude + 180.0) % 360.0 + 360.0) % 360.0 - 180.0
                                val clampedLat = pos.latitude.coerceIn(-85.0, 85.0)
                                latestOnMoved(GeoPoint(latitude = clampedLat, longitude = normalizedLon))
                            }
                        }
                        isDragging = false
                        dragStartAnchor = null
                        dragDeltaPx = Offset.Zero
                    },
                    onDragCancel = {
                        isDragging = false
                        dragStartAnchor = null
                        dragDeltaPx = Offset.Zero
                    },
                )
            }
            .offset { IntOffset(dragDeltaPx.x.roundToInt(), dragDeltaPx.y.roundToInt()) },
    ) {
        if (isDragging) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                    .border(2.dp, Color.White, CircleShape),
            )
        }
        MarkerPin(
            name = name,
            icon = icon,
            color = color,
            modifier = Modifier.offset(y = liftOffset),
        )
    }
}
