package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PostRunJournalScreen(
    viewModel: RunningViewModel,
    onNavigateBackToDashboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val distance by viewModel.trackedDistance.collectAsState()
    val durationSeconds by viewModel.trackedDurationSeconds.collectAsState()
    val paceSeconds by viewModel.currentPaceSeconds.collectAsState()

    var selectedMood by remember { mutableStateOf("⚡ Energized") }
    var selectedPainPoints by remember { mutableStateOf(setOf<String>()) }

    val moodOptions = listOf(
        "⚡ Energized",
        "😀 Relaxed",
        "😴 Tired",
        "🤢 Exhausted",
        "🤕 Sore"
    )

    val painOptions = listOf(
        "None",
        "Shins",
        "Knees",
        "Ankles",
        "Quads",
        "Lower Back"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Congratulations Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(Color(0xFFD1E8D7), RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = VoltGreen,
                    modifier = Modifier.size(36.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "AWESOME JOG!",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
                color = VoltGreen
            )
            Text(
                text = "PaceFlex successfully recorded your activity.",
                style = MaterialTheme.typography.bodySmall,
                color = SoftTextGrey,
                textAlign = TextAlign.Center
            )
        }

        // Summary Metric Display
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = String.format("%.2f", distance),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = CrispWhite
                    )
                    Text("DISTANCE (KM)", fontSize = 10.sp, color = SoftTextGrey, fontWeight = FontWeight.Bold)
                }

                val mins = durationSeconds / 60
                val secs = durationSeconds % 60
                val timeStr = String.format("%02d:%02d", mins, secs)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = timeStr,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = CrispWhite
                    )
                    Text("DURATION", fontSize = 10.sp, color = SoftTextGrey, fontWeight = FontWeight.Bold)
                }

                val minP = paceSeconds / 60
                val secP = paceSeconds % 60
                val paceStr = if (paceSeconds > 0) String.format("%0d:%02d", minP, secP) else "--:--"
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = paceStr,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = CrispWhite
                    )
                    Text("PACE (/KM)", fontSize = 10.sp, color = SoftTextGrey, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Section A: Psychological feedback
        Text(
            text = "Mental State: How do you feel emotionally?",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = CrispWhite
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            moodOptions.forEach { mood ->
                val isSelected = (selectedMood == mood)
                Box(
                    modifier = Modifier
                        .background(
                            color = if (isSelected) Color(0xFFE8F3EB) else MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .border(
                            width = 1.dp,
                            color = if (isSelected) VoltGreen else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { selectedMood = mood }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .testTag("mood_option_${mood.replace(" ", "_")}")
                ) {
                    Text(text = mood, fontWeight = FontWeight.SemiBold, color = if (isSelected) VoltGreen else CrispWhite)
                }
            }
        }

        // Section B: Bio-Mechanical feedback (Pain point targets)
        Text(
            text = "Physical Feedback: Any shin/knee splint discomfort?",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = CrispWhite
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            painOptions.forEach { pain ->
                val isSelected = selectedPainPoints.contains(pain)
                Box(
                    modifier = Modifier
                        .background(
                            color = if (isSelected) {
                                if (pain == "None") Color(0xFFE8F3EB) else Color(0xFFFCEEE7)
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            shape = RoundedCornerShape(12.dp)
                        )
                        .border(
                            width = 1.dp,
                            color = if (isSelected) {
                                if (pain == "None") VoltGreen else PremiumRuby
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable {
                            if (pain == "None") {
                                selectedPainPoints = setOf("None")
                            } else {
                                var updated = selectedPainPoints.minus("None").toMutableSet()
                                if (isSelected) {
                                    updated.remove(pain)
                                } else {
                                    updated.add(pain)
                                }
                                selectedPainPoints = updated
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .testTag("pain_option_${pain.replace(" ", "_")}")
                ) {
                    Text(
                        text = pain,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isSelected) {
                            if (pain == "None") VoltGreen else PremiumRuby
                        } else {
                            CrispWhite
                        }
                    )
                }
            }
        }

        // Warning or Advice Dynamic Callout
        if (selectedPainPoints.any { it != "None" && it.isNotEmpty() }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFCEEE7)),
                border = BorderStroke(1.dp, Color(0xFFF4DDCC)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = PremiumRuby,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Take care of your legs! Consistent pain signals trigger our injury-prevision engine. We will scale down next sessions until your tissues recover.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF311300),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Save Button
        Button(
            onClick = {
                val painString = selectedPainPoints.joinToString(", ")
                viewModel.completeAndSaveRun(context, selectedMood, painString)
                onNavigateBackToDashboard()
            },
            colors = ButtonDefaults.buttonColors(containerColor = VoltGreen),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("save_journal_btn")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text("Save & Sync Session", color = OnVoltBlack, fontWeight = FontWeight.Black)
                Spacer(modifier = Modifier.width(6.dp))
                Icon(imageVector = Icons.Default.ChevronRight, contentDescription = null, tint = OnVoltBlack)
            }
        }
    }
}
