package com.klaudjoshkurta.hopwise.ui.stopdetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.klaudjoshkurta.hopwise.domain.model.Arrival
import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.Stop
import com.klaudjoshkurta.hopwise.domain.usecase.GetStopArrivalsUseCase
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

sealed interface StopDetailUiState {
    val stopCode: String

    /** First load, nothing cached yet. */
    data class Loading(override val stopCode: String) : StopDetailUiState

    /** The first refresh failed and there is nothing cached to show. */
    data class Error(override val stopCode: String, val error: DataError) : StopDetailUiState

    /**
     * Cached arrivals (possibly empty → "no upcoming buses").
     * [isOffline] shows the offline banner; [refreshError] is a non-offline failure of the latest refresh.
     */
    data class Content(
        override val stopCode: String,
        val stop: Stop?,
        val arrivals: List<Arrival>,
        val isFavorite: Boolean,
        val lastUpdatedMillis: Long?,
        val isOffline: Boolean = false,
        val refreshError: DataError? = null,
    ) : StopDetailUiState {
        val isEmpty: Boolean get() = arrivals.isEmpty()
    }
}

/**
 * Stop detail. The stop code comes in through assisted injection, so the ViewModel can be built
 * in tests with a plain constructor call (no SavedStateHandle needed).
 */
@HiltViewModel(assistedFactory = StopDetailViewModel.Factory::class)
class StopDetailViewModel @AssistedInject constructor(
    @Assisted private val stopCode: String,
    getStopArrivals: GetStopArrivalsUseCase,
    observeStop: ObserveStopUseCase,
    observeIsFavorite: ObserveIsFavoriteUseCase,
    private val refreshArrivals: RefreshArrivalsUseCase,
    private val toggleFavoriteStop: ToggleFavoriteStopUseCase,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(stopCode: String): StopDetailViewModel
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

    val uiState: StateFlow<StopDetailUiState> = combine(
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
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StopDetailUiState.Loading(stopCode))

    fun onRetry() {
        retryRequests.trySend(Unit)
    }

    fun onToggleFavorite() {
        viewModelScope.launch { toggleFavoriteStop(stopCode) }
    }
}
