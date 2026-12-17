package com.klaudjoshkurta.hopwise.domain.model

enum class StopAmenity { COVERED, SEATING, LIT_AT_NIGHT, ACCESSIBLE, ELECTRONIC_BOARD }

enum class AmenityStatus { CONFIRMED_YES, CONFIRMED_NO, UNVERIFIED_YES, UNVERIFIED_NO, CONTESTED, UNKNOWN }

enum class StopIssue { STOP_CLOSED, VERY_CROWDED, BOARD_BROKEN }

enum class AlertAction { CONFIRM, RESOLVE }

data class AmenitySummary(
    val amenity: StopAmenity,
    val yesCount: Int,
    val noCount: Int,
    val status: AmenityStatus,
    val myVote: Boolean?,
)

data class StopAlert(
    val id: String,
    val issue: StopIssue,
    val createdAtMillis: Long,
    val expiresAtMillis: Long,
    val confirmCount: Int,
    val resolveCount: Int,
    val myAction: AlertAction?,
    val isMine: Boolean,
)

data class StopCommunityInfo(
    val stopCode: String,
    val amenities: List<AmenitySummary>,
    val activeAlerts: List<StopAlert>,
)
