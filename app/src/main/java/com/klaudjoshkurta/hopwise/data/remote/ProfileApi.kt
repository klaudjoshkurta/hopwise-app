package com.klaudjoshkurta.hopwise.data.remote

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Query

interface ProfileApi {

    /** GET /rest/v1/profiles?id=eq.<uid>&select=*  (PostgREST always answers with an array) */
    @GET("rest/v1/profiles")
    suspend fun getProfiles(
        @Query("id") idFilter: String,
        @Query("select") select: String,
    ): List<ProfileDto>

    /** Upsert = POST + "resolution=merge-duplicates". "return=representation" sends the saved row back. */
    @Headers("Prefer: resolution=merge-duplicates, return=representation")
    @POST("rest/v1/profiles")
    suspend fun upsertProfile(@Body profile: ProfileUpsertDto): List<ProfileDto>
}