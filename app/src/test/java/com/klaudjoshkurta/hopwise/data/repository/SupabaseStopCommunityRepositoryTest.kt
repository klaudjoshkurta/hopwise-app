package com.klaudjoshkurta.hopwise.data.repository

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
import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.StopAmenity
import com.klaudjoshkurta.hopwise.domain.model.StopIssue
import java.io.IOException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SupabaseStopCommunityRepositoryTest {

    private var response = StopCommunityInfoDto(
        stopCode = "-2",
        amenities = listOf(
            AmenitySummaryDto("covered", 3, 0, "confirmed_yes", true),
            AmenitySummaryDto("seating", 0, 2, "confirmed_no", false),
            AmenitySummaryDto("lit_at_night", 1, 0, "unverified_yes", true),
            AmenitySummaryDto("accessible", 0, 1, "unverified_no", null),
            AmenitySummaryDto("electronic_board", 1, 1, "contested", null),
            AmenitySummaryDto("future_amenity", 5, 0, "confirmed_yes", null),
            AmenitySummaryDto("covered", 1, 0, "future_status", null),
        ),
        activeAlerts = listOf(
            StopAlertDto("a1", "stop_closed", "2026-12-17T10:00:00.123456+00:00", "2026-12-17T14:00:00.123456+00:00", 2, 0, "confirm", true),
            StopAlertDto("a2", "very_crowded", "2026-12-17T10:05:00+00:00", "2026-12-17T14:05:00+00:00", 1, 1, "resolve", false),
            StopAlertDto("a3", "board_broken", "2026-12-17T10:10:00+00:00", "2026-12-17T14:10:00+00:00", 1, 0, "future_action", false),
            StopAlertDto("a4", "future_issue", "2026-12-17T10:15:00+00:00", "2026-12-17T14:15:00+00:00", 1, 0, null, false),
        ),
    )
    private var failNext = false
    private val lastRequests = mutableListOf<Any>()

    private val api = object : SupabaseCommunityApi {
        override suspend fun getStopCommunityInfo(body: GetStopCommunityInfoRequest): StopCommunityInfoDto {
            lastRequests += body
            if (failNext) throw IOException("offline")
            return response
        }

        override suspend fun upsertStopAmenityVote(body: UpsertStopAmenityVoteRequest): StopCommunityInfoDto {
            lastRequests += body
            if (failNext) throw IOException("offline")
            return response
        }

        override suspend fun submitStopLiveReport(body: SubmitStopLiveReportRequest): StopCommunityInfoDto {
            lastRequests += body
            if (failNext) throw IOException("offline")
            return response
        }

        override suspend fun reactToStopLiveReport(body: ReactToStopLiveReportRequest): StopCommunityInfoDto {
            lastRequests += body
            if (failNext) throw IOException("offline")
            return response
        }
    }

    private val repo = SupabaseStopCommunityRepository(api = api, reporterId = { "device-uuid" })

    @Test
    fun mapsAllStatusesAndIssuesAndDropsUnknownValues() = runTest {
        assertNull(repo.observeStopCommunityInfo("-2").first())

        val refresh = repo.refreshStopCommunityInfo("-2")
        assertEquals(DataResult.Success(Unit), refresh)
        assertEquals(GetStopCommunityInfoRequest("-2", "device-uuid"), lastRequests.last())

        val cached = requireNotNull(repo.observeStopCommunityInfo("-2").first())
        assertEquals("-2", cached.stopCode)
        assertEquals(
            listOf(
                StopAmenity.COVERED to AmenityStatus.CONFIRMED_YES,
                StopAmenity.SEATING to AmenityStatus.CONFIRMED_NO,
                StopAmenity.LIT_AT_NIGHT to AmenityStatus.UNVERIFIED_YES,
                StopAmenity.ACCESSIBLE to AmenityStatus.UNVERIFIED_NO,
                StopAmenity.ELECTRONIC_BOARD to AmenityStatus.CONTESTED,
            ),
            cached.amenities.map { it.amenity to it.status },
        )
        assertEquals(
            listOf(
                StopIssue.STOP_CLOSED to AlertAction.CONFIRM,
                StopIssue.VERY_CROWDED to AlertAction.RESOLVE,
                StopIssue.BOARD_BROKEN to null,
            ),
            cached.activeAlerts.map { it.issue to it.myAction },
        )
    }

    @Test
    fun cacheUpdatesOnSuccessfulWriteAndRemainsUnchangedOnFailure() = runTest {
        repo.refreshStopCommunityInfo("-2")
        val initial = requireNotNull(repo.observeStopCommunityInfo("-2").first())

        val updatedDto = StopCommunityInfoDto(
            stopCode = "-2",
            amenities = listOf(AmenitySummaryDto("seating", 1, 0, "unknown", null)),
            activeAlerts = emptyList(),
        )
        response = updatedDto

        val voteResult = repo.voteAmenity("-2", StopAmenity.SEATING, true)
        assertTrue(voteResult is DataResult.Success)
        assertEquals(UpsertStopAmenityVoteRequest("-2", "seating", true, "device-uuid"), lastRequests.last())
        val afterVote = requireNotNull(repo.observeStopCommunityInfo("-2").first())
        assertEquals(AmenityStatus.UNKNOWN, afterVote.amenities.single().status)
        assertTrue(afterVote != initial)

        failNext = true
        val failedSubmit = repo.submitLiveReport("-2", StopIssue.BOARD_BROKEN)
        assertEquals(DataResult.Failure(DataError.Network), failedSubmit)
        assertEquals(afterVote, repo.observeStopCommunityInfo("-2").first())

        val failedReact = repo.reactToLiveReport("-2", "a1", AlertAction.RESOLVE)
        assertEquals(DataResult.Failure(DataError.Network), failedReact)
        assertEquals(afterVote, repo.observeStopCommunityInfo("-2").first())
    }
}
