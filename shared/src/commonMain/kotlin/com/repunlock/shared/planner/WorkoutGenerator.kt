package com.repunlock.shared.planner

import com.repunlock.shared.catalog.ExerciseCatalog
import com.repunlock.shared.model.Exercise
import com.repunlock.shared.model.TrackingMode
import com.repunlock.shared.model.WorkoutExerciseTarget
import com.repunlock.shared.model.WorkoutPlan
import kotlin.math.abs

object WorkoutGenerator {

    fun builtInPrograms(catalog: ExerciseCatalog): List<WorkoutPlan> {
        val plans = mutableListOf<WorkoutPlan>()

        fun pickExisting(ids: List<String>, sets: Int, reps: Int, hold: Int, rest: Int): List<WorkoutExerciseTarget> =
            ids.mapNotNull { id ->
                val ex = catalog.getById(id) ?: return@mapNotNull null
                WorkoutExerciseTarget(
                    exerciseId = ex.id,
                    sets = sets,
                    targetReps = if (ex.camera_tracking_spec.mode == TrackingMode.ISOMETRIC_HOLD) 1 else reps,
                    targetHoldSeconds = if (ex.camera_tracking_spec.mode == TrackingMode.ISOMETRIC_HOLD) hold else 0,
                    restSeconds = rest
                )
            }

        plans += WorkoutPlan(
            id = "prog_zero_gear_ignite",
            title = "Zero-Gear Ignition",
            subtitle = "Full-body bodyweight strength & AI-verified form flow",
            focusTag = "Full Body",
            estimatedMinutes = 18,
            difficultyLabel = "Foundation",
            accentHex = "#C8FF2E",
            items = pickExisting(
                listOf(
                    "jumping_jack",
                    "bodyweight_squat",
                    "standard_pushup",
                    "reverse_lunge_left",
                    "forearm_plank",
                    "glute_bridge",
                    "mountain_climber"
                ),
                sets = 3,
                reps = 12,
                hold = 35,
                rest = 40
            )
        )

        plans += WorkoutPlan(
            id = "prog_hiit_inferno",
            title = "Kinetic HIIT Inferno",
            subtitle = "High-velocity conditioning to spike metabolic output",
            focusTag = "HIIT / Burn",
            estimatedMinutes = 15,
            difficultyLabel = "Elite",
            accentHex = "#FF4D6D",
            items = pickExisting(
                listOf(
                    "high_knees",
                    "jump_squat",
                    "burpee",
                    "skater_hop",
                    "plank_jack",
                    "bicycle_crunch"
                ),
                sets = 3,
                reps = 14,
                hold = 30,
                rest = 30
            )
        )

        plans += WorkoutPlan(
            id = "prog_pullup_mastery",
            title = "Pull-Up Bar Mastery",
            subtitle = "Back width, grip stamina & hanging core control",
            focusTag = "Pull-Up Bar",
            estimatedMinutes = 22,
            difficultyLabel = "Intermediate",
            accentHex = "#2CE6FF",
            items = pickExisting(
                listOf(
                    "scapular_pull_up",
                    "pull_up",
                    "chin_up",
                    "neutral_grip_pull_up",
                    "hanging_knee_raise",
                    "dead_hang"
                ),
                sets = 3,
                reps = 8,
                hold = 35,
                rest = 60
            )
        )

        plans += WorkoutPlan(
            id = "prog_dumbbell_hypertrophy",
            title = "Dumbbell Power Sculpt",
            subtitle = "Balanced upper/lower iron hypertrophy session",
            focusTag = "Dumbbells",
            estimatedMinutes = 26,
            difficultyLabel = "Intermediate",
            accentHex = "#FF9F1C",
            items = pickExisting(
                listOf(
                    "dumbbell_goblet_squat",
                    "dumbbell_floor_press",
                    "dumbbell_bent_over_row",
                    "dumbbell_shoulder_press",
                    "dumbbell_rdl",
                    "dumbbell_bicep_curl",
                    "dumbbell_lateral_raise"
                ),
                sets = 3,
                reps = 10,
                hold = 30,
                rest = 50
            )
        )

        plans += WorkoutPlan(
            id = "prog_band_sculpt",
            title = "Resistance Band Kinetic",
            subtitle = "Constant-tension upper pull, glutes & posture",
            focusTag = "Bands",
            estimatedMinutes = 18,
            difficultyLabel = "Foundation",
            accentHex = "#A78BFA",
            items = pickExisting(
                listOf(
                    "band_squat",
                    "band_chest_press",
                    "band_bent_over_row",
                    "band_face_pull",
                    "band_lateral_raise",
                    "band_bicep_curl"
                ),
                sets = 3,
                reps = 14,
                hold = 30,
                rest = 40
            )
        )

        plans += WorkoutPlan(
            id = "prog_core_armor",
            title = "360° Core Armor",
            subtitle = "Anti-extension, obliques & deep spinal stability",
            focusTag = "Core",
            estimatedMinutes = 14,
            difficultyLabel = "Intermediate",
            accentHex = "#2CE6FF",
            items = pickExisting(
                listOf(
                    "dead_bug",
                    "hollow_body_hold",
                    "russian_twist",
                    "bicycle_crunch",
                    "side_plank_left",
                    "side_plank_right",
                    "v_up"
                ),
                sets = 3,
                reps = 15,
                hold = 35,
                rest = 30
            )
        )

        plans += WorkoutPlan(
            id = "prog_mobility_reset",
            title = "10-Min Mobility Reset",
            subtitle = "Unlock hips, thoracic spine & shoulders post-session",
            focusTag = "Mobility",
            estimatedMinutes = 10,
            difficultyLabel = "Foundation",
            accentHex = "#34D399",
            items = pickExisting(
                listOf(
                    "worlds_greatest_stretch",
                    "cat_cow",
                    "downward_dog",
                    "hip_flexor_lunge_stretch",
                    "seated_butterfly_stretch",
                    "childs_pose"
                ),
                sets = 2,
                reps = 8,
                hold = 35,
                rest = 15
            )
        )

        return plans.filter { it.items.isNotEmpty() }
    }

