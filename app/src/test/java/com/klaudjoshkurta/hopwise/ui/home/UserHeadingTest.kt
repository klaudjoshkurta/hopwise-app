package com.klaudjoshkurta.hopwise.ui.home

import android.view.Surface
import com.klaudjoshkurta.hopwise.ui.home.components.displayHeading
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UserHeadingTest {
    @Test
    fun headingUsesTopOfRotatedDisplay() {
        val north = floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f)
        assertEquals(0f, displayHeading(north, Surface.ROTATION_0)!!, 0.01f)
        assertEquals(-90f, displayHeading(north, Surface.ROTATION_90)!!, 0.01f)
        assertEquals(180f, kotlin.math.abs(displayHeading(north, Surface.ROTATION_180)!!), 0.01f)
        assertEquals(90f, displayHeading(north, Surface.ROTATION_270)!!, 0.01f)
    }

    @Test
    fun eastIsClockwiseFromNorth() {
        val east = floatArrayOf(0f, 1f, 0f, -1f, 0f, 0f, 0f, 0f, 1f)
        assertEquals(90f, displayHeading(east, Surface.ROTATION_0)!!, 0.01f)
    }

    @Test
    fun verticalTopEdgeHasNoBearing() {
        val vertical = floatArrayOf(1f, 0f, 0f, 0f, 0f, -1f, 0f, 1f, 0f)
        assertNull(displayHeading(vertical, Surface.ROTATION_0))
    }
}
