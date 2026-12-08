package com.klaudjoshkurta.hopwise.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.klaudjoshkurta.hopwise.designsystem.component.OFFLINE_BANNER_TAG
import com.klaudjoshkurta.hopwise.ui.stopdetail.StopDetailContent
import com.klaudjoshkurta.hopwise.ui.stopdetail.StopDetailUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Compose UI tests on the JVM via Robolectric, so they run in `testDebugUnitTest` and CI without an emulator. */
@RunWith(RobolectricTestRunner::class)
class StopDetailScreenTest {

    @get:Rule val composeRule = createComposeRule()

    @Test
    fun rendersArrivals() {
        composeRule.setContent {
            TestTheme { StopDetailContent(SampleStates.stopDetail, {}, {}, {}, {}) }
        }
        composeRule.onNodeWithText("SYNTAGMA").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Line 040 towards PIRAEUS, Now").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Line Α1 towards PIRAEUS, 3 min").assertIsDisplayed()
        composeRule.onNodeWithText("Updated 2 min ago").assertIsDisplayed()
    }

    @Test
    fun favoriteToggleCallsBackAndUpdatesDescription() {
        var state by mutableStateOf(SampleStates.stopDetail)
        var toggles = 0
        composeRule.setContent {
            TestTheme {
                StopDetailContent(
                    state = state,
                    onBack = {},
                    onToggleFavorite = {
                        toggles++
                        state = state.copy(isFavorite = !state.isFavorite)
                    },
                    onRetry = {},
                    onOpenLine = {},
                )
            }
        }
        composeRule.onNodeWithContentDescription("Add to favorites").performClick()
        assertEquals(1, toggles)
        composeRule.onNodeWithContentDescription("Remove from favorites").assertIsDisplayed()
    }

    @Test
    fun offlineBannerAppearsWithCachedData() {
        composeRule.setContent {
            TestTheme { StopDetailContent(SampleStates.stopDetail.copy(isOffline = true), {}, {}, {}, {}) }
        }
        composeRule.onNodeWithTag(OFFLINE_BANNER_TAG).assertIsDisplayed()
        composeRule.onNodeWithText("Offline · updated 2 min ago").assertIsDisplayed()
    }

    @Test
    fun emptyAndErrorStates() {
        var state: StopDetailUiState by mutableStateOf(SampleStates.stopDetail.copy(arrivals = emptyList()))
        var retries = 0
        composeRule.setContent { TestTheme { StopDetailContent(state, {}, {}, { retries++ }, {}) } }
        composeRule.onNodeWithText("No upcoming buses").assertIsDisplayed()

        state = StopDetailUiState.Error("400075", com.klaudjoshkurta.hopwise.domain.model.DataError.Network)
        composeRule.onNodeWithText("Try again").performClick()
        assertEquals(1, retries)
    }
}
