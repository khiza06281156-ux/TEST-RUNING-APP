package com.example.data.repository

import com.example.data.db.RunDao
import com.example.data.model.DynamicPlan
import com.example.data.model.RunSession
import com.example.data.model.UserPerformance
import com.example.data.model.WeeklyGoal
import kotlinx.coroutines.flow.Flow
import java.util.Calendar

class RunningRepository(private val runDao: RunDao) {

    val latestWeeklyGoal: Flow<WeeklyGoal?> = runDao.getLatestWeeklyGoalFlow()
    val allRunSessions: Flow<List<RunSession>> = runDao.getAllRunSessionsFlow()
    val userPerformance: Flow<UserPerformance?> = runDao.getUserPerformanceFlow()

    fun getDynamicPlansFlow(weeklyGoalTimestamp: Long): Flow<List<DynamicPlan>> {
        return runDao.getDynamicPlansFlow(weeklyGoalTimestamp)
    }

    suspend fun getLatestWeeklyGoalDirect(): WeeklyGoal? {
        return runDao.getLatestWeeklyGoal()
    }

    suspend fun getDynamicPlansDirect(weeklyGoalTimestamp: Long): List<DynamicPlan> {
        return runDao.getDynamicPlans(weeklyGoalTimestamp)
    }

    suspend fun insertWeeklyGoal(weeklyGoal: WeeklyGoal) {
        runDao.insertWeeklyGoal(weeklyGoal)
    }

    suspend fun updateWeeklyGoal(weeklyGoal: WeeklyGoal) {
        runDao.updateWeeklyGoal(weeklyGoal)
    }

    suspend fun insertRunSession(runSession: RunSession) {
        runDao.insertRunSession(runSession)
    }

    suspend fun insertDynamicPlans(plans: List<DynamicPlan>) {
        runDao.insertDynamicPlans(plans)
    }

    suspend fun updateDynamicPlan(plan: DynamicPlan) {
        runDao.updateDynamicPlan(plan)
    }

    suspend fun getPerformanceProfile(): UserPerformance? {
        return runDao.getUserPerformance()
    }

    suspend fun savePerformanceProfile(profile: UserPerformance) {
        runDao.insertUserPerformance(profile)
    }

    // Helper to clear and re-create a weekly layout
    suspend fun deleteDynamicPlansForWeek(timestamp: Long) {
        runDao.deleteDynamicPlansForWeek(timestamp)
    }

    // Initialize with starter setup to give user high-fidelity immediate action items
    suspend fun prePopulateIfEmpty() {
        val currentGoal = runDao.getLatestWeeklyGoal()
        if (currentGoal == null) {
            // Create beginning of current week timestamp (Monday at midnight)
            val cal = Calendar.getInstance()
            cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            val startWeek = cal.timeInMillis

            val defaultGoal = WeeklyGoal(
                startWeekTimestamp = startWeek,
                targetDistance = 25.0, // 25 km spread over 3 days
                targetDurationMinutes = 150,
                plannedDays = 3,
                isClosed = false
            )
            runDao.insertWeeklyGoal(defaultGoal)

            // Split 25km into 3 days: 8.0, 8.0, 9.0
            val subPlans = listOf(
                DynamicPlan(
                    startWeekTimestamp = startWeek,
                    runDayIndex = 0,
                    scheduledDistance = 8.0,
                    originalScheduledDistance = 8.0,
                    isCompleted = false
                ),
                DynamicPlan(
                    startWeekTimestamp = startWeek,
                    runDayIndex = 1,
                    scheduledDistance = 8.0,
                    originalScheduledDistance = 8.0,
                    isCompleted = false
                ),
                DynamicPlan(
                    startWeekTimestamp = startWeek,
                    runDayIndex = 2,
                    scheduledDistance = 9.0,
                    originalScheduledDistance = 9.0,
                    isCompleted = false
                )
            )
            runDao.insertDynamicPlans(subPlans)

            // Setup default baseline performance
            val performance = UserPerformance(
                id = 1,
                baselineDistanceKm = 10.0,
                baselinePaceSeconds = 306, // 5m06s per km (= 51 minutes for 10km)
                personalBestDistanceKm = 10.0,
                personalBestDurationSeconds = 3060, // 51 mins
                currentWeeklyMileage = 20.0,
                preferredTimeOfDay = "Morning"
            )
            runDao.insertUserPerformance(performance)

            // Add some completed sessions for historical context and mood trends
            val yesterday = System.currentTimeMillis() - 86400000 * 2
            val fourDaysAgo = System.currentTimeMillis() - 86400000 * 5

            runDao.insertRunSession(
                RunSession(
                    id = 1,
                    timestamp = fourDaysAgo,
                    distance = 5.0,
                    durationSeconds = 1530, // 30 mins 30s
                    averagePaceSeconds = 306,
                    averageCadence = 168,
                    moodEmoji = "⚡ Energized",
                    painPoints = "None",
                    readinessState = "Excellent",
                    alignmentAdjustmentScale = 1.0,
                    routeCoordinatesJson = "[]"
                )
            )
            runDao.insertRunSession(
                RunSession(
                    id = 2,
                    timestamp = yesterday,
                    distance = 8.0,
                    durationSeconds = 2520, // 42 mins
                    averagePaceSeconds = 315,
                    averageCadence = 165,
                    moodEmoji = "😀 Relaxed",
                    painPoints = "Shins",
                    readinessState = "Tired",
                    alignmentAdjustmentScale = 0.8, // was scaled down
                    routeCoordinatesJson = "[]"
                )
            )
        }
    }
}
