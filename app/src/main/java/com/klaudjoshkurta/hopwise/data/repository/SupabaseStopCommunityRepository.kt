package com.klaudjoshkurta.hopwise.data.repository

import com.klaudjoshkurta.hopwise.data.local.SettingsDataSource
import com.klaudjoshkurta.hopwise.data.remote.safeApiCall
import com.klaudjoshkurta.hopwise.data.remote.supabase.SupabaseCommunityApi
import com.klaudjoshkurta.hopwise.data.remote.supabase.dto.AmenitySummaryDto
import com.klaudjoshkurta.hopwise.data.remote.supabase.dto.GetStopCommunityInfoRequest
import com.klaudjoshkurta.hopwise.data.remote.supabase.dto.ReactToStopLiveReportRequest
import com.klaudjoshkurta.hopwise.data.remote.supabase.dto.StopAlertDto
import com.klaudjoshkurta.hopwise.data.remote.supabase.dto.StopCommunityInfoDto
import com.klaudjoshkurta.hopwise.data.remote.supabase.dto.SubmitStopLiveReportRequest
import com.klaudjoshkurta.hopwise.data.remote.supabase.dto.UpsertStopAmenityVoteRequest
import com.klaudjoshkurta.hopwise.domain.model.AlertAction
import com.klaudjoshkurta.hopwise.domain.model.AmenityStatus
import com.klaudjoshkurta.hopwise.domain.model.AmenitySummary
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.StopAlert
import com.klaudjoshkurta.hopwise.domain.model.StopAmenity
import com.klaudjoshkurta.hopwise.domain.model.StopCommunityInfo
import com.klaudjoshkurta.hopwise.domain.model.StopIssue
import com.klaudjoshkurta.hopwise.domain.model.map
import com.klaudjoshkurta.hopwise.domain.repository.StopCommunityRepository
import java.time.OffsetDateTime
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

@Singleton
class SupabaseStopCommunityRepository internal constructor(
    private val api: SupabaseCommunityApi,
    private val reporterId: suspend () -> String,
) : StopCommunityRepository {

    @Inject
    constructor(
        api: SupabaseCommunityApi,
        settings: SettingsDataSource,
    ) : this(api, settings::reporterId)

    private val cache = MutableStateFlow<Map<String, StopCommunityInfo>>(emptyMap())

    override fun observeStopCommunityInfo(stopCode: String): Flow<StopCommunityInfo?> =
        cache.map { it[stopCode] }.distinctUntilChanged()

    override suspend fun refreshStopCommunityInfo(stopCode: String): DataResult<Unit> =
        fetchAndCache(stopCode) { id ->
            api.getStopCommunityInfo(GetStopCommunityInfoRequest(stopCode = stopCode, reporterId = id))
        }.map {}

    override suspend fun voteAmenity(
        stopCode: String,
        amenity: StopAmenity,
        value: Boolean,
    ): DataResult<StopCommunityInfo> = fetchAndCache(stopCode) { id ->
        api.upsertStopAmenityVote(
            UpsertStopAmenityVoteRequest(
                stopCode = stopCode,
                amenity = amenity.toWire(),
                value = value,
                reporterId = id,
            ),
        )
    }

    override suspend fun submitLiveReport(
        stopCode: String,
        issue: StopIssue,
    ): DataResult<StopCommunityInfo> = fetchAndCache(stopCode) { id ->
        api.submitStopLiveReport(
            SubmitStopLiveReportRequest(
                stopCode = stopCode,
                issueType = issue.toWire(),
                reporterId = id,
            ),
        )
    }

    override suspend fun reactToLiveReport(
        stopCode: String,
        reportId: String,
        action: AlertAction,
    ): DataResult<StopCommunityInfo> = fetchAndCache(stopCode) { id ->
        api.reactToStopLiveReport(
            ReactToStopLiveReportRequest(
                reportId = reportId,
                action = action.toWire(),
                reporterId = id,
            ),
        )
    }

    private suspend fun fetchAndCache(
        stopCode: String,
        call: suspend (reporterId: String) -> StopCommunityInfoDto,
    ): DataResult<StopCommunityInfo> {
        val result = safeApiCall { call(reporterId()).toDomain() }
        if (result is DataResult.Success) {
            cache.update { it + (stopCode to result.data) }
        }
        return result
    }
}

