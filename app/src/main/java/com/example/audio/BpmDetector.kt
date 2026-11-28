package com.example.audio

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Real-time PCM audio analysis:
 * 1. Energy-flux onset autocorrelation BPM detector (75..165 BPM)
 * 2. Downsampled RMS/peak waveform generator for high-res console display
 */
object BpmDetector {

    fun detectBpm(stereoInterleavedPcm: ShortArray, sampleRate: Int = 44100): Float {
        val totalFrames = stereoInterleavedPcm.size / 2
        if (totalFrames < sampleRate * 3) return 124.0f

        // Analyze up to 30 seconds from the middle or start of the track
        val maxAnalyzeFrames = min(totalFrames, sampleRate * 30)
        val hopFrames = sampleRate / 100 // 10ms energy frames -> 100 Hz envelope rate
        val envelopeCount = maxAnalyzeFrames / hopFrames
        if (envelopeCount < 200) return 124.0f

        // 1. Compute short-time low-pass emphasized RMS energy envelope
        val energy = FloatArray(envelopeCount)
        var lpState = 0f
        val lpAlpha = 0.08f // Emphasize kick/bass beat energy
        for (i in 0 until envelopeCount) {
            val baseFrame = i * hopFrames
            var sumSq = 0.0
            for (j in 0 until hopFrames) {
                val idx = (baseFrame + j) * 2
                val mono = (stereoInterleavedPcm[idx] + stereoInterleavedPcm[idx + 1]) * (0.5f / 32768f)
                lpState += lpAlpha * (mono - lpState)
                val weighted = lpState * 0.75f + mono * 0.25f
                sumSq += weighted * weighted
            }
            energy[i] = sqrt((sumSq / hopFrames).toFloat())
        }

        // 2. Half-wave rectified onset flux (positive energy differences)
        val flux = FloatArray(envelopeCount)
        var meanFlux = 0f
        for (i in 1 until envelopeCount) {
            val diff = energy[i] - energy[i - 1]
            flux[i] = if (diff > 0f) diff else 0f
            meanFlux += flux[i]
        }
        meanFlux /= envelopeCount

        // Subtract adaptive threshold
        for (i in 0 until envelopeCount) {
            flux[i] = max(0f, flux[i] - meanFlux * 0.6f)
        }

        // 3. Autocorrelation across lags corresponding to 75..165 BPM
        // At 100 Hz envelope rate: lag = 6000 / BPM
        val minLag = (6000f / 165f).roundToInt() // ~36
        val maxLag = (6000f / 75f).roundToInt()  // ~80

        var bestLag = 48 // ~125 BPM default
        var bestScore = -1.0

        for (lag in minLag..maxLag) {
            var corr = 0.0
            val limit = envelopeCount - lag
            for (i in 0 until limit) {
                corr += flux[i] * flux[i + lag]
            }
            // Add harmonic reinforcement at 2x lag to reduce half/double-time errors
            val lag2 = lag * 2
            if (lag2 < envelopeCount) {
                var corr2 = 0.0
                val limit2 = envelopeCount - lag2
                for (i in 0 until limit2) {
                    corr2 += flux[i] * flux[i + lag2]
                }
                corr += corr2 * 0.55
            }
            // Gentle perceptual prior around club tempo (115-135 BPM)
            val candidateBpm = 6000.0 / lag
            val prior = 1.0 - 0.08 * abs(candidateBpm - 124.0) / 50.0
            val score = corr * prior
            if (score > bestScore) {
                bestScore = score
                bestLag = lag
            }
        }

        // Parabolic interpolation around bestLag for sub-frame precision
        val refinedLag = if (bestLag in (minLag + 1) until maxLag) {
            val cPrev = computeCorr(flux, bestLag - 1)
            val cCurr = computeCorr(flux, bestLag)
            val cNext = computeCorr(flux, bestLag + 1)
            val denom = (cPrev - 2.0 * cCurr + cNext)
            if (abs(denom) > 1e-9) {
                bestLag + 0.5 * (cPrev - cNext) / denom
            } else {
                bestLag.toDouble()
            }
        } else {
            bestLag.toDouble()
        }

        val rawBpm = (6000.0 / refinedLag).toFloat()
        val normalizedBpm = when {
            rawBpm < 80f -> rawBpm * 2f
            rawBpm > 165f -> rawBpm / 2f
            else -> rawBpm
        }
        return ((normalizedBpm * 10f).roundToInt() / 10f).coerceIn(78f, 162f)
    }

    private fun computeCorr(flux: FloatArray, lag: Int): Double {
        var sum = 0.0
        val limit = flux.size - lag
        for (i in 0 until limit) {
            sum += flux[i] * flux[i + lag]
        }
        return sum
    }

    fun extractWaveformPeaks(
        stereoInterleavedPcm: ShortArray,
        binCount: Int = 260
    ): List<Float> {
        val totalFrames = stereoInterleavedPcm.size / 2
        if (totalFrames <= 0 || binCount <= 0) return List(binCount) { 0.15f }

        val framesPerBin = max(1, totalFrames / binCount)
        val rawPeaks = FloatArray(binCount)
        var maxPeak = 0.001f

        for (bin in 0 until binCount) {
            val startFrame = bin * framesPerBin
            val endFrame = min(totalFrames, startFrame + framesPerBin)
            val step = max(1, (endFrame - startFrame) / 64)
            var peak = 0f
            var frame = startFrame
            while (frame < endFrame) {
                val idx = frame * 2
                val l = abs(stereoInterleavedPcm[idx].toInt()) / 32768f
                val r = abs(stereoInterleavedPcm[idx + 1].toInt()) / 32768f
                val v = max(l, r)
                if (v > peak) peak = v
                frame += step
            }
            rawPeaks[bin] = peak
            if (peak > maxPeak) maxPeak = peak
        }

        val norm = 1f / maxPeak
        return List(binCount) { i ->
            (rawPeaks[i] * norm).coerceIn(0.08f, 1.0f)
        }
    }
}
