package com.klaudjoshkurta.hopwise.domain.model

/** The geographic rectangle currently visible on the map. */
data class MapBounds(
    val south: Double,
    val west: Double,
    val north: Double,
    val east: Double,
)
