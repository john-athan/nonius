package dev.kaleve.nonius.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.kaleve.nonius.core.AWeighting
import dev.kaleve.nonius.core.DEFAULT_SPL_OFFSET_DB
import dev.kaleve.nonius.core.HoldTracker
import dev.kaleve.nonius.core.rms
import dev.kaleve.nonius.core.soundPressureLevel
import dev.kaleve.nonius.data.rememberSetting
import dev.kaleve.nonius.sensor.SAMPLE_RATE
import dev.kaleve.nonius.sensor.rememberMicrophone
import dev.kaleve.nonius.ui.Action
import dev.kaleve.nonius.ui.Adjuster
import dev.kaleve.nonius.ui.Body
import dev.kaleve.nonius.ui.Instrument
import dev.kaleve.nonius.ui.Reading
import dev.kaleve.nonius.ui.Trace
import dev.kaleve.nonius.ui.Type
import java.util.Locale

private const val TRACE_LENGTH = 160

@Composable
fun SoundScreen(onBack: () -> Unit) {
    val microphone = rememberMicrophone()
    val recording = rememberSoundRecording()
    val frame = rememberAudioFrame(microphone.granted, recording::hear)
    var offset by rememberSetting("sound.offset", DEFAULT_SPL_OFFSET_DB)
    var weighted by rememberSetting("sound.weighted", true)
    var calibrating by rememberSaveable { mutableStateOf(false) }
    // Kept running regardless of the toggle, so switching from Z to A never
    // shows the settling transient of a filter that has been sitting idle.
    val filter = remember { AWeighting(SAMPLE_RATE) }
    val hold = remember { HoldTracker() }
    var trace by remember { mutableStateOf(FloatArray(0)) }
    LaunchedEffect(Unit) { hold.reset(System.currentTimeMillis()) }

    // The filter carries state from sample to sample, so each frame goes through
    // it once, not again on every recomposition a calibration drag causes.
    val loudness = remember(frame) {
        frame?.let {
            val aWeighted = rms(FloatArray(it.samples.size) { i -> filter.process(it.samples[i]) })
            aWeighted to rms(it.samples)
        }
    }
    val level = loudness?.let { (aWeighted, flat) ->
        soundPressureLevel(if (weighted) aWeighted else flat, offset)
    }
    LaunchedEffect(frame) {
        val reading = level ?: return@LaunchedEffect
        hold.update(reading, System.currentTimeMillis())
        val kept = if (trace.size >= TRACE_LENGTH) trace.copyOfRange(1, trace.size) else trace
        trace = kept + reading
    }

    val record = rememberRecordAction(recording, weighted, offset)
    val unit = if (weighted) "dB(A)" else "dB(Z)"
    Instrument(
        title = "Sound level",
        onBack = onBack,
        trailing = frame?.let { if (it.unprocessed) "raw mic" else "processed mic" },
        footnote = when {
            !microphone.granted -> null
            recording.problem != null -> recording.problem
            frame == null -> "opening the microphone"
            recording.running ->
                "Recording levels, ${clock(recording.seconds)} so far. Keep this screen open: " +
                    "the microphone stops when you leave it."
            frame.unprocessed -> "Set the offset against a meter you trust, at 1 kHz or with broadband noise."
            else -> "This device applies gain control, so the reading drifts under it."
        },
        actions = {
            if (recording.running) {
                // Weighting and offset are fixed for the length of a file, so
                // the controls that change them are away until it is closed.
                Action("Stop recording", latched = true) { recording.stop() }
            } else if (microphone.granted) {
                // A held peak from one weighting next to a live reading in the
                // other would compare two different scales, so a switch starts
                // the holds and the trace over.
                Action(unit, latched = weighted) {
                    weighted = !weighted
                    hold.reset(System.currentTimeMillis())
                    trace = FloatArray(0)
                }
                Action("Calibrate", latched = calibrating) { calibrating = !calibrating }
                Action("Reset") {
                    hold.reset(System.currentTimeMillis())
                    trace = FloatArray(0)
                }
                Action("Record") {
                    calibrating = false
                    record()
                }
            } else {
                Action("Allow microphone") { microphone.ask() }
            }
        },
    ) {
        if (!microphone.granted) {
            Body(
                "A sound level meter has to listen. The sound itself is never recorded, kept or " +
                    "sent: each frame is turned into one number and thrown away. The numbers " +
                    "are kept only if you tap Record, in a file you choose."
            )
            return@Instrument
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Reading(
                level?.let { String.format(Locale.US, "%.1f", it) } ?: "--",
                unit, "now",
            )
            Reading(
                if (hold.peak > 0f) String.format(Locale.US, "%.1f", hold.peak) else "--",
                unit, "peak", style = Type.readingSmall,
            )
            Reading(
                if (!hold.minimum.isNaN()) String.format(Locale.US, "%.1f", hold.minimum) else "--",
                unit, "min", style = Type.readingSmall,
            )
        }
        Trace(
            trace, 30f..110f,
            Modifier.fillMaxWidth().height(110.dp).padding(top = 18.dp),
        )
        if (calibrating) {
            Adjuster(
                value = offset,
                range = 70f..130f,
                label = "microphone offset",
                display = String.format(Locale.US, "%+.1f dB", offset),
                onChange = { offset = it },
                onReset = { offset = DEFAULT_SPL_OFFSET_DB },
            )
        }
    }
}

/** Hours, minutes and seconds, the way a tape counter reads. */
private fun clock(seconds: Int): String =
    String.format(Locale.US, "%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60)
