package com.repunlock.shared.tracking

import kotlin.math.acos
import kotlin.math.hypot
import kotlin.math.sqrt

/**
 * MediaPipe 33-point Pose Landmark indices.
 */
object PoseLandmarkIndex {
    const val NOSE = 0
    const val LEFT_EYE_INNER = 1
    const val LEFT_EYE = 2
    const val LEFT_EYE_OUTER = 3
    const val RIGHT_EYE_INNER = 4
    const val RIGHT_EYE = 5
    const val RIGHT_EYE_OUTER = 6
    const val LEFT_EAR = 7
    const val RIGHT_EAR = 8
    const val MOUTH_LEFT = 9
    const val MOUTH_RIGHT = 10
    const val LEFT_SHOULDER = 11
    const val RIGHT_SHOULDER = 12
    const val LEFT_ELBOW = 13
    const val RIGHT_ELBOW = 14
    const val LEFT_WRIST = 15
    const val RIGHT_WRIST = 16
    const val LEFT_PINKY = 17
    const val RIGHT_PINKY = 18
    const val LEFT_INDEX = 19
    const val RIGHT_INDEX = 20
    const val LEFT_THUMB = 21
    const val RIGHT_THUMB = 22
    const val LEFT_HIP = 23
    const val RIGHT_HIP = 24
    const val LEFT_KNEE = 25
    const val RIGHT_KNEE = 26
    const val LEFT_ANKLE = 27
    const val RIGHT_ANKLE = 28
    const val LEFT_HEEL = 29
    const val RIGHT_HEEL = 30
    const val LEFT_FOOT_INDEX = 31
    const val RIGHT_FOOT_INDEX = 32

    fun forJoint(jointName: String, leftSide: Boolean): Int = when (jointName.lowercase()) {
        "shoulder" -> if (leftSide) LEFT_SHOULDER else RIGHT_SHOULDER
        "elbow" -> if (leftSide) LEFT_ELBOW else RIGHT_ELBOW
        "wrist" -> if (leftSide) LEFT_WRIST else RIGHT_WRIST
        "hip" -> if (leftSide) LEFT_HIP else RIGHT_HIP
        "knee" -> if (leftSide) LEFT_KNEE else RIGHT_KNEE
        "ankle" -> if (leftSide) LEFT_ANKLE else RIGHT_ANKLE
        else -> if (leftSide) LEFT_HIP else RIGHT_HIP
    }
}

data class PosePoint(
    val x: Float,
    val y: Float,
    val z: Float = 0f,
    val visibility: Float = 1f
)

object PoseMath {
    /**
     * Computes 2D/3D joint angle ABC in degrees [0.0, 180.0] using vectors BA and BC.
     */
    fun angleDegrees(a: PosePoint, b: PosePoint, c: PosePoint, use3D: Boolean = false): Double {
        val bax = (a.x - b.x).toDouble()
        val bay = (a.y - b.y).toDouble()
        val baz = if (use3D) (a.z - b.z).toDouble() else 0.0

        val bcx = (c.x - b.x).toDouble()
        val bcy = (c.y - b.y).toDouble()
        val bcz = if (use3D) (c.z - b.z).toDouble() else 0.0

        val magBA = sqrt(bax * bax + bay * bay + baz * baz)
        val magBC = sqrt(bcx * bcx + bcy * bcy + bcz * bcz)
        if (magBA < 1e-6 || magBC < 1e-6) return 180.0

        val dot = bax * bcx + bay * bcy + baz * bcz
        val cosTheta = (dot / (magBA * magBC)).coerceIn(-1.0, 1.0)
        return acos(cosTheta) * (180.0 / kotlin.math.PI)
    }

    fun distance2D(a: PosePoint, b: PosePoint): Double =
        hypot((a.x - b.x).toDouble(), (a.y - b.y).toDouble())
}
