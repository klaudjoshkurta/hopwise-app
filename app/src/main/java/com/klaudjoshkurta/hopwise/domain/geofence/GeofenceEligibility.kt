package com.klaudjoshkurta.hopwise.domain.geofence

import com.klaudjoshkurta.hopwise.domain.model.SavedMarker
import kotlinx.serialization.Serializable

/** Android's GeofencingClient allows at most 100 active geofences per app. */
const val MAX_ACTIVE_GEOFENCES = 100

/** Minimum circular geofence radius (in metres) enforced when registering with Play Services. */
const val MIN_GEOFENCE_RADIUS_METERS = 100

/**
 * Identity and geometry of a registered arrival geofence. Only fields that affect the OS geofence
 * live here, so renaming a place or toggling one of several open todos leaves the spec unchanged.
 */
@Serializable
data class GeofenceSpec(
    val id: String,
    val latitude: Double,
    val longitude: Double,
    val radiusMeters: Int,
)

/**
 * Incremental delta needed to sync [registered] geofences with [desired] ones.
 * Unchanged geofences appear in neither [toRemove] nor [toAdd].
 */
data class GeofenceDiff(
    val toRemove: List<String>,
    val toAdd: List<GeofenceSpec>,
) {
    val isEmpty: Boolean get() = toRemove.isEmpty() && toAdd.isEmpty()
}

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

/** Maps eligible markers to the minimal geometry spec tracked by Play Services geofencing. */
fun eligibleGeofenceSpecs(markers: List<SavedMarker>): List<GeofenceSpec> =
    eligibleGeofenceMarkers(markers).map { marker ->
        GeofenceSpec(
            id = marker.id,
            latitude = marker.latitude,
            longitude = marker.longitude,
            radiusMeters = marker.radiusMeters.coerceAtLeast(MIN_GEOFENCE_RADIUS_METERS),
        )
    }

/** Computes which geofence IDs to remove and which new or changed specs to register. */
fun diffGeofences(
    registered: Map<String, GeofenceSpec>,
    desired: List<GeofenceSpec>,
): GeofenceDiff {
    val desiredById = desired.associateBy { it.id }
    val toRemove = registered.keys.filter { it !in desiredById }
    val toAdd = desired.filter { spec -> registered[spec.id] != spec }
    return GeofenceDiff(toRemove = toRemove, toAdd = toAdd)
}
