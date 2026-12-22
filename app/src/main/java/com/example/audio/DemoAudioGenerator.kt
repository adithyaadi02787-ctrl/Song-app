package com.example.audio

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

data class DemoTrackSpec(
    val id: Int,
    val fileName: String,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val durationSec: Int,
    val bpm: Double,
    val baseMidi: Int,
    val chordProgression: List<List<Int>>,
    val artworkKey: String,
    val isFavorite: Boolean = false
)

object DemoAudioGenerator {

    private const val SAMPLE_RATE = 22050

    val defaultSpecs: List<DemoTrackSpec> = listOf(
        DemoTrackSpec(
            id = 1,
            fileName = "midnight_nodes.wav",
            title = "Midnight Nodes",
            artist = "Kavi Rao",
            album = "Linked Horizons",
            genre = "Synthwave",
            durationSec = 22,
            bpm = 104.0,
            baseMidi = 57, // A3
            chordProgression = listOf(listOf(0, 3, 7, 10), listOf(-4, 0, 3, 7), listOf(-2, 2, 5, 9), listOf(-5, -1, 2, 7)),
            artworkKey = "midnight_nodes",
            isFavorite = true
        ),
        DemoTrackSpec(
            id = 2,
            fileName = "amber_resonance.wav",
            title = "Amber Resonance",
            artist = "Meera Sen",
            album = "Warm Vectors",
            genre = "Ambient",
            durationSec = 20,
            bpm = 82.0,
            baseMidi = 60, // C4
            chordProgression = listOf(listOf(0, 4, 7, 11), listOf(-3, 0, 4, 7), listOf(-7, -3, 0, 4), listOf(-5, -1, 2, 7)),
            artworkKey = "amber_pulse",
            isFavorite = true
        ),
        DemoTrackSpec(
            id = 3,
            fileName = "emerald_ripples.wav",
            title = "Emerald Ripples",
            artist = "Aarav Nair",
            album = "Dawn Traversals",
            genre = "Chillout",
            durationSec = 24,
            bpm = 90.0,
            baseMidi = 55, // G3
            chordProgression = listOf(listOf(0, 4, 7, 11), listOf(-5, -1, 2, 7), listOf(-3, 0, 4, 7), listOf(-7, -3, 0, 4)),
            artworkKey = "emerald_echo",
            isFavorite = false
        ),
        DemoTrackSpec(
            id = 4,
            fileName = "crystal_stack.wav",
            title = "Crystal Stack",
            artist = "Diya Verma",
            album = "Prism Memory",
            genre = "Lo-Fi",
            durationSec = 19,
            bpm = 96.0,
            baseMidi = 62, // D4
            chordProgression = listOf(listOf(0, 3, 7, 10), listOf(-2, 2, 5, 9), listOf(-5, -1, 2, 7), listOf(-3, 0, 4, 7)),
            artworkKey = "crimson_drift",
            isFavorite = true
        ),
        DemoTrackSpec(
            id = 5,
            fileName = "binary_drift.wav",
            title = "Binary Drift",
            artist = "Rohan Das",
            album = "Linked Horizons",
            genre = "Electronic",
            durationSec = 21,
            bpm = 112.0,
            baseMidi = 52, // E3
            chordProgression = listOf(listOf(0, 3, 7, 10), listOf(-4, 0, 3, 7), listOf(-7, -3, 0, 4), listOf(-5, -2, 2, 5)),
            artworkKey = "midnight_nodes",
            isFavorite = false
        ),
        DemoTrackSpec(
            id = 6,
            fileName = "golden_pointer.wav",
            title = "Golden Pointer",
            artist = "Meera Sen",
            album = "Warm Vectors",
            genre = "Acoustic Synth",
            durationSec = 18,
            bpm = 88.0,
            baseMidi = 59, // B3
            chordProgression = listOf(listOf(0, 3, 7, 10), listOf(-5, -1, 2, 7), listOf(-3, 0, 4, 7), listOf(-7, -3, 0, 4)),
            artworkKey = "amber_pulse",
            isFavorite = false
        ),
        DemoTrackSpec(
            id = 7,
            fileName = "aurora_echo.wav",
            title = "Aurora",
            artist = "Aarav Nair",
            album = "Dawn Traversals",
            genre = "Ambient",
            durationSec = 20,
            bpm = 78.0,
            baseMidi = 64, // E4
            chordProgression = listOf(listOf(0, 4, 7, 11), listOf(-5, -1, 2, 7), listOf(-3, 0, 4, 7), listOf(-8, -4, 0, 3)),
            artworkKey = "emerald_echo",
            isFavorite = true
        ),
        DemoTrackSpec(
            id = 8,
            fileName = "aurora_reprise.wav",
            title = "Aurora",
            artist = "Diya Verma",
            album = "Prism Memory",
            genre = "Lo-Fi",
            durationSec = 17,
            bpm = 86.0,
            baseMidi = 57, // A3
            chordProgression = listOf(listOf(0, 4, 7, 11), listOf(-3, 0, 4, 7), listOf(-7, -3, 0, 4), listOf(-2, 2, 5, 9)),
            artworkKey = "crimson_drift",
            isFavorite = false
        )
    )

