package com.example.game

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

object SoundEffectsManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    @Volatile var soundEnabled: Boolean = true
    @Volatile var musicEnabled: Boolean = false
    private var musicJob: Job? = null

    fun playCardDeal() {
        if (!soundEnabled) return
        playTone(freqHz = 620.0, durationMs = 55, volume = 0.25)
    }

    fun playChipClink() {
        if (!soundEnabled) return
        scope.launch {
            playToneSync(freqHz = 1480.0, durationMs = 45, volume = 0.22)
            delay(25)
            playToneSync(freqHz = 1860.0, durationMs = 55, volume = 0.20)
        }
    }

    fun playWheelTick() {
        if (!soundEnabled) return
        playTone(freqHz = 920.0, durationMs = 28, volume = 0.18)
    }

    fun playWinFanfare() {
        if (!soundEnabled) return
        scope.launch {
            val notes = listOf(523.25, 659.25, 783.99, 1046.50)
            for (n in notes) {
                playToneSync(freqHz = n, durationMs = 110, volume = 0.28)
                delay(20)
            }
        }
    }

    fun updateMusicState(enabled: Boolean) {
        musicEnabled = enabled
        if (enabled) {
            if (musicJob?.isActive == true) return
            musicJob = scope.launch {
                val loungeNotes = listOf(261.63, 329.63, 392.00, 493.88, 392.00, 329.63)
                var idx = 0
                while (isActive && musicEnabled) {
                    playToneSync(freqHz = loungeNotes[idx % loungeNotes.size], durationMs = 420, volume = 0.06)
                    idx++
                    delay(480)
                }
            }
        } else {
            musicJob?.cancel()
            musicJob = null
        }
    }

    private fun playTone(freqHz: Double, durationMs: Int, volume: Double) {
        scope.launch { playToneSync(freqHz, durationMs, volume) }
    }

    private fun playToneSync(freqHz: Double, durationMs: Int, volume: Double) {
        try {
            val sampleRate = 22050
            val count = (sampleRate * durationMs / 1000).coerceAtLeast(1)
            val buffer = ShortArray(count)
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val envelope = exp(-4.5 * i.toDouble() / count)
                val sample = sin(2.0 * PI * freqHz * t) * envelope * volume
                buffer[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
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
                .setBufferSizeInBytes(buffer.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(buffer, 0, buffer.size)
            track.play()
            Thread.sleep(durationMs.toLong() + 15L)
            track.stop()
            track.release()
        } catch (_: Throwable) {
            // Safe no-op on devices/emulators without audio sink
        }
    }
}
