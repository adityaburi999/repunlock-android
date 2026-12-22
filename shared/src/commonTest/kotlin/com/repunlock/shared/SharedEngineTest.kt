package com.repunlock.shared

import com.repunlock.shared.catalog.ExerciseCatalog
import com.repunlock.shared.model.CameraTrackingSpec
import com.repunlock.shared.model.Exercise
import com.repunlock.shared.model.GearSku
import com.repunlock.shared.model.StreakState
import com.repunlock.shared.model.TrackingMode
import com.repunlock.shared.planner.WorkoutGenerator
import com.repunlock.shared.streak.StreakEngine
import com.repunlock.shared.tracking.OneEuroFilter
import com.repunlock.shared.tracking.PoseLandmarkIndex
import com.repunlock.shared.tracking.PosePoint
import com.repunlock.shared.tracking.RepCounterEngine
import com.repunlock.shared.tracking.TrackingStatus
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SharedEngineTest {

    private fun makeExercise(
        id: String,
        mode: TrackingMode,
        joints: List<String> = listOf("hip", "knee", "ankle"),
        downDeg: Double = 95.0,
        upDeg: Double = 165.0,
        hyst: Double = 10.0
    ): Exercise = Exercise(
        id = id,
        name = id,
        category = "Lower Body",
        equipment = "none",
        camera_preset = "side_profile",
        primary_muscles = listOf("quadriceps", "glutes"),
        animation_template = "squat",
        camera_tracking_spec = CameraTrackingSpec(
            joints = joints,
            down_deg = downDeg,
            up_deg = upDeg,
            hysteresis_deg = hyst,
            view = "side_profile",
            mode = mode
        )
    )

    private fun landmarksWithAngle(
        aIdx: Int,
        bIdx: Int,
        cIdx: Int,
        angleDeg: Double,
        visibility: Float = 0.95f
    ): List<PosePoint> {
        val list = MutableList(33) { PosePoint(0.5f, 0.5f, 0f, visibility) }
        val rad = angleDeg * PI / 180.0
        list[bIdx] = PosePoint(0.5f, 0.5f, 0f, visibility)
        list[aIdx] = PosePoint(0.5f, 0.2f, 0f, visibility) // straight up vector (0, -0.3)
        // rotate (0, -0.3) by angleDeg
        val dx = (0.3 * sin(rad)).toFloat()
        val dy = (-0.3 * cos(rad)).toFloat()
        list[cIdx] = PosePoint(0.5f + dx, 0.5f + dy, 0f, visibility)
        return list
    }

    @Test
    fun oneEuroFilterSmoothsNoiseWithoutLag() {
        val filter = OneEuroFilter(minCutoff = 1.0, beta = 0.05)
        var out = 0.0
        for (i in 0 until 20) {
            val noisy = 100.0 + if (i % 2 == 0) 2.0 else -2.0
            out = filter.filter(noisy, i * 0.033)
        }
        assertTrue(out in 98.5..101.5)
    }

    @Test
    fun repCounterCountsSquatsAndEnforcesVisibilityGate() {
        val squat = makeExercise("bodyweight_squat", TrackingMode.ANGLE_THRESHOLD)
        val engine = RepCounterEngine(squat, targetRepsForSpotCheck = 6)

        val sequenceDegs = listOf(
            172.0, 170.0, 140.0, 110.0, 90.0, 88.0, 120.0, 150.0, 168.0, 170.0,
            172.0, 145.0, 92.0, 85.0, 125.0, 166.0, 170.0
        )

        var lastSnap = engine.processFrame(
            landmarksWithAngle(
                PoseLandmarkIndex.LEFT_HIP,
                PoseLandmarkIndex.LEFT_KNEE,
                PoseLandmarkIndex.LEFT_ANKLE,
                172.0
            ),
            0L
        )
        var t = 50L
        for (deg in sequenceDegs) {
            repeat(5) {
                lastSnap = engine.processFrame(
                    landmarksWithAngle(
                        PoseLandmarkIndex.LEFT_HIP,
                        PoseLandmarkIndex.LEFT_KNEE,
                        PoseLandmarkIndex.LEFT_ANKLE,
                        deg
                    ),
                    t
                )
                t += 50L
            }
        }
        assertEquals(2, lastSnap.repsCompleted)
        assertEquals(TrackingStatus.ACTIVE, lastSnap.status)

        // Low visibility should trigger gate and preserve repsCompleted
        val lowVisSnap = engine.processFrame(
            landmarksWithAngle(
                PoseLandmarkIndex.LEFT_HIP,
                PoseLandmarkIndex.LEFT_KNEE,
                PoseLandmarkIndex.LEFT_ANKLE,
                90.0,
                visibility = 0.35f
            ),
            t
        )
        assertEquals(TrackingStatus.LOW_VISIBILITY, lowVisSnap.status)
        assertEquals(2, lowVisSnap.repsCompleted)
    }

    @Test
    fun repCounterHandlesInvertedCurlAndPullUpThresholds() {
        val curl = makeExercise(
            id = "dumbbell_bicep_curl",
            mode = TrackingMode.ANGLE_THRESHOLD,
            joints = listOf("shoulder", "elbow", "wrist"),
            downDeg = 165.0,
            upDeg = 40.0,
            hyst = 10.0
        )
        val engine = RepCounterEngine(curl)
        val cycle = listOf(170.0, 130.0, 80.0, 38.0, 35.0, 90.0, 140.0, 168.0, 170.0)
        var t = 0L
        var snap = engine.processFrame(
            landmarksWithAngle(
                PoseLandmarkIndex.LEFT_SHOULDER,
                PoseLandmarkIndex.LEFT_ELBOW,
                PoseLandmarkIndex.LEFT_WRIST,
                170.0
            ),
            t
        )
        for (deg in cycle) {
            repeat(6) {
                t += 50L
                snap = engine.processFrame(
                    landmarksWithAngle(
                        PoseLandmarkIndex.LEFT_SHOULDER,
                        PoseLandmarkIndex.LEFT_ELBOW,
                        PoseLandmarkIndex.LEFT_WRIST,
                        deg
                    ),
                    t
                )
            }
        }
        assertEquals(1, snap.repsCompleted)
    }

    @Test
    fun isometricHoldAccumulatesSecondsWithinBand() {
        val plank = makeExercise(
            id = "forearm_plank",
            mode = TrackingMode.ISOMETRIC_HOLD,
            joints = listOf("shoulder", "hip", "ankle"),
            downDeg = 165.0,
            upDeg = 180.0,
            hyst = 5.0
        )
        val engine = RepCounterEngine(plank)
        var t = 0L
        var snap = engine.processFrame(
            landmarksWithAngle(
                PoseLandmarkIndex.LEFT_SHOULDER,
                PoseLandmarkIndex.LEFT_HIP,
                PoseLandmarkIndex.LEFT_ANKLE,
                174.0
            ),
            t
        )
        repeat(20) {
            t += 100L
            snap = engine.processFrame(
                landmarksWithAngle(
                    PoseLandmarkIndex.LEFT_SHOULDER,
                    PoseLandmarkIndex.LEFT_HIP,
                    PoseLandmarkIndex.LEFT_ANKLE,
                    174.0
                ),
                t
            )
        }
        assertTrue(snap.holdSeconds >= 1.8)
    }

    @Test
    fun streakEngineFreezesMissedDaysAndUnlocksGear() {
        var state = StreakState()
        // Complete 13 days straight
        for (day in 1L..13L) {
            state = StreakEngine.recordWorkoutCompletion(state, day, repsCompleted = 40, activeSeconds = 600, spotCheckVerified = true)
        }
        assertEquals(13, state.currentStreak)
        assertEquals(3, state.freezeDaysRemaining)
        assertFalse(state.isGearUnlocked(GearSku.RESISTANCE_BAND_SET))

        // Miss day 14, complete on day 15 -> 1 freeze day consumed, streak becomes 14 -> Resistance Band unlocked!
        state = StreakEngine.recordWorkoutCompletion(state, 15L, repsCompleted = 40, activeSeconds = 600, spotCheckVerified = true)
        assertEquals(14, state.currentStreak)
        assertEquals(2, state.freezeDaysRemaining)
        assertTrue(state.isGearUnlocked(GearSku.RESISTANCE_BAND_SET))
    }

    @Test
    fun workoutGeneratorProducesValidSmartRoutine() {
        val ex1 = makeExercise("bodyweight_squat", TrackingMode.ANGLE_THRESHOLD)
        val ex2 = makeExercise("forearm_plank", TrackingMode.ISOMETRIC_HOLD)
        val catalog = ExerciseCatalog(listOf(ex1, ex2))
        val plan = WorkoutGenerator.generateSmartDaily(catalog, ownedEquipment = setOf("none"), exerciseCount = 2)
        assertEquals(2, plan.items.size)
    }
}
