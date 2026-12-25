package com.klaudjoshkurta.hopwise.domain.usecase

import com.klaudjoshkurta.hopwise.domain.model.DEFAULT_MARKER_COLOR
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.MarkerTodo
import com.klaudjoshkurta.hopwise.domain.model.SavedMarker
import com.klaudjoshkurta.hopwise.domain.repository.LocationRepository
import com.klaudjoshkurta.hopwise.domain.repository.MarkerRepository
import java.util.UUID
import javax.inject.Inject

class ObserveMarkersUseCase @Inject constructor(private val repository: MarkerRepository) {
    operator fun invoke() = repository.markers
}

class MarkerPositionUseCase @Inject constructor(private val location: LocationRepository) {
    suspend operator fun invoke() = location.currentLocation()
}

class AddMarkerUseCase @Inject constructor(private val repository: MarkerRepository) {
    suspend operator fun invoke(
        name: String,
        icon: String,
        point: GeoPoint,
        color: Int = DEFAULT_MARKER_COLOR,
        initialTodoTitle: String? = null,
        initialTodoNotes: String = "",
        moveGeneralTodoId: String? = null,
    ) {
        require(name.isNotBlank() && icon.isNotBlank())
        val baseMarker = SavedMarker(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            icon = icon,
            latitude = point.latitude,
            longitude = point.longitude,
            color = color,
        )
        if (moveGeneralTodoId != null) {
            repository.addWithGeneralTodo(baseMarker, moveGeneralTodoId)
            return
        }
        val initialTodos = initialTodoTitle?.trim()?.takeIf { it.isNotEmpty() }?.let { title ->
            listOf(
                MarkerTodo(
                    id = UUID.randomUUID().toString(),
                    title = title,
                    notes = initialTodoNotes.trim(),
                ),
            )
        }.orEmpty()
        repository.add(baseMarker.copy(todos = initialTodos))
    }
}

class UpdateMarkerUseCase @Inject constructor(private val repository: MarkerRepository) {
    suspend operator fun invoke(
        markerId: String,
        name: String,
        icon: String,
        color: Int,
        point: GeoPoint? = null,
    ) {
        require(name.isNotBlank() && icon.isNotBlank())
        repository.update(
            markerId = markerId,
            name = name.trim(),
            icon = icon,
            color = color,
            point = point,
        )
    }
}

class SetMarkerReminderUseCase @Inject constructor(private val repository: MarkerRepository) {
    suspend operator fun invoke(markerId: String, enabled: Boolean) {
        repository.setRemindOnArrival(markerId, enabled)
    }
}

class DeleteMarkerUseCase @Inject constructor(private val repository: MarkerRepository) {
    suspend operator fun invoke(markerId: String) {
        repository.delete(markerId)
    }
}

class AddMarkerTodoUseCase @Inject constructor(private val repository: MarkerRepository) {
    suspend operator fun invoke(markerId: String, title: String, notes: String = "") {
        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty()) return
        repository.addTodo(
            markerId = markerId,
            todo = MarkerTodo(
                id = UUID.randomUUID().toString(),
                title = trimmedTitle,
                notes = notes.trim(),
            ),
        )
    }
}

class ToggleMarkerTodoUseCase @Inject constructor(private val repository: MarkerRepository) {
    suspend operator fun invoke(markerId: String, todoId: String) {
        repository.toggleTodo(markerId, todoId)
    }
}

class DeleteMarkerTodoUseCase @Inject constructor(private val repository: MarkerRepository) {
    suspend operator fun invoke(markerId: String, todoId: String) {
        repository.deleteTodo(markerId, todoId)
    }
}

class ObserveGeneralTodosUseCase @Inject constructor(private val repository: MarkerRepository) {
    operator fun invoke() = repository.generalTodos
}

class AddGeneralTodoUseCase @Inject constructor(private val repository: MarkerRepository) {
    suspend operator fun invoke(title: String, notes: String = "") {
        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty()) return
        repository.addGeneralTodo(
            MarkerTodo(
                id = UUID.randomUUID().toString(),
                title = trimmedTitle,
                notes = notes.trim(),
            ),
        )
    }
}

class ToggleGeneralTodoUseCase @Inject constructor(private val repository: MarkerRepository) {
    suspend operator fun invoke(todoId: String) {
        repository.toggleGeneralTodo(todoId)
    }
}

class DeleteGeneralTodoUseCase @Inject constructor(private val repository: MarkerRepository) {
    suspend operator fun invoke(todoId: String) {
        repository.deleteGeneralTodo(todoId)
    }
}

class AssignGeneralTodoToMarkerUseCase @Inject constructor(private val repository: MarkerRepository) {
    suspend operator fun invoke(todoId: String, markerId: String) {
        repository.assignGeneralTodoToMarker(todoId = todoId, markerId = markerId)
    }
}
