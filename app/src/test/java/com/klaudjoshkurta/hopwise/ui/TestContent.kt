package com.klaudjoshkurta.hopwise.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.klaudjoshkurta.hopwise.designsystem.component.LocalFixedTime
import com.klaudjoshkurta.hopwise.designsystem.theme.HopwiseTheme
import com.klaudjoshkurta.hopwise.domain.model.FavoriteStop
import com.klaudjoshkurta.hopwise.domain.model.Line
import com.klaudjoshkurta.hopwise.testing.NOW
import com.klaudjoshkurta.hopwise.testing.arrival
import com.klaudjoshkurta.hopwise.testing.stop
import com.klaudjoshkurta.hopwise.ui.stopdetail.StopDetailUiState

/** Wraps test content in the app theme with a fixed clock and optional dark mode / font scale. */
@Composable
fun TestTheme(darkTheme: Boolean = false, fontScale: Float = 1f, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalFixedTime provides NOW + 2 * 60_000,
        LocalDensity provides Density(density.density, fontScale),
    ) {
        HopwiseTheme(darkTheme = darkTheme, content = content)
    }
}

object SampleStates {
    val syntagma = stop("400075", "ΣΥΝΤΑΓΜΑ", "SYNTAGMA")

    val stopDetail = StopDetailUiState.Content(
        stopCode = "400075",
        stop = syntagma,
        arrivals = listOf(arrival(0), arrival(3, lineId = "Α1"), arrival(12, lineId = "224")),
        isFavorite = false,
        lastUpdatedMillis = NOW,
    )

    val favorites = listOf(
        FavoriteStop(syntagma, listOf(arrival(2), arrival(9, lineId = "Α1")), NOW),
        FavoriteStop(stop("60010", "ΒΟΥΛΗ", null), emptyList(), NOW),
    )

    val lines = listOf(
        Line("962", "2", "ΠΑΝΕΠΙΣΤΗΜΙΟΥΠΟΛΗ - ΚΑΤΩ ΠΑΤΗΣΙΑ", "PANEPISTIMIOUPOLI - KATO PATISIA"),
        Line("815", "040", "ΠΕΙΡΑΙΑΣ - ΣΥΝΤΑΓΜΑ", "PIRAEUS - SYNTAGMA"),
        Line("1151", "Α1", "ΚΗΦΙΣΙΑ - ΧΑΛΑΝΔΡΙ", null),
    )
}
