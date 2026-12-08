package com.klaudjoshkurta.hopwise.di

import com.klaudjoshkurta.hopwise.data.remote.EmptyBodyInterceptor
import com.klaudjoshkurta.hopwise.data.remote.OasaApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.create
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    /** Shared by Retrofit and tests, so both parse OASA responses the same lenient way. */
    val oasaJson = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        explicitNulls = false
    }

    @Provides
    @Singleton
    fun providesOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .addInterceptor(EmptyBodyInterceptor())
        .build()

    @Provides
    @Singleton
    fun providesOasaApi(client: OkHttpClient): OasaApi = createOasaApi(OasaApi.BASE_URL, client)

    fun createOasaApi(baseUrl: String, client: OkHttpClient): OasaApi = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(oasaJson.asConverterFactory("application/json".toMediaType()))
        .build()
        .create()
}
