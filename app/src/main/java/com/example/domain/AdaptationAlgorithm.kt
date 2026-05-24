package com.example.domain

import com.example.data.model.DynamicPlan
import com.example.data.model.UserPerformance
import com.example.data.model.WeeklyGoal
import kotlin.math.round

object AdaptationAlgorithm {

    /**
     * Safety Validation: The 10% Rule.
     * Weekly target mileage cannot exceed the previous/historical weekly mileage by more than 10%.
     * Returns the maximum safe mileage or a boolean indicating if it's safe.
     */
    fun calculateMaxSafeWeeklyMileage(historicalWeeklyMileage: Double): Double {
        val rawMax = historicalWeeklyMileage * 1.10
        return round(rawMax * 10.0) / 10.0 // Round to 1 decimal place
    }

    fun isGoalProgressionSafe(currentGoalKm: Double, historicalWeeklyMileage: Double): Boolean {
        if (historicalWeeklyMileage <= 0) return true // No history, allow setup
        val maxSafe = calculateMaxSafeWeeklyMileage(historicalWeeklyMileage)
        return currentGoalKm <= maxSafe
    }

    /**
     * Readiness Adjustment Scaling.
     * Adjusts the distance of the run based on the user's pre-run self report.
     * Excellent -> 1.0x (maintains target)
     * Tired -> 0.8x (80% recovery light jog)
     * Sore/In Pain -> 0.6x (60% easy slow pace to protect knees and shins)
     */
    fun adjustTargetForReadiness(originalDistance: Double, readiness: String): Pair<Double, Double> {
        val scale = when (readiness.lowercase().trim()) {
            "tired" -> 0.80
            "sore", "sore/in pain", "sore/pain" -> 0.60
            else -> 1.00 // Excellent
        }
        val adjustedDist = round((originalDistance * scale) * 10.0) / 10.0
        return Pair(adjustedDist, scale)
    }

    /**
     * Auto-Rescheduling: Distribute Remainder Algorithm.
     * Takes the distance from a missed/skipped run and spreads it evenly across
     * all remaining uncompleted, unskipped runs in the active weekly schedule.
     */
    fun distributeRemainderIntoUpcomingRuns(
        missedDistance: Double,
        upcomingPlans: List<DynamicPlan>
    ): List<DynamicPlan> {
        if (upcomingPlans.isEmpty()) return emptyList()

        val activeCount = upcomingPlans.count { !it.isCompleted && !it.isSkipped }
        if (activeCount == 0) return upcomingPlans // nowhere to distribute

        val additionalPerRun = missedDistance / activeCount
        return upcomingPlans.map { plan ->
            if (!plan.isCompleted && !plan.isSkipped) {
                val newDist = round((plan.scheduledDistance + additionalPerRun) * 10.0) / 10.0
                plan.copy(scheduledDistance = newDist)
            } else {
                plan
            }
        }
    }

    /**
     * Auto-Rescheduling: Extend Week Goal.
     * Appends an additional planned day to the weekly schedule to take care of the missed distance,
     * maintaining the user's focus on consistency without stress.
     */
    fun extendWeekWithAdditionalRun(
        missedDistance: Double,
        existingPlans: List<DynamicPlan>
    ): List<DynamicPlan> {
        val mutablePlans = existingPlans.toMutableList()
        val nextDayIndex = existingPlans.size
        
        val newPlan = DynamicPlan(
            startWeekTimestamp = existingPlans.firstOrNull()?.startWeekTimestamp ?: System.currentTimeMillis(),
            runDayIndex = nextDayIndex,
            scheduledDistance = round(missedDistance * 10.0) / 10.0,
            originalScheduledDistance = round(missedDistance * 10.0) / 10.0,
            isCompleted = false
        )
        mutablePlans.add(newPlan)
        return mutablePlans
    }
}
