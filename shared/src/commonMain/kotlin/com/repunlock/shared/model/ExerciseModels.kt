package com.repunlock.shared.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ExerciseManifest(
    val version: String,
    val studio: StudioConfig,
    val exercises: List<Exercise>
)

@Serializable
data class StudioConfig(
    val background_hex: String = "#FFFFFF",
    val resolution: String = "1280x720",
    val fps: Int = 30,
    val rig_default: String = "procedural_anatomical_v1"
)

@Serializable
data class Exercise(
    val id: String,
    val name: String,
    val category: String,
    val equipment: String,
    val camera_preset: String,
    val primary_muscles: List<String>,
    val animation_template: String,
    val pose_params: PoseParams = PoseParams(),
    val duration_sec: Double = 3.0,
    val form_cues: List<String> = emptyList(),
    val camera_tracking_spec: CameraTrackingSpec
) {
    val equipmentType: EquipmentType
        get() = EquipmentType.fromKey(equipment)

    val displayMuscles: List<String>
        get() = primary_muscles.map { formatMuscleName(it) }

    val formattedCameraPreset: String
        get() = when (camera_preset) {
            "side_profile" -> "Side Profile"
            "front_3_4" -> "Front 3/4"
            "rear_3_4" -> "Rear 3/4"
            else -> camera_preset.replace('_', ' ').replaceFirstChar { it.uppercase() }
        }

    val difficultyTier: DifficultyTier
        get() = when {
            id.contains("pistol") || id.contains("archer") || id.contains("dragon") ||
                id.contains("l_sit") || id.contains("muscle") || id.contains("burpee") ||
                id.contains("explosive") || id.contains("clap") -> DifficultyTier.ELITE
            equipment == "pullup_bar" || id.contains("bulgarian") || id.contains("jump") ||
                id.contains("hollow") || id.contains("single_leg") || id.contains("arnold") ||
                id.contains("skull") -> DifficultyTier.INTERMEDIATE
            else -> DifficultyTier.FOUNDATION
        }

    companion object {
        fun formatMuscleName(raw: String): String =
            raw.split('_').joinToString(" ") { word ->
                if (word.equals("abs", ignoreCase = true)) "Abs"
                else word.replaceFirstChar { it.uppercase() }
            }
    }
}

@Serializable
data class PoseParams(
    val tempo: TempoSpec = TempoSpec()
)

@Serializable
data class TempoSpec(
    val eccentric: Double = 1.2,
    val hold: Double = 0.2,
    val concentric: Double = 1.0,
    val rest: Double = 0.3
) {
    val totalRepSeconds: Double
        get() = eccentric + hold + concentric + rest
}

@Serializable
data class CameraTrackingSpec(
    val joints: List<String>,
    val down_deg: Double,
    val up_deg: Double,
    val hysteresis_deg: Double,
    val view: String,
    val mode: TrackingMode
) {
    val isInvertedRange: Boolean
        get() = down_deg > up_deg
}

@Serializable
enum class TrackingMode {
    @SerialName("angle_threshold")
    ANGLE_THRESHOLD,

    @SerialName("isometric_hold")
    ISOMETRIC_HOLD,

    @SerialName("landmark_displacement")
    LANDMARK_DISPLACEMENT;

    val displayName: String
        get() = when (this) {
            ANGLE_THRESHOLD -> "AI Rep Counter"
            ISOMETRIC_HOLD -> "Isometric Hold"
            LANDMARK_DISPLACEMENT -> "Dynamic Motion"
        }
}

@Serializable
enum class EquipmentType(val key: String, val label: String) {
    NONE("none", "No Gear"),
    MAT("mat", "Floor / Mat"),
    BENCH("bench", "Bench / Chair"),
    PULLUP_BAR("pullup_bar", "Pull-Up Bar"),
    DUMBBELL("dumbbell", "Dumbbells"),
    RESISTANCE_BAND("resistance_band", "Resistance Band");

    companion object {
        fun fromKey(key: String): EquipmentType =
            entries.firstOrNull { it.key == key } ?: NONE
    }
}

enum class DifficultyTier(val label: String) {
    FOUNDATION("Foundation"),
    INTERMEDIATE("Intermediate"),
    ELITE("Elite")
}
