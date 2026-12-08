package com.klaudjoshkurta.hopwise.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/*
 * Raw OASA response shapes. Every field is a nullable LenientString: the API mixes strings and
 * numbers and sometimes omits fields, so all parsing and validation happen in the mappers.
 */

/** `getStopArrivals`, e.g. `{"route_code":"2045","veh_code":20256,"btime2":"3"}`. */
@Serializable
data class ArrivalDto(
    @SerialName("route_code") val routeCode: LenientString? = null,
    @SerialName("veh_code") val vehicleCode: LenientString? = null,
    @SerialName("btime2") val minutes: LenientString? = null,
)

/** `webRoutesForStop`: the routes (line + direction) that serve a stop. */
@Serializable
data class RouteForStopDto(
    @SerialName("RouteCode") val routeCode: LenientString? = null,
    @SerialName("LineCode") val lineCode: LenientString? = null,
    @SerialName("LineID") val lineId: LenientString? = null,
    @SerialName("RouteDescr") val description: LenientString? = null,
    @SerialName("RouteDescrEng") val descriptionEnglish: LenientString? = null,
    @SerialName("RouteType") val routeType: LenientString? = null,
)

/** `getStopNameAndXY`. */
@Serializable
data class StopNameDto(
    @SerialName("stop_descr") val name: LenientString? = null,
    @SerialName("stop_descr_matrix_eng") val nameEnglish: LenientString? = null,
    @SerialName("stop_lat") val latitude: LenientString? = null,
    @SerialName("stop_lng") val longitude: LenientString? = null,
)

/** `getClosestStops`. `distance` is in degrees, so we compute metres ourselves. */
@Serializable
data class ClosestStopDto(
    @SerialName("StopCode") val stopCode: LenientString? = null,
    @SerialName("StopDescr") val name: LenientString? = null,
    @SerialName("StopDescrEng") val nameEnglish: LenientString? = null,
    @SerialName("StopLat") val latitude: LenientString? = null,
    @SerialName("StopLng") val longitude: LenientString? = null,
    @SerialName("distance") val distance: LenientString? = null,
)

/** `webGetLines`. */
@Serializable
data class LineDto(
    @SerialName("LineCode") val lineCode: LenientString? = null,
    @SerialName("LineID") val lineId: LenientString? = null,
    @SerialName("LineDescr") val description: LenientString? = null,
    @SerialName("LineDescrEng") val descriptionEnglish: LenientString? = null,
)

/** `webGetRoutes`: the directions of a line. */
@Serializable
data class RouteDto(
    @SerialName("RouteCode") val routeCode: LenientString? = null,
    @SerialName("LineCode") val lineCode: LenientString? = null,
    @SerialName("RouteDescr") val description: LenientString? = null,
    @SerialName("RouteDescrEng") val descriptionEnglish: LenientString? = null,
    @SerialName("RouteType") val routeType: LenientString? = null,
)

/** `webGetStops`: the ordered stops of a route. */
@Serializable
data class RouteStopDto(
    @SerialName("StopCode") val stopCode: LenientString? = null,
    @SerialName("StopDescr") val name: LenientString? = null,
    @SerialName("StopDescrEng") val nameEnglish: LenientString? = null,
    @SerialName("StopLat") val latitude: LenientString? = null,
    @SerialName("StopLng") val longitude: LenientString? = null,
    @SerialName("RouteStopOrder") val order: LenientString? = null,
)
