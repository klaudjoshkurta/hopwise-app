package com.klaudjoshkurta.hopwise.ui.home.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.SavedMarker
import com.klaudjoshkurta.hopwise.ui.marker.MarkerPin
import com.klaudjoshkurta.hopwise.ui.theme.UserLocationDotBlue
import kotlin.math.pow
import kotlin.time.Duration.Companion.milliseconds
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
 * hidden. Shows saved location markers and the user's live location overlay.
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

    val longPressCallback by rememberUpdatedState(onLongPress)
    val haptic = LocalHapticFeedback.current
    val interactions = remember(haptic) {
        MapInteractions {
            callbacks {
                longClick {
                    onEvent { event ->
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

    // Our own overlay: saved markers, user dot on top, and the compass.
    MaplibreMap(
        modifier = modifier,
        state = mapState,
        interactions = interactions,
        viewportInsets = viewportInsets,
        overlay = {
            markers.forEach { marker ->
                key(marker.id) {
                    MarkerPin(
                        name = marker.name,
                        icon = marker.icon,
                        color = Color(marker.color),
                        openTodoCount = marker.todos.count { !it.done },
                        onClick = { onOpenMarker(marker.id) },
                        modifier = Modifier.placedAt(Position(latitude = marker.latitude, longitude = marker.longitude), Alignment.BottomCenter),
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
