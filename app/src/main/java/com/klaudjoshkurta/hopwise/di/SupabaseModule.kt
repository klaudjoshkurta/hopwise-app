package com.klaudjoshkurta.hopwise.di

import com.klaudjoshkurta.hopwise.BuildConfig
import com.klaudjoshkurta.hopwise.data.remote.supabase.*
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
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
object SupabaseModule {
    private val json = Json { ignoreUnknownKeys = true }

    @Provides
    @Singleton
    fun transitApi(): SupabaseTransitApi =
        create(BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_PUBLISHABLE_KEY)

    internal fun create(
        baseUrl: String,
        key: String,
        configure: OkHttpClient.Builder.() -> Unit = {},
    ): SupabaseTransitApi {
        val url = (baseUrl.trimEnd('/') + "/").toHttpUrlOrNull()
        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .followRedirects(false)
            .addInterceptor { chain ->
                if (url?.isHttps != true || key.isBlank()) throw MissingTransitConfig()
                chain.proceed(
                    chain.request().newBuilder()
                        .header("apikey", key)
                        .header("Authorization", "Bearer $key")
                        .header("Content-Profile", "transit")
                        .header("Accept-Profile", "transit")
                        .build(),
                )
            }
            .apply(configure)
            .build()
        return Retrofit.Builder()
            .baseUrl(url?.toString() ?: "https://missing.invalid/")
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build().create()
    }
}