internal fun StopCommunityInfoDto.toDomain(): StopCommunityInfo = StopCommunityInfo(
    stopCode = stopCode,
    amenities = amenities.mapNotNull { it.toDomain() },
    activeAlerts = activeAlerts.mapNotNull { it.toDomain() },
)

private fun AmenitySummaryDto.toDomain(): AmenitySummary? {
    val parsedAmenity = amenity.toStopAmenity() ?: return null
    val parsedStatus = status.toAmenityStatus() ?: return null
    return AmenitySummary(
        amenity = parsedAmenity,
        yesCount = yesCount,
        noCount = noCount,
        status = parsedStatus,
        myVote = myVote,
    )
}

private fun StopAlertDto.toDomain(): StopAlert? {
    val parsedIssue = issueType.toStopIssue() ?: return null
    val createdAtMillis = parseIsoMillis(createdAt) ?: return null
    val expiresAtMillis = parseIsoMillis(expiresAt) ?: return null
    return StopAlert(
        id = id,
        issue = parsedIssue,
        createdAtMillis = createdAtMillis,
        expiresAtMillis = expiresAtMillis,
        confirmCount = confirmCount,
        resolveCount = resolveCount,
        myAction = myAction?.toAlertAction(),
        isMine = isMine,
    )
}

private fun parseIsoMillis(value: String): Long? =
    runCatching { OffsetDateTime.parse(value).toInstant().toEpochMilli() }.getOrNull()

private fun StopAmenity.toWire(): String = when (this) {
    StopAmenity.COVERED -> "covered"
    StopAmenity.SEATING -> "seating"
    StopAmenity.LIT_AT_NIGHT -> "lit_at_night"
    StopAmenity.ACCESSIBLE -> "accessible"
    StopAmenity.ELECTRONIC_BOARD -> "electronic_board"
}

private fun String.toStopAmenity(): StopAmenity? = when (this) {
    "covered" -> StopAmenity.COVERED
    "seating" -> StopAmenity.SEATING
    "lit_at_night" -> StopAmenity.LIT_AT_NIGHT
    "accessible" -> StopAmenity.ACCESSIBLE
    "electronic_board" -> StopAmenity.ELECTRONIC_BOARD
    else -> null
}

private fun String.toAmenityStatus(): AmenityStatus? = when (this) {
    "confirmed_yes" -> AmenityStatus.CONFIRMED_YES
    "confirmed_no" -> AmenityStatus.CONFIRMED_NO
    "unverified_yes" -> AmenityStatus.UNVERIFIED_YES
    "unverified_no" -> AmenityStatus.UNVERIFIED_NO
    "contested" -> AmenityStatus.CONTESTED
    "unknown" -> AmenityStatus.UNKNOWN
    else -> null
}

private fun StopIssue.toWire(): String = when (this) {
    StopIssue.STOP_CLOSED -> "stop_closed"
    StopIssue.VERY_CROWDED -> "very_crowded"
    StopIssue.BOARD_BROKEN -> "board_broken"
}

private fun String.toStopIssue(): StopIssue? = when (this) {
    "stop_closed" -> StopIssue.STOP_CLOSED
    "very_crowded" -> StopIssue.VERY_CROWDED
    "board_broken" -> StopIssue.BOARD_BROKEN
    else -> null
}

private fun AlertAction.toWire(): String = when (this) {
    AlertAction.CONFIRM -> "confirm"
    AlertAction.RESOLVE -> "resolve"
}

private fun String.toAlertAction(): AlertAction? = when (this) {
    "confirm" -> AlertAction.CONFIRM
    "resolve" -> AlertAction.RESOLVE
    else -> null
}
