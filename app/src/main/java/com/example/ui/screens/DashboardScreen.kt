package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SentimentSatisfied
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.window.Dialog
import com.example.data.model.DynamicPlan
import com.example.data.model.RunSession
import com.example.data.model.WeeklyGoal
import com.example.ui.theme.CardOutline
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ElectricTeal
import com.example.ui.theme.OnVoltBlack
import com.example.ui.theme.PremiumRuby
import com.example.ui.theme.SoftTextGrey
import com.example.ui.theme.VoltGreen
import com.example.ui.theme.WarmGold
import com.example.ui.viewmodel.RunningViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: RunningViewModel,
    onNavigateToActiveRun: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val latestGoal by viewModel.latestWeeklyGoal.collectAsState()
    val plans by viewModel.activeWeeklyPlans.collectAsState()
    val runs by viewModel.allRunSessions.collectAsState()
    val safetyWarning by viewModel.safetyWarningMessage.collectAsState()

    var showSetupDialog by remember { mutableStateOf(false) }
    var showReadinessDialog by remember { mutableStateOf(false) }
    var selectedPlanToRun by remember { mutableStateOf<DynamicPlan?>(null) }
    var selectedPlanToReschedule by remember { mutableStateOf<DynamicPlan?>(null) }

    // Dynamic stats Calculations
    val totalGoalKm = latestGoal?.targetDistance ?: 25.0
    val completedKm = plans.filter { it.isCompleted }.sumOf { it.scheduledDistance }
    val progressFraction = if (totalGoalKm > 0) (completedKm / totalGoalKm).toFloat().coerceIn(0f, 1f) else 0f
    
    val totalGoalMin = latestGoal?.targetDurationMinutes ?: 150
    val completedMin = runs.sumOf { it.durationSeconds } / 60

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // App header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "DAILY MOMENTUM",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = SoftTextGrey
                    )
                    Text(
                        text = "PACEFLEX",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp,
                            color = VoltGreen
                        )
                    )
                }

                IconButton(
                    onClick = { showSetupDialog = true },
                    modifier = Modifier
                        .size(46.dp)
                        .background(Color(0xFFD1E8D7), CircleShape)
                        .border(2.dp, Color.White, CircleShape)
                        .testTag("configure_goals_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Configure Goals",
                        tint = VoltGreen
                    )
                }
            }
        }

        // Progression Banner
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("weekly_progress_card")
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Flexible Weekly Target",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = CrispWhite
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = WarmGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Week Progress",
                                style = MaterialTheme.typography.bodySmall,
                                color = SoftTextGrey
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Progress Arc Indicator
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .background(Color(0xFFDCE5DE), RoundedCornerShape(6.dp))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progressFraction)
                                .fillMaxHeight()
                                .background(
                                    color = VoltGreen,
                                    shape = RoundedCornerShape(6.dp)
                                )
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = String.format("%.1f / %.0f km", completedKm, totalGoalKm),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Black,
                                color = VoltGreen
                            )
                            Text(
                                text = "Distance Completed",
                                style = MaterialTheme.typography.labelSmall,
                                color = SoftTextGrey
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            val percent = (progressFraction * 100).toInt()
                            Text(
                                text = "$percent%",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Black,
                                color = ElectricTeal
                            )
                            Text(
                                text = "Flexible Completion",
                                style = MaterialTheme.typography.labelSmall,
                                color = SoftTextGrey
                            )
                        }
                    }
                }
            }
        }

        // Dynamic Plans Header
        item {
            Text(
                text = "Training Plan (Self-Chosen Days)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = CrispWhite
            )
        }

        // List of Planned Dynamic Days
        if (plans.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.FitnessCenter,
                            contentDescription = null,
                            tint = SoftTextGrey,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No active training plan set.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CrispWhite
                        )
                        Text(
                            text = "Click the pencil icon above to configure your weekly goal and target runs.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SoftTextGrey,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(plans) { plan ->
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (plan.isCompleted) Color(0xFFE8F3EB)
                        else if (plan.isSkipped) Color(0xFFFCEEE7)
                        else MaterialTheme.colorScheme.surface
                    ),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (plan.isCompleted) Color(0xFFDCE5DE)
                        else if (plan.isSkipped) Color(0xFFF4DDCC)
                        else MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(
                                            color = if (plan.isCompleted) Color(0xFFD1E8D7)
                                            else if (plan.isSkipped) Color(0xFFFFDBCB)
                                            else Color(0xFFEEF2ED),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (plan.isCompleted) Icons.Default.CheckCircle
                                        else if (plan.isSkipped) Icons.Default.Cancel
                                        else Icons.Default.DirectionsRun,
                                        contentDescription = null,
                                        tint = if (plan.isCompleted) VoltGreen
                                        else if (plan.isSkipped) PremiumRuby
                                        else VoltGreen,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Session #${plan.runDayIndex + 1}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = CrispWhite
                                    )
                                    Text(
                                        text = if (plan.isCompleted) "Completed Jog Session"
                                        else if (plan.isSkipped) "Rescheduled / Skipped"
                                        else "Spread Focus target",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SoftTextGrey
                                    )
                                }
                            }

                            Text(
                                text = String.format("%.1f km", plan.scheduledDistance),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black,
                                color = VoltGreen
                            )
                        }

                        // Options if session is editable (Planned day)
                        if (!plan.isCompleted && !plan.isSkipped) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Divider(color = MaterialTheme.colorScheme.surfaceVariant, thickness = 0.5.dp)
                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Start Run
                                Button(
                                    onClick = {
                                        selectedPlanToRun = plan
                                        viewModel.prepareRunSetup(plan)
                                        showReadinessDialog = true
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = VoltGreen),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1.5f)
                                        .height(40.dp)
                                        .testTag("start_session_${plan.runDayIndex}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        tint = OnVoltBlack,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Start Run", color = OnVoltBlack, fontWeight = FontWeight.Bold)
                                }

                                // Skip / Reschedule trigger
                                Button(
                                    onClick = { selectedPlanToReschedule = plan },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF1F5F2)),
                                    border = BorderStroke(1.dp, CardOutline),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                        .testTag("skip_session_${plan.runDayIndex}")
                                ) {
                                    Text("Skip / Reschedule", color = SoftTextGrey, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Resilience Insight Banner
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFCEEE7)),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, Color(0xFFF4DDCC)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(Color(0xFFFFDBCB), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("⚡", fontSize = 18.sp)
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Anti-Frustration Guarantee",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF311300)
                        )
                        Text(
                            text = "Missed runs never fail you here. We redistribute distances without colored metrics to keep you smiling.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF52443C)
                        )
                    }
                }
            }
        }

        // Long-term journal insights
        item {
            Text(
                text = "Mental & Physical Health Dashboard",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = CrispWhite
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Healing,
                            contentDescription = null,
                            tint = PremiumRuby,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Aesthetic Feedback Journal Data",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = CrispWhite
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (runs.isEmpty()) {
                        Text(
                            text = "No recorded runs yet! Completed activities generate local bio-mechanical trend insights.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SoftTextGrey,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp)
                        )
                    } else {
                        // Gather pain metrics
                        var shinPainCount = 0
                        var kneePainCount = 0
                        var anklePainCount = 0
                        var totalRuns = runs.size

                        runs.forEach { run ->
                            if (run.painPoints.contains("Shins", ignoreCase = true)) shinPainCount++
                            if (run.painPoints.contains("Knees", ignoreCase = true)) kneePainCount++
                            if (run.painPoints.contains("Ankles", ignoreCase = true)) anklePainCount++
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Mood Trend Insights:", style = MaterialTheme.typography.bodySmall, color = SoftTextGrey)
                                Text("Excellent Consistency ⚡", style = MaterialTheme.typography.bodySmall, color = VoltGreen, fontWeight = FontWeight.Bold)
                            }

                            Divider(color = MaterialTheme.colorScheme.surfaceVariant, thickness = 0.5.dp)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Shin Tension Ratio", style = MaterialTheme.typography.bodyMedium, color = CrispWhite)
                                Text("$shinPainCount / $totalRuns Runs", style = MaterialTheme.typography.bodySmall, color = if (shinPainCount > 0) PremiumRuby else VoltGreen)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Knee Fatigue Record", style = MaterialTheme.typography.bodyMedium, color = CrispWhite)
                                Text("$kneePainCount / $totalRuns Runs", style = MaterialTheme.typography.bodySmall, color = if (kneePainCount > 0) PremiumRuby else VoltGreen)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Ankle Alignment", style = MaterialTheme.typography.bodyMedium, color = CrispWhite)
                                Text("$anklePainCount / $totalRuns Runs", style = MaterialTheme.typography.bodySmall, color = if (anklePainCount > 0) PremiumRuby else VoltGreen)
                            }
                            
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            // Advice generator
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFF1F5F2), RoundedCornerShape(14.dp))
                                    .padding(8.dp)
                            ) {
                                Text(
                                    text = "💡 Advice: We noticed you feel most energized and pain-free under recovery levels. We successfully recommended scaling down targets on tired mornings to keep legs happy.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SoftTextGrey
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // 1. DIALOG: Goal Configuration Dialog
    if (showSetupDialog) {
        Dialog(onDismissRequest = { showSetupDialog = false; viewModel.dismissSafetyWarning() }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
                    .testTag("configure_goals_dialog")
            ) {
                var distanceInput by remember { mutableStateOf(totalGoalKm.toString()) }
                var daysInput by remember { mutableStateOf((latestGoal?.plannedDays ?: 3).toString()) }

                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Customize Flexible Plan",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = VoltGreen
                    )

                    Text(
                        text = "Instead of hard rigid calendars, PaceFlex gives you total flexibility to reach your goal across chosen days.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftTextGrey
                    )

                    OutlinedTextField(
                        value = distanceInput,
                        onValueChange = { distanceInput = it },
                        label = { Text("Weekly Distance (km)", color = SoftTextGrey) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = VoltGreen,
                            unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant,
                            focusedTextColor = CrispWhite,
                            unfocusedTextColor = CrispWhite
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("goal_distance_field")
                    )

                    OutlinedTextField(
                        value = daysInput,
                        onValueChange = { daysInput = it },
                        label = { Text("Runs per Week (Recommended: 3-5)", color = SoftTextGrey) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = VoltGreen,
                            unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant,
                            focusedTextColor = CrispWhite,
                            unfocusedTextColor = CrispWhite
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("goal_days_field")
                    )

                    // Display Safety Warning if triggered
                    AnimatedVisibility(
                        visible = safetyWarning != null,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .background(Color(0xFFFCEEE7), RoundedCornerShape(14.dp))
                                .border(1.dp, Color(0xFFF4DDCC), RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = safetyWarning ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF311300),
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Button(
                                    onClick = { viewModel.dismissSafetyWarning() },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
                                ) {
                                    Text("Back", color = CrispWhite, fontSize = 11.sp)
                                }
                                Button(
                                    onClick = {
                                        val dist = distanceInput.toDoubleOrNull() ?: 25.0
                                        val days = daysInput.toIntOrNull() ?: 3
                                        viewModel.forceCreateNewWeeklyGoal(dist, days)
                                        showSetupDialog = false
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = PremiumRuby)
                                ) {
                                    Text("Override & Save", color = CrispWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    if (safetyWarning == null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { showSetupDialog = false },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Cancel", color = SoftTextGrey)
                            }
                            Button(
                                onClick = {
                                    val dist = distanceInput.toDoubleOrNull() ?: 25.0
                                    val days = daysInput.toIntOrNull() ?: 3
                                    val success = viewModel.createNewWeeklyGoal(dist, days)
                                    if (success) {
                                        showSetupDialog = false
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = VoltGreen),
                                modifier = Modifier.weight(1f).testTag("save_goals_btn")
                            ) {
                                Text("Generate Goal", color = OnVoltBlack, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    // 2. DIALOG: Pre-Run Readiness Dialog (Anti-Injury Auto-scaling engine)
    if (showReadinessDialog && selectedPlanToRun != null) {
        val targetDistBeforeRun by viewModel.targetDistanceForActiveRun.collectAsState()
        val originalDistBeforeRun by viewModel.originalTargetDistance.collectAsState()
        val currentReadiness by viewModel.readinessSelected.collectAsState()

        Dialog(onDismissRequest = { showReadinessDialog = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp)
                    .testTag("readiness_dialog")
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Pre-Run Readiness Check",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = VoltGreen,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "How does your body feel today? We scale the target automatically to protect knees and shins.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftTextGrey,
                        textAlign = TextAlign.Center
                    )

                    // 1. Excellent Chip Choice
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                color = if (currentReadiness == "Excellent") Color(0xFFE8F3EB) else Color(0xFFEEF2ED),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .border(
                                width = 1.dp,
                                color = if (currentReadiness == "Excellent") VoltGreen else Color.Transparent,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { viewModel.updatePreRunReadiness("Excellent") }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = (currentReadiness == "Excellent"),
                            onClick = { viewModel.updatePreRunReadiness("Excellent") },
                            colors = RadioButtonDefaults.colors(selectedColor = VoltGreen)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Excellent ⚡", fontWeight = FontWeight.Bold, color = CrispWhite)
                            Text("Energized! Keep full pace target.", fontSize = 11.sp, color = SoftTextGrey)
                        }
                    }

                    // 2. Tired Chip Choice
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                color = if (currentReadiness == "Tired") Color(0xFFFFF9E6) else Color(0xFFEEF2ED),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .border(
                                width = 1.dp,
                                color = if (currentReadiness == "Tired") WarmGold else Color.Transparent,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { viewModel.updatePreRunReadiness("Tired") }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = (currentReadiness == "Tired"),
                            onClick = { viewModel.updatePreRunReadiness("Tired") },
                            colors = RadioButtonDefaults.colors(selectedColor = WarmGold)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Tired 😴", fontWeight = FontWeight.Bold, color = CrispWhite)
                            Text("Scale down distance to 80% (Recovery).", fontSize = 11.sp, color = SoftTextGrey)
                        }
                    }

                    // 3. Sore Check Choice
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                color = if (currentReadiness == "Sore") Color(0xFFFCEEE7) else Color(0xFFEEF2ED),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .border(
                                width = 1.dp,
                                color = if (currentReadiness == "Sore") PremiumRuby else Color.Transparent,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { viewModel.updatePreRunReadiness("Sore") }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = (currentReadiness == "Sore"),
                            onClick = { viewModel.updatePreRunReadiness("Sore") },
                            colors = RadioButtonDefaults.colors(selectedColor = PremiumRuby)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Sore / Pain 🤒", fontWeight = FontWeight.Bold, color = CrispWhite)
                            Text("Defensive scale to 60% (Injury protection).", fontSize = 11.sp, color = SoftTextGrey)
                        }
                    }

                    // Scaled target display
                    AnimatedVisibility(visible = true) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFF1F5F2), RoundedCornerShape(20.dp))
                                .padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Auto-Adjusted Recommendation", fontSize = 11.sp, color = SoftTextGrey)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = String.format("%.1f km", originalDistBeforeRun),
                                    style = MaterialTheme.typography.bodyMedium.copy(color = SoftTextGrey),
                                    textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Default.TrendingUp,
                                    contentDescription = null,
                                    tint = VoltGreen,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = String.format("%.1f km", targetDistBeforeRun),
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        color = VoltGreen
                                    )
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = { showReadinessDialog = false },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancel", color = SoftTextGrey)
                        }
                        Button(
                            onClick = {
                                showReadinessDialog = false
                                viewModel.startRun(context)
                                onNavigateToActiveRun()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = VoltGreen),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1.5f).testTag("confirm_and_launch_run")
                        ) {
                            Text("Launch Track", color = OnVoltBlack, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    // 3. DIALOG: Reschedule Selection Dialog
    if (selectedPlanToReschedule != null) {
        val activeReschedulePlan = selectedPlanToReschedule!!

        Dialog(onDismissRequest = { selectedPlanToReschedule = null }) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp)
                    .testTag("reschedule_selector_dialog")
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Auto-Reschedule Workout",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = VoltGreen
                    )

                    Text(
                        text = "Life happens! Select how PaceFlex should adjust remaining runs. Your training remains stress-free and aligned.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftTextGrey
                    )

                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Option A: Distribute Remaining Distance
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F3EB)),
                            border = BorderStroke(1.dp, Color(0xFFDCE5DE)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.rescheduleMissedRunDistribute(activeReschedulePlan)
                                    selectedPlanToReschedule = null
                                }
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("Distribute Remaining Distance", fontWeight = FontWeight.Bold, color = CrispWhite)
                                Text("Spreads the missed ${activeReschedulePlan.scheduledDistance}km evenly across all upcoming days remaining this week.", fontSize = 11.sp, color = SoftTextGrey)
                            }
                        }

                        // Option B: Extend current week plan
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFCEEE7)),
                            border = BorderStroke(1.dp, Color(0xFFF4DDCC)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.rescheduleMissedRunExtend(activeReschedulePlan)
                                    selectedPlanToReschedule = null
                                }
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("Extend Week Plan", fontWeight = FontWeight.Bold, color = CrispWhite)
                                Text("Appends a brand new running session to this week to track the missed mileage without modifying existing targets.", fontSize = 11.sp, color = SoftTextGrey)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Button(
                            onClick = { selectedPlanToReschedule = null },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
                        ) {
                            Text("Cancel", color = SoftTextGrey)
                        }
                    }
                }
            }
        }
    }
}
