package com.klaudjoshkurta.hopwise.ui.todo

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.klaudjoshkurta.hopwise.domain.model.SavedMarker
import com.klaudjoshkurta.hopwise.domain.usecase.AddGeneralTodoUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.AddMarkerTodoUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveMarkersUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel(assistedFactory = AddTodoViewModel.Factory::class)
class AddTodoViewModel @AssistedInject constructor(
    @Assisted private val markerId: String?,
    observeMarkers: ObserveMarkersUseCase,
    private val addMarkerTodo: AddMarkerTodoUseCase,
    private val addGeneralTodo: AddGeneralTodoUseCase,
) : ViewModel() {

    val marker: StateFlow<SavedMarker?> = if (markerId != null) {
        observeMarkers()
            .map { list -> list.firstOrNull { it.id == markerId } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    } else {
        flowOf<SavedMarker?>(null).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    }

    var saving by mutableStateOf(false)
        private set
    var failed by mutableStateOf(false)
        private set
    var saved by mutableStateOf(false)
        private set

    fun save(title: String, notes: String) {
        if (saving || saved || title.isBlank()) return
        saving = true
        failed = false
        viewModelScope.launch {
            try {
                if (markerId != null) {
                    addMarkerTodo(markerId, title, notes)
                } else {
                    addGeneralTodo(title, notes)
                }
                saved = true
            } catch (_: IOException) {
                failed = true
            } finally {
                saving = false
            }
        }
    }

    @AssistedFactory
    interface Factory {
        fun create(markerId: String?): AddTodoViewModel
    }
}