    /**
     * Generates a smart daily workout tailored to the user's owned equipment and focus category.
     */
    fun generateSmartDaily(
        catalog: ExerciseCatalog,
        ownedEquipment: Set<String>,
        focusCategory: String? = null,
        exerciseCount: Int = 6,
        seedDay: Long = 1L
    ): WorkoutPlan {
        val eligible = catalog.exercises.filter { ex ->
            ex.equipment in ownedEquipment &&
                (focusCategory == null || ex.category == focusCategory) &&
                ex.category != "Mobility / Stretches"
        }.ifEmpty {
            catalog.exercises.filter { it.equipment in setOf("none", "mat") }
        }

        val grouped = eligible.groupBy { it.category }
        val categories = grouped.keys.sorted()
        val chosen = mutableListOf<Exercise>()

        var idx = abs(seedDay.toInt())
        while (chosen.size < exerciseCount && chosen.size < eligible.size) {
            val cat = categories[idx % categories.size]
            val pool = grouped[cat].orEmpty().filter { it !in chosen }
            if (pool.isNotEmpty()) {
                chosen += pool[abs((idx * 7 + chosen.size * 3)) % pool.size]
            }
            idx++
            if (idx > eligible.size * 3) break
        }

        val targets = chosen.map { ex ->
            val isHold = ex.camera_tracking_spec.mode == TrackingMode.ISOMETRIC_HOLD
            WorkoutExerciseTarget(
                exerciseId = ex.id,
                sets = 3,
                targetReps = if (isHold) 1 else 12,
                targetHoldSeconds = if (isHold) 35 else 0,
                restSeconds = 40
            )
        }

        return WorkoutPlan(
            id = "smart_daily_${seedDay}_${focusCategory ?: "all"}",
            title = focusCategory?.let { "$it Smart Blast" } ?: "Today's Smart Protocol",
            subtitle = "${targets.size} AI-tracked moves matched to your gear",
            focusTag = focusCategory ?: "Smart Mix",
            estimatedMinutes = (targets.size * 3).coerceAtLeast(10),
            difficultyLabel = "Adaptive",
            accentHex = "#C8FF2E",
            items = targets
        )
    }
}
