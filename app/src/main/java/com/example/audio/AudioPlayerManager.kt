package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

data class PlayerState(
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val volume: Float = 0.85f,
    val isMuted: Boolean = false,
    val speed: Float = 1.0f,
    val errorMessage: String? = null
)

class AudioPlayerManager(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onTrackCompleted: () -> Unit
) {
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null
    private var currentUri: String? = null

    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    fun loadAndPlay(audioUri: String, autoStart: Boolean = true, fallbackDurationMs: Long = 20_000L) {
        currentUri = audioUri
        releasePlayerOnly()
        _state.value = _state.value.copy(
            isPlaying = false,
            positionMs = 0L,
            durationMs = fallbackDurationMs,
            errorMessage = null
        )

        if (audioUri.isBlank()) {
            _state.value = _state.value.copy(errorMessage = "Audio file path is empty")
            return
        }

        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                if (audioUri.startsWith("content://") || audioUri.startsWith("file://")) {
                    setDataSource(context, Uri.parse(audioUri))
                } else {
                    val file = File(audioUri)
                    if (!file.exists()) {
                        throw IllegalStateException("Audio file not found locally")
                    }
                    setDataSource(file.absolutePath)
                }
                setOnPreparedListener { player ->
                    val dur = player.duration.toLong().coerceAtLeast(fallbackDurationMs)
                    val effVol = if (_state.value.isMuted) 0f else _state.value.volume
                    player.setVolume(effVol, effVol)
                    applySpeed(player, _state.value.speed)
                    _state.value = _state.value.copy(durationMs = dur, errorMessage = null)
                    if (autoStart) {
                        player.start()
                        _state.value = _state.value.copy(isPlaying = true)
                        startProgressPolling()
                    }
                }
                setOnCompletionListener {
                    stopProgressPolling()
                    _state.value = _state.value.copy(isPlaying = false, positionMs = _state.value.durationMs)
                    onTrackCompleted()
                }
                setOnErrorListener { _, _, _ ->
                    stopProgressPolling()
                    _state.value = _state.value.copy(
                        isPlaying = false,
                        errorMessage = "Unable to decode this audio file"
                    )
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        } catch (e: Exception) {
            _state.value = _state.value.copy(
                isPlaying = false,
                errorMessage = e.localizedMessage ?: "Audio playback error"
            )
        }
    }

    fun togglePlayPause() {
        val mp = mediaPlayer ?: return
        try {
            if (mp.isPlaying) {
                mp.pause()
                stopProgressPolling()
                _state.value = _state.value.copy(isPlaying = false)
            } else {
                mp.start()
                applySpeed(mp, _state.value.speed)
                _state.value = _state.value.copy(isPlaying = true, errorMessage = null)
                startProgressPolling()
            }
        } catch (_: Exception) {
            // Re-prepare if needed
            currentUri?.let { loadAndPlay(it, autoStart = true) }
        }
    }

    fun pause() {
        val mp = mediaPlayer ?: return
        if (runCatching { mp.isPlaying }.getOrDefault(false)) {
            runCatching { mp.pause() }
            stopProgressPolling()
            _state.value = _state.value.copy(isPlaying = false)
        }
    }

    fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(1L))
        runCatching { mediaPlayer?.seekTo(clamped.toInt()) }
        _state.value = _state.value.copy(positionMs = clamped)
    }

    fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        val muted = clamped == 0f
        _state.value = _state.value.copy(volume = clamped, isMuted = muted)
        runCatching { mediaPlayer?.setVolume(clamped, clamped) }
    }

    fun toggleMute() {
        val nextMuted = !_state.value.isMuted
        _state.value = _state.value.copy(isMuted = nextMuted)
        val eff = if (nextMuted) 0f else _state.value.volume
        runCatching { mediaPlayer?.setVolume(eff, eff) }
    }

    fun setSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        _state.value = _state.value.copy(speed = clamped)
        mediaPlayer?.let { applySpeed(it, clamped) }
    }

    private fun applySpeed(player: MediaPlayer, speed: Float) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching {
                val wasPlaying = player.isPlaying
                val params = player.playbackParams
                params.speed = speed
                player.playbackParams = params
                if (!wasPlaying && player.isPlaying) {
                    player.pause()
                }
            }
        }
    }

    private fun startProgressPolling() {
        stopProgressPolling()
        progressJob = scope.launch {
            while (true) {
                val mp = mediaPlayer
                if (mp != null) {
                    val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(_state.value.positionMs)
                    val playing = runCatching { mp.isPlaying }.getOrDefault(false)
                    _state.value = _state.value.copy(
                        positionMs = pos.coerceAtLeast(0L),
                        isPlaying = playing
                    )
                    if (!playing) break
                } else {
                    break
                }
                delay(120L)
            }
        }
    }

    private fun stopProgressPolling() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun releasePlayerOnly() {
        stopProgressPolling()
        runCatching {
            mediaPlayer?.reset()
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }

    fun release() {
        releasePlayerOnly()
    }
}
