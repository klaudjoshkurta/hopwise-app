package com.klaudjoshkurta.hopwise.domain.model

/** A stop the user starred, with its cached next arrivals. */
data class FavoriteStop(
    val stop: Stop,
    val nextArrivals: List<Arrival>,
    val lastUpdatedMillis: Long?,
)

/** Results of a combined stop + line search. */
data class SearchResults(
    val stops: List<Stop>,
    val lines: List<Line>,
) {
    val isEmpty: Boolean get() = stops.isEmpty() && lines.isEmpty()

    companion object {
        val EMPTY = SearchResults(emptyList(), emptyList())
    }
}

enum class AppLanguage(val languageTag: String?) {
    SYSTEM(null),
    ENGLISH("en"),
    GREEK("el"),
}
