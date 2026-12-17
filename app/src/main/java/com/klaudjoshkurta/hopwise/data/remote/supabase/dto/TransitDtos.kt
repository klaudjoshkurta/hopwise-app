package com.klaudjoshkurta.hopwise.data.remote.supabase.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class DatasetVersionDto(
    @SerialName("version_id") val id: Int,
    @SerialName("valid_from") val validFrom: String?,
    @SerialName("valid_to") val validTo: String?,
)

@Serializable
data class SnapshotRequest(@SerialName("p_have_version") val haveVersion: Int? = null)

@Serializable
data class NextDeparturesRequest(
    @SerialName("p_stop_code") val stopCode: Int,
    @SerialName("p_limit") val limit: Int,
)

@Serializable
data class ScheduledDepartureDto(
    @SerialName("route_code") val routeCode: Int,
    @SerialName("line_code") val lineCode: Int,
    @SerialName("line_number") val lineNumber: String,
    val headsign: String?,
    @SerialName("scheduled_at") val scheduledAt: String,
    @SerialName("is_last_stop") val isLastStop: Boolean,
)
