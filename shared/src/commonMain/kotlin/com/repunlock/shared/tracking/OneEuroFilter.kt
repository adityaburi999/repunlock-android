package com.repunlock.shared.tracking

import kotlin.math.PI
import kotlin.math.abs

/**
 * Adaptive 1-Euro low-pass filter for real-time 30fps pose landmarks.
 * Eliminates micro-jitter during isometric holds while keeping concentric tracking snappy.
 */
class OneEuroFilter(
    private val minCutoff: Double = 1.2,
    private val beta: Double = 0.06,
    private val dCutoff: Double = 1.0
) {
    private var initialized = false
    private var lastTimeSec = 0.0
    private var xPrev = 0.0
    private var dxPrev = 0.0

    fun filter(value: Double, timestampSec: Double): Double {
        if (!initialized) {
            initialized = true
            lastTimeSec = timestampSec
            xPrev = value
            dxPrev = 0.0
            return value
        }

        val dt = (timestampSec - lastTimeSec).coerceIn(1e-4, 1.0)
        lastTimeSec = timestampSec

        val rate = 1.0 / dt
        val dAlpha = smoothingAlpha(rate, dCutoff)
        val dx = (value - xPrev) * rate
        val dxHat = exponentialSmooth(dAlpha, dx, dxPrev)
        dxPrev = dxHat

        val cutoff = minCutoff + beta * abs(dxHat)
        val alpha = smoothingAlpha(rate, cutoff)
        val xHat = exponentialSmooth(alpha, value, xPrev)
        xPrev = xHat
        return xHat
    }

    fun reset() {
        initialized = false
        lastTimeSec = 0.0
        xPrev = 0.0
        dxPrev = 0.0
    }

    private fun smoothingAlpha(rate: Double, cutoff: Double): Double {
        val tau = 1.0 / (2.0 * PI * cutoff)
        val te = 1.0 / rate
        return 1.0 / (1.0 + tau / te)
    }

    private fun exponentialSmooth(alpha: Double, current: Double, previous: Double): Double =
        alpha * current + (1.0 - alpha) * previous
}

class Landmark3DFilter(
    minCutoff: Double = 1.2,
    beta: Double = 0.06,
    dCutoff: Double = 1.0
) {
    private val fx = OneEuroFilter(minCutoff, beta, dCutoff)
    private val fy = OneEuroFilter(minCutoff, beta, dCutoff)
    private val fz = OneEuroFilter(minCutoff, beta, dCutoff)

    fun filter(x: Float, y: Float, z: Float, timestampSec: Double): Triple<Float, Float, Float> =
        Triple(
            fx.filter(x.toDouble(), timestampSec).toFloat(),
            fy.filter(y.toDouble(), timestampSec).toFloat(),
            fz.filter(z.toDouble(), timestampSec).toFloat()
        )

    fun reset() {
        fx.reset()
        fy.reset()
        fz.reset()
    }
}
