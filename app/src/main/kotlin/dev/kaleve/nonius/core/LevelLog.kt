package dev.kaleve.nonius.core

import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max
import kotlin.math.sqrt

/**
 * How numbers are written so that the spreadsheet on the reader's own machine
 * opens the file by double click: where the decimal mark is a comma, the comma
 * cannot separate columns as well, and Excel there expects a semicolon.
 */
class CsvStyle(decimalMark: Char) {
    private val decimal = if (decimalMark == ',') ',' else '.'
    private val separator = if (decimal == ',') ';' else ','

    fun row(vararg cells: String): String = cells.joinToString(separator.toString(), postfix = "\r\n")

    fun number(value: Float): String =
        String.format(Locale.US, "%.1f", value).replace('.', decimal)
}

/**
 * Turns microphone frames into one CSV row per second of the clock: the average
 * level and the loudest single frame. The average is taken over energy, not over
 * decibels, because a second that is half loud and half quiet is nearly as loud
 * as the loud half, and averaging the decibels would hide that.
 *
 * Only whole seconds are written. The second a run starts in is dropped, since
 * the filter and the microphone are both still settling in it, and so is the one
 * it ends in. A pause leaves a gap in the times rather than an invented value.
 *
 * [weighted] and [offsetDb] hold for the whole file, and so does [zone]: a night
 * in which the clocks change must not contain the same hour twice.
 */
class LevelLog(
    sampleRate: Int,
    private val weighted: Boolean,
    private val offsetDb: Float,
    private val zone: ZoneOffset,
    private val style: CsvStyle,
) {
    private val filter = AWeighting(sampleRate)
    private var second = Long.MIN_VALUE
    private var settled = false
    private var energy = 0.0
    private var samples = 0
    private var loudest = 0f
    private var heard = false

    /** The one header line. It carries what the numbers cannot be read without. */
    fun header(unprocessed: Boolean): String {
        val unit = if (weighted) "dB(A)" else "dB(Z)"
        val microphone = if (unprocessed) "raw mic" else "processed mic"
        val utc = if (zone.totalSeconds == 0) "UTC" else "UTC${zone.id}"
        return style.row(
            "time ($utc)",
            "average $unit [offset ${style.number(offsetDb).replace(',', '.')} dB $microphone]",
            "maximum $unit",
        )
    }

    /** Takes one frame, and returns the row for the second it completed, if any. */
    fun add(frame: FloatArray, atMillis: Long): String? {
        val now = Math.floorDiv(atMillis, 1000L)
        var row: String? = null
        if (now != second) {
            val adjacent = now == second + 1
            if (adjacent && settled) row = finished()
            settled = adjacent
            second = now
            energy = 0.0
            samples = 0
            loudest = 0f
            heard = false
        }
        var sum = 0.0
        for (sample in frame) {
            // The filter runs either way, so it never starts cold mid file.
            val aWeighted = filter.process(sample)
            val value = if (weighted) aWeighted else sample
            sum += value.toDouble() * value
            if (sample != 0f) heard = true
        }
        energy += sum
        samples += frame.size
        if (frame.isNotEmpty()) loudest = max(loudest, sqrt(sum / frame.size).toFloat())
        return row
    }

    private fun finished(): String {
        val time = TIME.format(Instant.ofEpochSecond(second).atOffset(zone))
        // A whole second of exact zeros is a microphone that was muted or taken
        // by a phone call, not a quiet room, so it gets a time and no level.
        if (!heard) return style.row(time, "", "")
        val average = sqrt(energy / samples).toFloat()
        return style.row(
            time,
            style.number(soundPressureLevel(average, offsetDb)),
            style.number(soundPressureLevel(loudest, offsetDb)),
        )
    }

    private companion object {
        // The one form that spreadsheets in every locale read as a time.
        val TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.US)
    }
}
