package com.klaudjoshkurta.hopwise.data.remote.supabase.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class GetStopCommunityInfoRequest(
    @SerialName("p_stop_code") val stopCode: String,
    @SerialName("p_reporter_id") val reporterId: String? = null,
)

@Serializable
data class UpsertStopAmenityVoteRequest(
    @SerialName("p_stop_code") val stopCode: String,
    @SerialName("p_amenity") val amenity: String,
    @SerialName("p_value") val value: Boolean,
    @SerialName("p_reporter_id") val reporterId: String,
)

@Serializable
data class SubmitStopLiveReportRequest(
    @SerialName("p_stop_code") val stopCode: String,
    @SerialName("p_issue_type") val issueType: String,
    @SerialName("p_reporter_id") val reporterId: String,
)

@Serializable
data class ReactToStopLiveReportRequest(
    @SerialName("p_report_id") val reportId: String,
    @SerialName("p_action") val action: String,
    @SerialName("p_reporter_id") val reporterId: String,
)

@Serializable
data class StopCommunityInfoDto(
    @SerialName("stop_code") val stopCode: String,
    val amenities: List<AmenitySummaryDto> = emptyList(),
    @SerialName("active_alerts") val activeAlerts: List<StopAlertDto> = emptyList(),
)

@Serializable
data class AmenitySummaryDto(
    val amenity: String,
    @SerialName("yes_count") val yesCount: Int = 0,
    @SerialName("no_count") val noCount: Int = 0,
    val status: String,
    @SerialName("my_vote") val myVote: Boolean? = null,
)

@Serializable
data class StopAlertDto(
    val id: String,
    @SerialName("issue_type") val issueType: String,
    @SerialName("created_at") val createdAt: String,
    @SerialName("expires_at") val expiresAt: String,
    @SerialName("confirm_count") val confirmCount: Int = 0,
    @SerialName("resolve_count") val resolveCount: Int = 0,
    @SerialName("my_action") val myAction: String? = null,
    @SerialName("is_mine") val isMine: Boolean = false,
)
