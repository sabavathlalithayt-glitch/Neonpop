package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Calm procedural "East Duo" ambient music synthesizer (bamboo flute + plucked koto/pentatonic duo)
 * plus crisp neon bubble sound effects. Runs fully offline using Android AudioTrack.
 */
class EastDuoAudioEngine {

    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var musicJob: Job? = null

    @Volatile
    var musicMuted: Boolean = false

    @Volatile
    var sfxMuted: Boolean = false

    // Calm D pentatonic / Eastern-inspired frequencies (Hz)
    private val flutePhrase = listOf(
        587.33 to 1.6, // D5
        659.25 to 0.8, // E5
        698.46 to 1.6, // F5
        587.33 to 1.2, // D5
        523.25 to 1.2, // C5
        440.00 to 2.0, // A4
        0.0 to 0.6,
        523.25 to 1.2, // C5
        587.33 to 1.2, // D5
        440.00 to 1.6, // A4
        392.00 to 1.0, // G4
        440.00 to 2.4, // A4
        0.0 to 0.8,
        698.46 to 1.4, // F5
        880.00 to 1.8, // A5
        783.99 to 1.2, // G5
        659.25 to 1.6, // E5
        587.33 to 2.6, // D5
        0.0 to 1.0
    )

    private val kotoArp = listOf(
        293.66, 440.00, 349.23, 440.00,
        261.63, 392.00, 329.63, 392.00,
        220.00, 329.63, 293.66, 440.00,
        293.66, 349.23, 440.00, 587.33
    )

    fun startMusic() {
        if (musicMuted || musicJob?.isActive == true) return
        musicJob = scope.launch {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)

            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Exception) {
                return@launch
            }

