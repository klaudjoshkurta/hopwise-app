package com.klaudjoshkurta.hopwise.ui.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.RectF
import androidx.core.graphics.scale
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.MapBusStop
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression.all
import org.maplibre.android.style.expressions.Expression.eq
import org.maplibre.android.style.expressions.Expression.get
import org.maplibre.android.style.expressions.Expression.interpolate
import org.maplibre.android.style.expressions.Expression.linear
import org.maplibre.android.style.expressions.Expression.literal
import org.maplibre.android.style.expressions.Expression.neq
import org.maplibre.android.style.expressions.Expression.stop
import org.maplibre.android.style.expressions.Expression.zoom
import org.maplibre.android.style.layers.PropertyFactory.iconAllowOverlap
import org.maplibre.android.style.layers.PropertyFactory.iconIgnorePlacement
import org.maplibre.android.style.layers.PropertyFactory.iconImage
import org.maplibre.android.style.layers.PropertyFactory.iconSize
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point

/**
 * Bus stops come from the OpenStreetMap data already inside OpenFreeMap's vector tiles (OpenMapTiles
 * schema: source-layer `poi`, `class = bus`), so markers sit where OSM mappers placed the stop. They
 * are drawn by a symbol layer with our bus icon; the style's own bus icons are hidden.
 *
 * The tapped stop is drawn again, larger, from a one-point GeoJSON source on top.
 */
internal object StopsLayer {
    /** The vector source both OpenFreeMap styles use. */
    private const val TILES_SOURCE_ID = "openmaptiles"
    private const val POI_SOURCE_LAYER = "poi"
    private const val CLASS_BUS = "bus"

    private const val BUS_STOPS_LAYER_ID = "hopwise-bus-stops"
    private const val SELECTED_SOURCE_ID = "hopwise-selected-stop"
    private const val SELECTED_LAYER_ID = "hopwise-selected-stop-layer"
    private const val ICON_ID = "hopwise-bus-stop"

    /** Marker size at zoom 17 and above; smaller when zoomed out. */
    private const val ICON_SIZE_DP = 36f
    private const val SELECTED_SCALE = 1.4f

    /** OpenMapTiles carries POIs (bus stops included) at zoom 14 and up. */
    const val MIN_ZOOM = 14f

    private val isBusStop = eq(get("class"), literal(CLASS_BUS))

    /** Adds the icon and layers. Must run again after every style change (theme switch). */
    fun addTo(style: Style, context: Context) {
        style.addImage(ICON_ID, busIcon(context))
        hideStyleBusIcons(style)
        if (style.getSource(TILES_SOURCE_ID) != null) {
            style.addLayer(
                SymbolLayer(BUS_STOPS_LAYER_ID, TILES_SOURCE_ID)
                    .withSourceLayer(POI_SOURCE_LAYER)
                    .withFilter(isBusStop)
                    .withProperties(
                        iconImage(ICON_ID),
                        iconSize(zoomedSize(1f / SELECTED_SCALE)),
                        // Every stop stays visible and tappable, even where markers overlap.
                        iconAllowOverlap(true),
                        iconIgnorePlacement(true),
                    )
                    .apply { minZoom = MIN_ZOOM },
            )
        }
        style.addSource(GeoJsonSource(SELECTED_SOURCE_ID))
        style.addLayer(
            SymbolLayer(SELECTED_LAYER_ID, SELECTED_SOURCE_ID).withProperties(
                iconImage(ICON_ID),
                iconSize(zoomedSize(1f)),
                iconAllowOverlap(true),
                iconIgnorePlacement(true),
            ),
        )
    }

    /** Highlights [stop] (or nothing). */
    fun setSelected(style: Style, stop: MapBusStop?) {
        val features = listOfNotNull(stop?.let { Feature.fromGeometry(it.location.toPoint()) })
        style.getSourceAs<GeoJsonSource>(SELECTED_SOURCE_ID)?.setGeoJson(FeatureCollection.fromFeatures(features))
    }

    /** The bus stop under a tap at ([x], [y]) screen pixels: the nearest marker within the touch radius. */
    fun busStopAt(map: MapLibreMap, x: Float, y: Float, touchRadiusPx: Float): MapBusStop? {
        val area = RectF(x - touchRadiusPx, y - touchRadiusPx, x + touchRadiusPx, y + touchRadiusPx)
        val feature = map.queryRenderedFeatures(area, BUS_STOPS_LAYER_ID).minByOrNull { feature ->
            val point = feature.geometry() as? Point ?: return@minByOrNull Float.MAX_VALUE
            val screen = map.projection.toScreenLocation(LatLng(point.latitude(), point.longitude()))
            (screen.x - x) * (screen.x - x) + (screen.y - y) * (screen.y - y)
        } ?: return null
        val point = feature.geometry() as? Point ?: return null
        fun text(key: String) = if (feature.hasNonNullValueForProperty(key)) feature.getStringProperty(key) else null
        return MapBusStop(
            location = GeoPoint(point.latitude(), point.longitude()),
            name = text("name"),
            nameLatin = text("name:latin") ?: text("name_en") ?: text("name_int"),
        )
    }

    /** The Liberty style draws bus stops with its own icon in its POI layers; leave those to us. */
    private fun hideStyleBusIcons(style: Style) {
        style.layers.filterIsInstance<SymbolLayer>()
            .filter { it.sourceLayer == POI_SOURCE_LAYER }
            .forEach { layer ->
                val notBus = neq(get("class"), literal(CLASS_BUS))
                layer.setFilter(layer.filter?.let { all(it, notBus) } ?: notBus)
            }
    }

    private fun zoomedSize(scale: Float) =
        interpolate(linear(), zoom(), stop(MIN_ZOOM, literal(0.6f * scale)), stop(17, literal(scale)))

    /**
     * MapLibre reads an image's pixel ratio from the bitmap density, so the icon is scaled for this
     * screen and tagged with its density. It is made at the selected size (36dp × 1.4), the largest
     * it is ever drawn, so it stays sharp; normal markers are drawn at 1/1.4 of it.
     */
    private fun busIcon(context: Context): Bitmap {
        val metrics = context.resources.displayMetrics
        val sizePx = (ICON_SIZE_DP * SELECTED_SCALE * metrics.density).toInt()
        val source = BitmapFactory.decodeResource(context.resources, R.drawable.map_bus_stop)
        return source.scale(sizePx, sizePx).apply { density = metrics.densityDpi }
    }

    private fun GeoPoint.toPoint(): Point = Point.fromLngLat(longitude, latitude)
}
