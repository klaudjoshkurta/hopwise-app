package com.klaudjoshkurta.hopwise.data.remote

import com.klaudjoshkurta.hopwise.data.remote.dto.ArrivalDto
import com.klaudjoshkurta.hopwise.data.remote.dto.ClosestStopDto
import com.klaudjoshkurta.hopwise.data.remote.dto.LineDto
import com.klaudjoshkurta.hopwise.data.remote.dto.RouteDto
import com.klaudjoshkurta.hopwise.data.remote.dto.RouteForStopDto
import com.klaudjoshkurta.hopwise.data.remote.dto.RouteStopDto
import com.klaudjoshkurta.hopwise.data.remote.dto.StopNameDto
import retrofit2.http.POST
import retrofit2.http.Query

/**
 * OASA Telematics (unofficial, no API key). Every call is `POST /api/?act=<action>&p1=…`.
 * Empty or `null` bodies are turned into `[]` by [EmptyBodyInterceptor].
 */
interface OasaApi {

    @POST("api/?act=getStopArrivals")
    suspend fun getStopArrivals(@Query("p1") stopCode: String): List<ArrivalDto>

    @POST("api/?act=webRoutesForStop")
    suspend fun getRoutesForStop(@Query("p1") stopCode: String): List<RouteForStopDto>

    @POST("api/?act=getStopNameAndXY")
    suspend fun getStopNameAndXY(@Query("p1") stopCode: String): List<StopNameDto>

    /** Note: p1 is the latitude and p2 the longitude, even though the docs call them x/y. */
    @POST("api/?act=getClosestStops")
    suspend fun getClosestStops(
        @Query("p1") latitude: Double,
        @Query("p2") longitude: Double,
    ): List<ClosestStopDto>

    @POST("api/?act=webGetLines")
    suspend fun getLines(): List<LineDto>

    @POST("api/?act=webGetRoutes")
    suspend fun getRoutes(@Query("p1") lineCode: String): List<RouteDto>

    @POST("api/?act=webGetStops")
    suspend fun getRouteStops(@Query("p1") routeCode: String): List<RouteStopDto>

    companion object {
        const val BASE_URL = "https://telematics.oasa.gr/"
    }
}
