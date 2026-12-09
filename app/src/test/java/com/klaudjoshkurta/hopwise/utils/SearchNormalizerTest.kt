package com.klaudjoshkurta.hopwise.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchNormalizerTest {

    @Test
    fun `greek, accent-less greek, capitals and latin spellings share one key`() {
        val spellings = listOf("Σύνταγμα", "συνταγμα", "ΣΥΝΤΑΓΜΑ", "Syntagma", "sintagma", "SYNTAGMA")
        val keys = spellings.map(SearchNormalizer::normalize).toSet()
        assertEquals(setOf("sintagma"), keys)
    }

    @Test
    fun `ou digraph and u spelling match`() {
        assertEquals(SearchNormalizer.normalize("Κουκάκι"), SearchNormalizer.normalize("Koukaki"))
        assertEquals(SearchNormalizer.normalize("Koukaki"), SearchNormalizer.normalize("Kukaki"))
    }

    @Test
    fun `chi typed as kh or ch matches`() {
        assertEquals(SearchNormalizer.normalize("Χαλάνδρι"), SearchNormalizer.normalize("Khalandri"))
        assertEquals(SearchNormalizer.normalize("Χαλάνδρι"), SearchNormalizer.normalize("Chalandri"))
    }

    @Test
    fun `eta and theta transliterate the way riders type them`() {
        assertEquals(SearchNormalizer.normalize("Θησείο"), SearchNormalizer.normalize("Thiseio"))
        assertEquals(SearchNormalizer.normalize("Αμπελόκηποι"), SearchNormalizer.normalize("Ampelokipoi"))
    }

    @Test
    fun `final sigma, punctuation and extra spaces are normalized away`() {
        assertEquals("sintagma pl", SearchNormalizer.normalize("  Σύνταγμα -  Πλ. "))
        assertEquals(SearchNormalizer.normalize("Πειραιάς"), SearchNormalizer.normalize("Πειραιασ"))
    }

    @Test
    fun `doubled letters collapse so either spelling matches`() {
        assertEquals(SearchNormalizer.normalize("Άλλη"), SearchNormalizer.normalize("Ali"))
    }

    @Test
    fun `a partial query is a substring of the stored key`() {
        val key = SearchNormalizer.searchKey("Σύνταγμα", "Syntagma", "400075")
        assertTrue(key.contains(SearchNormalizer.normalize("Synt")))
        assertTrue(key.contains(SearchNormalizer.normalize("σύντ")))
    }

    @Test
    fun `search key keeps names apart and skips missing ones`() {
        assertEquals("sintagma|sintagma", SearchNormalizer.searchKey("Σύνταγμα", null, "Syntagma", " "))
    }

    @Test
    fun `greek capital line ids match latin keyboard input`() {
        assertEquals("a1", SearchNormalizer.normalizeLineId("Α1"))
        assertEquals("a1", SearchNormalizer.normalizeLineId("a1"))
        assertEquals("x95", SearchNormalizer.normalizeLineId("Χ95"))
        assertEquals("040", SearchNormalizer.normalizeLineId("040"))
    }
}
