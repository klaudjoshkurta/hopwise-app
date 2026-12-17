package com.klaudjoshkurta.hopwise.data.remote.supabase

import com.klaudjoshkurta.hopwise.data.remote.supabase.dto.GetStopCommunityInfoRequest
import com.klaudjoshkurta.hopwise.data.remote.supabase.dto.ReactToStopLiveReportRequest
import com.klaudjoshkurta.hopwise.data.remote.supabase.dto.StopCommunityInfoDto
import com.klaudjoshkurta.hopwise.data.remote.supabase.dto.SubmitStopLiveReportRequest
import com.klaudjoshkurta.hopwise.data.remote.supabase.dto.UpsertStopAmenityVoteRequest
import retrofit2.http.Body
import retrofit2.http.POST

/**
 * PostgREST RPCs in the `public` schema for anonymous stop amenities and live alerts.
 * Must use a client without `transit` profile headers (see [com.klaudjoshkurta.hopwise.di.SupabaseModule]).
 */
interface SupabaseCommunityApi {
    @POST("rest/v1/rpc/get_stop_community_info")
    suspend fun getStopCommunityInfo(@Body body: GetStopCommunityInfoRequest): StopCommunityInfoDto

    @POST("rest/v1/rpc/upsert_stop_amenity_vote")
    suspend fun upsertStopAmenityVote(@Body body: UpsertStopAmenityVoteRequest): StopCommunityInfoDto

    @POST("rest/v1/rpc/submit_stop_live_report")
    suspend fun submitStopLiveReport(@Body body: SubmitStopLiveReportRequest): StopCommunityInfoDto

    @POST("rest/v1/rpc/react_to_stop_live_report")
    suspend fun reactToStopLiveReport(@Body body: ReactToStopLiveReportRequest): StopCommunityInfoDto
}
