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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import org.maplibre.compose.overlay.DisappearingCompassButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.klaudjoshkurta.hopwise.utils.preferGreekNames
import com.klaudjoshkurta.hopwise.ui.theme.MapStopLabel
import kotlinx.coroutines.launch
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.MapBounds
import com.klaudjoshkurta.hopwise.domain.model.Stop
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.pow
import org.maplibre.compose.camera.CameraAnimation
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.camera.CameraUpdate
import org.maplibre.compose.expressions.dsl.asString
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.expressions.dsl.feature
import org.maplibre.compose.expressions.dsl.not
import org.maplibre.compose.expressions.dsl.textOffset
import androidx.compose.runtime.key
import com.klaudjoshkurta.hopwise.domain.model.SavedMarker
import com.klaudjoshkurta.hopwise.ui.marker.MarkerPin
import androidx.compose.ui.res.painterResource
import org.maplibre.compose.expressions.value.SymbolAnchor
import org.maplibre.compose.expressions.dsl.image
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import org.maplibre.compose.interaction.ClickResult
import org.maplibre.compose.interaction.MapInteractions
import org.maplibre.compose.layers.CircleLayer
import org.maplibre.compose.layers.SymbolLayer
import org.maplibre.compose.map.MapEvent
import org.maplibre.compose.map.MapState
import org.maplibre.compose.map.MaplibreMap
import org.maplibre.compose.map.StyleLoadState
import org.maplibre.compose.map.rememberMapState
import org.maplibre.compose.sources.GeoJsonData
import org.maplibre.compose.sources.GeoJsonSource
import org.maplibre.compose.sources.rememberGeoJsonSource
import org.maplibre.compose.style.BaseStyle
import org.maplibre.compose.util.VisibleBounds
import org.maplibre.spatialk.geojson.Feature
import org.maplibre.spatialk.geojson.FeatureCollection
import org.maplibre.spatialk.geojson.Point
import org.maplibre.spatialk.geojson.Position
import kotlin.time.Duration.Companion.milliseconds

internal const val POSITRON_STYLE = "https://tiles.openfreemap.org/styles/positron"

/** OpenFreeMap's dark counterpart to Positron, used when the app is in dark mode. */
internal const val DARK_STYLE = "https://tiles.openfreemap.org/styles/dark"
private const val POI_SOURCE_LAYER = "poi"
private const val AIRPORT_LAYER_ID = "airport"
private const val STOPS_LAYER_ID = "hopwise-stops"
private const val CLUSTER_LAYER_ID = "hopwise-stop-clusters"
private const val CLUSTER_SHADOW_LAYER_ID = "hopwise-stop-clusters-shadow"
private const val CLUSTER_COUNT_LAYER_ID = "hopwise-stop-cluster-counts"

/** A font the OpenFreeMap style serves glyphs for (Greek included). */
private const val BOLD_FONT = "Noto Sans Bold"

/** The bus icon, and the white sticker border around it and around clusters. */
private val STOP_ICON_SIZE = 36.dp
private val STICKER_BORDER = 3.dp

/** Stops within this many tile 512ths merge; clusters stop forming past this zoom. */
private const val CLUSTER_RADIUS = 60
private const val CLUSTER_MAX_ZOOM = 14
private val CLUSTER_RADIUS_DP = 18.dp

/** The user dot: blue fill inside a white border. */
private val USER_DOT_RADIUS = 9.dp
private val USER_DOT_BORDER = 2.dp

/** Centre of Athens, used until we have a location to move to. */
private const val ATHENS_LATITUDE = 37.9795
private const val ATHENS_LONGITUDE = 23.7275

/** Zoom used when flying to a single stop. */
private const val FOCUS_ZOOM = 16.5

/**
 * How far (in metres, at zoom 16) the camera may drift from the user before the "back to my
 * location" button shows. Doubles with every zoom level out, so it is about the same on screen.
 */
private const val AWAY_METERS_AT_ZOOM_16 = 120.0

/** A request to fly the camera to [point]. A new [id] repeats the flight to the same place. */
data class HomeMapFocus(val point: GeoPoint, val id: Long)

/**
 * OpenFreeMap Positron (Dark in dark mode), edge to edge. POI symbols from the base style stay hidden. Pins are
 * stops, and a tap reports that stop's code.
 */
