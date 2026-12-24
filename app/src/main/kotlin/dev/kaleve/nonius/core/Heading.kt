package dev.kaleve.nonius.core

/**
 * The bearing of the screen's top edge, 0 to under 360, from the azimuth of the
 * device's natural top edge. [quarterTurns] is Display.rotation, 0 to 3.
 */
fun headingOnScreen(azimuthDegrees: Float, quarterTurns: Int): Float =
    (azimuthDegrees + 90f * quarterTurns).mod(360f)
