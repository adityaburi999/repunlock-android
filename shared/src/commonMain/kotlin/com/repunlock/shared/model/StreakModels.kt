package com.repunlock.shared.model

import kotlinx.serialization.Serializable

@Serializable
enum class GearSku(
    val title: String,
    val subtitle: String,
    val unlockDay: Int,
    val equipmentKey: String
) {
    RESISTANCE_BAND_SET(
        title = "Pro Resistance Band Set",
        subtitle = "Unlocks 18 banded strength & mobility drills",
        unlockDay = 14,
        equipmentKey = "resistance_band"
    ),
    DOORWAY_PULLUP_BAR(
        title = "Doorway Pull-Up Bar",
        subtitle = "Unlocks 14 pull-up, chin-up & hanging core moves",
        unlockDay = 30,
        equipmentKey = "pullup_bar"
    ),
    ADJUSTABLE_DUMBBELL(
        title = "Adjustable Dumbbell Pair",
        subtitle = "Unlocks 24 hypertrophy & power exercises",
        unlockDay = 90,
        equipmentKey = "dumbbell"
    )
}

@Serializable
data class GearUnlockRecord(
    val sku: GearSku,
    val unlockedOnEpochDay: Long
)

@Serializable
data class StreakState(
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val freezeDaysRemaining: Int = 3,
    val lastCompletedEpochDay: Long? = null,
    val activeEpochDays: List<Long> = emptyList(),
    val frozenEpochDays: List<Long> = emptyList(),
    val unlockedGear: List<GearUnlockRecord> = emptyList(),
    val totalWorkoutsCompleted: Int = 0,
    val totalRepsCompleted: Int = 0,
    val totalActiveSeconds: Int = 0,
    val xp: Int = 0
) {
    val athleteLevel: Int
        get() = (xp / 500) + 1

    val levelProgress: Float
        get() = (xp % 500) / 500f

    val athleteRankTitle: String
        get() = when {
            athleteLevel >= 25 -> "Apex Titan"
            athleteLevel >= 15 -> "Kinetic Elite"
            athleteLevel >= 8 -> "Iron Vanguard"
            athleteLevel >= 4 -> "Momentum Builder"
            else -> "Rep Initiate"
        }

    fun isGearUnlocked(sku: GearSku): Boolean =
        unlockedGear.any { it.sku == sku } || currentStreak >= sku.unlockDay || longestStreak >= sku.unlockDay
}
