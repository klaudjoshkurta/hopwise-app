package com.klaudjoshkurta.hopwise.ui.common

import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.isOffline

/** The state of the latest network refresh behind a screen. */
sealed interface RefreshStatus {
    data object Running : RefreshStatus
    data object Succeeded : RefreshStatus
    data class Failed(val error: DataError) : RefreshStatus
}

fun DataResult<*>.toRefreshStatus(): RefreshStatus = when (this) {
    is DataResult.Success -> RefreshStatus.Succeeded
    is DataResult.Failure -> RefreshStatus.Failed(error)
}

val RefreshStatus.isOffline: Boolean
    get() = this is RefreshStatus.Failed && error.isOffline

val RefreshStatus.errorOrNull: DataError?
    get() = (this as? RefreshStatus.Failed)?.error
