package com.klaudjoshkurta.hopwise.data.remote

import com.klaudjoshkurta.hopwise.BuildConfig
import io.github.jan.supabase.auth.Auth
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Adds the two headers every Supabase REST call needs. supabase-js does this for you;
 * here OkHttp does it once for every Retrofit call.
 */
class SupabaseAuthInterceptor(private val auth: Auth) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val accessToken = auth.currentAccessTokenOrNull()
        val request = chain.request().newBuilder()
            .header("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
            .apply { if (accessToken != null) header("Authorization", "Bearer $accessToken") }
            .build()
        return chain.proceed(request)
    }
}