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
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.json.JsonNames("LineCode")
    @SerialName("line_code") val lineCode: LenientString? = null,
    @SerialName("veh_code") val vehicleCode: LenientString? = null,
    @SerialName("btime2") val minutes: LenientString? = null,
)
