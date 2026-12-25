package com.klaudjoshkurta.hopwise.ui.todo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.klaudjoshkurta.hopwise.domain.model.MarkerTodo
import com.klaudjoshkurta.hopwise.domain.usecase.DeleteGeneralTodoUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveGeneralTodosUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ToggleGeneralTodoUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class GeneralTodosViewModel @Inject constructor(
    observeGeneralTodos: ObserveGeneralTodosUseCase,
    private val toggleGeneralTodo: ToggleGeneralTodoUseCase,
    private val deleteGeneralTodo: DeleteGeneralTodoUseCase,
) : ViewModel() {

    val todos: StateFlow<List<MarkerTodo>> = observeGeneralTodos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun onToggleTodo(todoId: String) {
        viewModelScope.launch {
            try {
                toggleGeneralTodo(todoId)
            } catch (_: IOException) {
                // Keep UI responsive on transient DataStore I/O errors.
            }
        }
    }

    fun onDeleteTodo(todoId: String) {
        viewModelScope.launch {
            try {
                deleteGeneralTodo(todoId)
            } catch (_: IOException) {
                // Keep UI responsive on transient DataStore I/O errors.
            }
        }
    }
}
