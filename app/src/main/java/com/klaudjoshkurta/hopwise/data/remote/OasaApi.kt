package com.klaudjoshkurta.hopwise.data.remote

import retrofit2.http.GET
import retrofit2.http.Query

interface OasaApi {

    @GET("api/?act=getStopArrivals")
    suspend fun getStopArrivals(@Query("p1") stopCode: String): List<ArrivalDto>

    companion object {
        const val BASE_URL = "https://telematics.oasa.gr/"
    }
}
