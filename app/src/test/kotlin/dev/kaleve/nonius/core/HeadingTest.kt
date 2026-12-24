package dev.kaleve.nonius.core

import org.junit.Assert.assertEquals
import org.junit.Test

class HeadingTest {
    @Test fun uprightWindowKeepsTheAzimuth() {
        assertEquals(30f, headingOnScreen(30f, 0), 0.001f)
    }

    @Test fun eachQuarterTurnAddsNinetyDegrees() {
        assertEquals(90f, headingOnScreen(0f, 1), 0.001f)
        assertEquals(180f, headingOnScreen(0f, 2), 0.001f)
        assertEquals(270f, headingOnScreen(0f, 3), 0.001f)
    }

    @Test fun resultStaysWithinOneTurn() {
        assertEquals(270f, headingOnScreen(-90f, 0), 0.001f)
        assertEquals(40f, headingOnScreen(-50f, 1), 0.001f)
        assertEquals(10f, headingOnScreen(100f, 3), 0.001f)
    }
}
