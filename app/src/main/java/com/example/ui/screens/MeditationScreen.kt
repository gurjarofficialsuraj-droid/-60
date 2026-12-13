package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.system.ActiveTimerKind
import com.example.system.TimerForegroundService
import com.example.ui.components.Life60Card
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyElevated
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.TextIce
import com.example.ui.theme.TextSlate
import com.example.ui.viewmodel.Life60UiState
import kotlinx.coroutines.delay

private data class MeditationProgram(
    val title: String,
    val subtitle: String,
    val guidance: String,
    val recommendedMinutes: Int
)

private val BEGINNER_PROGRAMS = listOf(
    MeditationProgram(
        title = "श्वास जागरूकता (Breathing Awareness)",
        subtitle = "3-5 मिनट • शुरुआती शांति",
        guidance = "सीधे बैठें। 4 सेकंड नाक से गहरी साँस अंदर लें, 2 सेकंड रुकें और 6 सेकंड में धीरे छोड़ें। मन भटके तो फिर साँस पर लौट आएं।",
        recommendedMinutes = 3
    ),
    MeditationProgram(
        title = "सचेतन एकाग्रता (Mindfulness Focus)",
        subtitle = "5 मिनट • पढ़ाई से पहले फोकस",
        guidance = "आँखें बंद करके वर्तमान क्षण पर ध्यान दें। विचारों को बिना पकड़े बादलों की तरह गुजरने दें और अपनी एकाग्रता मजबूत करें।",
        recommendedMinutes = 5
    ),
    MeditationProgram(
        title = "शरीर विश्राम (Body Relaxation)",
        subtitle = "5-10 मिनट • तनाव व थकान मुक्ति",
        guidance = "पैर के अंगूठे से सिर तक हर अंग को धीरे-धीरे ढीला छोड़ें। कंधे, जबड़ा और आँखों के आसपास का तनाव साँस छोड़ते हुए मुक्त करें।",
        recommendedMinutes = 5
    )
)

