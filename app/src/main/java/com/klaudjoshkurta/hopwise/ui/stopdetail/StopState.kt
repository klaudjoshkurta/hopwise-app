package com.klaudjoshkurta.hopwise.ui.stopdetail

import com.klaudjoshkurta.hopwise.domain.usecase.GetStopArrivalsUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveIsFavoriteUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveStopUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.RefreshArrivalsUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.RefreshBackoff
import com.klaudjoshkurta.hopwise.ui.common.RefreshStatus
import com.klaudjoshkurta.hopwise.ui.common.errorOrNull
import com.klaudjoshkurta.hopwise.ui.common.isOffline
import com.klaudjoshkurta.hopwise.ui.common.toRefreshStatus
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withTimeoutOrNull

/**
 * The live state of one stop: cached arrivals, name, favorite flag, plus a refresh loop. Shared by
 * the stop detail screen and the map's stop sheet.
 *
 * The refresh loop refreshes, waits (30 s, or longer with backoff after errors) and repeats. It is
 * part of this cold flow, so it only runs while someone collects it: with `stateIn(WhileSubscribed)`
 * and `collectAsStateWithLifecycle` it stops when the UI goes to the background. A lifecycle-aware
 * poller without manual start/stop. A value sent to [retryRequests] refreshes right away.
 */
internal fun stopStateFlow(
    stopCode: String,
    getStopArrivals: GetStopArrivalsUseCase,
    observeStop: ObserveStopUseCase,
    observeIsFavorite: ObserveIsFavoriteUseCase,
    refreshArrivals: RefreshArrivalsUseCase,
    retryRequests: ReceiveChannel<Unit>,
): Flow<StopDetailUiState> {
    val refreshStatus = channelFlow {
        send(RefreshStatus.Running)
        val backoff = RefreshBackoff()
        while (true) {
            val result = refreshArrivals(stopCode)
            send(result.toRefreshStatus())
            val retried = withTimeoutOrNull(backoff.nextDelay(result)) { retryRequests.receive() }
            if (retried != null) send(RefreshStatus.Running)
        }
    }
    return combine(
        getStopArrivals(stopCode),
        observeStop(stopCode),
        observeIsFavorite(stopCode),
        refreshStatus,
    ) { cachedArrivals, stop, isFavorite, status ->
        when {
            cachedArrivals.lastUpdatedMillis == null && status is RefreshStatus.Running ->
                StopDetailUiState.Loading(stopCode)
            cachedArrivals.lastUpdatedMillis == null && status is RefreshStatus.Failed ->
                StopDetailUiState.Error(stopCode, status.error)
            else -> StopDetailUiState.Content(
                stopCode = stopCode,
                stop = stop,
                arrivals = cachedArrivals.data,
                isFavorite = isFavorite,
                lastUpdatedMillis = cachedArrivals.lastUpdatedMillis,
                isOffline = status.isOffline,
                refreshError = status.errorOrNull?.takeUnless { status.isOffline },
            )
        }
    }
}
