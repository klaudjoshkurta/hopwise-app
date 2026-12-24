package com.klaudjoshkurta.hopwise.domain.model

/**
 * An upcoming arrival of a vehicle at a stop.
 *
 * For each arrival, [lineId] and the route descriptions are
 * filled in from the routes that serve the stop, and are null until those are cached.
 *
 * @property lineId the public line number.
 */
data class Arrival(
    val routeCode: String,
    val vehicleCode: String,
    val minutesUntilArrival: Int,
    val lineCode: String? = null,
    val lineId: String? = null,
    val routeNameGreek: String? = null,
    val routeNameEnglish: String? = null,
) {
    fun localizedRouteName(preferGreek: Boolean): String? =
        if (preferGreek) routeNameGreek ?: routeNameEnglish
        else routeNameEnglish ?: routeNameGreek
}
