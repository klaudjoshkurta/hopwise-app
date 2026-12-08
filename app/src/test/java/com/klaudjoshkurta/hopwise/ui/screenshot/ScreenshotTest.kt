package com.klaudjoshkurta.hopwise.ui.screenshot

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.klaudjoshkurta.hopwise.testing.NOW
import com.klaudjoshkurta.hopwise.ui.SampleStates
import com.klaudjoshkurta.hopwise.ui.TestTheme
import com.klaudjoshkurta.hopwise.ui.MapPlaceholder
import com.klaudjoshkurta.hopwise.ui.home.HomeContent
import com.klaudjoshkurta.hopwise.ui.home.HomeUiState
import com.klaudjoshkurta.hopwise.ui.lines.LinesContent
import com.klaudjoshkurta.hopwise.ui.lines.LinesUiState
import com.klaudjoshkurta.hopwise.ui.stopdetail.StopDetailContent
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Screenshot tests with Roborazzi: `./gradlew recordRoborazziDebug` writes the reference images to
 * `app/src/test/screenshots/`, and `./gradlew verifyRoborazziDebug` fails if the UI changed.
 * Each key screen is captured in light, dark, and with a large (2x) font.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class ScreenshotTest {

    @get:Rule val composeRule = createComposeRule()

    private val options = RoborazziOptions(
        // Tolerate anti-aliasing differences between machines (e.g. Windows vs the Linux CI runner).
        compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.01f),
    )


    // setContent can only be called once per test, so each variant is its own test.
    @Test fun stopDetail_light() = single("stop_detail", false, 1f) { StopDetailContent(SampleStates.stopDetail, {}, {}, {}, {}) }
    @Test fun stopDetail_dark() = single("stop_detail", true, 1f) { StopDetailContent(SampleStates.stopDetail, {}, {}, {}, {}) }
    @Test fun stopDetail_largeFont() = single("stop_detail", false, 2f) { StopDetailContent(SampleStates.stopDetail, {}, {}, {}, {}) }

    @Test fun stopDetailOffline_light() =
        single("stop_detail_offline", false, 1f) { StopDetailContent(SampleStates.stopDetail.copy(isOffline = true), {}, {}, {}, {}) }

    @Test fun home_light() = single("home", false, 1f) { Home(HomeUiState()) }
    @Test fun home_dark() = single("home", true, 1f) { Home(HomeUiState()) }
    @Test fun home_largeFont() = single("home", false, 2f) { Home(HomeUiState()) }

    @Test fun stopSheet_light() = single("stop_sheet", false, 1f) { Home(HomeUiState(stopSheet = SampleStates.stopSheet)) }
    @Test fun stopSheet_dark() = single("stop_sheet", true, 1f) { Home(HomeUiState(stopSheet = SampleStates.stopSheet)) }
    @Test fun stopSheet_largeFont() = single("stop_sheet", false, 2f) { Home(HomeUiState(stopSheet = SampleStates.stopSheet)) }

    @Test fun lines_light() = single("lines", false, 1f) { LinesContent(linesState, {}, {}, {}) }
    @Test fun lines_dark() = single("lines", true, 1f) { LinesContent(linesState, {}, {}, {}) }
    @Test fun lines_largeFont() = single("lines", false, 2f) { LinesContent(linesState, {}, {}, {}) }

    @Composable
    private fun Home(state: HomeUiState) =
        HomeContent(state, {}, {}, {}, {}, {}, {}, {}, map = { MapPlaceholder() })

    private fun single(name: String, dark: Boolean, fontScale: Float, content: @Composable () -> Unit) {
        val variant = when {
            dark -> "dark"
            fontScale > 1f -> "largefont"
            else -> "light"
        }
        composeRule.setContent { TestTheme(darkTheme = dark, fontScale = fontScale, content = content) }
        // The whole screen, not just the Compose root, so popups such as the stop sheet are captured too.
        composeRule.waitForIdle()
        captureScreenRoboImage("src/test/screenshots/${name}_$variant.png", roborazziOptions = options)
    }

    private val linesState = LinesUiState.Content(SampleStates.lines, NOW, isOffline = false)
}
