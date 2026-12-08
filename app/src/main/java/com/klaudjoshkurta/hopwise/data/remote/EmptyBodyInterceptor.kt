package com.klaudjoshkurta.hopwise.data.remote

import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody

/**
 * OASA answers "nothing found" (e.g. no buses coming) with an empty body or a literal `null`.
 * Every endpoint we use returns a JSON array, so this rewrites those answers to `[]`,
 * which the converter can decode into an empty list instead of throwing.
 */
class EmptyBodyInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())
        if (!response.isSuccessful) return response
        val body = response.body
        val text = body.string()
        val normalized = if (text.isBlank() || text.trim() == "null") "[]" else text
        return response.newBuilder()
            .body(normalized.toResponseBody(body.contentType() ?: JSON))
            .build()
    }

    private companion object {
        val JSON = "application/json".toMediaType()
    }
}
