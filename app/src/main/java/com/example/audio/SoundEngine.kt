package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class SoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var musicJob: Job? = null

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var musicEnabled: Boolean = true
        set(value) {
            field = value
            if (!value) stopMusic() else startMusic()
        }

    fun playCoin() {
        if (!soundEnabled) return
        playToneSequence(listOf(987.77 to 65, 1318.51 to 110), volume = 0.25f)
    }

    fun playJump() {
        if (!soundEnabled) return
        playSweep(startHz = 240.0, endHz = 560.0, durationMs = 130, volume = 0.22f)
    }

    fun playChest() {
        if (!soundEnabled) return
        playToneSequence(
            listOf(523.25 to 90, 659.25 to 90, 783.99 to 100, 1046.50 to 200),
            volume = 0.28f
        )
    }

    fun playHit() {
        if (!soundEnabled) return
        playSweep(startHz = 220.0, endHz = 85.0, durationMs = 180, volume = 0.26f)
    }

    fun playVictory() {
        if (!soundEnabled) return
        playToneSequence(
            listOf(523.25 to 110, 659.25 to 110, 783.99 to 110, 1046.50 to 260),
            volume = 0.30f
        )
    }

    fun playClick() {
        if (!soundEnabled) return
        playToneSequence(listOf(640.0 to 35), volume = 0.14f)
    }

    fun startMusic() {
        if (!musicEnabled || musicJob?.isActive == true) return
        musicJob = scope.launch {
            val melody = listOf(
                261.63, 329.63, 392.00, 523.25,
                392.00, 329.63, 293.66, 349.23,
                440.00, 392.00, 329.63, 293.66
            )
            var idx = 0
            while (isActive && musicEnabled) {
                val freq = melody[idx % melody.size]
                playSoftNote(freq, durationMs = 420, volume = 0.06f)
                idx++
                delay(450L)
            }
        }
    }

    fun stopMusic() {
        musicJob?.cancel()
        musicJob = null
    }

    private fun playToneSequence(notes: List<Pair<Double, Int>>, volume: Float) {
        scope.launch {
            val sampleRate = 22050
            val totalSamples = notes.sumOf { (sampleRate * it.second) / 1000 }
            if (totalSamples <= 0) return@launch
            val buffer = ShortArray(totalSamples)
            var cursor = 0
            for ((freq, ms) in notes) {
                val count = (sampleRate * ms) / 1000
                for (i in 0 until count) {
                    val t = i.toDouble() / sampleRate
                    val env = exp(-4.5 * i / count)
                    val sample = (sin(2.0 * PI * freq * t) * env * volume * Short.MAX_VALUE).toInt()
                    buffer[cursor++] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
            }
            playPcm(buffer, sampleRate)
        }
    }

    private fun playSweep(startHz: Double, endHz: Double, durationMs: Int, volume: Float) {
        scope.launch {
            val sampleRate = 22050
            val count = (sampleRate * durationMs) / 1000
            val buffer = ShortArray(count)
            var phase = 0.0
            for (i in 0 until count) {
                val progress = i.toDouble() / count
                val freq = startHz + (endHz - startHz) * progress
                phase += 2.0 * PI * freq / sampleRate
                val env = (1.0 - progress)
                val sample = (sin(phase) * env * volume * Short.MAX_VALUE).toInt()
                buffer[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            playPcm(buffer, sampleRate)
        }
    }

    private fun playSoftNote(freq: Double, durationMs: Int, volume: Float) {
        val sampleRate = 22050
        val count = (sampleRate * durationMs) / 1000
        val buffer = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = sin(PI * i / count) * exp(-1.2 * i / count)
            val tone = 0.7 * sin(2.0 * PI * freq * t) + 0.3 * sin(2.0 * PI * (freq * 0.5) * t)
            val sample = (tone * env * volume * Short.MAX_VALUE).toInt()
            buffer[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        playPcm(buffer, sampleRate)
    }

    private fun playPcm(samples: ShortArray, sampleRate: Int) {
        try {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val bufBytes = maxOf(minBuf, samples.size * 2)
            val track = AudioTrack.Builder()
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
                .setBufferSizeInBytes(bufBytes)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(samples, 0, samples.size)
            track.play()
            val sleepMs = (samples.size * 1000L) / sampleRate + 60L
            Thread.sleep(sleepMs)
            track.stop()
            track.release()
        } catch (_: Throwable) {
            // Audio hardware unavailable in headless tests/emulators
        }
    }
}