    private fun midiToFreq(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)

    suspend fun ensureDemoAudioGenerated(context: Context): Map<Int, Pair<String, List<Float>>> =
        withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, "demo_audio")
            if (!dir.exists()) dir.mkdirs()

            val result = mutableMapOf<Int, Pair<String, List<Float>>>()
            for (spec in defaultSpecs) {
                val outFile = File(dir, spec.fileName)
                val waveform = if (!outFile.exists() || outFile.length() < 1000L) {
                    synthesizeTrack(outFile, spec)
                } else {
                    computeWaveformFromWav(outFile)
                }
                result[spec.id] = outFile.absolutePath to waveform
            }
            result
        }

    private fun synthesizeTrack(outFile: File, spec: DemoTrackSpec): List<Float> {
        val totalSamples = spec.durationSec * SAMPLE_RATE
        val chordDurationSec = (60.0 / spec.bpm) * 4.0
        val beatSec = 60.0 / spec.bpm
        val halfBeatSec = beatSec / 2.0

        val barCount = 48
        val samplesPerBar = (totalSamples / barCount).coerceAtLeast(1)
        val barPeaks = FloatArray(barCount)

        val pcmBytes = ByteArray(totalSamples * 2)
        val chordFreqs = spec.chordProgression.map { chord ->
            chord.map { interval -> midiToFreq(spec.baseMidi + interval) }
        }

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val chordIdx = ((t / chordDurationSec).toInt()) % chordFreqs.size
            val freqs = chordFreqs[chordIdx]
            val chordLocalT = t % chordDurationSec

            // Soft pad envelope per bar
            val padEnv = (sin((chordLocalT / chordDurationSec) * PI).pow(0.45)).coerceIn(0.0, 1.0)
            var pad = 0.0
            for (f in freqs) {
                pad += sin(2.0 * PI * f * t) * 0.14
                pad += sin(2.0 * PI * f * 2.0 * t) * 0.03
            }

            // Gentle sub bass root
            val bassFreq = freqs[0] * 0.5
            val bassEnv = exp(-((t % beatSec) * 2.6))
            val bass = sin(2.0 * PI * bassFreq * t) * 0.24 * (0.45 + 0.55 * bassEnv)

            // Melodic arpeggio bell pluck
            val stepIdx = (t / halfBeatSec).toInt()
            val arpT = t % halfBeatSec
            val arpNoteFreq = freqs[stepIdx % freqs.size] * (if (stepIdx % 4 == 3) 2.0 else 1.0)
            val arpEnv = exp(-arpT * 8.5) * (1.0 - exp(-arpT * 180.0))
            val arp = (sin(2.0 * PI * arpNoteFreq * t) + 0.25 * sin(4.0 * PI * arpNoteFreq * t)) * 0.18 * arpEnv

            // Soft shaker-like hi-hat pulse
            val beatLocalT = t % beatSec
            val pulseEnv = exp(-beatLocalT * 42.0)
            val kickFreq = 58.0 + 75.0 * exp(-beatLocalT * 28.0)
            val softKick = sin(2.0 * PI * kickFreq * beatLocalT) * 0.16 * pulseEnv

            // Fade in & fade out across whole track
            val fadeIn = (t / 0.8).coerceIn(0.0, 1.0)
            val fadeOut = ((spec.durationSec - t) / 1.4).coerceIn(0.0, 1.0)
            val mixed = ((pad * padEnv + bass + arp + softKick) * fadeIn * fadeOut * 0.82).coerceIn(-0.98, 0.98)

            val sample16 = (mixed * Short.MAX_VALUE).toInt().toShort()
            pcmBytes[i * 2] = (sample16.toInt() and 0xFF).toByte()
            pcmBytes[i * 2 + 1] = ((sample16.toInt() shr 8) and 0xFF).toByte()

            val barIdx = (i / samplesPerBar).coerceIn(0, barCount - 1)
            val amp = abs(mixed).toFloat()
            if (amp > barPeaks[barIdx]) barPeaks[barIdx] = amp
        }

        DataOutputStream(BufferedOutputStream(FileOutputStream(outFile))).use { dos ->
            val dataSize = pcmBytes.size
            // RIFF header
            dos.writeBytes("RIFF")
            dos.writeIntLE(36 + dataSize)
            dos.writeBytes("WAVE")
            // fmt chunk
            dos.writeBytes("fmt ")
            dos.writeIntLE(16)
            dos.writeShortLE(1) // PCM
            dos.writeShortLE(1) // Mono
            dos.writeIntLE(SAMPLE_RATE)
            dos.writeIntLE(SAMPLE_RATE * 2) // Byte rate
            dos.writeShortLE(2) // Block align
            dos.writeShortLE(16) // Bits per sample
            // data chunk
            dos.writeBytes("data")
            dos.writeIntLE(dataSize)
            dos.write(pcmBytes)
        }

        val maxPeak = barPeaks.maxOrNull()?.coerceAtLeast(0.05f) ?: 1f
        return barPeaks.map { ((it / maxPeak) * 0.85f + 0.15f).coerceIn(0.15f, 1f) }
    }

    private fun computeWaveformFromWav(file: File): List<Float> {
        val barCount = 48
        val bytes = file.readBytes()
        if (bytes.size <= 44) return List(barCount) { 0.4f }
        val pcmStart = 44
        val sampleCount = (bytes.size - pcmStart) / 2
        val samplesPerBar = (sampleCount / barCount).coerceAtLeast(1)
        val peaks = FloatArray(barCount)
        for (i in 0 until sampleCount) {
            val lo = bytes[pcmStart + i * 2].toInt() and 0xFF
            val hi = bytes[pcmStart + i * 2 + 1].toInt()
            val sample = ((hi shl 8) or lo).toShort()
            val amp = abs(sample.toFloat() / Short.MAX_VALUE)
            val barIdx = (i / samplesPerBar).coerceIn(0, barCount - 1)
            if (amp > peaks[barIdx]) peaks[barIdx] = amp
        }
        val maxPeak = peaks.maxOrNull()?.coerceAtLeast(0.05f) ?: 1f
        return peaks.map { ((it / maxPeak) * 0.85f + 0.15f).coerceIn(0.15f, 1f) }
    }

    fun syntheticWaveform(seed: Int): List<Float> {
        val list = mutableListOf<Float>()
        for (i in 0 until 48) {
            val v = abs(sin((i + seed * 1.7) * 0.38)) * 0.55 + abs(sin((i * 0.9) + seed)) * 0.35
            list.add((v.toFloat() + 0.14f).coerceIn(0.14f, 1f))
        }
        return list
    }

    private fun DataOutputStream.writeIntLE(value: Int) {
        write(value and 0xFF)
        write((value shr 8) and 0xFF)
        write((value shr 16) and 0xFF)
        write((value shr 24) and 0xFF)
    }

    private fun DataOutputStream.writeShortLE(value: Int) {
        write(value and 0xFF)
        write((value shr 8) and 0xFF)
    }
}
