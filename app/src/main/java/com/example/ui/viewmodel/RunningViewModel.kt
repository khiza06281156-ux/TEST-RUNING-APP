package com.example.ui.viewmodel

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.model.DynamicPlan
import com.example.data.model.RunSession
import com.example.data.model.UserPerformance
import com.example.data.model.WeeklyGoal
import com.example.data.repository.RunningRepository
import com.example.domain.AdaptationAlgorithm
import com.example.service.RunningService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

class RunningViewModel(private val repository: RunningRepository) : ViewModel() {

    init {
        viewModelScope.launch {
            repository.prePopulateIfEmpty()
        }
    }

    // Goal and plan states
    val latestWeeklyGoal: StateFlow<WeeklyGoal?> = repository.latestWeeklyGoal
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val activeWeeklyPlans: StateFlow<List<DynamicPlan>> = latestWeeklyGoal
        .flatMapLatest { goal ->
            if (goal != null) {
                repository.getDynamicPlansFlow(goal.startWeekTimestamp)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allRunSessions: StateFlow<List<RunSession>> = repository.allRunSessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userPerformance: StateFlow<UserPerformance?> = repository.userPerformance
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Running tracker states reflecting live foreground service
    val isTracking: StateFlow<Boolean> = RunningService.isTrackingFlow
    val trackedDistance: StateFlow<Double> = RunningService.distanceKmFlow
    val trackedDurationSeconds: StateFlow<Long> = RunningService.durationSecondsFlow
    val currentPaceSeconds: StateFlow<Int> = RunningService.currentPaceFlow
    val currentCadence: StateFlow<Int> = RunningService.currentCadenceFlow
    val routeCoordinates: StateFlow<List<Pair<Double, Double>>> = RunningService.routeCoordinatesFlow

    // Pre-run Readiness & Setup States
    private val _targetDistanceForActiveRun = MutableStateFlow(5.0)
    val targetDistanceForActiveRun = _targetDistanceForActiveRun.asStateFlow()

    private val _originalTargetDistance = MutableStateFlow(5.0)
    val originalTargetDistance = _originalTargetDistance.asStateFlow()

    private val _readinessSelected = MutableStateFlow("Excellent")
    val readinessSelected = _readinessSelected.asStateFlow()

    private val _adjustmentScaleFactor = MutableStateFlow(1.0)
    val adjustmentScaleFactor = _adjustmentScaleFactor.asStateFlow()

    private val _activePlanIndexUnderTracking = MutableStateFlow<Int?>(null)
    val activePlanIndexUnderTracking = _activePlanIndexUnderTracking.asStateFlow()

    // Control panel to schedule new goal
    private val _safetyWarningMessage = MutableStateFlow<String?>(null)
    val safetyWarningMessage = _safetyWarningMessage.asStateFlow()

    fun updatePreRunReadiness(readiness: String) {
        _readinessSelected.value = readiness
        val orig = _originalTargetDistance.value
        val (adjustedDist, scale) = AdaptationAlgorithm.adjustTargetForReadiness(orig, readiness)
        _targetDistanceForActiveRun.value = adjustedDist
        _adjustmentScaleFactor.value = scale
    }

    fun prepareRunSetup(plan: DynamicPlan) {
        _activePlanIndexUnderTracking.value = plan.runDayIndex
        _originalTargetDistance.value = plan.scheduledDistance
        _targetDistanceForActiveRun.value = plan.scheduledDistance
        _readinessSelected.value = "Excellent"
        _adjustmentScaleFactor.value = 1.0
    }

    // Trigger Android Intent Services
    fun startRun(context: Context) {
        val intent = Intent(context, RunningService::class.java).apply {
            action = RunningService.ACTION_START
        }
        context.startService(intent)
    }

    fun pauseRun(context: Context) {
        val intent = Intent(context, RunningService::class.java).apply {
            action = RunningService.ACTION_PAUSE
        }
        context.startService(intent)
    }

    fun stopTrackingDirect(context: Context) {
        val intent = Intent(context, RunningService::class.java).apply {
            action = RunningService.ACTION_STOP
        }
        context.startService(intent)
    }

    // Save Run Session, update plan day, and shutdown service
    fun completeAndSaveRun(context: Context, mood: String, painPoints: String) {
        viewModelScope.launch {
            val dist = trackedDistance.value
            val duration = trackedDurationSeconds.value
            val pace = if (dist > 0) (duration / dist).toInt() else 0
            val cadence = currentCadence.value
            
            // Log run session to DB
            val session = RunSession(
                distance = dist,
                durationSeconds = duration,
                averagePaceSeconds = pace,
                averageCadence = cadence,
                moodEmoji = mood,
                painPoints = if (painPoints.isEmpty()) "None" else painPoints,
                readinessState = _readinessSelected.value,
                alignmentAdjustmentScale = _adjustmentScaleFactor.value,
                routeCoordinatesJson = "" // Coordinates could be stored if needed as JSON
            )
            repository.insertRunSession(session)

            // Mark plan day as completed inside current week
            val goal = repository.getLatestWeeklyGoalDirect()
            val dayIndex = _activePlanIndexUnderTracking.value
            if (goal != null && dayIndex != null) {
                val plans = repository.getDynamicPlansDirect(goal.startWeekTimestamp)
                val targetPlan = plans.find { it.runDayIndex == dayIndex }
                if (targetPlan != null) {
                    repository.updateDynamicPlan(
                        targetPlan.copy(
                            isCompleted = true,
                            scheduledDistance = dist, // record what was actually achieved
                            feedbackRegistered = true
                        )
                    )
                }
            }

            // Also check UserPerformance benchmark updates for safe progressions
            val profile = repository.getPerformanceProfile()
            if (profile != null) {
                // Check if PB and update safely
                var newPbDist = profile.personalBestDistanceKm
                var newPbDur = profile.personalBestDurationSeconds
                if (dist > profile.personalBestDistanceKm) {
                    newPbDist = dist
                    newPbDur = duration
                }
                repository.savePerformanceProfile(
                    profile.copy(
                        currentWeeklyMileage = profile.currentWeeklyMileage + dist,
                        personalBestDistanceKm = newPbDist,
                        personalBestDurationSeconds = newPbDur
                    )
                )
            }

            // Reset setup states and turn off tracker service
            _activePlanIndexUnderTracking.value = null
            stopTrackingDirect(context)
        }
    }

    // Action Rescheduler: spread remaining distance into upcoming remaining days
    fun rescheduleMissedRunDistribute(plan: DynamicPlan) {
        viewModelScope.launch {
            val goal = repository.getLatestWeeklyGoalDirect() ?: return@launch
            val plans = repository.getDynamicPlansDirect(goal.startWeekTimestamp)
            
            // Mark the selected plan as skipped
            val updatedDay = plan.copy(isSkipped = true)
            repository.updateDynamicPlan(updatedDay)

            // Collect active upcoming runs
            val remainingPlans = plans.filter { 
                it.runDayIndex != plan.runDayIndex && !it.isCompleted && !it.isSkipped 
            }

            if (remainingPlans.isNotEmpty()) {
                val distributed = AdaptationAlgorithm.distributeRemainderIntoUpcomingRuns(
                    missedDistance = plan.scheduledDistance,
                    upcomingPlans = remainingPlans
                )
                distributed.forEach { repository.updateDynamicPlan(it) }
            } else {
                // If there are no upcoming active runs in the week, automatically append/extend week instead to save consistency
                val extended = AdaptationAlgorithm.extendWeekWithAdditionalRun(
                    missedDistance = plan.scheduledDistance,
                    existingPlans = plans.map { if (it.runDayIndex == plan.runDayIndex) updatedDay else it }
                )
                repository.deleteDynamicPlansForWeek(goal.startWeekTimestamp)
                repository.insertDynamicPlans(extended)
            }
        }
    }

    // Action Rescheduler: extends current week by adding a brand new run day
    fun rescheduleMissedRunExtend(plan: DynamicPlan) {
        viewModelScope.launch {
            val goal = repository.getLatestWeeklyGoalDirect() ?: return@launch
            val plans = repository.getDynamicPlansDirect(goal.startWeekTimestamp)

            // Mark missed run as skipped
            val updatedDay = plan.copy(isSkipped = true)
            repository.updateDynamicPlan(updatedDay)

            val updatedFullList = plans.map { if (it.runDayIndex == plan.runDayIndex) updatedDay else it }

            // Apply extension
            val extended = AdaptationAlgorithm.extendWeekWithAdditionalRun(
                missedDistance = plan.scheduledDistance,
                existingPlans = updatedFullList
            )

            repository.deleteDynamicPlansForWeek(goal.startWeekTimestamp)
            repository.insertDynamicPlans(extended)
        }
    }

    // Set up custom goal setup. Implements the safe "10% rule" validation
    fun createNewWeeklyGoal(targetDistance: Double, plannedDaysCount: Int): Boolean {
        // Clear safety warnings
        _safetyWarningMessage.value = null

        // Run validation against 10% rule rule
        val lastMileage = latestWeeklyGoal.value?.targetDistance ?: 20.0
        val isSafe = AdaptationAlgorithm.isGoalProgressionSafe(targetDistance, lastMileage)
        
        if (!isSafe) {
            val safeLimit = AdaptationAlgorithm.calculateMaxSafeWeeklyMileage(lastMileage)
            _safetyWarningMessage.value = "⚠️ Safety Check: This selection increases your weekly mileage by more than 10% (Limit: $safeLimit km). Increments too large increase knee & shin splint strain."
            return false
        }

        viewModelScope.launch {
            // Generate starting Monday timestamp
            val cal = Calendar.getInstance()
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            val startTime = cal.timeInMillis

            val goal = WeeklyGoal(
                startWeekTimestamp = startTime,
                targetDistance = targetDistance,
                targetDurationMinutes = (targetDistance * 6.0).toInt(), // estimate 6 mins/km
                plannedDays = plannedDaysCount,
                isClosed = false
            )
            repository.insertWeeklyGoal(goal)

            // Re-create sub plans split evenly
            repository.deleteDynamicPlansForWeek(startTime)
            val basePart = targetDistance / plannedDaysCount
            val subPlans = (0 until plannedDaysCount).map { idx ->
                DynamicPlan(
                    startWeekTimestamp = startTime,
                    runDayIndex = idx,
                    scheduledDistance = Math.round(basePart * 10.0) / 10.0,
                    originalScheduledDistance = Math.round(basePart * 10.0) / 10.0,
                    isCompleted = false
                )
            }
            repository.insertDynamicPlans(subPlans)
        }
        return true
    }

    // Force create even if safety warning triggers (respect user final choices)
    fun forceCreateNewWeeklyGoal(targetDistance: Double, plannedDaysCount: Int) {
        viewModelScope.launch {
            val cal = Calendar.getInstance()
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            val startTime = cal.timeInMillis

            val goal = WeeklyGoal(
                startWeekTimestamp = startTime,
                targetDistance = targetDistance,
                targetDurationMinutes = (targetDistance * 6).toInt(),
                plannedDays = plannedDaysCount,
                isClosed = false
            )
            repository.insertWeeklyGoal(goal)

            repository.deleteDynamicPlansForWeek(startTime)
            val basePart = targetDistance / plannedDaysCount
            val subPlans = (0 until plannedDaysCount).map { idx ->
                DynamicPlan(
                    startWeekTimestamp = startTime,
                    runDayIndex = idx,
                    scheduledDistance = Math.round(basePart * 10.0) / 10.0,
                    originalScheduledDistance = Math.round(basePart * 10.0) / 10.0,
                    isCompleted = false
                )
            }
            repository.insertDynamicPlans(subPlans)
            _safetyWarningMessage.value = null
        }
    }

    fun dismissSafetyWarning() {
        _safetyWarningMessage.value = null
    }

    // Helper for active run simulations to show pacer in action
    private val _simulatedRunActive = MutableStateFlow(false)
    val simulatedRunActive = _simulatedRunActive.asStateFlow()
    
    // Simulate GPS pacing updates
    private val simHandler = Handler(Looper.getMainLooper())
    private val simRunnable = object : Runnable {
        override fun run() {
            if (_simulatedRunActive.value && isTracking.value) {
                // Simulate running at ~5:00 / km (approximately 3.3 meters per second)
                // Add 3.3 meters = 0.0033 km every second
                val currentDist = RunningService.distanceKmFlow.value
                val gpsUpdates = RunningService.routeCoordinatesFlow.value.toMutableList()
                
                // Set fake coordinate movement increment
                val lastCoord = gpsUpdates.lastOrNull() ?: Pair(37.7749, -122.4194)
                val newLat = lastCoord.first + 0.00003
                val newLng = lastCoord.second + 0.00003
                
                // Safely update static state flows
                try {
                    val fieldDist = RunningService::class.java.getDeclaredField("totalDistanceKm")
                    fieldDist.isAccessible = true
                    val currentVal = fieldDist.get(null) as Double
                    fieldDist.set(null, currentVal + 0.0033)
                    
                    val flowDistField = RunningService::class.java.getDeclaredField("_distanceKmFlow")
                    flowDistField.isAccessible = true
                    val flowDist = flowDistField.get(null) as MutableStateFlow<Double>
                    flowDist.value = currentVal + 0.0033

                    val flowCoords = RunningService::class.java.getDeclaredField("_routeCoordinatesFlow")
                    flowCoords.isAccessible = true
                    val flowCoordsVal = flowCoords.get(null) as MutableStateFlow<List<Pair<Double, Double>>>
                    gpsUpdates.add(Pair(newLat, newLng))
                    flowCoordsVal.value = gpsUpdates
                } catch (e: Exception) {
                    // fallback
                }
                
                simHandler.postDelayed(this, 1000)
            }
        }
    }

    fun toggleSimulation(active: Boolean) {
        _simulatedRunActive.value = active
        if (active) {
            simHandler.post(simRunnable)
        } else {
            simHandler.removeCallbacks(simRunnable)
        }
    }

    override fun onCleared() {
        simHandler.removeCallbacks(simRunnable)
        super.onCleared()
    }
}

class RunningViewModelFactory(private val repository: RunningRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(RunningViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return RunningViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
