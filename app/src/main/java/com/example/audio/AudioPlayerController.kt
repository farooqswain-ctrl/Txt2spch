package com.example.audio

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.util.Log
import com.example.data.PlaybackSnapshot
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val TAG = "AudioPlayerController"

class AudioPlayerController(private val scope: CoroutineScope) {

    private var mediaPlayer: MediaPlayer? = null
    private var tickerJob: Job? = null

    private val _state = MutableStateFlow(PlaybackSnapshot())
    val state: StateFlow<PlaybackSnapshot> = _state.asStateFlow()

    fun togglePlayClip(
        clipId: Long,
        filePath: String,
        waveform: List<Float>,
    ) {
        val current = _state.value
        if (current.activeClipId == clipId && current.activeFilePath == filePath && mediaPlayer != null) {
            if (current.isPlaying) pause() else resume()
            return
        }
        playFile(clipId, filePath, waveform)
    }

    fun playFile(
        clipId: Long,
        filePath: String,
        waveform: List<Float> = Mp3Encoder.fallbackWaveformForSeed(filePath),
    ) {
        val file = File(filePath)
        if (!file.exists()) {
            Log.w(TAG, "Audio file missing: $filePath")
            return
        }

        releasePlayer()

        try {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(filePath)
                isLooping = _state.value.isLooping
                prepare()
                playbackParams = PlaybackParams().setSpeed(_state.value.speed)
                setOnCompletionListener { mp ->
                    if (!mp.isLooping) {
                        _state.update { it.copy(isPlaying = false, positionMs = 0) }
                        mp.seekTo(0)
                        stopTicker()
                    }
                }
                setOnErrorListener { _, what, extra ->
                    Log.e(TAG, "MediaPlayer error what=$what extra=$extra")
                    _state.update { it.copy(isPlaying = false) }
                    stopTicker()
                    true
                }
                start()
            }

            mediaPlayer = player
            _state.update {
                it.copy(
                    activeClipId = clipId,
                    activeFilePath = filePath,
                    isPlaying = true,
                    positionMs = 0,
                    durationMs = player.duration.coerceAtLeast(1),
                    waveform = waveform.ifEmpty { Mp3Encoder.fallbackWaveformForSeed(filePath) },
                )
            }
            startTicker()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to play MP3 file", e)
            releasePlayer()
        }
    }

    fun pause() {
        runCatching { mediaPlayer?.pause() }
        _state.update { it.copy(isPlaying = false) }
        stopTicker()
    }

    fun resume() {
        val player = mediaPlayer ?: return
        runCatching {
            player.playbackParams = PlaybackParams().setSpeed(_state.value.speed)
            player.start()
            _state.update { it.copy(isPlaying = true) }
            startTicker()
        }
    }

    fun seekTo(fraction: Float) {
        val player = mediaPlayer ?: return
        val duration = player.duration.coerceAtLeast(1)
        val targetMs = (fraction.coerceIn(0f, 1f) * duration).toInt()
        runCatching { player.seekTo(targetMs) }
        _state.update { it.copy(positionMs = targetMs) }
    }

    fun skipBy(deltaMs: Int) {
        val player = mediaPlayer ?: return
        val duration = player.duration.coerceAtLeast(1)
        val next = (player.currentPosition + deltaMs).coerceIn(0, duration)
        runCatching { player.seekTo(next) }
        _state.update { it.copy(positionMs = next) }
    }

    fun setSpeed(speed: Float) {
        val safeSpeed = speed.coerceIn(0.5f, 2.0f)
        _state.update { it.copy(speed = safeSpeed) }
        val player = mediaPlayer ?: return
        if (player.isPlaying) {
            runCatching { player.playbackParams = PlaybackParams().setSpeed(safeSpeed) }
        }
    }

    fun toggleLoop() {
        val nextLoop = !_state.value.isLooping
        _state.update { it.copy(isLooping = nextLoop) }
        mediaPlayer?.isLooping = nextLoop
    }

    fun stopIfActive(clipId: Long) {
        if (_state.value.activeClipId == clipId) {
            release()
        }
    }

    private fun startTicker() {
        stopTicker()
        tickerJob = scope.launch {
            while (isActive) {
                val player = mediaPlayer ?: break
                if (player.isPlaying) {
                    _state.update {
                        it.copy(
                            positionMs = player.currentPosition.coerceAtLeast(0),
                            durationMs = player.duration.coerceAtLeast(it.durationMs.coerceAtLeast(1)),
                        )
                    }
                }
                delay(60L)
            }
        }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    private fun releasePlayer() {
        stopTicker()
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }

    fun release() {
        releasePlayer()
        _state.value = PlaybackSnapshot(speed = _state.value.speed, isLooping = _state.value.isLooping)
    }
}
