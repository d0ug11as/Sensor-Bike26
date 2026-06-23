package com.example.sensorbike.dsp

import kotlin.math.abs

/**
 * Detects peaks in audio data representing magnetic sensor closures.
 * Implements a threshold-based detection with a temporal debounce.
 */
class PeakDetector(
    // Aumentamos o limite de 1000 para 15000.
    // Agora ele só vai escutar barulhos altos (como a batida do plástico perto do celular)
    private val threshold: Int = 15000,

    // Aumentamos de 50 para 300 milissegundos.
    // Assim, se o plástico vibrar, ele ignora o eco e conta apenas 1 batida limpa.
    private val debounceMs: Long = 300,

    private val sampleRate: Int = 44100
) {
    private var lastPeakTimestampMs: Long = 0
    private val debounceSamples = (sampleRate * debounceMs) / 1000

    private var samplesSinceLastPeak: Long = debounceSamples + 1

    /**
     * Processes a buffer of audio samples.
     * Returns a list of timestamps (relative to some start) where peaks were detected.
     * In this implementation, we simplify by returning the count of peaks in this buffer
     * and a callback for each detection with current system time.
     */
    fun processBuffer(buffer: ShortArray, size: Int, onPeakDetected: (Long) -> Unit) {
        for (i in 0 until size) {
            val sample = abs(buffer[i].toInt())
            samplesSinceLastPeak++

            if (sample > threshold && samplesSinceLastPeak > debounceSamples) {
                val now = System.currentTimeMillis()
                // Extra safety check with real time in case processBuffer is called irregularly
                if (now - lastPeakTimestampMs > debounceMs) {
                    lastPeakTimestampMs = now
                    samplesSinceLastPeak = 0
                    onPeakDetected(now)
                }
            }
        }
    }
}