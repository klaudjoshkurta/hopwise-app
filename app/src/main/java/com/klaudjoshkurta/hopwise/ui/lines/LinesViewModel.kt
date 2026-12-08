package com.klaudjoshkurta.hopwise.ui.lines

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.Line
import com.klaudjoshkurta.hopwise.domain.usecase.GetLinesUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.RefreshLinesUseCase
import com.klaudjoshkurta.hopwise.ui.common.RefreshStatus
import com.klaudjoshkurta.hopwise.ui.common.isOffline
import com.klaudjoshkurta.hopwise.ui.common.toRefreshStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface LinesUiState {
    data object Loading : LinesUiState
    data class Error(val error: DataError) : LinesUiState
    data object Empty : LinesUiState
    data class Content(val lines: List<Line>, val lastUpdatedMillis: Long?, val isOffline: Boolean) : LinesUiState
}

@HiltViewModel
class LinesViewModel @Inject constructor(
    getLines: GetLinesUseCase,
    private val refreshLines: RefreshLinesUseCase,
) : ViewModel() {

    private val refreshStatus = MutableStateFlow<RefreshStatus>(RefreshStatus.Running)

    val uiState: StateFlow<LinesUiState> = combine(getLines(), refreshStatus) { cached, status ->
        when {
            cached.data.isNotEmpty() -> LinesUiState.Content(cached.data, cached.lastUpdatedMillis, status.isOffline)
            status is RefreshStatus.Running -> LinesUiState.Loading
            status is RefreshStatus.Failed -> LinesUiState.Error(status.error)
            else -> LinesUiState.Empty
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LinesUiState.Loading)

    init {
        refresh(force = false)
    }

    fun onRetry() = refresh(force = true)

    private fun refresh(force: Boolean) {
        refreshStatus.value = RefreshStatus.Running
        viewModelScope.launch { refreshStatus.value = refreshLines(force).toRefreshStatus() }
    }
}
