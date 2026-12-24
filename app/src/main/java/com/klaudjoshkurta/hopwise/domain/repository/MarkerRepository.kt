package com.klaudjoshkurta.hopwise.domain.repository

import com.klaudjoshkurta.hopwise.domain.model.MarkerTodo
import com.klaudjoshkurta.hopwise.domain.model.SavedMarker
import kotlinx.coroutines.flow.Flow

interface MarkerRepository {
    val markers: Flow<List<SavedMarker>>
    suspend fun add(marker: SavedMarker)
    suspend fun addTodo(markerId: String, todo: MarkerTodo)
    suspend fun toggleTodo(markerId: String, todoId: String)
    suspend fun deleteTodo(markerId: String, todoId: String)
}
