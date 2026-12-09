package com.klaudjoshkurta.hopwise.domain.usecase

import com.klaudjoshkurta.hopwise.domain.model.Line
import com.klaudjoshkurta.hopwise.domain.model.SearchResults
import com.klaudjoshkurta.hopwise.domain.model.Stop
import com.klaudjoshkurta.hopwise.testing.FakeLinesRepository
import com.klaudjoshkurta.hopwise.testing.FakeStopsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchStopsAndLinesUseCaseTest {

    private val syntagma = Stop("400075", "Σύνταγμα", "Syntagma")
    private val omonia = Stop("400076", "Ομόνοια", "Omonia")
    private val line040 = Line("1", "040", "Πειραιάς - Σύνταγμα", "Piraeus - Syntagma")
    private val line140 = Line("2", "140", "Πολύγωνο - Γλυφάδα", "Polygono - Glyfada")
    private val lineA1 = Line("3", "Α1", "Πειραιάς - Βούλα", "Piraeus - Voula")

    private val search = SearchStopsAndLinesUseCase(
        stopsRepository = FakeStopsRepository(listOf(syntagma, omonia)),
        linesRepository = FakeLinesRepository(listOf(line140, line040, lineA1)),
    )

    @Test
    fun `greek and latin spellings find the same stop`() = runTest {
        for (query in listOf("Σύνταγμα", "συνταγμα", "Syntagma", "sintagma", "SYNT")) {
            assertEquals(query, listOf(syntagma), search(query).first().stops)
        }
    }

    @Test
    fun `a stop name also finds the lines that serve it by name`() = runTest {
        assertEquals(listOf(line040), search("Syntagma").first().lines)
    }

    @Test
    fun `exact line number comes before longer numbers that contain it`() = runTest {
        val lines = search("40").first().lines
        assertEquals(listOf(line040, line140), lines)
    }

    @Test
    fun `greek capital line ids match latin input`() = runTest {
        assertEquals(listOf(lineA1), search("a1").first().lines)
    }

    @Test
    fun `blank or punctuation-only queries return nothing`() = runTest {
        assertEquals(SearchResults.EMPTY, search("   ").first())
        assertEquals(SearchResults.EMPTY, search(" - . ").first())
    }

    @Test
    fun `no match is empty`() = runTest {
        assertTrue(search("Kifisia").first().isEmpty)
    }
}