@Composable
fun MeditationScreen(
    uiState: Life60UiState,
    onStartMeditation: (String, Int) -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onStopTimer: () -> Unit,
    onSaveSession: (String, Int, Int, String) -> Unit
) {
    var selectedProgramIdx by rememberSaveable { mutableIntStateOf(0) }
    var selectedMinutes by rememberSaveable { mutableIntStateOf(3) }
    var selectedMood by rememberSaveable { mutableStateOf("शांत") }
    var breathPhaseText by remember { mutableStateOf("गहरी साँस अंदर लें...") }

    val selectedProgram = BEGINNER_PROGRAMS[selectedProgramIdx]
    val timer = uiState.timerState
    val isMeditationActive = timer.isRunning && timer.kind == ActiveTimerKind.MEDITATION

    // Breathing rhythm guidance loop while active
    LaunchedEffect(isMeditationActive, timer.isPaused) {
        if (isMeditationActive && !timer.isPaused) {
            while (true) {
                breathPhaseText = "धीरे से साँस अंदर लें (4 सेकंड)..."
                delay(4000L)
                breathPhaseText = "आराम से रोकें (2 सेकंड)..."
                delay(2000L)
                breathPhaseText = "धीरे-धीरे साँस बाहर छोड़ें (6 सेकंड)..."
                delay(6000L)
            }
        } else {
            breathPhaseText = "शुरू करने के लिए तैयार — आराम से बैठें"
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "breath_circle")
    val breathScale by infiniteTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath_scale"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(Modifier.height(6.dp)) }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(155.dp)
                    .clip(RoundedCornerShape(20.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_meditation_calm_1797158916132),
                    contentDescription = "ध्यान शांति बैनर",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp),
                    color = NavyDeep.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text("शुरुआती ध्यान कार्यक्रम 🧘", style = MaterialTheme.typography.titleMedium, color = CyanGlow)
                        Text("3 से 5 मिनट से शुरुआत • तनाव मुक्ति व गहरी एकाग्रता", style = MaterialTheme.typography.bodySmall, color = TextIce)
                    }
                }
            }
        }

        // Guided Breathing Circle + Active Timer
        item {
            Life60Card(borderColor = CyanGlow.copy(alpha = 0.55f)) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(selectedProgram.title, style = MaterialTheme.typography.titleMedium, color = CyanGlow)
                    Spacer(Modifier.height(12.dp))

                    Box(
                        modifier = Modifier.size(168.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val activeScale = if (isMeditationActive && !timer.isPaused) breathScale else 0.78f
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val maxRadius = size.minDimension / 2f
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(CyanGlow.copy(alpha = 0.35f), IndigoAccent.copy(alpha = 0.08f))
                                ),
                                radius = maxRadius * activeScale
                            )
                            drawCircle(
                                color = CyanGlow.copy(alpha = 0.65f),
                                radius = maxRadius * activeScale * 0.68f,
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4f)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (isMeditationActive) {
                                    TimerForegroundService.formatSeconds(timer.remainingSeconds)
                                } else {
                                    String.format("%02d:00", selectedMinutes)
                                },
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextIce
                            )
                            Text(
                                text = if (isMeditationActive) "सक्रिय" else "तैयार",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanGlow
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = breathPhaseText,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextIce
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = selectedProgram.guidance,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSlate
                    )
                    Spacer(Modifier.height(14.dp))

                    if (!isMeditationActive) {
                        Text("अवधि चुनें (आरामदायक शुरुआत 3-5 मिनट):", style = MaterialTheme.typography.labelMedium, color = TextSlate)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(3, 5, 7, 10).forEach { mins ->
                                FilterChip(
                                    selected = selectedMinutes == mins,
                                    onClick = { selectedMinutes = mins },
                                    label = { Text("$mins मि") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ElectricBlue,
                                        selectedLabelColor = TextIce
                                    )
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { onStartMeditation(selectedProgram.title, selectedMinutes) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("start_meditation_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("ध्यान शुरू करें ($selectedMinutes मिनट)")
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = if (timer.isPaused) onResumeTimer else onPauseTimer,
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                            ) {
                                Icon(if (timer.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text(if (timer.isPaused) "जारी रखें" else "रोकें")
                            }
                            Button(
                                onClick = {
                                    onSaveSession(
                                        selectedProgram.title,
                                        selectedMinutes,
                                        timer.elapsedSeconds.coerceAtLeast(60),
                                        selectedMood
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk, contentColor = NavyDeep)
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("पूर्ण व सहेजें")
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(onClick = onStopTimer, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.Stop, contentDescription = null, tint = RoseAlert)
                            Spacer(Modifier.width(6.dp))
                            Text("रद्द करें", color = RoseAlert)
                        }
                    }
                }
            }
        }

        // Program selector
        item {
            Text("अभ्यास चुनें", style = MaterialTheme.typography.titleMedium, color = TextIce)
        }

        items(BEGINNER_PROGRAMS.indices.toList()) { idx ->
            val prog = BEGINNER_PROGRAMS[idx]
            val selected = idx == selectedProgramIdx
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = if (selected) NavyElevated else MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, if (selected) CyanGlow else NavyBorder),
                onClick = {
                    selectedProgramIdx = idx
                    selectedMinutes = prog.recommendedMinutes
                }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.SelfImprovement, contentDescription = null, tint = if (selected) CyanGlow else TextSlate)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(prog.title, style = MaterialTheme.typography.titleSmall, color = TextIce)
                        Text(prog.subtitle, style = MaterialTheme.typography.bodySmall, color = TextSlate)
                    }
                }
            }
        }

        // Mood after meditation + History
        item {
            Life60Card {
                Text("सत्र के बाद कैसा महसूस हुआ?", style = MaterialTheme.typography.titleSmall, color = TextIce)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("शांत", "एकाग्र", "हल्का", "ताज़ा").forEach { mood ->
                        FilterChip(
                            selected = selectedMood == mood,
                            onClick = { selectedMood = mood },
                            label = { Text(mood) }
                        )
                    }
                }
            }
        }

        item {
            Life60Card {
                Text("ध्यान सत्र इतिहास (${uiState.meditationSessions.size})", style = MaterialTheme.typography.titleMedium, color = TextIce)
                Spacer(Modifier.height(8.dp))
                if (uiState.meditationSessions.isEmpty()) {
                    Text(
                        text = "अभी तक कोई ध्यान सत्र दर्ज नहीं है। आज सिर्फ 3 मिनट से शुरुआत करें!",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSlate
                    )
                } else {
                    uiState.meditationSessions.take(8).forEach { sess ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sess.techniqueName, style = MaterialTheme.typography.bodyMedium, color = TextIce)
                                Text("अनुभव: ${sess.moodAfter}", style = MaterialTheme.typography.bodySmall, color = TextSlate)
                            }
                            Text(
                                text = "${(sess.actualSeconds / 60).coerceAtLeast(1)} मिनट ✓",
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldOk
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}
