package dev.kaleve.nonius.tools

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.res.Resources
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import dev.kaleve.nonius.core.CsvStyle
import dev.kaleve.nonius.core.LevelLog
import dev.kaleve.nonius.sensor.AudioFrame
import dev.kaleve.nonius.sensor.SAMPLE_RATE
import java.io.IOException
import java.io.OutputStream
import java.text.DecimalFormatSymbols
import java.time.LocalDateTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Sound levels written to a file the user picked, one row a second, straight
 * into the file as they happen. The app keeps no copy and no list of recordings,
 * and a phone that dies at four in the morning still leaves the night until four.
 *
 * Frames arrive on the audio thread and [stop] on the main one, hence the lock.
 */
class SoundRecording(private val context: Context) {
    private var out: OutputStream? = null
    private var log: LevelLog? = null
    private var headed = false

    var running by mutableStateOf(false)
        private set
    var seconds by mutableIntStateOf(0)
        private set
    var problem by mutableStateOf<String?>(null)
        private set

    @Synchronized
    fun start(file: Uri, weighted: Boolean, offsetDb: Float) {
        stop()
        problem = null
        seconds = 0
        headed = false
        val opened = try {
            context.contentResolver.openOutputStream(file, "wt")
        } catch (refused: IOException) {
            null
        } catch (refused: SecurityException) {
            null
        }
        if (opened == null) {
            problem = "That file could not be opened for writing."
            return
        }
        // The system's locale and not the app's: the app speaks only English,
        // but the spreadsheet that opens the file speaks what the user does.
        val locale = Resources.getSystem().configuration.locales[0]
        out = opened
        log = LevelLog(
            SAMPLE_RATE, weighted, offsetDb, ZonedDateTime.now().offset,
            CsvStyle(DecimalFormatSymbols.getInstance(locale).decimalSeparator),
        )
        running = true
    }

    @Synchronized
    fun hear(frame: AudioFrame) {
        val file = out ?: return
        val levels = log ?: return
        try {
            if (!headed) {
                file.write(levels.header(frame.unprocessed).toByteArray())
                headed = true
            }
            val row = levels.add(frame.samples, frame.atMillis) ?: return
            file.write(row.toByteArray())
            seconds++
        } catch (broken: IOException) {
            stop()
            problem = "Recording stopped: the file could not be written."
        }
    }

    @Synchronized
    fun stop() {
        try {
            out?.close()
        } catch (broken: IOException) {
            problem = "The file could not be closed properly and may be incomplete."
        }
        out = null
        log = null
        running = false
    }

    fun unavailable() {
        problem = "This device has no file picker to save with."
    }
}

/** A recording that ends when its instrument leaves the screen. */
@Composable
fun rememberSoundRecording(): SoundRecording {
    val context = LocalContext.current.applicationContext
    val recording = remember { SoundRecording(context) }
    DisposableEffect(recording) { onDispose { recording.stop() } }
    return recording
}

/**
 * Asks where to save and then starts. The system picker hands over exactly one
 * file, which is why recording needs no storage permission.
 */
@Composable
fun rememberRecordAction(
    recording: SoundRecording, weighted: Boolean, offsetDb: Float,
): () -> Unit {
    val currentWeighted by rememberUpdatedState(weighted)
    val currentOffset by rememberUpdatedState(offsetDb)
    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { file -> if (file != null) recording.start(file, currentWeighted, currentOffset) }
    return {
        try {
            picker.launch("sound-level-${LocalDateTime.now().format(FILE_TIME)}.csv")
        } catch (missing: ActivityNotFoundException) {
            recording.unavailable()
        }
    }
}

private val FILE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmm", Locale.US)
