package com.klaudjoshkurta.hopwise.domain.usecase

import com.klaudjoshkurta.hopwise.domain.model.Line
import com.klaudjoshkurta.hopwise.domain.model.LineIdComparator
import com.klaudjoshkurta.hopwise.domain.model.SearchResults
import com.klaudjoshkurta.hopwise.domain.repository.LinesRepository
import com.klaudjoshkurta.hopwise.domain.repository.StopsRepository
import com.klaudjoshkurta.hopwise.domain.search.SearchNormalizer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import javax.inject.Inject

/**
 * Searches cached stops and lines with one query. Matching is accent-insensitive and works
 * across Greek and Latin spellings (see [SearchNormalizer]), entirely offline.
 */
class SearchStopsAndLinesUseCase @Inject constructor(
    private val stopsRepository: StopsRepository,
    private val linesRepository: LinesRepository,
) {
    operator fun invoke(query: String, limit: Int = DEFAULT_LIMIT): Flow<SearchResults> {
        val normalized = SearchNormalizer.normalize(query)
        if (normalized.isEmpty()) return flowOf(SearchResults.EMPTY)
        val lineIdQuery = SearchNormalizer.normalizeLineId(query)
        return combine(
            stopsRepository.searchStops(normalized, limit),
            linesRepository.searchLines(normalized, limit),
        ) { stops, lines ->
            SearchResults(
                stops = stops,
                // Exact line-number matches first ("40" → line 040 before line 140), then by number.
                lines = lines.sortedWith(
                    compareByDescending<Line> {
                        SearchNormalizer.normalizeLineId(it.id).trimStart('0') == lineIdQuery.trimStart('0')
                    }.thenBy(LineIdComparator) { it.id },
                ),
            )
        }
    }

    companion object {
        const val DEFAULT_LIMIT = 50
    }
}
