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
import com.klaudjoshkurta.hopwise.domain.usecase.ToggleFavoriteStopUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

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
    refreshArrivals: RefreshArrivalsUseCase,
    private val toggleFavoriteStop: ToggleFavoriteStopUseCase,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(stopCode: String): StopDetailViewModel
    }

    private val retryRequests = Channel<Unit>(Channel.CONFLATED)

    val uiState: StateFlow<StopDetailUiState> =
        stopStateFlow(stopCode, getStopArrivals, observeStop, observeIsFavorite, refreshArrivals, retryRequests)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StopDetailUiState.Loading(stopCode))

    fun onRetry() {
        retryRequests.trySend(Unit)
    }

    fun onToggleFavorite() {
        viewModelScope.launch { toggleFavoriteStop(stopCode) }
    }
}
