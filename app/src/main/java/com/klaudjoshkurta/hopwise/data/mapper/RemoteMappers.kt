package com.klaudjoshkurta.hopwise.data.mapper

import com.klaudjoshkurta.hopwise.data.local.entity.ArrivalEntity
import com.klaudjoshkurta.hopwise.data.local.entity.LineEntity
import com.klaudjoshkurta.hopwise.data.local.entity.RouteEntity
import com.klaudjoshkurta.hopwise.data.local.entity.RouteStopEntity
import com.klaudjoshkurta.hopwise.data.local.entity.StopEntity
import com.klaudjoshkurta.hopwise.data.local.entity.StopRouteEntity
import com.klaudjoshkurta.hopwise.data.remote.dto.ArrivalDto
import com.klaudjoshkurta.hopwise.data.remote.dto.ClosestStopDto
import com.klaudjoshkurta.hopwise.data.remote.dto.LineDto
import com.klaudjoshkurta.hopwise.data.remote.dto.RouteDto
import com.klaudjoshkurta.hopwise.data.remote.dto.RouteForStopDto
import com.klaudjoshkurta.hopwise.data.remote.dto.RouteStopDto
import com.klaudjoshkurta.hopwise.data.remote.dto.StopNameDto
import com.klaudjoshkurta.hopwise.domain.search.SearchNormalizer

/*
 * DTO → entity mappers. They are the defensive-parsing layer: every function returns null for an
 * entry it can't make sense of, so one bad row never breaks a whole response.
 */

/** Trims, and treats blank text and the literal "null" as missing. */
internal fun String?.cleaned(): String? =
    this?.trim()?.takeUnless { it.isEmpty() || it.equals("null", ignoreCase = true) }

/** Parses "3", "3.0" or " 3 " as 3. */
internal fun String?.toIntLenient(): Int? {
    val text = cleaned() ?: return null
    return text.toIntOrNull() ?: text.toDoubleOrNull()?.toInt()
}

/** Parses a coordinate; zero means "unknown" in OASA data. */
internal fun String?.toCoordinate(): Double? =
    cleaned()?.replace(',', '.')?.toDoubleOrNull()?.takeIf { it != 0.0 }

/** Integer codes sometimes arrive as "2045.0"; keep them as clean strings. */
internal fun String?.toCode(): String? {
    val text = cleaned() ?: return null
    return text.toDoubleOrNull()?.takeIf { it % 1.0 == 0.0 && !text.contains('e', true) }
        ?.toLong()?.toString()
        ?: text
}

fun ArrivalDto.toEntity(stopCode: String, fetchedAtMillis: Long): ArrivalEntity? {
    return ArrivalEntity(
        stopCode = stopCode,
        routeCode = routeCode.toCode() ?: return null,
        vehicleCode = vehicleCode.toCode() ?: "",
        minutes = minutes.toIntLenient() ?: return null,
        fetchedAtMillis = fetchedAtMillis,
    )
}

fun RouteForStopDto.toEntity(stopCode: String): StopRouteEntity? = StopRouteEntity(
    stopCode = stopCode,
    routeCode = routeCode.toCode() ?: return null,
    lineCode = lineCode.toCode(),
    lineId = lineId.cleaned(),
    nameGreek = description.cleaned(),
    nameEnglish = descriptionEnglish.cleaned(),
)

fun stopEntity(
    code: String,
    nameGreek: String?,
    nameEnglish: String?,
    latitude: Double?,
    longitude: Double?,
): StopEntity {
    // Fall back to the English name (or the code) if the Greek one is missing.
    val greek = nameGreek ?: nameEnglish ?: code
    return StopEntity(
        code = code,
        nameGreek = greek,
        nameEnglish = nameEnglish,
        latitude = latitude,
        longitude = longitude,
        searchKey = SearchNormalizer.searchKey(greek, nameEnglish, code),
    )
}

fun StopNameDto.toEntity(stopCode: String): StopEntity? {
    if (name.cleaned() == null && nameEnglish.cleaned() == null) return null
    return stopEntity(stopCode, name.cleaned(), nameEnglish.cleaned(), latitude.toCoordinate(), longitude.toCoordinate())
}

fun ClosestStopDto.toEntity(): StopEntity? {
    val code = stopCode.toCode() ?: return null
    return stopEntity(code, name.cleaned(), nameEnglish.cleaned(), latitude.toCoordinate(), longitude.toCoordinate())
}

fun RouteStopDto.toStopEntity(): StopEntity? {
    val code = stopCode.toCode() ?: return null
    return stopEntity(code, name.cleaned(), nameEnglish.cleaned(), latitude.toCoordinate(), longitude.toCoordinate())
}

fun LineDto.toEntity(): LineEntity? {
    val code = lineCode.toCode() ?: return null
    val id = lineId.cleaned() ?: return null
    val greek = description.cleaned() ?: descriptionEnglish.cleaned() ?: id
    val english = descriptionEnglish.cleaned()
    return LineEntity(
        code = code,
        lineId = id,
        nameGreek = greek,
        nameEnglish = english,
        searchKey = SearchNormalizer.searchKey(id, SearchNormalizer.normalizeLineId(id), greek, english),
    )
}

fun RouteDto.toEntity(fallbackLineCode: String): RouteEntity? {
    val code = routeCode.toCode() ?: return null
    val greek = description.cleaned() ?: descriptionEnglish.cleaned() ?: code
    return RouteEntity(
        code = code,
        lineCode = lineCode.toCode() ?: fallbackLineCode,
        nameGreek = greek,
        nameEnglish = descriptionEnglish.cleaned(),
    )
}

/** Route stops, ordered by `RouteStopOrder` (or by response order when it's missing). */
fun List<RouteStopDto>.toRouteStopEntities(routeCode: String): List<RouteStopEntity> =
    mapIndexedNotNull { index, dto ->
        val stopCode = dto.stopCode.toCode() ?: return@mapIndexedNotNull null
        RouteStopEntity(routeCode = routeCode, stopOrder = dto.order.toIntLenient() ?: (index + 1), stopCode = stopCode)
    }.distinctBy { it.stopOrder }
