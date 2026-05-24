package com.example.ui.screens

import android.speech.tts.TextToSpeech
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.ui.draw.scale
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberMarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.CameraUpdateFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ElectricTeal
import com.example.ui.theme.OnVoltBlack
import com.example.ui.theme.PremiumRuby
import com.example.ui.theme.SoftTextGrey
import com.example.ui.theme.VoltGreen
import com.example.ui.viewmodel.RunningViewModel
import java.util.Locale

@Composable
fun ActiveRunScreen(
    viewModel: RunningViewModel,
    onNavigateToJournal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isTracking by viewModel.isTracking.collectAsState()
    val distance by viewModel.trackedDistance.collectAsState()
    val durationSeconds by viewModel.trackedDurationSeconds.collectAsState()
    val paceSeconds by viewModel.currentPaceSeconds.collectAsState()
    val cadence by viewModel.currentCadence.collectAsState()
    val simulationsActive by viewModel.simulatedRunActive.collectAsState()
    val profile by viewModel.userPerformance.collectAsState()
    val routeCoordinates by viewModel.routeCoordinates.collectAsState()

    // Setup Text to Speech for auditory coaching
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    var ttsReady by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
            }
        }
        ttsEngine = tts
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    // Pacer calculation details:
    // User historical baseline is e.g. 5:06 pace = 306 seconds per km
    val baselinePace = profile?.baselinePaceSeconds ?: 306 
    
    // Expected distance coverage at baseline pace for elapsed time
    val expectedDistanceKm = if (baselinePace > 0) durationSeconds.toDouble() / baselinePace.toDouble() else 0.0
    val distanceDiffMeters = ((distance - expectedDistanceKm) * 1000.0).toInt()

    // Decide ghost runner verbal cue
    val spacingMeters = Math.abs(distanceDiffMeters)
    val coachMessage = when {
        durationSeconds < 10 -> "Adaptive run tracking initialized. Take a comfortable pace and listen to your body."
        distanceDiffMeters > 5 -> "You are doing great! You are $spacingMeters meters ahead of your target pace, maintain this rhythm."
        distanceDiffMeters < -5 -> "Ghost runner is pulling away. You are lagging behind by $spacingMeters meters, push a bit on the next straight."
        else -> "Perfect pacing! You are neck and neck with your personal best. Stay focused on breathing."
    }

    // Read audio coaching queues every 30 seconds
    LaunchedEffect(durationSeconds) {
        if (durationSeconds > 0 && durationSeconds % 20L == 0L && ttsReady) {
            ttsEngine?.setLanguage(Locale.US)
            ttsEngine?.speak(coachMessage, TextToSpeech.QUEUE_FLUSH, null, "PacerCue")
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Tracker Title Header
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "ACTIVE RUN TRACKER",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = SoftTextGrey
                )
                Text(
                    text = if (isTracking) "Tracking live" else "Activity paused",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isTracking) VoltGreen else PremiumRuby
                )
            }

            // Simulated GPS jog toggler
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(20.dp))
                    .border(0.5.dp, MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(20.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text("Sim Run", fontSize = 10.sp, color = CrispWhite, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.width(6.dp))
                Switch(
                    checked = simulationsActive,
                    onCheckedChange = { viewModel.toggleSimulation(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = VoltGreen,
                        checkedTrackColor = Color(0xFF1B3B1E),
                        uncheckedThumbColor = SoftTextGrey,
                        uncheckedTrackColor = Color(0xFF232529)
                    ),
                    modifier = Modifier.scale(0.81f).testTag("sim_run_switch")
                )
            }
        }

        // 1. STATS WORKSPACE: Huge Elapsed Timer
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth().height(180.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(14.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Time Clock
                val hours = durationSeconds / 3600
                val mins = (durationSeconds % 3600) / 60
                val secs = durationSeconds % 60
                val timerString = String.format("%02d:%02d:%02d", hours, mins, secs)

                Text(
                    text = timerString,
                    fontSize = 44.sp,
                    fontWeight = FontWeight.Black,
                    color = CrispWhite,
                    letterSpacing = 1.sp,
                    modifier = Modifier.testTag("active_timer")
                )
                Text(
                    text = "ELAPSED WORKOUT TIME",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = SoftTextGrey
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Distance, Pace & Cadence Panel
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Distance Column
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = String.format("%.2f", distance),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = VoltGreen,
                            modifier = Modifier.testTag("active_distance")
                        )
                        Text("DISTANCE (KM)", fontSize = 10.sp, color = SoftTextGrey, fontWeight = FontWeight.Bold)
                    }

                    // Pace Column
                    val minutesPace = paceSeconds / 60
                    val secondsPace = paceSeconds % 60
                    val paceString = if (paceSeconds > 0) String.format("%d:%02d", minutesPace, secondsPace) else "--:--"

                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = paceString,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = ElectricTeal
                        )
                        Text("PACE (/KM)", fontSize = 10.sp, color = SoftTextGrey, fontWeight = FontWeight.Bold)
                    }

                    // Cadence Column
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = cadence.toString(),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = CrispWhite
                        )
                        Text("CADENCE (SPM)", fontSize = 10.sp, color = SoftTextGrey, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // --- Live Route Map & Telemetry Dashboard Tabs ---
        var activeTab by remember { mutableStateOf(1) } // Default to 1 (GPS Live Map)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                .border(1.dp, MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val tabs = listOf("🏁 PACER TRACK", "🗺️ GPS LIVE MAP", "⚡ NEON TRACE")
            tabs.forEachIndexed { index, title ->
                val isSelected = activeTab == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(
                            color = if (isSelected) VoltGreen else Color.Transparent,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable { activeTab = index }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) OnVoltBlack else SoftTextGrey
                    )
                }
            }
        }

        // Active Tab Screen Panel
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
        ) {
            when (activeTab) {
                0 -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxSize().testTag("virtual_pacer_container")
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "VIRTUAL PACER TRACKING (GHOST RUNNER)",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = SoftTextGrey
                            )

                            Spacer(modifier = Modifier.height(20.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(34.dp)
                                    .background(Color(0xFFEEF2ED), RoundedCornerShape(17.dp))
                                    .padding(horizontal = 12.dp)
                            ) {
                                val normalizedFraction = ((distanceDiffMeters + 50f) / 100f).coerceIn(0f, 1f)

                                Box(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(16.dp)
                                        .background(Color.White, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("G", fontSize = 9.sp, color = Color.Black, fontWeight = FontWeight.Bold)
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(normalizedFraction)
                                        .fillMaxHeight(),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .background(VoltGreen, CircleShape)
                                            .border(1.dp, Color.Black, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DirectionsRun,
                                            contentDescription = null,
                                            tint = OnVoltBlack,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(24.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val comparisonText = when {
                                    distanceDiffMeters > 0 -> "Ahead of Personal Best"
                                    distanceDiffMeters < 0 -> "Lagging Behind Personal Best"
                                    else -> "Neck-and-Neck"
                                }
                                val comparisonColor = when {
                                    distanceDiffMeters > 0 -> VoltGreen
                                    distanceDiffMeters < 0 -> PremiumRuby
                                    else -> CrispWhite
                                }

                                Text(comparisonText, fontSize = 12.sp, color = comparisonColor, fontWeight = FontWeight.Bold)
                                
                                Text(
                                    text = "${Math.abs(distanceDiffMeters)} meters",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Black,
                                    color = comparisonColor
                                )
                            }
                        }
                    }
                }
                1 -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "LIVE GPS ROUTE PATH (SATELLITE SYNC)",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SoftTextGrey
                                )
                                Text(
                                    text = if (routeCoordinates.isEmpty()) "Awaiting GPS coordinates..." else "${routeCoordinates.size} logs",
                                    fontSize = 10.sp,
                                    color = VoltGreen,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            
                            val latLngPoints = remember(routeCoordinates) {
                                routeCoordinates.map { LatLng(it.first, it.second) }
                            }

                            val cameraPositionState = rememberCameraPositionState {
                                val defaultLatLng = if (latLngPoints.isNotEmpty()) latLngPoints.last() else LatLng(37.7749, -122.4194)
                                position = CameraPosition.fromLatLngZoom(defaultLatLng, 15f)
                            }

                            LaunchedEffect(latLngPoints.lastOrNull()) {
                                latLngPoints.lastOrNull()?.let { lastPoint ->
                                    cameraPositionState.animate(
                                        CameraUpdateFactory.newLatLng(lastPoint)
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFFEEF2ED)),
                                contentAlignment = Alignment.Center
                            ) {
                                GoogleMap(
                                    modifier = Modifier.fillMaxSize(),
                                    cameraPositionState = cameraPositionState,
                                    properties = MapProperties(isMyLocationEnabled = false),
                                    uiSettings = MapUiSettings(
                                        zoomControlsEnabled = true,
                                        myLocationButtonEnabled = false,
                                        compassEnabled = true
                                    )
                                ) {
                                    if (latLngPoints.isNotEmpty()) {
                                        Marker(
                                            state = rememberMarkerState(position = latLngPoints.first()),
                                            title = "Start Point"
                                        )

                                        Polyline(
                                            points = latLngPoints,
                                            color = VoltGreen,
                                            width = 10f
                                        )

                                        Marker(
                                            state = rememberMarkerState(position = latLngPoints.last()),
                                            title = "Live Position"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "CYBERPUNK NEON GRID TRACE RADAR",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = SoftTextGrey,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF0F1115))
                                    .border(1.dp, Color(0xFF1F222B), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (routeCoordinates.isEmpty()) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DirectionsRun,
                                            contentDescription = null,
                                            tint = SoftTextGrey,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text("Neon trace system active", color = SoftTextGrey, fontSize = 11.sp)
                                        Text("Waiting for GPS data feed...", color = ElectricTeal, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    Canvas(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                                        val width = size.width
                                        val height = size.height

                                        val gridLines = 4
                                        for (i in 1..gridLines) {
                                            val x = (width / (gridLines + 1)) * i
                                            val y = (height / (gridLines + 1)) * i
                                            drawLine(
                                                color = Color(0xFF1E222B),
                                                start = androidx.compose.ui.geometry.Offset(x, 0f),
                                                end = androidx.compose.ui.geometry.Offset(x, height),
                                                strokeWidth = 1f
                                            )
                                            drawLine(
                                                color = Color(0xFF1E222B),
                                                start = androidx.compose.ui.geometry.Offset(0f, y),
                                                end = androidx.compose.ui.geometry.Offset(width, y),
                                                strokeWidth = 1f
                                            )
                                        }

                                        val lats = routeCoordinates.map { it.first }
                                        val lngs = routeCoordinates.map { it.second }
                                        val minLat = lats.minOrNull() ?: 0.0
                                        val maxLat = lats.maxOrNull() ?: 0.0
                                        val minLng = lngs.minOrNull() ?: 0.0
                                        val maxLng = lngs.maxOrNull() ?: 0.0

                                        val rangeLat = if (maxLat - minLat == 0.0) 1.0 else maxLat - minLat
                                        val rangeLng = if (maxLng - minLng == 0.0) 1.0 else maxLng - minLng

                                        val points = routeCoordinates.map { (lat, lng) ->
                                            val x = (((lng - minLng) / rangeLng) * (width - 32f) + 16f).toFloat()
                                            val y = (height - (((lat - minLat) / rangeLat) * (height - 32f) + 16f)).toFloat()
                                            androidx.compose.ui.geometry.Offset(x, y)
                                        }

                                        if (points.size > 1) {
                                            for (i in 0 until points.size - 1) {
                                                drawLine(
                                                    brush = Brush.linearGradient(
                                                        colors = listOf(ElectricTeal, VoltGreen)
                                                    ),
                                                    start = points[i],
                                                    end = points[i + 1],
                                                    strokeWidth = 6f,
                                                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                                                )
                                            }
                                        }

                                        drawCircle(
                                            color = Color(0xFFFF5252),
                                            radius = 8f,
                                            center = points.first()
                                        )

                                        val currentPoint = points.last()
                                        drawCircle(
                                            color = VoltGreen,
                                            radius = 12f,
                                            center = currentPoint
                                        )
                                        drawCircle(
                                            color = VoltGreen.copy(alpha = 0.4f),
                                            radius = 24f,
                                            center = currentPoint
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }


        // 3. COACHING CUE BOX: Real-time visual narration bubble
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F3EB)),
            border = BorderStroke(1.dp, Color(0xFFDCE5DE)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.VolumeUp,
                    contentDescription = null,
                    tint = VoltGreen,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = coachMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = SoftTextGrey,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 4. ACTION CONTROLS: Pause, Resume, Stop
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isTracking) {
                // Pause Action button
                Button(
                    onClick = { viewModel.pauseRun(context) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEEF2ED)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("pause_run_btn")
                ) {
                    Icon(imageVector = Icons.Default.Pause, contentDescription = "Pause", tint = VoltGreen)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Pause Run", color = VoltGreen, fontWeight = FontWeight.Bold)
                }
            } else {
                // Resume Action button
                Button(
                    onClick = { viewModel.startRun(context) },
                    colors = ButtonDefaults.buttonColors(containerColor = VoltGreen),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("resume_run_btn")
                ) {
                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = "Resume", tint = OnVoltBlack)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Resume Run", color = OnVoltBlack, fontWeight = FontWeight.Bold)
                }
            }

            // Stop/Complete Action Button (Hold, or double tap to click is popular, but direct tap works)
            Button(
                onClick = {
                    viewModel.toggleSimulation(false)
                    onNavigateToJournal()
                },
                colors = ButtonDefaults.buttonColors(containerColor = PremiumRuby),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("stop_run_btn")
            ) {
                Icon(imageVector = Icons.Default.Stop, contentDescription = "Stop", tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Complete Run", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}
