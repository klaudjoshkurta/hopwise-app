package com.klaudjoshkurta.hopwise.domain.model

/**
 * The outcome of an operation that can fail, e.g. a network refresh.
 *
 * Errors are values, not exceptions: callers must handle [Failure] explicitly,
 * which keeps exceptions from ever reaching the UI.
 */
sealed interface DataResult<out T> {
    data class Success<out T>(val data: T) : DataResult<T>
    data class Failure(val error: DataError) : DataResult<Nothing>
}

/** Why an operation failed. */
sealed interface DataError {
    /** No connectivity, timeout, DNS failure… The user is most likely offline. */
    data object Network : DataError

    data object MissingTransitConfiguration : DataError

    /** The server asked us to slow down (HTTP 429 or community rate limit). */
    data object RateLimited : DataError

    /** A community stop alert no longer exists or has already ended. */
    data object ReportNotActive : DataError

    /** Any other non-2xx HTTP response. */
    data class Http(val code: Int) : DataError

    /** The response body could not be understood. */
    data object Parse : DataError

    /** Neither precise nor approximate location permission has been granted. */
    data object LocationPermissionMissing : DataError

    /** Location is enabled but no fix is available (e.g. location services off). */
    data object LocationUnavailable : DataError

    data class Unknown(val message: String?) : DataError
}

/** True when the error most likely means "no connection", so cached data should be shown. */
val DataError.isOffline: Boolean
    get() = this == DataError.Network

inline fun <T, R> DataResult<T>.map(transform: (T) -> R): DataResult<R> = when (this) {
    is DataResult.Success -> DataResult.Success(transform(data))
    is DataResult.Failure -> this
}

val DataResult<*>.errorOrNull: DataError?
    get() = (this as? DataResult.Failure)?.error
