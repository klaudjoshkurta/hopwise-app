package com.klaudjoshkurta.hopwise.domain.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchNormalizerTest {

    private fun matches(candidate: String, query: String) =
        SearchNormalizer.normalize(candidate).contains(SearchNormalizer.normalize(query))

    @Test
    fun `strips tonos and dialytika and lowercases`() {
        assertEquals("συνταγμα", SearchNormalizer.stripAccents("Σύνταγμα"))
        assertEquals("προαστιακοσ", SearchNormalizer.stripAccents("ΠΡΟΑΣΤΙΑΚΌΣ"))
        assertEquals("πρωιμοσ", SearchNormalizer.stripAccents("πρώιμος"))
        assertEquals("αυπνια", SearchNormalizer.stripAccents("αϋπνία"))
    }

    @Test
    fun `final sigma is treated like sigma`() {
        assertEquals(SearchNormalizer.normalize("Πειραιάς"), SearchNormalizer.normalize("ΠΕΙΡΑΙΑΣ"))
    }

    @Test
    fun `Greek matches regardless of case and accents`() {
        assertTrue(matches("Σύνταγμα", "συνταγμα"))
        assertTrue(matches("ΣΥΝΤΑΓΜΑ", "Σύντ"))
        assertTrue(matches("Κηφισιά", "κηφισια"))
    }

    @Test
    fun `Latin input matches Greek names`() {
        assertTrue(matches("Σύνταγμα", "Syntagma"))
        assertTrue(matches("Σύνταγμα", "sintagma"))
        assertTrue(matches("Κηφισιά", "Kifisia"))
        assertTrue(matches("Κηφισιά", "kifissia"))
        assertTrue(matches("Χαλάνδρι", "Chalandri"))
        assertTrue(matches("Χαλάνδρι", "Khalandri"))
        assertTrue(matches("Ομόνοια", "Omonoia"))
        assertTrue(matches("Θησείο", "Thiseio"))
        assertTrue(matches("Ψυχικό", "Psychiko"))
        assertTrue(matches("Φάληρο", "Phaliro"))
        assertTrue(matches("Κουκάκι", "Kukaki"))
        assertTrue(matches("Ξενία", "Ksenia"))
    }

    @Test
    fun `OASA English transliterations match Latin queries`() {
        assertTrue(matches("PEIRAIAS - SYNTAGMA", "syntagma"))
        assertTrue(matches("PIRAEUS", "piraeus"))
    }

    @Test
    fun `Greek input matches Latin names`() {
        assertTrue(matches("SYNTAGMA", "Σύνταγμα"))
    }

    @Test
    fun `does not match unrelated text`() {
        assertFalse(matches("Σύνταγμα", "Ομόνοια"))
        assertFalse(matches("Κηφισιά", "Pireas"))
    }

    @Test
    fun `punctuation and repeated whitespace are ignored`() {
        assertEquals("n falhroi", SearchNormalizer.normalize("N.   FALHROY"))
        assertEquals(SearchNormalizer.normalize("Αγ. Παρασκευή"), SearchNormalizer.normalize("αγ παρασκευη"))
    }

    @Test
    fun `blank text normalizes to empty`() {
        assertEquals("", SearchNormalizer.normalize("   "))
        assertEquals("", SearchNormalizer.normalize("..."))
    }

    @Test
    fun `line ids map Greek lookalike capitals to Latin`() {
        assertEquals("a1", SearchNormalizer.normalizeLineId("Α1"))
        assertEquals("x95", SearchNormalizer.normalizeLineId("Χ95"))
        assertEquals("040", SearchNormalizer.normalizeLineId("040"))
        assertEquals(SearchNormalizer.normalizeLineId("Β10"), SearchNormalizer.normalizeLineId("b10"))
    }

    @Test
    fun `search key joins names so a query cannot span two names`() {
        val key = SearchNormalizer.searchKey("ΑΒ", "CD")
        assertFalse(key.contains(SearchNormalizer.normalize("ab cd")))
        assertTrue(key.contains("av"))
    }
}
