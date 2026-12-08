package com.klaudjoshkurta.hopwise.domain.usecase

import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.MapBusStop
import com.klaudjoshkurta.hopwise.domain.model.Stop
import com.klaudjoshkurta.hopwise.domain.repository.StopsRepository
import com.klaudjoshkurta.hopwise.domain.search.SearchNormalizer
import javax.inject.Inject

/**
 * Finds the OASA stop behind a bus stop tapped on the map. The marker's position and name come
 * from OpenStreetMap, which has no OASA stop code, so the match is by place and name:
 *
 * 1. a stop within [MAX_NAMED_DISTANCE_METERS] whose name shares a word stem with the OSM name
 *    (after accent/transliteration folding, so "Σύνταγμα" ~ "ΣΥΝΤΑΓΜΑΤΟΣ" ~ "Syntagma"), nearest first;
 * 2. otherwise the nearest stop within [MAX_UNNAMED_DISTANCE_METERS], for unnamed or renamed stops.
 *
 * Cached stops are tried first (no request, works offline); if none match, OASA's closest stops
 * to that point are fetched (and cached). A successful result with `null` means OASA has no stop there.
 */
class ResolveMapStopUseCase @Inject constructor(
    private val stopsRepository: StopsRepository,
) {
    suspend operator fun invoke(mapStop: MapBusStop): DataResult<Stop?> {
        val cached = stopsRepository.getCachedStopsNear(mapStop.location, MAX_NAMED_DISTANCE_METERS)
        bestMatch(mapStop, cached)?.let { return DataResult.Success(it) }
        return when (val result = stopsRepository.getNearbyStops(mapStop.location)) {
            is DataResult.Success -> DataResult.Success(bestMatch(mapStop, result.data.stops.map { it.stop }))
            is DataResult.Failure -> result
        }
    }

    companion object {
        const val MAX_NAMED_DISTANCE_METERS = 80.0
        const val MAX_UNNAMED_DISTANCE_METERS = 30.0
        private const val MIN_WORD_LENGTH = 4
        private const val STEM_LENGTH = 5

        internal fun bestMatch(mapStop: MapBusStop, candidates: List<Stop>): Stop? {
            val nearby = candidates.mapNotNull { stop ->
                stop.location?.distanceTo(mapStop.location)?.takeIf { it <= MAX_NAMED_DISTANCE_METERS }?.let { stop to it }
            }
            val osmWords = words(mapStop.name) + words(mapStop.nameLatin)
            return nearby.filter { (stop, _) -> sharesWord(osmWords, words(stop.nameGreek) + words(stop.nameEnglish)) }
                .minByOrNull { it.second }?.first
                ?: nearby.filter { it.second <= MAX_UNNAMED_DISTANCE_METERS }.minByOrNull { it.second }?.first
        }

        /**
         * Greek names change their ending with grammatical case ("Σύνταγμα" vs "ΠΛ. ΣΥΝΤΑΓΜΑΤΟΣ"), so
         * words match when they share a stem: one starts with the other, or they share 5+ letters.
         */
        private fun sharesWord(a: Set<String>, b: Set<String>): Boolean = a.any { x ->
            b.any { y -> x.startsWith(y) || y.startsWith(x) || x.commonPrefixWith(y).length >= STEM_LENGTH }
        }

        /** Significant words, folded so Greek, Latin and accented spellings compare equal. */
        private fun words(name: String?): Set<String> =
            name?.let(SearchNormalizer::normalize)
                ?.split(' ')
                ?.filter { it.length >= MIN_WORD_LENGTH }
                ?.toSet()
                .orEmpty()
    }
}
