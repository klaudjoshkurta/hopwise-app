package com.klaudjoshkurta.hopwise.data.remote

import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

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
        DataResult.Failure(
            when (e.code()) {
                429 -> DataError.RateLimited
                else -> DataError.Http(e.code())
            },
        )
    } catch (e: SerializationException) {
        DataResult.Failure(DataError.Parse)
    } catch (e: IllegalArgumentException) {
        DataResult.Failure(DataError.Parse)
    } catch (e: com.klaudjoshkurta.hopwise.data.remote.supabase.MissingTransitConfig) {
        DataResult.Failure(DataError.Unknown("Missing SUPABASE_URL or SUPABASE_PUBLISHABLE_KEY"))
    } catch (e: IOException) {
        DataResult.Failure(DataError.Network)
    } catch (e: Exception) {
        DataResult.Failure(DataError.Unknown(e.message))
    }
