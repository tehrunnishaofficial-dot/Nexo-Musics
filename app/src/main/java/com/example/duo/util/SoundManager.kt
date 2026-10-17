package com.example.duo.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

object SoundManager {

    private val scope = CoroutineScope(Dispatchers.Default)
    private var isSoundEnabled = true

    fun setSoundEnabled(enabled: Boolean) {
        isSoundEnabled = enabled
    }

    fun isSoundEnabled(): Boolean = isSoundEnabled

    // Pre-generated audio buffers for ultra-fast, zero-latency playback
    private val tapPcm: ShortArray by lazy { generateClickBuffer(freq = 1200.0, durationMs = 15) }
    private val checkPcm: ShortArray by lazy { generateChimeBuffer(freq1 = 880.0, freq2 = 1320.0, durationMs = 110) }
    private val addPcm: ShortArray by lazy { generateChimeBuffer(freq1 = 660.0, freq2 = 990.0, durationMs = 90) }
    private val deletePcm: ShortArray by lazy { generateDropBuffer(startFreq = 600.0, endFreq = 180.0, durationMs = 120) }
    private val equalsPcm: ShortArray by lazy { generateChordBuffer(freqs = listOf(523.25, 659.25, 783.99, 1046.50), durationMs = 180) }

    fun playTap() {
        if (!isSoundEnabled) return
        scope.launch { playPcm(tapPcm) }
    }

    fun playCheck() {
        if (!isSoundEnabled) return
        scope.launch { playPcm(checkPcm) }
    }

    fun playAdd() {
        if (!isSoundEnabled) return
        scope.launch { playPcm(addPcm) }
    }

    fun playDelete() {
        if (!isSoundEnabled) return
        scope.launch { playPcm(deletePcm) }
    }

    fun playEquals() {
        if (!isSoundEnabled) return
        scope.launch { playPcm(equalsPcm) }
    }

    private fun playPcm(buffer: ShortArray) {
        try {
            val sampleRate = 44100
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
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
            track.setNotificationMarkerPosition(buffer.size)
            track.setPlaybackPositionUpdateListener(object : AudioTrack.OnPlaybackPositionUpdateListener {
                override fun onMarkerReached(t: AudioTrack?) {
                    t?.release()
                }
                override fun onPeriodicNotification(t: AudioTrack?) {}
            })
        } catch (_: Exception) {}
    }

    private fun generateClickBuffer(freq: Double, durationMs: Int): ShortArray {
        val sampleRate = 44100
        val numSamples = (sampleRate * (durationMs / 1000.0)).toInt()
        val buffer = ShortArray(numSamples)
        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val decay = 1.0 - (i.toDouble() / numSamples)
            val sample = sin(2 * PI * freq * t) * decay * decay * 0.45
            buffer[i] = (sample * Short.MAX_VALUE).toInt().toShort()
        }
        return buffer
    }

    private fun generateChimeBuffer(freq1: Double, freq2: Double, durationMs: Int): ShortArray {
        val sampleRate = 44100
        val numSamples = (sampleRate * (durationMs / 1000.0)).toInt()
        val buffer = ShortArray(numSamples)
        val half = numSamples / 2
        for (i in 0 until numSamples) {
            val freq = if (i < half) freq1 else freq2
            val t = i.toDouble() / sampleRate
            val decay = 1.0 - (i.toDouble() / numSamples)
            val sample = sin(2 * PI * freq * t) * decay * 0.55
            buffer[i] = (sample * Short.MAX_VALUE).toInt().toShort()
        }
        return buffer
    }

    private fun generateDropBuffer(startFreq: Double, endFreq: Double, durationMs: Int): ShortArray {
        val sampleRate = 44100
        val numSamples = (sampleRate * (durationMs / 1000.0)).toInt()
        val buffer = ShortArray(numSamples)
        for (i in 0 until numSamples) {
            val progress = i.toDouble() / numSamples
            val freq = startFreq + (endFreq - startFreq) * progress
            val t = i.toDouble() / sampleRate
            val decay = (1.0 - progress) * (1.0 - progress)
            val sample = sin(2 * PI * freq * t) * decay * 0.5
            buffer[i] = (sample * Short.MAX_VALUE).toInt().toShort()
        }
        return buffer
    }

    private fun generateChordBuffer(freqs: List<Double>, durationMs: Int): ShortArray {
        val sampleRate = 44100
        val numSamples = (sampleRate * (durationMs / 1000.0)).toInt()
        val buffer = ShortArray(numSamples)
        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val decay = (1.0 - (i.toDouble() / numSamples))
            var sum = 0.0
            for (f in freqs) {
                sum += sin(2 * PI * f * t)
            }
            sum = (sum / freqs.size) * decay * 0.6
            buffer[i] = (sum * Short.MAX_VALUE).toInt().toShort()
        }
        return buffer
    }
}