@Composable
fun HomeMap(
    stops: List<Stop>,
    markers: List<SavedMarker>,
    userLocation: GeoPoint?,
    cameraTarget: GeoPoint?,
    recenterSignal: Int,
    focus: HomeMapFocus?,
    onOpenStop: (stopCode: String) -> Unit,
    onOpenMarker: (markerId: String) -> Unit,
    onVisibleBounds: (MapBounds) -> Unit,
    onAwayFromUserChange: (away: Boolean) -> Unit,
    onLongPress: (GeoPoint) -> Unit,
    modifier: Modifier = Modifier,
    viewportInsets: PaddingValues = PaddingValues(0.dp),
) {
    val busSticker = rememberHomeStickerIcon(
        res = R.drawable.ic_map_bus_stop,
        iconSize = STOP_ICON_SIZE,
        border = STICKER_BORDER,
        shadowBlur = 3.dp,
    )
    val preferGreek = preferGreekNames()
    // Follows the app theme (which may differ from the system's), not isSystemInDarkTheme().
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val stopLabelColor = if (isDark) Color.White else MapStopLabel
    val stopLabelHalo = if (isDark) Color.Black else Color.White
    // Clusters wear the bus's yellow stripe, with dark ink numbers.
    val clusterColor = MaterialTheme.colorScheme.secondary
    val clusterTextColor = MaterialTheme.colorScheme.onSecondary
    val scope = rememberCoroutineScope()
    val clusterZoom = remember { ClusterZoom() }
    // Rebuild the GeoJSON only when the stops (or the name language) change, not on every recomposition.
    val stopsData = remember(stops, preferGreek) { GeoJsonData.Features(stops.toFeatureCollection(preferGreek)) }
    val heading = userLocation?.let { rememberUserHeading(it) }
    val mapState = rememberMapState(
        baseStyle = BaseStyle.Uri(if (isDark) DARK_STYLE else POSITRON_STYLE),
        initialCameraPosition = CameraPosition(
            center = Position(latitude = ATHENS_LATITUDE, longitude = ATHENS_LONGITUDE),
            zoom = 15.0,
        ),
    ) {
        // Synchronous tiling shows each update in the next frame instead of an empty gap. Zoomed
        // out, nearby stops merge into clusters that show how many stops they hold.
        val stopsSource = rememberGeoJsonSource(stopsData) {
            synchronousTiling = true
            cluster = true
            clusterRadius = CLUSTER_RADIUS
            clusterMaxZoom = CLUSTER_MAX_ZOOM
        }
        clusterZoom.source = stopsSource
        val isCluster = feature.has("point_count")

        // Clusters: a yellow sticker-style disc (white ring, soft shadow) with the stop count.
        // Tapping one zooms in until it splits.
        CircleLayer(
            id = CLUSTER_SHADOW_LAYER_ID,
            source = stopsSource,
            filter = isCluster,
            radius = const(CLUSTER_RADIUS_DP + STICKER_BORDER + 2.dp),
            color = const(Color.Black),
            opacity = const(0.25f),
            blur = const(0.5f),
            translate = const(DpOffset(0.dp, 2.dp)),
        )
        CircleLayer(
            id = CLUSTER_LAYER_ID,
            source = stopsSource,
            filter = isCluster,
            radius = const(CLUSTER_RADIUS_DP),
            color = const(clusterColor),
            strokeColor = const(Color.White),
            strokeWidth = const(STICKER_BORDER),
            onClick = { features ->
                val cluster = features.firstOrNull() ?: return@CircleLayer ClickResult.Pass
                val center = (cluster.geometry as? Point)?.coordinates ?: return@CircleLayer ClickResult.Pass
                scope.launch {
                    val state = clusterZoom.mapState ?: return@launch
                    val source = clusterZoom.source ?: return@launch
                    val zoom = state.style.sources[source]?.getClusterExpansionZoom(cluster)
                        ?: (state.cameraPosition.zoom + 2)
                    state.animateCamera(
                        update = CameraUpdate(center = center, zoom = zoom + 0.5),
                        animation = CameraAnimation.Ease { duration = 600.milliseconds },
                    )
                }
                ClickResult.Consume
            },
        )
        SymbolLayer(
            id = CLUSTER_COUNT_LAYER_ID,
            source = stopsSource,
            filter = isCluster,
            textField = feature["point_count_abbreviated"].asString().cast(),
            textFont = const(listOf(BOLD_FONT)),
            textSize = const(14.sp),
            textColor = const(clusterTextColor),
            textAllowOverlap = const(true),
            textIgnorePlacement = const(true),
        )

        // Single stops: the bus sticker with the stop name underneath. Names that would collide
        // are hidden, but every bus still shows.
        SymbolLayer(
            id = STOPS_LAYER_ID,
            source = stopsSource,
            filter = !isCluster,
            iconImage = image(busSticker.painter, size = busSticker.size),
            iconAllowOverlap = const(true),
            iconIgnorePlacement = const(true),
            textField = feature["name"].asString().cast(),
            textFont = const(listOf(BOLD_FONT)),
            textSize = const(11.sp),
            textColor = const(stopLabelColor),
            textHaloColor = const(stopLabelHalo),
            textHaloWidth = const(2.dp),
            textHaloBlur = const(0.5.dp),
            textAnchor = const(SymbolAnchor.Top),
            textOffset = textOffset(0.dp, STOP_ICON_SIZE / 2 + STICKER_BORDER),
            textMaxWidth = const(8f.em),
            textOptional = const(true),
            hitPadding = 12.dp,
            onClick = { features ->
                val code = features.firstNotNullOfOrNull { feature ->
                    (feature.properties?.get("code") as? JsonPrimitive)?.content
                }
                if (code != null) onOpenStop(code)
                ClickResult.Consume
            },
        )
    }

    clusterZoom.mapState = mapState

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

    LaunchedEffect(mapState) {
        fun publish() {
            val bounds = mapState.viewport?.visibleBounds ?: return
            onVisibleBounds(bounds.toMapBounds())
        }
        while (mapState.viewport == null) delay(50.milliseconds)
        publish()
        mapState.events.collect { event ->
            when (event) {
                MapEvent.Idle, is MapEvent.CameraMoveEnded -> publish()
                else -> Unit
            }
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

    // A stop picked from the nearby list: fly to its pin.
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

    // Our own overlay: only the compass. The attribution is drawn by Home, above the sheet.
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
            // Drawn after stops (GL layers) and saved markers (overlay) so the user dot stays on top.
            userLocation?.let { user ->
                UserLocationMarker(
                    heading = heading,
                    bearing = { mapState.cameraPosition.bearing.toFloat() },
                    modifier = Modifier.placedAt(Position(latitude = user.latitude, longitude = user.longitude), Alignment.Center),
                )
            }
            // Below the menu button in the top-right corner.
            Box(Modifier.fillMaxSize().statusBarsPadding().padding(top = 68.dp, end = 12.dp)) {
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
                .background(Color(0xFF1674ED), CircleShape),
        )
    }
}

/**
 * What a cluster tap needs to zoom in. The map's layers are declared before the map state exists,
 * so the tap handler reads them from here once both are set.
 */
private class ClusterZoom {
    var mapState: MapState? = null
    var source: GeoJsonSource? = null
}

private fun List<Stop>.toFeatureCollection(preferGreek: Boolean): FeatureCollection<Point, JsonObject> =
    FeatureCollection(
        mapNotNull { stop ->
            val location = stop.location ?: return@mapNotNull null
            Feature(
                geometry = Point(Position(latitude = location.latitude, longitude = location.longitude)),
                properties = buildJsonObject {
                    put("code", stop.code)
                    put("name", stop.localizedName(preferGreek))
                },
            )
        },
    )

private fun VisibleBounds.toMapBounds(): MapBounds = MapBounds(
    south = south,
    west = west,
    north = north,
    east = east,
)

/** True once the camera's centre is far enough from [point] that the user pin looks left behind. */
private fun CameraPosition.isAwayFrom(point: GeoPoint): Boolean {
    val centerPoint = GeoPoint(latitude = center.latitude, longitude = center.longitude)
    val threshold = AWAY_METERS_AT_ZOOM_16 * 2.0.pow(16 - zoom)
    return centerPoint.distanceTo(point) > threshold
}
