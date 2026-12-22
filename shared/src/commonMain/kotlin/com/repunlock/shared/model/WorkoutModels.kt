package com.repunlock.shared.model

import kotlinx.serialization.Serializable

@Serializable
data class WorkoutExerciseTarget(
    val exerciseId: String,
    val sets: Int = 3,
    val targetReps: Int = 12,
    val targetHoldSeconds: Int = 30,
    val restSeconds: Int = 45
)

@Serializable
data class WorkoutPlan(
    val id: String,
    val title: String,
    val subtitle: String,
    val focusTag: String,
    val estimatedMinutes: Int,
    val difficultyLabel: String,
    val accentHex: String = "#C8FF2E",
    val isCustom: Boolean = false,
    val items: List<WorkoutExerciseTarget>
)

@Serializable
data class CompletedSessionRecord(
    val id: String,
    val workoutTitle: String,
    val completedAtEpochMs: Long,
    val epochDay: Long,
    val durationSeconds: Int,
    val totalReps: Int,
    val totalSets: Int,
    val averageQualityPercent: Int,
    val usedAiCamera: Boolean,
    val spotCheckPassed: Boolean,
    val exerciseIds: List<String>,
    val musclesTrained: List<String>
)

@Serializable
data class UserPreferences(
    val voiceCoachEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val countdownSeconds: Int = 3,
    val defaultRestSeconds: Int = 45,
    val ownedEquipment: List<String> = listOf("none", "mat", "bench", "pullup_bar", "dumbbell", "resistance_band"),
    val dailyGoalMinutes: Int = 20
)
