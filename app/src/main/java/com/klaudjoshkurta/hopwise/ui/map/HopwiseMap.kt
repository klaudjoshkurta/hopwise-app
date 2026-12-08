package com.klaudjoshkurta.hopwise.ui.map

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.klaudjoshkurta.hopwise.domain.model.MapBusStop
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style

/** Vector styles served by OpenFreeMap: free, no API key, OpenStreetMap data. */
object OpenFreeMapStyles {
    const val LIGHT = "https://tiles.openfreemap.org/styles/liberty"
    const val DARK = "https://tiles.openfreemap.org/styles/dark"
}

/** Where the camera starts: central Athens (Syntagma), close enough for bus stops to show. */
private val AthensCenter = MapCamera(latitude = 37.9755, longitude = 23.7348, zoom = 15.0)

/** The part of the camera worth restoring when the user comes back to the map. */
data class MapCamera(val latitude: Double, val longitude: Double, val zoom: Double, val bearing: Double = 0.0)

private val MapCameraSaver = Saver<MapCamera, DoubleArray>(
    save = { doubleArrayOf(it.latitude, it.longitude, it.zoom, it.bearing) },
    restore = { MapCamera(it[0], it[1], it[2], it[3]) },
)

/**
 * Full-bleed MapLibre map of OpenFreeMap tiles with their OpenStreetMap bus stops ([StopsLayer]).
 * MapView is a classic View, so it is hosted in [AndroidView] and driven by the screen's
 * lifecycle; the camera survives navigation and rotation.
 *
 * Attribution and the MapLibre logo are switched off for now: see DECISIONS.md, they must come
 * back (in some form) before release.
 */
@Composable
fun HopwiseMap(
    selectedStop: MapBusStop?,
    onBusStopClick: (MapBusStop) -> Unit,
    onZoomChanged: (zoom: Double) -> Unit,
    modifier: Modifier = Modifier,
    darkTheme: Boolean = isSystemInDarkTheme(),
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val currentOnBusStopClick by rememberUpdatedState(onBusStopClick)
    val currentOnZoomChanged by rememberUpdatedState(onZoomChanged)
    // The style currently on the map with the stops layer added; null while a style is loading.
    var loadedStyle by remember { mutableStateOf<Style?>(null) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val statusBarTop = WindowInsets.statusBars.getTop(LocalDensity.current)
    var camera by rememberSaveable(stateSaver = MapCameraSaver) { mutableStateOf(AthensCenter) }
    val styleUri = if (darkTheme) OpenFreeMapStyles.DARK else OpenFreeMapStyles.LIGHT

    val mapView = remember { createMapView(context, camera) }

    // Mirror the lifecycle into the MapView. addObserver replays events up to the current state, so
    // the view always matches it; on dispose we walk it back down before destroying it.
    DisposableEffect(lifecycle, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            val state = lifecycle.currentState
            if (state.isAtLeast(Lifecycle.State.RESUMED)) mapView.onPause()
            if (state.isAtLeast(Lifecycle.State.STARTED)) mapView.onStop()
            mapView.onDestroy()
        }
    }

    LaunchedEffect(mapView) {
        mapView.getMapAsync { map ->
            map.addOnCameraIdleListener {
                val position = map.cameraPosition
                val target = position.target ?: return@addOnCameraIdleListener
                camera = MapCamera(target.latitude, target.longitude, position.zoom, position.bearing)
                currentOnZoomChanged(position.zoom)
            }
            val touchRadiusPx = with(density) { STOP_TOUCH_RADIUS.toPx() }
            map.addOnMapClickListener { point ->
                val screen = map.projection.toScreenLocation(point)
                val busStop = StopsLayer.busStopAt(map, screen.x, screen.y, touchRadiusPx)
                busStop?.let(currentOnBusStopClick)
                busStop != null
            }
        }
    }

    LaunchedEffect(mapView, styleUri) {
        mapView.getMapAsync { map ->
            // Position the camera once the style is in and the view has its size: an initial camera
            // given before layout lands off-centre. Also restores the camera after a theme switch.
            loadedStyle = null
            map.setStyle(Style.Builder().fromUri(styleUri)) { style ->
                StopsLayer.addTo(style, context)
                loadedStyle = style
                map.moveCamera(CameraUpdateFactory.newCameraPosition(camera.toCameraPosition()))
            }
        }
    }

    LaunchedEffect(loadedStyle, selectedStop) {
        loadedStyle?.let { StopsLayer.setSelected(it, selectedStop) }
    }

    // Keep the compass (shown only when rotated) clear of the status bar in edge-to-edge.
    LaunchedEffect(mapView, statusBarTop) {
        mapView.getMapAsync { map ->
            val ui = map.uiSettings
            ui.setCompassMargins(ui.compassMarginLeft, statusBarTop + ui.compassMarginRight, ui.compassMarginRight, 0)
        }
    }

    AndroidView(factory = { mapView }, modifier = modifier)
}

/** Taps this close to a marker select it (48dp touch target). */
private val STOP_TOUCH_RADIUS = 24.dp

private fun MapCamera.toCameraPosition(): CameraPosition =
    CameraPosition.Builder().target(LatLng(latitude, longitude)).zoom(zoom).bearing(bearing).build()

private fun createMapView(context: Context, camera: MapCamera): MapView {
    MapLibre.getInstance(context.applicationContext)
    val options = MapLibreMapOptions.createFromAttributes(context)
        .attributionEnabled(false)
        .logoEnabled(false)
        .camera(camera.toCameraPosition())
    return MapView(context, options).apply { onCreate(null) }
}
