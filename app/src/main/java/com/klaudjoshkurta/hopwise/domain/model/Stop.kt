package com.klaudjoshkurta.hopwise.domain.model

/**
 * A public transport stop.
 *
 * @property nameEnglish may be null: OASA doesn't always provide an English name.
 */
data class Stop(
    val code: String,
    val nameGreek: String,
    val nameEnglish: String?,
) {
    /** The English name when available, otherwise the Greek one. */
    val displayName: String
        get() = nameEnglish ?: nameGreek
}
