package dev.kaleve.nonius.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset
import kotlin.math.PI
import kotlin.math.sin

class LevelLogTest {

    private val start = 1_798_099_200_000L // 2026-12-24 08:00:00 UTC
    private val german = CsvStyle(',')
    private val english = CsvStyle('.')

    private fun log(
        weighted: Boolean = false,
        style: CsvStyle = english,
        zone: ZoneOffset = ZoneOffset.UTC,
    ) = LevelLog(44100, weighted, 100f, zone, style)

    /** A tenth of a second of 1 kHz, where A-weighting changes nothing. */
    private fun tone(amplitude: Float) =
        FloatArray(4410) { amplitude * sin(2.0 * PI * 1000.0 * it / 44100.0).toFloat() }

    /** Ten frames a second for the given seconds, amplitude chosen per frame. */
    private fun LevelLog.run(seconds: IntRange, amplitude: (Int) -> Float): List<String> =
        seconds.flatMap { s ->
            (0..9).mapNotNull { f -> add(tone(amplitude(f)), start + s * 1000L + f * 100L) }
        }

    @Test fun `one row per whole second, without the first and the last`() {
        val rows = log().run(0..3) { 1f }
        assertEquals(
            listOf("2026-12-24 08:00:01,97.0,97.0\r\n", "2026-12-24 08:00:02,97.0,97.0\r\n"),
            rows,
        )
    }

    @Test fun `a comma as decimal mark moves the columns to semicolons`() {
        assertEquals("2026-12-24 08:00:01;97,0;97,0\r\n", log(style = german).run(0..2) { 1f }.single())
    }

    @Test fun `the average is over energy and the maximum is the loudest frame`() {
        // Half the second at full scale, half silent: 3 dB below the loud half.
        val row = log().run(0..2) { if (it < 5) 1f else 0f }.single()
        assertEquals("2026-12-24 08:00:01,94.0,97.0\r\n", row)
    }

    @Test fun `a weighting leaves 1 kHz alone`() {
        val cells = log(weighted = true).run(0..2) { 1f }.single().trim().split(",")
        assertEquals(97.0f, cells[1].toFloat(), 0.15f)
    }

    @Test fun `a pause leaves a gap and settles again`() {
        val log = log()
        log.run(0..2) { 1f }
        val rows = log.run(60..62) { 1f }
        assertEquals(listOf("2026-12-24 08:01:01,97.0,97.0\r\n"), rows)
    }

    @Test fun `a clock set back does not write a row out of a broken second`() {
        val log = log()
        log.run(0..2) { 1f }
        assertNull(log.add(tone(1f), start - 5000L))
    }

    @Test fun `a muted microphone has a time and no level`() {
        assertEquals("2026-12-24 08:00:01,,\r\n", log().run(0..2) { 0f }.single())
    }

    @Test fun `times are local and the header names the zone`() {
        val log = log(weighted = true, style = german, zone = ZoneOffset.ofHours(1))
        assertEquals(
            "time (UTC+01:00);average dB(A) [offset 100.0 dB raw mic];maximum dB(A)\r\n",
            log.header(unprocessed = true),
        )
        assertTrue(log.run(0..2) { 1f }.single().startsWith("2026-12-24 09:00:01;"))
    }

    @Test fun `header and rows have the same number of columns`() {
        val log = log()
        val header = log.header(unprocessed = false)
        assertEquals("time (UTC),average dB(Z) [offset 100.0 dB processed mic],maximum dB(Z)\r\n", header)
        assertEquals(header.count { it == ',' }, log.run(0..2) { 1f }.single().count { it == ',' })
    }
}
