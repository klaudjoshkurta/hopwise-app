package com.klaudjoshkurta.hopwise.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.klaudjoshkurta.hopwise.ui.home.HomeContent
import com.klaudjoshkurta.hopwise.ui.home.HomeUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HomeScreenTest {

    @get:Rule val composeRule = createComposeRule()

    private val opened = mutableListOf<String>()

    private fun setHome(state: HomeUiState) {
        composeRule.setContent {
            TestTheme {
                HomeContent(
                    state = state,
                    onOpenSearch = { opened += "search" },
                    onOpenLines = { opened += "lines" },
                    onOpenSettings = { opened += "settings" },
                    onOpenStop = { opened += "stop:$it" },
                    onDismissStop = { opened += "dismiss" },
                    onToggleFavorite = { opened += "favorite" },
                    onRetry = {},
                    map = { MapPlaceholder() },
                )
            }
        }
    }

    @Test
    fun mapButtonsAreLabelledAndOpenTheirScreens() {
        setHome(HomeUiState())
        listOf("Search", "Lines", "Settings").forEach {
            composeRule.onNodeWithContentDescription(it).assertIsDisplayed().performClick()
        }
        assertEquals(listOf("search", "lines", "settings"), opened)
    }

    @Test
    fun zoomedOutShowsHint() {
        setHome(HomeUiState(zoomInToSeeStops = true))
        composeRule.onNodeWithText("Zoom in to see bus stops").assertIsDisplayed()
    }

    @Test
    fun stopSheetShowsArrivalsAndOpensTheStop() {
        setHome(HomeUiState(stopSheet = SampleStates.stopSheet))
        composeRule.onNodeWithText("SYNTAGMA").assertIsDisplayed()
        composeRule.onNodeWithText("Stop code 400075").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Line 040 towards PIRAEUS, Now").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Add to favorites").performClick()
        composeRule.onNodeWithText("All arrivals and lines").performClick()
        assertEquals(listOf("favorite", "stop:400075"), opened)
    }
}
