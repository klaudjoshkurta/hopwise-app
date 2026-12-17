package com.klaudjoshkurta.hopwise.data.remote

import com.klaudjoshkurta.hopwise.data.remote.supabase.dto.GetStopCommunityInfoRequest
import com.klaudjoshkurta.hopwise.data.remote.supabase.dto.ReactToStopLiveReportRequest
import com.klaudjoshkurta.hopwise.data.remote.supabase.dto.SubmitStopLiveReportRequest
import com.klaudjoshkurta.hopwise.data.remote.supabase.dto.UpsertStopAmenityVoteRequest
import com.klaudjoshkurta.hopwise.data.repository.toDomain
import com.klaudjoshkurta.hopwise.di.SupabaseModule
import com.klaudjoshkurta.hopwise.domain.model.AlertAction
import com.klaudjoshkurta.hopwise.domain.model.AmenityStatus
import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.StopAmenity
import com.klaudjoshkurta.hopwise.domain.model.StopIssue
import java.time.OffsetDateTime
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CommunityApiTest {

    private val exampleResponse = """
        {
          "stop_code": "999",
          "amenities": [
            {"amenity": "covered", "yes_count": 2, "no_count": 0, "status": "confirmed_yes", "my_vote": true},
            {"amenity": "seating", "yes_count": 0, "no_count": 0, "status": "unknown", "my_vote": null}
          ],
          "active_alerts": [
            {
              "id": "20d31d47-26af-49c1-925e-f530ffd72f6f",
              "issue_type": "stop_closed",
              "created_at": "2026-12-17T17:50:42.803745+00:00",
              "expires_at": "2026-12-17T21:50:42.803745+00:00",
              "confirm_count": 2,
              "resolve_count": 0,
              "my_action": "confirm",
              "is_mine": true
            }
          ]
        }
    """.trimIndent()

    @Test
    fun pathsHeadersBodiesAndParsing() = runTest {
        val captured = mutableListOf<Pair<String, String>>()
        val api = SupabaseModule.createCommunity("https://example.invalid", "placeholder") {
            addInterceptor { chain ->
                val request = chain.request()
                assertEquals("POST", request.method)
                assertEquals("placeholder", request.header("apikey"))
                assertEquals("Bearer placeholder", request.header("Authorization"))
                assertNull(request.header("Content-Profile"))
                assertNull(request.header("Accept-Profile"))
                val buffer = Buffer()
                request.body!!.writeTo(buffer)
                captured += request.url.encodedPath to buffer.readUtf8()
                Response.Builder()
                    .request(request)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(exampleResponse.toResponseBody("application/json".toMediaType()))
                    .build()
            }
        }

        val readDto = api.getStopCommunityInfo(GetStopCommunityInfoRequest(stopCode = "999", reporterId = "uuid-1"))
        api.getStopCommunityInfo(GetStopCommunityInfoRequest(stopCode = "-2"))
        api.upsertStopAmenityVote(UpsertStopAmenityVoteRequest("999", "covered", true, "uuid-1"))
        api.submitStopLiveReport(SubmitStopLiveReportRequest("999", "stop_closed", "uuid-1"))
        api.reactToStopLiveReport(ReactToStopLiveReportRequest("20d31d47-26af-49c1-925e-f530ffd72f6f", "confirm", "uuid-1"))

        assertEquals(
            listOf(
                "/rest/v1/rpc/get_stop_community_info" to """{"p_stop_code":"999","p_reporter_id":"uuid-1"}""",
                "/rest/v1/rpc/get_stop_community_info" to """{"p_stop_code":"-2"}""",
                "/rest/v1/rpc/upsert_stop_amenity_vote" to """{"p_stop_code":"999","p_amenity":"covered","p_value":true,"p_reporter_id":"uuid-1"}""",
                "/rest/v1/rpc/submit_stop_live_report" to """{"p_stop_code":"999","p_issue_type":"stop_closed","p_reporter_id":"uuid-1"}""",
                "/rest/v1/rpc/react_to_stop_live_report" to """{"p_report_id":"20d31d47-26af-49c1-925e-f530ffd72f6f","p_action":"confirm","p_reporter_id":"uuid-1"}""",
            ),
            captured,
        )

        val info = readDto.toDomain()
        assertEquals("999", info.stopCode)
        assertEquals(2, info.amenities.size)
        assertEquals(StopAmenity.COVERED, info.amenities[0].amenity)
        assertEquals(AmenityStatus.CONFIRMED_YES, info.amenities[0].status)
        assertEquals(true, info.amenities[0].myVote)
        assertEquals(StopAmenity.SEATING, info.amenities[1].amenity)
        assertEquals(AmenityStatus.UNKNOWN, info.amenities[1].status)
        assertNull(info.amenities[1].myVote)

        val alert = info.activeAlerts.single()
        assertEquals("20d31d47-26af-49c1-925e-f530ffd72f6f", alert.id)
        assertEquals(StopIssue.STOP_CLOSED, alert.issue)
        assertEquals(OffsetDateTime.parse("2026-12-17T17:50:42.803745+00:00").toInstant().toEpochMilli(), alert.createdAtMillis)
        assertEquals(OffsetDateTime.parse("2026-12-17T21:50:42.803745+00:00").toInstant().toEpochMilli(), alert.expiresAtMillis)
        assertEquals(2, alert.confirmCount)
        assertEquals(0, alert.resolveCount)
        assertEquals(AlertAction.CONFIRM, alert.myAction)
        assertTrue(alert.isMine)
    }

    @Test
    fun mapsCommunityErrorsAndMissingConfig() = runTest {
        var status = 400
        var errorBody = """{"code":"P0001","message":"rate_limited"}"""
        val api = SupabaseModule.createCommunity("https://example.invalid", "placeholder") {
            addInterceptor { chain ->
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(status)
                    .message("Bad Request")
                    .body(errorBody.toResponseBody("application/json".toMediaType()))
                    .build()
            }
        }

        assertEquals(
            DataResult.Failure(DataError.RateLimited),
            safeApiCall { api.submitStopLiveReport(SubmitStopLiveReportRequest("999", "stop_closed", "uuid-1")) },
        )

        errorBody = """{"code":"22023","message":"report_not_active"}"""
        assertEquals(
            DataResult.Failure(DataError.ReportNotActive),
            safeApiCall { api.reactToStopLiveReport(ReactToStopLiveReportRequest("id-1", "confirm", "uuid-1")) },
        )

        errorBody = """{"code":"22023","message":"report_not_found"}"""
        assertEquals(
            DataResult.Failure(DataError.ReportNotActive),
            safeApiCall { api.reactToStopLiveReport(ReactToStopLiveReportRequest("id-1", "resolve", "uuid-1")) },
        )

        errorBody = """{"code":"22023","message":"unknown_stop"}"""
        assertEquals(
            DataResult.Failure(DataError.Http(400)),
            safeApiCall { api.getStopCommunityInfo(GetStopCommunityInfoRequest("999999", "uuid-1")) },
        )

        errorBody = "not json"
        assertEquals(
            DataResult.Failure(DataError.Http(400)),
            safeApiCall { api.getStopCommunityInfo(GetStopCommunityInfoRequest("999", "uuid-1")) },
        )

        status = 500
        errorBody = "{}"
        assertEquals(
            DataResult.Failure(DataError.Http(500)),
            safeApiCall { api.getStopCommunityInfo(GetStopCommunityInfoRequest("999", "uuid-1")) },
        )

        assertEquals(
            DataResult.Failure(DataError.MissingTransitConfiguration),
            safeApiCall {
                SupabaseModule.createCommunity("", "")
                    .getStopCommunityInfo(GetStopCommunityInfoRequest("999"))
            },
        )
    }
}
