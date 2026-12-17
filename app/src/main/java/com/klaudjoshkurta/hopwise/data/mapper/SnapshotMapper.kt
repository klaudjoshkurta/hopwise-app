package com.klaudjoshkurta.hopwise.data.mapper

import com.klaudjoshkurta.hopwise.data.local.entity.*
import com.klaudjoshkurta.hopwise.data.remote.supabase.dto.DatasetVersionDto
import com.klaudjoshkurta.hopwise.utils.SearchNormalizer
import kotlinx.serialization.json.*

data class NetworkSnapshot(
    val meta: DatasetMeta,
    val stops: List<StopEntity>,
    val lines: List<LineEntity>,
    val routes: List<RouteEntity>,
    val positions: List<RouteStopEntity>,
    val shapes: List<ShapeEntity>,
)

private val decoder = Json { ignoreUnknownKeys = true }

private fun JsonArray.text(index: Int) = (getOrNull(index) as? JsonPrimitive)?.contentOrNull?.cleaned()
private fun JsonArray.code(index: Int) = text(index)?.toIntOrNull()?.toString()

fun mapSnapshot(body: JsonElement): NetworkSnapshot? {
    if (body == JsonNull) return null
    val root = body.jsonObject
    val version = decoder.decodeFromJsonElement<DatasetVersionDto>(requireNotNull(root["version"]))
    fun rows(key: String) = requireNotNull(root[key] as? JsonArray).filterIsInstance<JsonArray>()

    val stops = rows("stops").mapNotNull { row ->
        val code = row.code(0) ?: return@mapNotNull null
        val name = row.text(1) ?: code
        val lat = row.text(3)?.toDoubleOrNull()?.takeIf { it in -90.0..90.0 } ?: return@mapNotNull null
        val lon = row.text(4)?.toDoubleOrNull()?.takeIf { it in -180.0..180.0 } ?: return@mapNotNull null
        StopEntity(code, name, null, lat, lon, SearchNormalizer.searchKey(name, code), row.text(2).orEmpty())
    }
    val lines = rows("routes").mapNotNull { row ->
        val code = row.code(0) ?: return@mapNotNull null
        val id = row.text(1) ?: return@mapNotNull null
        val name = row.text(2) ?: id
        val kind = row.text(3)?.takeIf { it == "bus" || it == "trolley" } ?: return@mapNotNull null
        val trips = row.text(6)?.toBooleanStrictOrNull() ?: return@mapNotNull null
        LineEntity(code, id, name, null,
            SearchNormalizer.searchKey(id, SearchNormalizer.normalizeLineId(id), name), kind, row.text(4), trips)
    }
    val positions = mutableListOf<RouteStopEntity>()
    val routes = rows("patterns").mapNotNull { row ->
        val pattern = row.code(0) ?: return@mapNotNull null
        val route = row.code(1) ?: return@mapNotNull null
        val line = row.code(2) ?: return@mapNotNull null
        val sequence = row.getOrNull(5) as? JsonArray ?: return@mapNotNull null
        val codes = sequence.indices.map { sequence.code(it) ?: return@mapNotNull null }
        if (codes.isEmpty()) return@mapNotNull null
        codes.forEachIndexed { index, code -> positions.add(RouteStopEntity(route, index + 1, code)) }
        RouteEntity(pattern, route, line, row.text(4) ?: route, null)
    }
    val shapes = rows("shapes").mapNotNull { row ->
        ShapeEntity(row.code(0) ?: return@mapNotNull null, row.text(1) ?: return@mapNotNull null)
    }
    require(stops.isNotEmpty() && lines.isNotEmpty() && routes.isNotEmpty() && shapes.isNotEmpty())
    return NetworkSnapshot(DatasetMeta(version.id, version.validFrom, version.validTo),
        stops, lines, routes, positions, shapes)
}
