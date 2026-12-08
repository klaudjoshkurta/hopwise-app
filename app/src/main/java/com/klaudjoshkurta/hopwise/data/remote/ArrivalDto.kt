package com.klaudjoshkurta.hopwise.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * One entry of OASA's `getStopArrivals` response, e.g.
 * `{"route_code":5565,"veh_code":52311,"btime2":1}`.
 *
 * Fields are kept as raw nullable strings; parsing and validation happen in the mapper.
 */
@Serializable
data class ArrivalDto(
    @SerialName("route_code") val routeCode: String? = null,
    @SerialName("veh_code") val vehicleCode: String? = null,
    @SerialName("btime2") val minutes: String? = null,
)
