package com.klaudjoshkurta.hopwise.domain.geofence

import com.klaudjoshkurta.hopwise.domain.model.SavedMarker

/** Android's GeofencingClient allows at most 100 active geofences per app. */
const val MAX_ACTIVE_GEOFENCES = 100

/**
 * Pure filter defining which saved places should have an active arrival geofence.
 * A place is eligible only when arrival reminders are enabled AND it has at least one open todo.
 */
fun eligibleGeofenceMarkers(markers: List<SavedMarker>): List<SavedMarker> =
    markers
        .asSequence()
        .filter { marker -> marker.remindOnArrival && marker.todos.any { !it.done } }
        .take(MAX_ACTIVE_GEOFENCES)
        .toList()
