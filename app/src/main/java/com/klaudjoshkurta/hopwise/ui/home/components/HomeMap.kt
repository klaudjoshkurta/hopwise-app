package com.klaudjoshkurta.hopwise.ui.home.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.SavedMarker
import com.klaudjoshkurta.hopwise.ui.marker.MarkerPin
import com.klaudjoshkurta.hopwise.ui.theme.UserLocationDotBlue
import kotlin.math.pow
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.serialization.json.JsonPrimitive
import org.maplibre.compose.camera.CameraAnimation
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.camera.CameraUpdate
import org.maplibre.compose.interaction.ClickResult
import org.maplibre.compose.interaction.MapInteractions
import org.maplibre.compose.map.MaplibreMap
import org.maplibre.compose.map.StyleLoadState
import org.maplibre.compose.map.rememberMapState
import org.maplibre.compose.overlay.DisappearingCompassButton
import org.maplibre.compose.style.BaseStyle
import org.maplibre.spatialk.geojson.Position

internal const val POSITRON_STYLE = "https://tiles.openfreemap.org/styles/positron"

/** OpenFreeMap's dark counterpart to Positron, used when the app is in dark mode. */
internal const val DARK_STYLE = "https://tiles.openfreemap.org/styles/dark"
private const val POI_SOURCE_LAYER = "poi"
private const val AIRPORT_LAYER_ID = "airport"

/** The user dot: blue fill inside a white border. */
private val USER_DOT_RADIUS = 9.dp
private val USER_DOT_BORDER = 2.dp

/** Delay before showing the long-press ring so quick taps and immediate drags never flash it. */
private const val LONG_PRESS_INDICATOR_GRACE_MS = 90L

/** Centre of Athens, used until we have a location to move to. */
private const val ATHENS_LATITUDE = 37.9795
private const val ATHENS_LONGITUDE = 23.7275

/** Zoom used when flying to a single marker. */
private const val FOCUS_ZOOM = 16.5

/**
 * How far (in metres, at zoom 16) the camera may drift from the user before the "back to my
 * location" button shows. Doubles with every zoom level out, so it is about the same on screen.
 */
private const val AWAY_METERS_AT_ZOOM_16 = 120.0

/** A request to fly the camera to [point]. A new [id] repeats the flight to the same place. */
data class HomeMapFocus(val point: GeoPoint, val id: Long)

/**
 * OpenFreeMap Positron (Dark in dark mode), edge to edge. POI symbols from the base style stay
 * hidden. Shows saved location markers, a circular hold-progress indicator while long-pressing
 * to pin a new place, and the user's live location overlay.
 */
