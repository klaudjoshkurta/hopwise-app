package com.klaudjoshkurta.hopwise.domain.model

/**
 * A public transport stop.
 *
 * @property nameEnglish may be null: OASA doesn't always provide an English name.
 * @property location may be null when the stop is only known by its code so far.
 */
data class Stop(
    val code: String,
    val nameGreek: String,
    val nameEnglish: String?,
    val location: GeoPoint? = null,
) {
    /** The English name when available, otherwise the Greek one. */
    val displayName: String
        get() = localizedName(preferGreek = false)

    fun localizedName(preferGreek: Boolean): String =
        if (preferGreek) nameGreek.ifBlank { nameEnglish ?: code }
        else nameEnglish?.takeIf { it.isNotBlank() } ?: nameGreek.ifBlank { code }
}

/** A stop close to the user, with its straight-line distance in metres. */
data class NearbyStop(
    val stop: Stop,
    val distanceMeters: Int,
)

/** The result of a nearby-stops lookup; [isFromCache] is true when the network was unreachable. */
data class NearbyStops(
    val stops: List<NearbyStop>,
    val isFromCache: Boolean,
)

/**
 * A bus stop as drawn on the map from OpenStreetMap data: its position and OSM names. OSM data
 * carries no OASA stop code, so it is matched to an OASA [Stop] when tapped.
 */
data class MapBusStop(
    val location: GeoPoint,
    val name: String?,
    val nameLatin: String?,
) {
    fun localizedName(preferGreek: Boolean): String? =
        if (preferGreek) name ?: nameLatin else nameLatin ?: name
}
