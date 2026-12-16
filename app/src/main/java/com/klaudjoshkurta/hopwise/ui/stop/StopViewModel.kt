package com.klaudjoshkurta.hopwise.ui.stop

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveStopDeparturesUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveIsFavoriteUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveStopUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.RefreshArrivalsUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.RefreshBackoff
import com.klaudjoshkurta.hopwise.domain.usecase.ToggleFavoriteStopUseCase
import com.klaudjoshkurta.hopwise.ui.common.RefreshStatus
import com.klaudjoshkurta.hopwise.ui.common.errorOrNull
import com.klaudjoshkurta.hopwise.ui.common.isOffline
import com.klaudjoshkurta.hopwise.ui.common.toRefreshStatus
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * A single stop's arrivals and favourite state, used by the stop screen and by the stop sheet on
 * Home. The stop code comes in through assisted injection, so the ViewModel takes it as a plain
 * constructor argument (no SavedStateHandle needed).
 */
@HiltViewModel(assistedFactory = StopViewModel.Factory::class)
class StopViewModel @AssistedInject constructor(
    @Assisted private val stopCode: String,
    departures: ObserveStopDeparturesUseCase,
    observeStop: ObserveStopUseCase,
    observeIsFavorite: ObserveIsFavoriteUseCase,
    private val refreshArrivals: RefreshArrivalsUseCase,
    private val toggleFavoriteStop: ToggleFavoriteStopUseCase,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(stopCode: String): StopViewModel
    }

    private val retryRequests = Channel<Unit>(Channel.CONFLATED)

    /**
     * The refresh loop: refresh, wait (30 s, or longer with backoff after errors), repeat. It's a
     * cold flow inside the `stateIn` below, so it only runs while the UI is collecting, i.e. while
     * the screen is visible: `collectAsStateWithLifecycle` stops collecting in the background and
     * `WhileSubscribed` then cancels the loop. A lifecycle-aware poller without manual start/stop.
     */
    private val refreshStatus = channelFlow {
        send(RefreshStatus.Running)
        val backoff = RefreshBackoff()
        while (true) {
            val result = refreshArrivals(stopCode)
            send(result.toRefreshStatus())
            val retried = withTimeoutOrNull(backoff.nextDelay(result)) { retryRequests.receive() }
            if (retried != null) send(RefreshStatus.Running)
        }
    }

    val uiState: StateFlow<StopUiState> = combine(
        departures(stopCode),
        observeStop(stopCode),
        observeIsFavorite(stopCode),
        refreshStatus,
    ) { input, stop, isFavorite, status ->
        val rows = input.merge(status is RefreshStatus.Failed)
        val cachedArrivals = input.live
        when {
            rows.isEmpty() && cachedArrivals.lastUpdatedMillis == null && status is RefreshStatus.Running ->
                StopUiState.Loading(stopCode)
            rows.isEmpty() && cachedArrivals.lastUpdatedMillis == null && status is RefreshStatus.Failed ->
                StopUiState.Error(stopCode, status.error)
            else -> StopUiState.Content(
                stopCode = stopCode,
                stop = stop,
                arrivals = rows,
                validFrom = input.timetable?.validFrom,
                isFavorite = isFavorite,
                lastUpdatedMillis = cachedArrivals.lastUpdatedMillis,
                isOffline = status.isOffline,
                refreshError = status.errorOrNull?.takeUnless { status.isOffline },
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StopUiState.Loading(stopCode))

    fun onRetry() {
        retryRequests.trySend(Unit)
    }

    fun onToggleFavorite() {
        viewModelScope.launch { toggleFavoriteStop(stopCode) }
    }
}
