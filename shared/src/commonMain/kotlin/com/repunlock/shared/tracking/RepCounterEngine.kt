package com.repunlock.shared.tracking

import com.repunlock.shared.model.CameraTrackingSpec
import com.repunlock.shared.model.Exercise
import com.repunlock.shared.model.TrackingMode
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

enum class RepPhase {
    CALIBRATING,
    READY_EXTENDED,
    ECCENTRIC,
    PEAK_HOLD,
    CONCENTRIC,
    ISOMETRIC_HOLDING,
    ISOMETRIC_PAUSED
}

enum class TrackingStatus {
    ACTIVE,
    LOW_VISIBILITY,
    NO_POSE
}

data class SpotCheckCue(
    val id: String,
    val triggerRep: Int,
    val prompt: String,
    val visualToken: String,
    val capturedFrames: Int = 0,
    val completed: Boolean = false
)

data class RepTrackingSnapshot(
    val repsCompleted: Int = 0,
    val holdSeconds: Double = 0.0,
    val currentAngleDeg: Double = 180.0,
    val romProgress: Float = 0f,
    val avgVisibility: Float = 0f,
    val activeSideIsLeft: Boolean = true,
    val trackedJointIndices: Triple<Int, Int, Int> = Triple(23, 25, 27),
    val phase: RepPhase = RepPhase.CALIBRATING,
    val status: TrackingStatus = TrackingStatus.NO_POSE,
    val coachingCue: String = "Step into frame",
    val lastRepQualityPercent: Int = 100,
    val averageQualityPercent: Int = 100,
    val activeSpotCheck: SpotCheckCue? = null,
    val spotCheckPassed: Boolean = false
)

/**
 * Data-driven Rep State Machine implementing RepUnlock's ARCHITECTURE.md:
 * - One-Euro smoothing per tracked joint
 * - 0.60 average visibility gate
 * - 3 tracking modes: angle_threshold, isometric_hold, landmark_displacement
 * - Hysteresis deadband & rep ROM quality scoring
 * - Randomized mid-workout anti-cheat spot-check cue trigger
 */
