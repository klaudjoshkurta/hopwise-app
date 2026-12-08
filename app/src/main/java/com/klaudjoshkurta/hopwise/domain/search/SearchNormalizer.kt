package com.klaudjoshkurta.hopwise.domain.search

import java.text.Normalizer

/**
 * Turns Greek and Latin text into one comparable "search key", so that
 * "Σύνταγμα", "ΣΥΝΤΑΓΜΑ", "συνταγμα", "Syntagma" and "sintagma" all match each other.
 *
 * Steps:
 * 1. lowercase and strip accents (tonos, dialytika, Latin diacritics),
 * 2. transliterate Greek to Latin (a few digraphs first, e.g. "ου" → "ou"),
 * 3. fold common spelling variants that riders type differently (y/i, w/o, ch/kh/h for χ, ph/f, ks/x, ou/u),
 * 4. drop punctuation and collapse doubled letters and whitespace.
 *
 * Both the stored names and the query go through the same function, so a substring check is enough.
 */
object SearchNormalizer {

    private val combiningMarks = Regex("\\p{Mn}+")
    private val nonAlphanumeric = Regex("[^a-z0-9 ]")
    private val whitespace = Regex("\\s+")

    private val greekDigraphs = listOf(
        "ου" to "ou",
        "γγ" to "ng",
        "γκ" to "gk",
        "γχ" to "nch",
        "γξ" to "nx",
    )

    private val greekLetters = mapOf(
        'α' to "a", 'β' to "v", 'γ' to "g", 'δ' to "d", 'ε' to "e", 'ζ' to "z",
        'η' to "i", 'θ' to "th", 'ι' to "i", 'κ' to "k", 'λ' to "l", 'μ' to "m",
        'ν' to "n", 'ξ' to "x", 'ο' to "o", 'π' to "p", 'ρ' to "r", 'σ' to "s",
        'ς' to "s", 'τ' to "t", 'υ' to "y", 'φ' to "f", 'χ' to "ch", 'ψ' to "ps",
        'ω' to "o",
    )

    /** Latin spelling variants folded to one canonical form, applied in order. */
    private val latinFolds = listOf(
        "kh" to "ch",
        "ph" to "f",
        "ks" to "x",
        "ou" to "u",
        "y" to "i",
        "w" to "o",
    )

    /** Removes accents and lowercases, keeping the Greek script (used for display-free comparisons). */
    fun stripAccents(text: String): String =
        Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
            .replace(combiningMarks, "")
            .replace('ς', 'σ')

    /** Greek → Latin transliteration of already accent-stripped, lowercase text. */
    fun transliterate(text: String): String {
        var result = text
        greekDigraphs.forEach { (greek, latin) -> result = result.replace(greek, latin) }
        return buildString(result.length) {
            result.forEach { char -> append(greekLetters[char] ?: char) }
        }
    }

    /** The full normalization: the key stored for names and used for queries. */
    fun normalize(text: String): String {
        var result = transliterate(stripAccents(text))
            .replace(nonAlphanumeric, " ")
        latinFolds.forEach { (from, to) -> result = result.replace(from, to) }
        return result
            .collapseRepeatedLetters()
            .replace(whitespace, " ")
            .trim()
    }

    /**
     * Normalizes a line number so Greek capital letters that look Latin ("Α1", "Χ95")
     * match what people type on a Latin keyboard ("A1", "X95").
     */
    fun normalizeLineId(lineId: String): String = buildString {
        lineId.uppercase().forEach { char -> append(greekLookalikes[char] ?: char) }
    }.lowercase().filter { it.isLetterOrDigit() }

    private val greekLookalikes = mapOf(
        'Α' to 'A', 'Β' to 'B', 'Ε' to 'E', 'Ζ' to 'Z', 'Η' to 'H', 'Ι' to 'I',
        'Κ' to 'K', 'Μ' to 'M', 'Ν' to 'N', 'Ο' to 'O', 'Ρ' to 'P', 'Τ' to 'T',
        'Υ' to 'Y', 'Χ' to 'X',
    )

    private fun String.collapseRepeatedLetters(): String = buildString(length) {
        this@collapseRepeatedLetters.forEach { char ->
            if (isEmpty() || char != last() || !char.isLetter()) append(char)
        }
    }

    /** Builds the stored search key for a set of names (e.g. Greek + English + line number). */
    fun searchKey(vararg names: String?): String =
        names.filterNotNull()
            .filter { it.isNotBlank() }
            .joinToString(separator = KEY_SEPARATOR) { normalize(it) }

    /** Separates the names inside one search key so a query never matches across two names. */
    const val KEY_SEPARATOR = "|"
}