            try {
                track.play()
                val chunkSize = 1024
                val buffer = ShortArray(chunkSize)
                var globalTime = 0.0
                val dt = 1.0 / sampleRate
                var fluteIndex = 0
                var fluteNoteElapsed = 0.0
                var kotoIndex = 0
                var kotoElapsed = 0.0
                val kotoPeriod = 0.65

                while (isActive && !musicMuted) {
                    val (fluteFreq, fluteDur) = flutePhrase[fluteIndex]
                    for (i in 0 until chunkSize) {
                        val t = globalTime

                        // Soft warm drone pad (D3 + A3)
                        val pad = (sin(2.0 * PI * 146.83 * t) * 0.55 +
                            sin(2.0 * PI * 220.0 * t) * 0.45) * 0.08 *
                            (0.85 + 0.15 * sin(2.0 * PI * 0.12 * t))

                        // Voice 1: Calm bamboo-style flute with gentle vibrato & breath envelope
                        val fluteSample = if (fluteFreq > 0.0) {
                            val env = when {
                                fluteNoteElapsed < 0.16 -> fluteNoteElapsed / 0.16
                                fluteNoteElapsed > fluteDur - 0.28 -> ((fluteDur - fluteNoteElapsed) / 0.28).coerceAtLeast(0.0)
                                else -> 1.0
                            }
                            val vibrato = 1.0 + 0.004 * sin(2.0 * PI * 4.5 * t)
                            val f = fluteFreq * vibrato
                            val body = sin(2.0 * PI * f * t) * 0.78 + sin(2.0 * PI * 2.0 * f * t) * 0.18
                            body * env * 0.18
                        } else 0.0

                        // Voice 2: Soft plucked koto/duet harmonic companion
                        val kotoFreq = kotoArp[kotoIndex]
                        val kotoEnv = exp(-kotoElapsed * 3.8) *
                            (if (kotoElapsed < 0.008) kotoElapsed / 0.008 else 1.0)
                        val kotoSample = (
                            sin(2.0 * PI * kotoFreq * t) * 0.72 +
                                sin(2.0 * PI * 2.0 * kotoFreq * t) * 0.22 +
                                sin(2.0 * PI * 3.0 * kotoFreq * t) * 0.06
                            ) * kotoEnv * 0.14

                        val mixed = (pad + fluteSample + kotoSample).coerceIn(-0.85, 0.85)
                        buffer[i] = (mixed * Short.MAX_VALUE).toInt().toShort()

                        globalTime += dt
                        fluteNoteElapsed += dt
                        kotoElapsed += dt

                        if (fluteNoteElapsed >= fluteDur) {
                            fluteNoteElapsed = 0.0
                            fluteIndex = (fluteIndex + 1) % flutePhrase.size
                        }
                        if (kotoElapsed >= kotoPeriod) {
                            kotoElapsed = 0.0
                            kotoIndex = (kotoIndex + 1) % kotoArp.size
                        }
                    }
                    track.write(buffer, 0, chunkSize)
                }
            } catch (_: Exception) {
                // Gracefully exit audio loop on teardown
            } finally {
                try {
                    track.stop()
                } catch (_: Exception) {}
                try {
                    track.release()
                } catch (_: Exception) {}
            }
        }
    }

    fun stopMusic() {
        musicJob?.cancel()
        musicJob = null
    }

    fun playShoot() = playToneSequence(listOf(Triple(380.0, 680.0, 0.075)), 0.18)

    fun playBounce() = playToneSequence(listOf(Triple(520.0, 420.0, 0.04)), 0.11)

    fun playPop(comboCount: Int = 3) {
        val base = 460.0 + (comboCount.coerceAtMost(8) * 55.0)
        playToneSequence(
            listOf(
                Triple(base, base * 1.45, 0.06),
                Triple(base * 1.25, base * 1.8, 0.05)
            ),
            0.22
        )
    }

    fun playFireball() = playToneSequence(
        listOf(Triple(260.0, 920.0, 0.18), Triple(520.0, 220.0, 0.18)),
        0.28
    )

    fun playBomb() = playToneSequence(
        listOf(Triple(170.0, 48.0, 0.28), Triple(110.0, 38.0, 0.22)),
        0.34
    )

    fun playWin() = playToneSequence(
        listOf(
            Triple(523.25, 523.25, 0.11),
            Triple(659.25, 659.25, 0.11),
            Triple(783.99, 783.99, 0.13),
            Triple(1046.5, 1046.5, 0.28)
        ),
        0.24
    )

    fun playLose() = playToneSequence(
        listOf(
            Triple(392.0, 349.23, 0.18),
            Triple(329.63, 293.66, 0.22),
            Triple(261.63, 220.0, 0.34)
        ),
        0.20
    )

    private fun playToneSequence(segments: List<Triple<Double, Double, Double>>, volume: Double) {
        if (sfxMuted) return
        scope.launch {
            val totalSamples = segments.sumOf { (it.third * sampleRate).toInt() }.coerceAtLeast(128)
            val pcm = ShortArray(totalSamples)
            var offset = 0
            for ((fStart, fEnd, dur) in segments) {
                val count = (dur * sampleRate).toInt().coerceAtLeast(1)
                var phase = 0.0
                for (i in 0 until count) {
                    if (offset + i >= totalSamples) break
                    val p = i.toDouble() / count
                    val freq = fStart + (fEnd - fStart) * p
                    phase += 2.0 * PI * freq / sampleRate
                    val env = sin(PI * p)
                    pcm[offset + i] = (sin(phase) * env * volume * Short.MAX_VALUE).toInt().toShort()
                }
                offset += count
            }

            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(totalSamples * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
            } catch (_: Exception) {
                return@launch
            }

            try {
                track.write(pcm, 0, totalSamples)
                track.play()
                val sleepMs = (totalSamples * 1000L / sampleRate) + 40L
                Thread.sleep(sleepMs)
            } catch (_: Exception) {
                // Ignore interrupted SFX
            } finally {
                try {
                    track.release()
                } catch (_: Exception) {}
            }
        }
    }

    fun release() {
        stopMusic()
        scope.cancel()
    }
}