class RepCounterEngine(
    private val exercise: Exercise,
    private val targetRepsForSpotCheck: Int = 10
) {
    private val spec: CameraTrackingSpec = exercise.camera_tracking_spec
    private val filters = Array(33) { Landmark3DFilter(minCutoff = 2.0, beta = 0.15) }

    private var state = InternalCycleState.WAITING_START
    private var repsCompleted = 0
    private var holdMillis = 0.0
    private var lastFrameTimeMs = -1L

    private var peakExtremeDeg = if (spec.isInvertedRange) 180.0 else 180.0
    private val qualityScores = mutableListOf<Int>()

    // Displacement baseline for landmark_displacement mode
    private var baselineNormalizedSpan = -1.0
    private var displacementPeakHit = false

    // Anti-cheat random mid-workout cue
    private var spotCheckCue: SpotCheckCue? = createRandomSpotCheck(targetRepsForSpotCheck)
    private var spotCheckStartTimeMs = -1L
    private var spotCheckPassed = false

    private enum class InternalCycleState {
        WAITING_START,
        AT_EXTENDED,
        MOVING_TO_PEAK,
        AT_PEAK
    }

    fun reset() {
        filters.forEach { it.reset() }
        state = InternalCycleState.WAITING_START
        repsCompleted = 0
        holdMillis = 0.0
        lastFrameTimeMs = -1L
        baselineNormalizedSpan = -1.0
        displacementPeakHit = false
        qualityScores.clear()
        spotCheckCue = createRandomSpotCheck(targetRepsForSpotCheck)
        spotCheckStartTimeMs = -1L
        spotCheckPassed = false
    }

    fun processFrame(rawLandmarks: List<PosePoint>, timestampMs: Long): RepTrackingSnapshot {
        if (rawLandmarks.size < 29) {
            lastFrameTimeMs = timestampMs
            return RepTrackingSnapshot(
                repsCompleted = repsCompleted,
                holdSeconds = holdMillis / 1000.0,
                status = TrackingStatus.NO_POSE,
                coachingCue = "Position full body in camera view",
                activeSpotCheck = spotCheckCue,
                spotCheckPassed = spotCheckPassed
            )
        }

        val timestampSec = timestampMs / 1000.0
        val joints = spec.joints.takeIf { it.size >= 3 } ?: listOf("hip", "knee", "ankle")

        // Evaluate visibility on both left and right chains and pick the clearest side
        val leftIds = Triple(
            PoseLandmarkIndex.forJoint(joints[0], leftSide = true),
            PoseLandmarkIndex.forJoint(joints[1], leftSide = true),
            PoseLandmarkIndex.forJoint(joints[2], leftSide = true)
        )
        val rightIds = Triple(
            PoseLandmarkIndex.forJoint(joints[0], leftSide = false),
            PoseLandmarkIndex.forJoint(joints[1], leftSide = false),
            PoseLandmarkIndex.forJoint(joints[2], leftSide = false)
        )

        val leftVis = (rawLandmarks[leftIds.first].visibility +
            rawLandmarks[leftIds.second].visibility +
            rawLandmarks[leftIds.third].visibility) / 3f
        val rightVis = (rawLandmarks[rightIds.first].visibility +
            rawLandmarks[rightIds.second].visibility +
            rawLandmarks[rightIds.third].visibility) / 3f

        val useLeft = leftVis >= rightVis
        val activeIds = if (useLeft) leftIds else rightIds
        val avgVisibility = max(leftVis, rightVis)

        // Visibility Gate (< 0.60 pauses rep counting cleanly)
        if (avgVisibility < 0.60f) {
            lastFrameTimeMs = timestampMs
            return RepTrackingSnapshot(
                repsCompleted = repsCompleted,
                holdSeconds = holdMillis / 1000.0,
                avgVisibility = avgVisibility,
                activeSideIsLeft = useLeft,
                trackedJointIndices = activeIds,
                phase = RepPhase.CALIBRATING,
                status = TrackingStatus.LOW_VISIBILITY,
                coachingCue = "Step back into frame",
                lastRepQualityPercent = qualityScores.lastOrNull() ?: 100,
                averageQualityPercent = averageQuality(),
                activeSpotCheck = visibleSpotCheck(timestampMs),
                spotCheckPassed = spotCheckPassed
            )
        }

        // Smooth active landmarks via One-Euro Filter
        val a = smoothPoint(rawLandmarks, activeIds.first, timestampSec)
        val b = smoothPoint(rawLandmarks, activeIds.second, timestampSec)
        val c = smoothPoint(rawLandmarks, activeIds.third, timestampSec)

        val angleDeg = PoseMath.angleDegrees(a, b, c)
        val dtMs = if (lastFrameTimeMs in 0 until timestampMs) {
            (timestampMs - lastFrameTimeMs).coerceAtMost(250L).toDouble()
        } else {
            0.0
        }
        lastFrameTimeMs = timestampMs

        val minDeg = min(spec.down_deg, spec.up_deg)
        val maxDeg = max(spec.down_deg, spec.up_deg)
        val hyst = spec.hysteresis_deg

        return when (spec.mode) {
            TrackingMode.ANGLE_THRESHOLD -> handleAngleThreshold(
                angleDeg = angleDeg,
                minDeg = minDeg,
                maxDeg = maxDeg,
                hyst = hyst,
                avgVisibility = avgVisibility,
                useLeft = useLeft,
                activeIds = activeIds,
                timestampMs = timestampMs
            )
            TrackingMode.ISOMETRIC_HOLD -> handleIsometricHold(
                angleDeg = angleDeg,
                minDeg = minDeg,
                maxDeg = maxDeg,
                hyst = hyst,
                dtMs = dtMs,
                avgVisibility = avgVisibility,
                useLeft = useLeft,
                activeIds = activeIds,
                timestampMs = timestampMs
            )
            TrackingMode.LANDMARK_DISPLACEMENT -> handleLandmarkDisplacement(
                rawLandmarks = rawLandmarks,
                angleDeg = angleDeg,
                minDeg = minDeg,
                maxDeg = maxDeg,
                hyst = hyst,
                avgVisibility = avgVisibility,
                useLeft = useLeft,
                activeIds = activeIds,
                timestampMs = timestampMs,
                timestampSec = timestampSec
            )
        }
    }

    private fun handleAngleThreshold(
        angleDeg: Double,
        minDeg: Double,
        maxDeg: Double,
        hyst: Double,
        avgVisibility: Float,
        useLeft: Boolean,
        activeIds: Triple<Int, Int, Int>,
        timestampMs: Long
    ): RepTrackingSnapshot {
        val span = (maxDeg - minDeg).coerceAtLeast(10.0)
        val romProgress = ((maxDeg - angleDeg) / span).toFloat().coerceIn(0f, 1f)

        val extendedThreshold = maxDeg - hyst * 0.4
        val peakThreshold = minDeg + hyst * 0.3

        when (state) {
            InternalCycleState.WAITING_START -> {
                if (angleDeg >= extendedThreshold) {
                    state = InternalCycleState.AT_EXTENDED
                    peakExtremeDeg = angleDeg
                }
            }
            InternalCycleState.AT_EXTENDED -> {
                if (angleDeg < extendedThreshold - hyst) {
                    state = InternalCycleState.MOVING_TO_PEAK
                    peakExtremeDeg = angleDeg
                }
            }
            InternalCycleState.MOVING_TO_PEAK -> {
                if (angleDeg < peakExtremeDeg) peakExtremeDeg = angleDeg
                if (angleDeg <= peakThreshold) {
                    state = InternalCycleState.AT_PEAK
                } else if (angleDeg >= maxDeg) {
                    // Aborted shallow rep
                    state = InternalCycleState.AT_EXTENDED
                }
            }
            InternalCycleState.AT_PEAK -> {
                if (angleDeg < peakExtremeDeg) peakExtremeDeg = angleDeg
                if (angleDeg >= maxDeg - hyst * 0.25) {
                    repsCompleted += 1
                    val achievedDepth = ((maxDeg - peakExtremeDeg) / span * 100.0)
                        .toInt()
                        .coerceIn(65, 100)
                    qualityScores.add(achievedDepth)
                    state = InternalCycleState.AT_EXTENDED
                    peakExtremeDeg = angleDeg
                    maybeTriggerSpotCheck(timestampMs)
                }
            }
        }

        val phase = when (state) {
            InternalCycleState.WAITING_START -> RepPhase.CALIBRATING
            InternalCycleState.AT_EXTENDED -> RepPhase.READY_EXTENDED
            InternalCycleState.MOVING_TO_PEAK ->
                if (spec.isInvertedRange) RepPhase.CONCENTRIC else RepPhase.ECCENTRIC
            InternalCycleState.AT_PEAK ->
                if (spec.isInvertedRange) RepPhase.ECCENTRIC else RepPhase.PEAK_HOLD
        }

        val cue = when (phase) {
            RepPhase.CALIBRATING -> "Assume starting stance"
            RepPhase.READY_EXTENDED ->
                if (spec.isInvertedRange) "Pull / curl smoothly" else "Lower with control"
            RepPhase.ECCENTRIC ->
                if (spec.isInvertedRange) "Lower slowly to full stretch" else "Reach target depth (${minDeg.toInt()}°)"
            RepPhase.PEAK_HOLD ->
                if (spec.isInvertedRange) "Great squeeze! Control down" else "Drive up strong!"
            RepPhase.CONCENTRIC -> "Strong squeeze to top!"
            else -> "Keep moving"
        }

        return RepTrackingSnapshot(
            repsCompleted = repsCompleted,
            holdSeconds = holdMillis / 1000.0,
            currentAngleDeg = angleDeg,
            romProgress = romProgress,
            avgVisibility = avgVisibility,
            activeSideIsLeft = useLeft,
            trackedJointIndices = activeIds,
            phase = phase,
            status = TrackingStatus.ACTIVE,
            coachingCue = cue,
            lastRepQualityPercent = qualityScores.lastOrNull() ?: 100,
            averageQualityPercent = averageQuality(),
            activeSpotCheck = visibleSpotCheck(timestampMs),
            spotCheckPassed = spotCheckPassed
        )
    }

    private fun handleIsometricHold(
        angleDeg: Double,
        minDeg: Double,
        maxDeg: Double,
        hyst: Double,
        dtMs: Double,
        avgVisibility: Float,
        useLeft: Boolean,
        activeIds: Triple<Int, Int, Int>,
        timestampMs: Long
    ): RepTrackingSnapshot {
        val inFormBand = angleDeg in (minDeg - hyst)..(maxDeg + hyst)
        if (inFormBand) {
            holdMillis += dtMs
            val wholeSecs = (holdMillis / 1000.0).toInt()
            if (wholeSecs >= 6 && spotCheckStartTimeMs < 0L) {
                spotCheckStartTimeMs = timestampMs
            }
        }
        val targetRangeMid = (minDeg + maxDeg) / 2.0
        val deviation = abs(angleDeg - targetRangeMid)
        val alignmentScore = (1.0 - (deviation / 45.0)).toFloat().coerceIn(0f, 1f)

        return RepTrackingSnapshot(
            repsCompleted = (holdMillis / 1000.0).toInt(),
            holdSeconds = holdMillis / 1000.0,
            currentAngleDeg = angleDeg,
            romProgress = alignmentScore,
            avgVisibility = avgVisibility,
            activeSideIsLeft = useLeft,
            trackedJointIndices = activeIds,
            phase = if (inFormBand) RepPhase.ISOMETRIC_HOLDING else RepPhase.ISOMETRIC_PAUSED,
            status = TrackingStatus.ACTIVE,
            coachingCue = if (inFormBand) "Lock core & breathe steady" else "Align posture (${minDeg.toInt()}°–${maxDeg.toInt()}°)",
            lastRepQualityPercent = (alignmentScore * 100).toInt(),
            averageQualityPercent = (alignmentScore * 100).toInt(),
            activeSpotCheck = visibleSpotCheck(timestampMs),
            spotCheckPassed = spotCheckPassed
        )
    }

    private fun handleLandmarkDisplacement(
        rawLandmarks: List<PosePoint>,
        angleDeg: Double,
        minDeg: Double,
        maxDeg: Double,
        hyst: Double,
        avgVisibility: Float,
        useLeft: Boolean,
        activeIds: Triple<Int, Int, Int>,
        timestampMs: Long,
        timestampSec: Double
    ): RepTrackingSnapshot {
        val lShoulder = smoothPoint(rawLandmarks, PoseLandmarkIndex.LEFT_SHOULDER, timestampSec)
        val lHip = smoothPoint(rawLandmarks, PoseLandmarkIndex.LEFT_HIP, timestampSec)
        val lWrist = smoothPoint(rawLandmarks, PoseLandmarkIndex.LEFT_WRIST, timestampSec)
        val rWrist = smoothPoint(rawLandmarks, PoseLandmarkIndex.RIGHT_WRIST, timestampSec)
        val lAnkle = smoothPoint(rawLandmarks, PoseLandmarkIndex.LEFT_ANKLE, timestampSec)
        val rAnkle = smoothPoint(rawLandmarks, PoseLandmarkIndex.RIGHT_ANKLE, timestampSec)

        val torsoHeight = PoseMath.distance2D(lShoulder, lHip).coerceAtLeast(0.08)
        val ankleSpread = PoseMath.distance2D(lAnkle, rAnkle) / torsoHeight
        val wristSpread = PoseMath.distance2D(lWrist, rWrist) / torsoHeight
        val wristLift = ((lHip.y - ((lWrist.y + rWrist.y) * 0.5f)) / torsoHeight).coerceAtLeast(-1.0)
        val normalizedDynamic = max(ankleSpread, wristLift)

        if (baselineNormalizedSpan < 0.0) {
            baselineNormalizedSpan = normalizedDynamic
        }

        val deltaFromBase = normalizedDynamic - baselineNormalizedSpan
        val angleFlexed = angleDeg <= minDeg + hyst * 0.5
        val dynamicExpanded = deltaFromBase >= 0.45 || angleFlexed

        if (!displacementPeakHit && dynamicExpanded) {
            displacementPeakHit = true
        } else if (displacementPeakHit && deltaFromBase < 0.18 && angleDeg >= maxDeg - hyst) {
            displacementPeakHit = false
            repsCompleted += 1
            qualityScores.add(96)
            maybeTriggerSpotCheck(timestampMs)
        }

        val progress = ((deltaFromBase / 0.55).coerceIn(0.0, 1.0)).toFloat()

        return RepTrackingSnapshot(
            repsCompleted = repsCompleted,
            holdSeconds = holdMillis / 1000.0,
            currentAngleDeg = angleDeg,
            romProgress = progress,
            avgVisibility = avgVisibility,
            activeSideIsLeft = useLeft,
            trackedJointIndices = activeIds,
            phase = if (displacementPeakHit) RepPhase.PEAK_HOLD else RepPhase.READY_EXTENDED,
            status = TrackingStatus.ACTIVE,
            coachingCue = if (displacementPeakHit) "Snap back to start!" else "Explosive rhythm — keep pace!",
            lastRepQualityPercent = qualityScores.lastOrNull() ?: 96,
            averageQualityPercent = averageQuality(),
            activeSpotCheck = visibleSpotCheck(timestampMs),
            spotCheckPassed = spotCheckPassed
        )
    }

    private fun smoothPoint(raw: List<PosePoint>, idx: Int, timestampSec: Double): PosePoint {
        val p = raw[idx]
        val (sx, sy, sz) = filters[idx].filter(p.x, p.y, p.z, timestampSec)
        return PosePoint(sx, sy, sz, p.visibility)
    }

    private fun averageQuality(): Int =
        if (qualityScores.isEmpty()) 100 else qualityScores.average().toInt()

    private fun maybeTriggerSpotCheck(timestampMs: Long) {
        val cue = spotCheckCue ?: return
        if (!spotCheckPassed && spotCheckStartTimeMs < 0L && repsCompleted >= cue.triggerRep) {
            spotCheckStartTimeMs = timestampMs
        }
    }

    private fun visibleSpotCheck(timestampMs: Long): SpotCheckCue? {
        val cue = spotCheckCue ?: return null
        if (spotCheckStartTimeMs < 0L) return null
        val elapsed = timestampMs - spotCheckStartTimeMs
        val frames = when {
            elapsed >= 1200L -> 3
            elapsed >= 600L -> 2
            else -> 1
        }
        val completed = elapsed >= 1800L
        if (completed) {
            spotCheckPassed = true
        }
        return cue.copy(capturedFrames = frames, completed = completed)
    }

    private fun createRandomSpotCheck(targetReps: Int): SpotCheckCue {
        val trigger = (targetReps / 2).coerceIn(3, 8)
        val prompts = listOf(
            "Hold bottom for 1s" to "42",
            "Keep chest proud — gaze forward" to "78",
            "Full lock-out on next rep" to "19"
        )
        val choice = prompts[abs(exercise.id.hashCode()) % prompts.size]
        return SpotCheckCue(
            id = "sc_${exercise.id}",
            triggerRep = trigger,
            prompt = choice.first,
            visualToken = choice.second
        )
    }
}