@Composable
fun HomeMap(
    markers: List<SavedMarker>,
    userLocation: GeoPoint?,
    cameraTarget: GeoPoint?,
    recenterSignal: Int,
    focus: HomeMapFocus?,
    onOpenMarker: (markerId: String) -> Unit,
    onAwayFromUserChange: (away: Boolean) -> Unit,
    onLongPress: (GeoPoint) -> Unit,
    modifier: Modifier = Modifier,
    onCameraCenterChange: (GeoPoint) -> Unit = {},
    viewportInsets: PaddingValues = PaddingValues(0.dp),
    hoveredDropMarkerId: String? = null,
    isDraggingTodo: Boolean = false,
    onMarkerBoundsChanged: (markerId: String, boundsInRoot: Rect?) -> Unit = { _, _ -> },
    isPointOnMarker: (Offset) -> Boolean = { false },
) {
    // Follows the app theme (which may differ from the system's), not isSystemInDarkTheme().
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val heading = userLocation?.let { rememberUserHeading(it) }
    val mapState = rememberMapState(
        baseStyle = BaseStyle.Uri(if (isDark) DARK_STYLE else POSITRON_STYLE),
        initialCameraPosition = CameraPosition(
            center = Position(latitude = ATHENS_LATITUDE, longitude = ATHENS_LONGITUDE),
            zoom = 15.0,
        ),
    ) {}

    val styleReady = mapState.style.loadState == StyleLoadState.Ready
    LaunchedEffect(styleReady) {
        if (!styleReady) return@LaunchedEffect
        mapState.style.layers.forEach { layer ->
            val mutable = layer.asMutable ?: return@forEach
            val isPoi = layer.sourceLayer == POI_SOURCE_LAYER ||
                layer.id == AIRPORT_LAYER_ID ||
                layer.id.startsWith("poi")
            if (isPoi) mutable.setLayoutProperty("visibility", JsonPrimitive("none"))
        }
    }

    // Tell Home whether the user pin has drifted away from the middle of the map.
    val awayCallback by rememberUpdatedState(onAwayFromUserChange)
    LaunchedEffect(mapState, userLocation) {
        val user = userLocation ?: return@LaunchedEffect awayCallback(false)
        snapshotFlow { mapState.cameraPosition.isAwayFrom(user) }
            .distinctUntilChanged()
            .collect { awayCallback(it) }
    }

    // Track current map center for place search location bias.
    val centerCallback by rememberUpdatedState(onCameraCenterChange)
    LaunchedEffect(mapState) {
        snapshotFlow {
            val c = mapState.cameraPosition.center
            GeoPoint(latitude = c.latitude, longitude = c.longitude)
        }
            .distinctUntilChanged()
            .collect { centerCallback(it) }
    }

    // A place picked from the list: fly to its marker.
    LaunchedEffect(focus) {
        val point = focus?.point ?: return@LaunchedEffect
        mapState.animateCamera(
            update = CameraUpdate(
                center = Position(latitude = point.latitude, longitude = point.longitude),
                zoom = maxOf(mapState.cameraPosition.zoom, FOCUS_ZOOM),
            ),
            animation = CameraAnimation.Ease { duration = 800.milliseconds },
        )
    }

    var didAutoCenter by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(cameraTarget, recenterSignal) {
        val target = cameraTarget ?: return@LaunchedEffect
        if (recenterSignal == 0 && didAutoCenter) return@LaunchedEffect
        didAutoCenter = true
        mapState.animateCamera(
            update = CameraUpdate(
                center = Position(latitude = target.latitude, longitude = target.longitude),
                zoom = 15.5,
            ),
            animation = CameraAnimation.Ease { duration = 800.milliseconds },
        )
    }

    // Circular long-press hold indicator state (non-consuming observer over MapLibre).
    var mapOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var longPressAnchor by remember { mutableStateOf<Offset?>(null) }
    var showHoldRing by remember { mutableStateOf(false) }
    val holdProgress = remember { Animatable(0f) }
    val viewConfig = LocalViewConfiguration.current
    val draggingTodoState by rememberUpdatedState(isDraggingTodo)
    val pointOnMarkerState by rememberUpdatedState(isPointOnMarker)

    LaunchedEffect(longPressAnchor) {
        val anchor = longPressAnchor
        if (anchor == null) {
            showHoldRing = false
            holdProgress.snapTo(0f)
            return@LaunchedEffect
        }
        delay(LONG_PRESS_INDICATOR_GRACE_MS.milliseconds)
        showHoldRing = true
        holdProgress.snapTo(0f)
        val durationMs = (viewConfig.longPressTimeoutMillis - LONG_PRESS_INDICATOR_GRACE_MS)
            .coerceIn(240L, 460L)
            .toInt()
        holdProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMs, easing = LinearEasing),
        )
    }

    val longPressCallback by rememberUpdatedState(onLongPress)
    val haptic = LocalHapticFeedback.current
    val interactions = remember(haptic) {
        MapInteractions {
            callbacks {
                longClick {
                    onEvent { event ->
                        longPressAnchor = null
                        val pos = event.position ?: return@onEvent ClickResult.Pass
                        val lon = ((pos.longitude + 180.0) % 360.0 + 360.0) % 360.0 - 180.0
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        longPressCallback(GeoPoint(latitude = pos.latitude, longitude = lon))
                        ClickResult.Consume
                    }
                }
            }
        }
    }

    val ringColor = MaterialTheme.colorScheme.primary
    val ringHaloColor = MaterialTheme.colorScheme.surface

    Box(
        modifier = modifier
            .onGloballyPositioned { coords -> mapOriginInRoot = coords.positionInRoot() }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val downPosition = down.position
                    val overMarker = pointOnMarkerState(mapOriginInRoot + downPosition)
                    if (!draggingTodoState && !overMarker) {
                        longPressAnchor = downPosition
                    }
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val pressedCount = event.changes.count { it.pressed }
                        val active = event.changes.firstOrNull { it.id == down.id }
                        if (
                            pressedCount > 1 ||
                            active == null ||
                            !active.pressed ||
                            (active.position - downPosition).getDistance() > viewConfiguration.touchSlop
                        ) {
                            longPressAnchor = null
                        }
                        if (pressedCount == 0) break
                    }
                    longPressAnchor = null
                }
            },
    ) {
        // Our own overlay: saved markers, user dot on top, and the compass.
        MaplibreMap(
            modifier = Modifier.fillMaxSize(),
            state = mapState,
            interactions = interactions,
            viewportInsets = viewportInsets,
            overlay = {
                markers.forEach { marker ->
                    key(marker.id) {
                        DisposableEffect(marker.id) {
                            onDispose { onMarkerBoundsChanged(marker.id, null) }
                        }
                        MarkerPin(
                            name = marker.name,
                            icon = marker.icon,
                            color = Color(marker.color),
                            openTodoCount = marker.todos.count { !it.done },
                            isDropTarget = marker.id == hoveredDropMarkerId,
                            onClick = { onOpenMarker(marker.id) },
                            modifier = Modifier
                                .placedAt(Position(latitude = marker.latitude, longitude = marker.longitude), Alignment.BottomCenter)
                                .onGloballyPositioned { coords ->
                                    onMarkerBoundsChanged(marker.id, coords.boundsInRoot())
                                },
                        )
                    }
                }
                // Drawn after saved markers so the user dot stays on top.
                userLocation?.let { user ->
                    UserLocationMarker(
                        heading = heading,
                        bearing = { mapState.cameraPosition.bearing.toFloat() },
                        modifier = Modifier.placedAt(Position(latitude = user.latitude, longitude = user.longitude), Alignment.Center),
                    )
                }
                // Top-right corner of the map.
                Box(Modifier.fillMaxSize().statusBarsPadding().padding(top = 16.dp, end = 12.dp)) {
                    DisappearingCompassButton(modifier = Modifier.align(Alignment.TopEnd))
                }
            },
        )

        val activeAnchor = longPressAnchor
        if (showHoldRing && activeAnchor != null) {
            MapLongPressIndicator(
                center = activeAnchor,
                progress = holdProgress.value,
                primaryColor = ringColor,
                haloColor = ringHaloColor,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun MapLongPressIndicator(
    center: Offset,
    progress: Float,
    primaryColor: Color,
    haloColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val baseRadius = 26.dp.toPx()
        val rippleRadius = baseRadius + 14.dp.toPx() * progress
        val arcStroke = 4.dp.toPx()
        val haloStroke = 7.dp.toPx()
        val topLeft = Offset(center.x - baseRadius, center.y - baseRadius)
        val arcSize = Size(baseRadius * 2f, baseRadius * 2f)

        // Soft expanding ripple under finger
        drawCircle(
            color = primaryColor.copy(alpha = 0.14f + 0.10f * progress),
            radius = rippleRadius,
            center = center,
        )
        // Subtle white/surface halo so the progress ring stays crisp over any map color
        drawCircle(
            color = haloColor.copy(alpha = 0.85f),
            radius = baseRadius,
            center = center,
            style = Stroke(width = haloStroke),
        )
        // Circular track
        drawCircle(
            color = primaryColor.copy(alpha = 0.22f),
            radius = baseRadius,
            center = center,
            style = Stroke(width = arcStroke),
        )
        // Animated sweep arc filling to 100%
        drawArc(
            color = primaryColor,
            startAngle = -90f,
            sweepAngle = 360f * progress,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = arcStroke, cap = StrokeCap.Round),
        )
        // Center anchor dot showing exact pin drop spot
        drawCircle(
            color = haloColor,
            radius = 5.5.dp.toPx(),
            center = center,
        )
        drawCircle(
            color = primaryColor,
            radius = 3.5.dp.toPx(),
            center = center,
        )
    }
}

@Composable
private fun UserLocationMarker(
    heading: Float?,
    bearing: () -> Float,
    modifier: Modifier = Modifier,
) {
    val dotDiameter = (USER_DOT_RADIUS + USER_DOT_BORDER) * 2
    Box(modifier, contentAlignment = Alignment.Center) {
        if (heading != null) {
            Image(
                painter = painterResource(R.drawable.ic_user_heading),
                contentDescription = null,
                modifier = Modifier
                    .size(128.dp)
                    .graphicsLayer { rotationZ = heading - bearing() },
            )
        }
        Box(
            modifier = Modifier
                .size(dotDiameter)
                .shadow(elevation = 4.dp, shape = CircleShape)
                .background(Color.White, CircleShape)
                .padding(USER_DOT_BORDER)
                .background(UserLocationDotBlue, CircleShape),
        )
    }
}

/** True once the camera's centre is far enough from [point] that the user pin looks left behind. */
private fun CameraPosition.isAwayFrom(point: GeoPoint): Boolean {
    val centerPoint = GeoPoint(latitude = center.latitude, longitude = center.longitude)
    val threshold = AWAY_METERS_AT_ZOOM_16 * 2.0.pow(16 - zoom)
    return centerPoint.distanceTo(point) > threshold
}
