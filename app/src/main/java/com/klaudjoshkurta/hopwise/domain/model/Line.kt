package com.klaudjoshkurta.hopwise.domain.model

/**
 * A bus or trolley line.
 *
 * @property code OASA's internal line code, used in API calls.
 * @property id the public line number shown on the bus, e.g. "040" or "Α1".
 */
data class Line(
    val code: String,
    val id: String,
    val nameGreek: String,
    val nameEnglish: String?,
) {
    fun localizedName(preferGreek: Boolean): String =
        if (preferGreek) nameGreek.ifBlank { nameEnglish.orEmpty() }
        else nameEnglish?.takeIf { it.isNotBlank() } ?: nameGreek
}

/** One direction of a line, e.g. "Piraeus → Syntagma". */
data class Route(
    val code: String,
    val lineCode: String,
    val nameGreek: String,
    val nameEnglish: String?,
) {
    fun localizedName(preferGreek: Boolean): String =
        if (preferGreek) nameGreek.ifBlank { nameEnglish.orEmpty() }
        else nameEnglish?.takeIf { it.isNotBlank() } ?: nameGreek
}

/** A line together with its directions. [line] is null if the line isn't cached yet. */
data class LineWithRoutes(
    val line: Line?,
    val routes: List<Route>,
    val lastUpdatedMillis: Long?,
)

/**
 * Orders line numbers the way riders expect: numeric part first ("2" < "10" < "040"),
 * then any letters ("040" < "040Β"), and purely alphabetic ids ("Α1", "Χ95") by text.
 */
object LineIdComparator : Comparator<String> {
    private val leadingNumber = Regex("^(\\d+)(.*)$")

    override fun compare(a: String, b: String): Int {
        val matchA = leadingNumber.find(a)
        val matchB = leadingNumber.find(b)
        return when {
            matchA != null && matchB != null -> {
                val byNumber = matchA.groupValues[1].toInt().compareTo(matchB.groupValues[1].toInt())
                if (byNumber != 0) byNumber else matchA.groupValues[2].compareTo(matchB.groupValues[2])
            }
            matchA != null -> -1
            matchB != null -> 1
            else -> a.compareTo(b)
        }
    }
}
