package com.repunlock.shared.streak

import com.repunlock.shared.model.GearSku
import com.repunlock.shared.model.GearUnlockRecord
import com.repunlock.shared.model.StreakState
import kotlin.math.max

/**
 * Implements RepUnlock's streak, 3-auto-freeze-day shield, XP leveling, and Gear Milestone engine.
 */
object StreakEngine {

    /**
     * Reconciles missed days up to [todayEpochDay], consuming freeze days before resetting streak.
     */
    fun reconcileForDay(state: StreakState, todayEpochDay: Long): StreakState {
        val last = state.lastCompletedEpochDay ?: return state
        val gapDays = (todayEpochDay - last).toInt()
        if (gapDays <= 1) return state

        // Number of missed full days between lastCompleted and today
        val missedDays = gapDays - 1
        var freezeLeft = state.freezeDaysRemaining
        var streak = state.currentStreak
        val newFrozen = state.frozenEpochDays.toMutableList()

        for (offset in 1..missedDays) {
            val missedEpochDay = last + offset
            if (freezeLeft > 0) {
                freezeLeft -= 1
                if (!newFrozen.contains(missedEpochDay)) {
                    newFrozen.add(missedEpochDay)
                }
            } else {
                streak = 0
            }
        }

        return state.copy(
            currentStreak = streak,
            freezeDaysRemaining = freezeLeft,
            frozenEpochDays = newFrozen.distinct().sorted(),
            lastCompletedEpochDay = if (streak == 0) null else state.lastCompletedEpochDay
        )
    }

    /**
     * Records a completed workout on [todayEpochDay] and awards streak, XP, and gear unlocks.
     */
    fun recordWorkoutCompletion(
        currentState: StreakState,
        todayEpochDay: Long,
        repsCompleted: Int,
        activeSeconds: Int,
        spotCheckVerified: Boolean
    ): StreakState {
        val reconciled = reconcileForDay(currentState, todayEpochDay)
        val alreadyDoneToday = reconciled.lastCompletedEpochDay == todayEpochDay

        val newStreak = when {
            alreadyDoneToday -> max(1, reconciled.currentStreak)
            reconciled.lastCompletedEpochDay == null -> 1
            else -> reconciled.currentStreak + 1
        }
        val newLongest = max(reconciled.longestStreak, newStreak)

        val newActiveDays = (reconciled.activeEpochDays + todayEpochDay).distinct().sorted()
        val earnedXp = 80 + (repsCompleted * 2) + (activeSeconds / 10) + if (spotCheckVerified) 40 else 0

        val existingSkus = reconciled.unlockedGear.map { it.sku }.toSet()
        val newUnlocks = reconciled.unlockedGear.toMutableList()
        for (sku in GearSku.entries) {
            if (sku !in existingSkus && newStreak >= sku.unlockDay) {
                newUnlocks.add(GearUnlockRecord(sku = sku, unlockedOnEpochDay = todayEpochDay))
            }
        }

        return reconciled.copy(
            currentStreak = newStreak,
            longestStreak = newLongest,
            lastCompletedEpochDay = todayEpochDay,
            activeEpochDays = newActiveDays,
            unlockedGear = newUnlocks,
            totalWorkoutsCompleted = reconciled.totalWorkoutsCompleted + 1,
            totalRepsCompleted = reconciled.totalRepsCompleted + repsCompleted,
            totalActiveSeconds = reconciled.totalActiveSeconds + activeSeconds,
            xp = reconciled.xp + earnedXp
        )
    }

    fun nextMilestone(state: StreakState): GearSku? =
        GearSku.entries
            .sortedBy { it.unlockDay }
            .firstOrNull { !state.isGearUnlocked(it) }
}
