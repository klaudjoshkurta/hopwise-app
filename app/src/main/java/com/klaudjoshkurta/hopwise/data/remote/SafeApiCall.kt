package com.klaudjoshkurta.hopwise.data.remote

import com.klaudjoshkurta.hopwise.data.remote.supabase.MissingTransitConfig
import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import retrofit2.HttpException

private val errorJson = Json { ignoreUnknownKeys = true }

@Serializable
private data class PostgrestErrorBody(
    val code: String? = null,
    val message: String? = null,
)

/**
 * Runs a network call and converts every exception into a [DataError].
 * This is the boundary where exceptions stop: nothing above the data layer sees one.
 */
suspend fun <T> safeApiCall(block: suspend () -> T): DataResult<T> =
    try {
        DataResult.Success(block())
    } catch (e: CancellationException) {
        throw e // never swallow coroutine cancellation
    } catch (e: HttpException) {
        DataResult.Failure(e.toDataError())
    } catch (e: SerializationException) {
        DataResult.Failure(DataError.Parse)
    } catch (e: IllegalArgumentException) {
        DataResult.Failure(DataError.Parse)
    } catch (e: MissingTransitConfig) {
        DataResult.Failure(DataError.MissingTransitConfiguration)
    } catch (e: IOException) {
        DataResult.Failure(DataError.Network)
    } catch (e: Exception) {
        DataResult.Failure(DataError.Unknown(e.message))
    }

private fun HttpException.toDataError(): DataError {
    if (code() == 429) return DataError.RateLimited
    if (code() == 400) {
        val body = runCatching { response()?.errorBody()?.string() }.getOrNull()
        val parsed = body?.let { runCatching { errorJson.decodeFromString<PostgrestErrorBody>(it) }.getOrNull() }
        if (parsed != null) {
            if (parsed.code == "P0001" && parsed.message == "rate_limited") {
                return DataError.RateLimited
            }
            if (parsed.message == "report_not_active" || parsed.message == "report_not_found") {
                return DataError.ReportNotActive
            }
        }
    }
    return DataError.Http(code())
}
