package com.example.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.sqrt

class RunningService : Service(), SensorEventListener {

    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.Main + serviceJob)

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var notificationManager: NotificationManager
    private var sensorManager: SensorManager? = null
    private var accelerometer: Sensor? = null

    // For keeping track of run duration
    private var isTracking = false
    private var secondsElapsed = 0L
    private val handler = Handler(Looper.getMainLooper())
    private val timerRunnable = object : Runnable {
        override fun run() {
            if (isTracking) {
                secondsElapsed++
                _durationSecondsFlow.value = secondsElapsed
                _currentPaceFlow.value = calculatePace()
                
                // Accelerometer Dead Reckoning Fallback logic:
                // If last GPS is older than 6s, and we detect active cadence steps,
                // we fill gaps with step-based estimates
                val currentTime = System.currentTimeMillis()
                if (currentTime - lastGpsTime > 6000 && lastStepCountSinceGps > 0) {
                    val estimatedDistanceDelta = lastStepCountSinceGps * AVERAGE_STRIDE_LENGTH_METERS / 1000.0
                    totalDistanceKm += estimatedDistanceDelta
                    _distanceKmFlow.value = totalDistanceKm
                    lastStepCountSinceGps = 0 // consume
                    Log.d("RunningService", "GPS signal gap detected. Interpolated $estimatedDistanceDelta km using accelerometer.")
                }
                
                updateCounterNotification()
                handler.postDelayed(this, 1000)
            }
        }
    }

    // Accelerometer variables for cadence and path smoothing
    private var lastAccelerationMagnitudes = DoubleArray(5) { 9.8 } // gravity baseline
    private var magnitudeIndex = 0
    private var filterSumM = 9.8 * 5
    private var isPeak = false
    private var stepCount = 0
    private var lastGpsTime = 0L
    private var lastStepCountSinceGps = 0
    private var totalDistanceKm = 0.0
    private var gpsCoordinatesList = mutableListOf<String>() // serialized lat,lng list

    private lateinit var locationCallback: LocationCallback
    private var previousLocation: Location? = null

    companion object {
        const val CHANNEL_ID = "paceflex_tracking_channel"
        const val NOTIFICATION_ID = 8801
        
        const val ACTION_START = "ACTION_START_TRACKING"
        const val ACTION_PAUSE = "ACTION_PAUSE_TRACKING"
        const val ACTION_STOP = "ACTION_STOP_TRACKING"
        
        const val AVERAGE_STRIDE_LENGTH_METERS = 0.85 // cadence estimator

        // Live Service States
        private val _isTrackingFlow = MutableStateFlow(false)
        val isTrackingFlow = _isTrackingFlow.asStateFlow()

        private val _distanceKmFlow = MutableStateFlow(0.0)
        val distanceKmFlow = _distanceKmFlow.asStateFlow()

        private val _durationSecondsFlow = MutableStateFlow(0L)
        val durationSecondsFlow = _durationSecondsFlow.asStateFlow()

        private val _currentPaceFlow = MutableStateFlow(0) // Seconds per km
        val currentPaceFlow = _currentPaceFlow.asStateFlow()

        private val _currentCadenceFlow = MutableStateFlow(0) // Steps per min
        val currentCadenceFlow = _currentCadenceFlow.asStateFlow()

        private val _routeCoordinatesFlow = MutableStateFlow<List<Pair<Double, Double>>>(emptyList())
        val routeCoordinatesFlow = _routeCoordinatesFlow.asStateFlow()
    }

    override fun onCreate() {
        super.onCreate()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        
        createNotificationChannel()
        setupLocationCallback()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        when (action) {
            ACTION_START -> startTrackingService()
            ACTION_PAUSE -> pauseTrackingService()
            ACTION_STOP -> stopTrackingService()
        }
        return START_STICKY
    }

    private fun startTrackingService() {
        if (isTracking) return
        isTracking = true
        _isTrackingFlow.value = true
        
        // Reset counters if initial setup
        if (secondsElapsed == 0L) {
            totalDistanceKm = 0.0
            stepCount = 0
            _distanceKmFlow.value = 0.0
            _durationSecondsFlow.value = 0L
            _currentCadenceFlow.value = 0
            _routeCoordinatesFlow.value = emptyList()
            gpsCoordinatesList.clear()
            previousLocation = null
        }

        lastGpsTime = System.currentTimeMillis()
        lastStepCountSinceGps = 0

        // Start Foreground Banner
        startForeground(NOTIFICATION_ID, buildNotification())
        
        // Register Accelerometer
        accelerometer?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }

        // Start GPS
        requestLocationUpdates()

        // Start Timer
        handler.post(timerRunnable)
    }

    private fun pauseTrackingService() {
        isTracking = false
        _isTrackingFlow.value = false
        handler.removeCallbacks(timerRunnable)
        sensorManager?.unregisterListener(this)
        stopLocationUpdates()
        updateCounterNotification("[PAUSED] Active Running State")
    }

    private fun stopTrackingService() {
        isTracking = false
        _isTrackingFlow.value = false
        handler.removeCallbacks(timerRunnable)
        sensorManager?.unregisterListener(this)
        stopLocationUpdates()
        
        // Reset flows
        secondsElapsed = 0L
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    @SuppressLint("MissingPermission")
    private fun requestLocationUpdates() {
        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 2000L).apply {
            setMinUpdateIntervalMillis(1000L)
            setWaitForAccurateLocation(true)
        }.build()

        try {
            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback,
                Looper.getMainLooper()
            )
        } catch (unlikely: SecurityException) {
            Log.e("RunningService", "No Permissions. Unable to request updates: $unlikely")
        }
    }

    private fun stopLocationUpdates() {
        fusedLocationClient.removeLocationUpdates(locationCallback)
    }

    private fun setupLocationCallback() {
        locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                super.onLocationResult(result)
                if (!isTracking) return
                
                val location = result.lastLocation ?: return
                
                // Accelerometer sync reset
                lastGpsTime = System.currentTimeMillis()
                lastStepCountSinceGps = 0

                if (previousLocation != null) {
                    val distanceDelta = previousLocation!!.distanceTo(location) // in meters
                    
                    // Filter outlier jumps (Speed > 36km/h or 10m/s is unrealistic for runs)
                    val speed = distanceDelta / 2.0 // roughly 2 seconds sampling
                    if (speed < 10.0 && distanceDelta > 1.2) {
                        totalDistanceKm += (distanceDelta / 1000.0)
                        _distanceKmFlow.value = totalDistanceKm
                        
                        // Append to route coordinates
                        val updatedList = _routeCoordinatesFlow.value.toMutableList()
                        updatedList.add(Pair(location.latitude, location.longitude))
                        _routeCoordinatesFlow.value = updatedList
                        
                        previousLocation = location
                    }
                } else {
                    previousLocation = location
                    val updatedList = _routeCoordinatesFlow.value.toMutableList()
                    updatedList.add(Pair(location.latitude, location.longitude))
                    _routeCoordinatesFlow.value = updatedList
                }
            }
        }
    }

    private fun calculatePace(): Int {
        if (totalDistanceKm <= 0) return 0
        return (secondsElapsed / totalDistanceKm).toInt() // seconds per km
    }

    // Accelerometer Sensor Processing (Cadence & Movement Dead-Reckoning)
    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || event.sensor.type != Sensor.TYPE_ACCELEROMETER) return
        
        val x = event.values[0].toDouble()
        val y = event.values[1].toDouble()
        val z = event.values[2].toDouble()
        
        // Acceleration Magnitude
        val rawMagnitude = sqrt(x*x + y*y + z*z)
        
        // Rolling average filter for 5 values to remove high frequency jitter
        filterSumM -= lastAccelerationMagnitudes[magnitudeIndex]
        lastAccelerationMagnitudes[magnitudeIndex] = rawMagnitude
        filterSumM += rawMagnitude
        magnitudeIndex = (magnitudeIndex + 1) % 5
        
        val filteredMagnitude = filterSumM / 5.0
        
        // Detect simple acceleration peak above dynamic running threshold
        val threshold = 11.8 // baseline gravity (~9.8) + dynamic step offset (2.0)
        if (filteredMagnitude > threshold) {
            if (!isPeak) {
                stepCount++
                lastStepCountSinceGps++
                isPeak = true
                
                // Cadence = steps per minute estimate (based on last step signals)
                // Average over duration
                if (secondsElapsed > 2) {
                    val c = ((stepCount.toDouble() / secondsElapsed.toDouble()) * 60.0).toInt()
                    _currentCadenceFlow.value = c.coerceIn(50, 220)
                }
            }
        } else if (filteredMagnitude < 9.5) {
            isPeak = false
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // No-op
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "PaceFlex Tracking Active",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows real-time status of your active adaptive run."
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            121,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("PaceFlex Active Tracking")
            .setContentText("Adaptive Goal Journey Started...")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    private fun updateCounterNotification(textOverride: String? = null) {
        val distanceStr = String.format("%.2f km", totalDistanceKm)
        val minutes = secondsElapsed / 60
        val seconds = secondsElapsed % 60
        val durationStr = String.format("%02d:%02d", minutes, seconds)
        
        val paceMin = (calculatePace() / 60)
        val paceSec = (calculatePace() % 60)
        val paceStr = if (calculatePace() > 0) String.format("%d:%02d/km", paceMin, paceSec) else "--:--/km"

        val contentText = textOverride ?: "Tracked: $distanceStr  |  Time: $durationStr  |  Pace: $paceStr"

        val launchIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            121,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Active PaceFlex Goal")
            .setContentText(contentText)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setSilent(true) // prevent constant alert noises while running
            .build()

        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        stopTrackingService()
        serviceJob.cancel()
        super.onDestroy()
    }
}
