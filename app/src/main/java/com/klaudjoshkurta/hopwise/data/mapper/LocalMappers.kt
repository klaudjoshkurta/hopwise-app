package com.klaudjoshkurta.hopwise.data.mapper

import com.klaudjoshkurta.hopwise.data.local.entity.ArrivalWithRoute
import com.klaudjoshkurta.hopwise.data.local.entity.FavoriteStopWithDetails
import com.klaudjoshkurta.hopwise.data.local.entity.LineEntity
import com.klaudjoshkurta.hopwise.data.local.entity.RouteEntity
import com.klaudjoshkurta.hopwise.data.local.entity.StopEntity
import com.klaudjoshkurta.hopwise.domain.model.Arrival
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.Line
import com.klaudjoshkurta.hopwise.domain.model.Route
import com.klaudjoshkurta.hopwise.domain.model.Stop

/* Entity → domain mappers. */

private fun geoPointOrNull(latitude: Double?, longitude: Double?): GeoPoint? =
    if (latitude != null && longitude != null) GeoPoint(latitude, longitude) else null

fun StopEntity.toDomain() = Stop(
    code = code,
    nameGreek = nameGreek,
    nameEnglish = nameEnglish,
    location = geoPointOrNull(latitude, longitude),
)

fun FavoriteStopWithDetails.toDomain() = Stop(
    code = stopCode,
    nameGreek = nameGreek ?: stopCode,
    nameEnglish = nameEnglish,
    location = geoPointOrNull(latitude, longitude),
)

fun ArrivalWithRoute.toDomain() = Arrival(
    routeCode = routeCode,
    vehicleCode = vehicleCode,
    minutesUntilArrival = minutes,
    lineCode = lineCode,
    lineId = lineId,
    routeNameGreek = nameGreek,
    routeNameEnglish = nameEnglish,
)

fun LineEntity.toDomain() = Line(code = code, id = lineId, nameGreek = nameGreek, nameEnglish = nameEnglish)

fun RouteEntity.toDomain() = Route(code = code, lineCode = lineCode, nameGreek = nameGreek, nameEnglish = nameEnglish)
