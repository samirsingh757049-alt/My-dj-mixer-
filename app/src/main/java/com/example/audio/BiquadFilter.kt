package com.example.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Zero-allocation real-time stereo 2nd-order Biquad DSP filter
 * implementing Audio EQ Cookbook transfer functions.
 */
class StereoBiquadFilter(private val sampleRate: Float = 44100f) {
    @Volatile private var b0 = 1f
    @Volatile private var b1 = 0f
    @Volatile private var b2 = 0f
    @Volatile private var a1 = 0f
    @Volatile private var a2 = 0f

    // Direct Form II Transposed state per channel
    private var z1L = 0f
    private var z2L = 0f
    private var z1R = 0f
    private var z2R = 0f

    fun resetState() {
        z1L = 0f; z2L = 0f
        z1R = 0f; z2R = 0f
    }

    fun setPeakingEq(freqHz: Float, q: Float, gainDb: Float) {
        val clampedFreq = freqHz.coerceIn(20f, sampleRate * 0.45f)
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * PI * clampedFreq / sampleRate
        val cosW0 = cos(w0)
        val sinW0 = sin(w0)
        val alpha = sinW0 / (2.0 * q.coerceAtLeast(0.1f))

        val nb0 = 1.0 + alpha * a
        val nb1 = -2.0 * cosW0
        val nb2 = 1.0 - alpha * a
        val na0 = 1.0 + alpha / a
        val na1 = -2.0 * cosW0
        val na2 = 1.0 - alpha / a

        assignNormalized(nb0, nb1, nb2, na0, na1, na2)
    }

    fun setLowShelf(freqHz: Float, gainDb: Float, slope: Float = 0.9f) {
        val clampedFreq = freqHz.coerceIn(20f, sampleRate * 0.45f)
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * PI * clampedFreq / sampleRate
        val cosW0 = cos(w0)
        val sinW0 = sin(w0)
        val alpha = sinW0 / 2.0 * sqrt((a + 1.0 / a) * (1.0 / slope - 1.0) + 2.0)
        val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha

        val nb0 = a * ((a + 1.0) - (a - 1.0) * cosW0 + twoSqrtAAlpha)
        val nb1 = 2.0 * a * ((a - 1.0) - (a + 1.0) * cosW0)
        val nb2 = a * ((a + 1.0) - (a - 1.0) * cosW0 - twoSqrtAAlpha)
        val na0 = (a + 1.0) + (a - 1.0) * cosW0 + twoSqrtAAlpha
        val na1 = -2.0 * ((a - 1.0) + (a + 1.0) * cosW0)
        val na2 = (a + 1.0) + (a - 1.0) * cosW0 - twoSqrtAAlpha

        assignNormalized(nb0, nb1, nb2, na0, na1, na2)
    }

    fun setHighShelf(freqHz: Float, gainDb: Float, slope: Float = 0.9f) {
        val clampedFreq = freqHz.coerceIn(20f, sampleRate * 0.45f)
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * PI * clampedFreq / sampleRate
        val cosW0 = cos(w0)
        val sinW0 = sin(w0)
        val alpha = sinW0 / 2.0 * sqrt((a + 1.0 / a) * (1.0 / slope - 1.0) + 2.0)
        val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha

        val nb0 = a * ((a + 1.0) + (a - 1.0) * cosW0 + twoSqrtAAlpha)
        val nb1 = -2.0 * a * ((a - 1.0) + (a + 1.0) * cosW0)
        val nb2 = a * ((a + 1.0) + (a - 1.0) * cosW0 - twoSqrtAAlpha)
        val na0 = (a + 1.0) - (a - 1.0) * cosW0 + twoSqrtAAlpha
        val na1 = 2.0 * ((a - 1.0) - (a + 1.0) * cosW0)
        val na2 = (a + 1.0) - (a - 1.0) * cosW0 - twoSqrtAAlpha

        assignNormalized(nb0, nb1, nb2, na0, na1, na2)
    }

    fun setLowPass(freqHz: Float, q: Float = 0.707f) {
        val clampedFreq = freqHz.coerceIn(30f, sampleRate * 0.45f)
        val w0 = 2.0 * PI * clampedFreq / sampleRate
        val cosW0 = cos(w0)
        val sinW0 = sin(w0)
        val alpha = sinW0 / (2.0 * q.coerceIn(0.2f, 12f))

        val nb0 = (1.0 - cosW0) / 2.0
        val nb1 = 1.0 - cosW0
        val nb2 = (1.0 - cosW0) / 2.0
        val na0 = 1.0 + alpha
        val na1 = -2.0 * cosW0
        val na2 = 1.0 - alpha

        assignNormalized(nb0, nb1, nb2, na0, na1, na2)
    }

    fun setHighPass(freqHz: Float, q: Float = 0.707f) {
        val clampedFreq = freqHz.coerceIn(30f, sampleRate * 0.45f)
        val w0 = 2.0 * PI * clampedFreq / sampleRate
        val cosW0 = cos(w0)
        val sinW0 = sin(w0)
        val alpha = sinW0 / (2.0 * q.coerceIn(0.2f, 12f))

        val nb0 = (1.0 + cosW0) / 2.0
        val nb1 = -(1.0 + cosW0)
        val nb2 = (1.0 + cosW0) / 2.0
        val na0 = 1.0 + alpha
        val na1 = -2.0 * cosW0
        val na2 = 1.0 - alpha

        assignNormalized(nb0, nb1, nb2, na0, na1, na2)
    }

    fun setBandPass(freqHz: Float, q: Float = 1.0f) {
        val clampedFreq = freqHz.coerceIn(40f, sampleRate * 0.45f)
        val w0 = 2.0 * PI * clampedFreq / sampleRate
        val cosW0 = cos(w0)
        val sinW0 = sin(w0)
        val alpha = sinW0 / (2.0 * q.coerceIn(0.2f, 12f))

        val nb0 = alpha
        val nb1 = 0.0
        val nb2 = -alpha
        val na0 = 1.0 + alpha
        val na1 = -2.0 * cosW0
        val na2 = 1.0 - alpha

        assignNormalized(nb0, nb1, nb2, na0, na1, na2)
    }

    private fun assignNormalized(
        nb0: Double, nb1: Double, nb2: Double,
        na0: Double, na1: Double, na2: Double
    ) {
        val invA0 = 1.0 / na0
        b0 = (nb0 * invA0).toFloat()
        b1 = (nb1 * invA0).toFloat()
        b2 = (nb2 * invA0).toFloat()
        a1 = (na1 * invA0).toFloat()
        a2 = (na2 * invA0).toFloat()
    }

    fun processLeft(input: Float): Float {
        val out = b0 * input + z1L
        z1L = b1 * input - a1 * out + z2L
        z2L = b2 * input - a2 * out
        return out
    }

    fun processRight(input: Float): Float {
        val out = b0 * input + z1R
        z1R = b1 * input - a1 * out + z2R
        z2R = b2 * input - a2 * out
        return out
    }
}

class MonoBiquadFilter(private val sampleRate: Float = 44100f) {
    private val stereo = StereoBiquadFilter(sampleRate)
    fun setLowPass(freqHz: Float, q: Float = 0.707f) = stereo.setLowPass(freqHz, q)
    fun setHighPass(freqHz: Float, q: Float = 0.707f) = stereo.setHighPass(freqHz, q)
    fun setBandPass(freqHz: Float, q: Float = 1.0f) = stereo.setBandPass(freqHz, q)
    fun resetState() = stereo.resetState()
    fun process(input: Float): Float = stereo.processLeft(input)
}
