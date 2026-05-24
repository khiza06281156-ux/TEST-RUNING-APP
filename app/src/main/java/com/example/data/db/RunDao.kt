package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.DynamicPlan
import com.example.data.model.RunSession
import com.example.data.model.UserPerformance
import com.example.data.model.WeeklyGoal
import kotlinx.coroutines.flow.Flow

@Dao
interface RunDao {

    // Weekly Goal queries
    @Query("SELECT * FROM weekly_goals ORDER BY startWeekTimestamp DESC LIMIT 1")
    fun getLatestWeeklyGoalFlow(): Flow<WeeklyGoal?>

    @Query("SELECT * FROM weekly_goals ORDER BY startWeekTimestamp DESC LIMIT 1")
    suspend fun getLatestWeeklyGoal(): WeeklyGoal?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWeeklyGoal(weeklyGoal: WeeklyGoal)

    @Update
    suspend fun updateWeeklyGoal(weeklyGoal: WeeklyGoal)

    // Run Session queries
    @Query("SELECT * FROM run_sessions ORDER BY timestamp DESC")
    fun getAllRunSessionsFlow(): Flow<List<RunSession>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRunSession(runSession: RunSession)

    // Dynamic Plan queries
    @Query("SELECT * FROM dynamic_plans WHERE startWeekTimestamp = :startWeekTimestamp ORDER BY runDayIndex ASC")
    fun getDynamicPlansFlow(startWeekTimestamp: Long): Flow<List<DynamicPlan>>

    @Query("SELECT * FROM dynamic_plans WHERE startWeekTimestamp = :startWeekTimestamp ORDER BY runDayIndex ASC")
    suspend fun getDynamicPlans(startWeekTimestamp: Long): List<DynamicPlan>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDynamicPlan(dynamicPlan: DynamicPlan)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDynamicPlans(dynamicPlans: List<DynamicPlan>)

    @Update
    suspend fun updateDynamicPlan(dynamicPlan: DynamicPlan)

    @Query("DELETE FROM dynamic_plans WHERE startWeekTimestamp = :startWeekTimestamp")
    suspend fun deleteDynamicPlansForWeek(startWeekTimestamp: Long)

    // User Performance Queries
    @Query("SELECT * FROM user_performances WHERE id = 1")
    fun getUserPerformanceFlow(): Flow<UserPerformance?>

    @Query("SELECT * FROM user_performances WHERE id = 1")
    suspend fun getUserPerformance(): UserPerformance?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUserPerformance(performance: UserPerformance)
}
