package com.klaudjoshkurta.hopwise.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class SavedMarker(
    val id: String,
    val name: String,
    val icon: String,
    val latitude: Double,
    val longitude: Double,
)
