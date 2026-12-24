package dev.kaleve.nonius.tools

import android.annotation.SuppressLint
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kaleve.nonius.sensor.AudioFrame
import dev.kaleve.nonius.sensor.audioFrames
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onEach

/** Frames held back for a slow [rememberAudioFrame] listener, about ten seconds. */
private const val BACKLOG = 200

/**
 * Frames from the microphone, or nothing at all while the permission is not
 * given. Recording starts when a listening instrument is on screen and stops
 * when it leaves, which is the whole of the app's microphone policy.
 *
 * [onFrame] sees every frame, off the main thread. The returned state does not
 * promise that: composition reads the latest frame and may skip some. The buffer
 * lets [onFrame] wait on a slow disk without the microphone overrunning.
 */
@SuppressLint("MissingPermission")
@Composable
fun rememberAudioFrame(granted: Boolean, onFrame: (AudioFrame) -> Unit = {}): AudioFrame? {
    val context = LocalContext.current
    val hear by rememberUpdatedState(onFrame)
    val frames = remember(granted) {
        if (!granted) emptyFlow()
        else context.audioFrames().buffer(BACKLOG).onEach { hear(it) }.flowOn(Dispatchers.IO)
    }
    return frames.collectAsStateWithLifecycle(null).value
}
