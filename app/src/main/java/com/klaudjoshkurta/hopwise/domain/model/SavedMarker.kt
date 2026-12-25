package com.klaudjoshkurta.hopwise.domain.model

import kotlinx.serialization.Serializable

const val DEFAULT_MARKER_COLOR: Int = 0xFFFFFFFF.toInt()

@Serializable
data class MarkerTodo(
    val id: String,
    val title: String,
    val notes: String = "",
    val done: Boolean = false,
)

@Serializable
data class SavedMarker(
    val id: String,
    val name: String,
    val icon: String,
    val latitude: Double,
    val longitude: Double,
    val color: Int = DEFAULT_MARKER_COLOR,
    val todos: List<MarkerTodo> = emptyList(),
)
