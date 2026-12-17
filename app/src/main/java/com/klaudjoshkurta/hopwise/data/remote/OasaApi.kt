package com.klaudjoshkurta.hopwise.data.remote

import com.klaudjoshkurta.hopwise.data.remote.dto.ArrivalDto
import retrofit2.http.POST
import retrofit2.http.Query

/**
 * OASA Telematics (unofficial, no API key). Every call is `POST /api/?act=<action>&p1=…`.
 * Empty or `null` bodies are turned into `[]` by [EmptyBodyInterceptor].
 */
interface OasaApi {

    @POST("api/?act=getStopArrivals")
    suspend fun getStopArrivals(@Query("p1") stopCode: String): List<ArrivalDto>

    companion object {
        const val BASE_URL = "https://telematics.oasa.gr/"
    }
}
