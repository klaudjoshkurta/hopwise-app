package com.klaudjoshkurta.hopwise.data.mapper

import com.klaudjoshkurta.hopwise.data.local.entity.ArrivalEntity
import com.klaudjoshkurta.hopwise.data.remote.dto.ArrivalDto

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
        reportedLine = lineCode.toCode(),
        fetchedAtMillis = fetchedAtMillis,
    )
}
