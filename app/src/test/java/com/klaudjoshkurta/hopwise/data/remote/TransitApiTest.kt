package com.klaudjoshkurta.hopwise.data.remote

import com.klaudjoshkurta.hopwise.data.remote.supabase.dto.SnapshotRequest
import com.klaudjoshkurta.hopwise.di.SupabaseModule
import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonNull
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Test

class TransitApiTest {
    @Test fun profilesAuthenticationAndLiteralNull() = runTest {
        var status = 200
        val api = SupabaseModule.create("https://example.invalid", "placeholder") {
            addInterceptor { chain ->
                val request = chain.request()
                assertEquals("/rest/v1/rpc/network_snapshot", request.url.encodedPath)
                assertEquals("POST", request.method)
                assertEquals("transit", request.header("Content-Profile"))
                assertEquals("transit", request.header("Accept-Profile"))
                assertEquals("placeholder", request.header("apikey"))
                assertEquals("Bearer placeholder", request.header("Authorization"))
                val buffer = Buffer()
                request.body!!.writeTo(buffer)
                assertEquals("""{"p_have_version":1}""", buffer.readUtf8())
                Response.Builder().request(request).protocol(Protocol.HTTP_1_1)
                    .code(status).message("fixture").body("null".toResponseBody()).build()
            }
        }
        assertEquals(JsonNull, api.networkSnapshot(SnapshotRequest(1)))
        for (code in listOf(401, 403, 429)) {
            status = code
            val result = safeApiCall { api.networkSnapshot(SnapshotRequest(1)) }
            assertEquals(DataResult.Failure(if (code == 429) DataError.RateLimited else DataError.Http(code)), result)
        }
    }

    @Test fun absentConfigFailsWithoutConnecting() = runTest {
        val result = safeApiCall { SupabaseModule.create("", "").currentVersion() }
        assertEquals(DataResult.Failure(DataError.MissingTransitConfiguration), result)
    }
}
