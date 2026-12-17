package com.klaudjoshkurta.hopwise.data.remote.supabase

import com.klaudjoshkurta.hopwise.data.remote.supabase.dto.*
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import retrofit2.http.Body
import retrofit2.http.POST

interface SupabaseTransitApi {
    @POST("rest/v1/rpc/current_version")
    suspend fun currentVersion(@Body body: JsonObject = JsonObject(emptyMap())): DatasetVersionDto

    @POST("rest/v1/rpc/network_snapshot")
    suspend fun networkSnapshot(@Body body: SnapshotRequest): JsonElement

    @POST("rest/v1/rpc/next_departures")
    suspend fun nextDepartures(@Body body: NextDeparturesRequest): List<ScheduledDepartureDto>
}

class MissingTransitConfig : java.io.IOException()
