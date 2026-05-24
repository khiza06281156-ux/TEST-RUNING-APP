package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "weekly_goals")
data class WeeklyGoal(
    @PrimaryKey val startWeekTimestamp: Long, // Start of week (Monday)
    val targetDistance: Double,               // in kilometers
    val targetDurationMinutes: Int,          // in minutes
    val plannedDays: Int,                    // spread across X days
    val isClosed: Boolean = false            // whether the week is marked over
)

@Entity(tableName = "run_sessions")
data class RunSession(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val distance: Double,                    // in kilometers
    val durationSeconds: Long,
    val averagePaceSeconds: Int,            // seconds per kilometer
    val averageCadence: Int,                // steps per minute
    val moodEmoji: String = "",              // emoji selection
    val painPoints: String = "",             // comma-separated list of pain points
    val readinessState: String = "Excellent", // survey selection: Excellent, Tired, Sore
    val alignmentAdjustmentScale: Double = 1.0, // scale factor applied (e.g. 0.7)
    val routeCoordinatesJson: String = ""    // JSON list of GPS pairs
)

@Entity(tableName = "dynamic_plans")
data class DynamicPlan(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val startWeekTimestamp: Long,             // tied to WeeklyGoal
    val runDayIndex: Int,                    // e.g. 0 to plannedDays-1
    val scheduledDistance: Double,           // target distance to run (km)
    val originalScheduledDistance: Double,   // saved original target distance
    val isCompleted: Boolean = false,
    val isSkipped: Boolean = false,
    val feedbackRegistered: Boolean = false
)

@Entity(tableName = "user_performances")
data class UserPerformance(
    @PrimaryKey val id: Int = 1,              // Singleton baseline configuration
    val baselineDistanceKm: Double = 5.0,    // Baseline performance distance
    val baselinePaceSeconds: Int = 300,       // Baseline 5min/km (300)
    val personalBestDistanceKm: Double = 10.0,
    val personalBestDurationSeconds: Long = 3060, // 51 minutes for 10k
    val currentWeeklyMileage: Double = 20.0,  // active weekly mileage baseline
    val preferredTimeOfDay: String = "Morning" // e.g. Morning, Evening
)
