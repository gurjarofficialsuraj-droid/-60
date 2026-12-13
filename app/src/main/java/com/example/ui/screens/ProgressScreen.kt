package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.SubjectType
import com.example.system.ScreenTimeManager
import com.example.ui.components.Life60Card
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyElevated
import com.example.ui.theme.NavySurface
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.TextIce
import com.example.ui.theme.TextSlate
import com.example.ui.theme.accentColor
import com.example.ui.viewmodel.Life60UiState
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun ProgressScreen(
    uiState: Life60UiState,
    onRefreshScreenTime: () -> Unit,
    onSaveManualScreenTime: (Int, Int, Int, String) -> Unit
) {
    var selectedSubTab by rememberSaveable { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = selectedSubTab,
            containerColor = NavySurface,
            contentColor = CyanGlow
        ) {
            Tab(selected = selectedSubTab == 0, onClick = { selectedSubTab = 0 }, text = { Text("प्रगति रिपोर्ट") })
            Tab(selected = selectedSubTab == 1, onClick = { selectedSubTab = 1 }, text = { Text("60-दिन कैलेंडर") })
            Tab(selected = selectedSubTab == 2, onClick = { selectedSubTab = 2 }, text = { Text("स्क्रीन-टाइम") })
        }

        when (selectedSubTab) {
            0 -> AnalyticsReportTab(uiState)
            1 -> SixtyDayCalendarTab(uiState)
            2 -> ScreenTimeDashboardTab(
                uiState = uiState,
                onRefresh = onRefreshScreenTime,
                onSaveManual = onSaveManualScreenTime
            )
        }
    }
}

@Composable
private fun AnalyticsReportTab(uiState: Life60UiState) {
    val totalTopics = uiState.topics.size
    val completedTopics = uiState.topics.count { it.isCompleted }
    val studyPct = if (totalTopics > 0) (completedTopics * 100f / totalTopics).roundToInt() else 0

    val daysElapsed = uiState.currentDayNumber.coerceAtLeast(1)
    val workoutDays = uiState.workoutLogs.filter { it.userConfirmedComplete }.map { it.epochDay }.distinct().size
    val meditationDays = uiState.meditationSessions.map { it.epochDay }.distinct().size

    val todayEpoch = LocalDate.now().toEpochDay()
    val weekStart = todayEpoch - 6
    val weeklyStudyMins = uiState.studySessions.filter { it.epochDay >= weekStart }.sumOf { it.durationSeconds } / 60
    val weeklyMeditationMins = uiState.meditationSessions.filter { it.epochDay >= weekStart }.sumOf { it.actualSeconds } / 60
    val weeklyWorkouts = uiState.workoutLogs.filter { it.epochDay >= weekStart && it.userConfirmedComplete }.size

    // Calculate real good habit streak
    val habitCompletedDays = uiState.habitLogs.filter { it.status == "COMPLETED" }.map { it.epochDay }.toSet()
    var habitStreak = 0
    for (offset in 0..59) {
        if ((todayEpoch - offset) in habitCompletedDays) habitStreak++ else if (offset > 0) break
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(Modifier.height(6.dp)) }

        item {
            Life60Card(borderColor = CyanGlow.copy(alpha = 0.5f)) {
                Text("वास्तविक 60-दिन प्रगति विश्लेषण", style = MaterialTheme.typography.titleMedium, color = CyanGlow)
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MetricPill("अध्ययन पूर्ण", "$studyPct%", "$completedTopics/$totalTopics टॉपिक")
                    MetricPill("व्यायाम निरंतरता", "${(workoutDays * 100 / daysElapsed)}%", "$workoutDays/$daysElapsed दिन")
                    MetricPill("ध्यान निरंतरता", "${(meditationDays * 100 / daysElapsed)}%", "$meditationDays/$daysElapsed दिन")
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "वर्तमान आदत स्ट्रीक: $habitStreak दिन  •  समीक्षा दर्ज: ${uiState.dailyReviews.size} दिन",
                    style = MaterialTheme.typography.bodySmall,
                    color = EmeraldOk
                )
            }
        }

        // Subject-wise real progress
        item {
            Life60Card {
                Text("विषय-वार वास्तविक प्रगति", style = MaterialTheme.typography.titleMedium, color = TextIce)
                Spacer(Modifier.height(10.dp))
                if (totalTopics == 0) {
                    Text(
                        text = "अभी तक कोई पाठ्यक्रम टॉपिक नहीं जुड़ा है। अध्ययन टैब में पाठ्यक्रम जोड़ने के बाद यहाँ सटीक प्रगति दिखेगी।",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSlate
                    )
                } else {
                    SubjectType.entries.forEach { subj ->
                        val list = uiState.topics.filter { it.subjectKey == subj.key }
                        val done = list.count { it.isCompleted }
                        val ratio = if (list.isNotEmpty()) done.toFloat() / list.size else 0f
                        Column(modifier = Modifier.padding(vertical = 5.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${subj.emoji} ${subj.hindiName}", style = MaterialTheme.typography.bodySmall, color = TextIce)
                                Text(
                                    text = if (list.isEmpty()) "0 टॉपिक" else "$done/${list.size} (${(ratio * 100).roundToInt()}%)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSlate
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = subj.accentColor(),
                                trackColor = NavyElevated
                            )
                        }
                    }
                }
            }
        }

        // Weekly report
        item {
            Life60Card {
                Text("पिछले 7 दिनों की साप्ताहिक रिपोर्ट", style = MaterialTheme.typography.titleMedium, color = TextIce)
                Spacer(Modifier.height(8.dp))
                ReportLine("अध्ययन समय", "$weeklyStudyMins मिनट")
                ReportLine("व्यायाम सत्र", "$weeklyWorkouts बार")
                ReportLine("ध्यान समय", "$weeklyMeditationMins मिनट")
                ReportLine("दैनिक समीक्षा", "${uiState.dailyReviews.count { it.epochDay >= weekStart }} दिन")
            }
        }

        // Screen time trends
        item {
            Life60Card {
                Text("स्क्रीन-टाइम और स्क्रॉलिंग रुझान", style = MaterialTheme.typography.titleMedium, color = TextIce)
                Spacer(Modifier.height(8.dp))
                if (uiState.screenTimeLogs.isEmpty() && !uiState.screenTimeReport.hasUsagePermission) {
                    Text(
                        text = "अभी कोई स्क्रीन-टाइम डेटा दर्ज नहीं है। 'स्क्रीन-टाइम' टैब में अनुमति दें या दैनिक लॉग दर्ज करें।",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSlate
                    )
                } else {
                    uiState.screenTimeLogs.take(7).forEach { log ->
                        val date = LocalDate.ofEpochDay(log.epochDay)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${date.dayOfMonth}/${date.monthValue}", style = MaterialTheme.typography.bodySmall, color = TextSlate)
                            Text(
                                text = "कुल: ${log.manualTotalMinutes} मि  |  स्क्रॉलिंग: ${log.manualScrollingMinutes} मि (लक्ष्य ${log.goalMinutes} मि)",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (log.manualScrollingMinutes <= log.goalMinutes) EmeraldOk else AmberWarn
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun MetricPill(label: String, value: String, sub: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = CyanGlow, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextIce)
        Text(sub, style = MaterialTheme.typography.labelSmall, color = TextSlate)
    }
}

@Composable
private fun ReportLine(title: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, style = MaterialTheme.typography.bodyMedium, color = TextSlate)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = CyanGlow, fontWeight = FontWeight.SemiBold)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SixtyDayCalendarTab(uiState: Life60UiState) {
    val startEpoch = (uiState.profile?.challengeStartEpochDay ?: 0L).let {
        if (it > 0L) it else LocalDate.now().toEpochDay()
    }
    var selectedDay by rememberSaveable { mutableIntStateOf(uiState.currentDayNumber) }
    val selectedEpoch = startEpoch + (selectedDay - 1)

    val dayWorkouts = uiState.workoutLogs.count { it.epochDay == selectedEpoch && it.userConfirmedComplete }
    val dayMeditations = uiState.meditationSessions.count { it.epochDay == selectedEpoch }
    val dayStudyMins = uiState.studySessions.filter { it.epochDay == selectedEpoch }.sumOf { it.durationSeconds } / 60
    val dayHabitsDone = uiState.habitLogs.count { it.epochDay == selectedEpoch && it.status == "COMPLETED" }
    val dayReview = uiState.dailyReviews.firstOrNull { it.epochDay == selectedEpoch }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(Modifier.height(6.dp)) }

        item {
            Life60Card {
                Text("60-दिवसीय यात्रा कैलेंडर", style = MaterialTheme.typography.titleMedium, color = TextIce)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "किसी भी दिन पर टैप करके उस दिन का वास्तविक विवरण देखें।",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSlate
                )
                Spacer(Modifier.height(12.dp))
                FlowRow(
                    maxItemsInEachRow = 6,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    (1..60).forEach { day ->
                        val epoch = startEpoch + (day - 1)
                        val hasActivity = uiState.workoutLogs.any { it.epochDay == epoch && it.userConfirmedComplete } ||
                            uiState.meditationSessions.any { it.epochDay == epoch } ||
                            uiState.studySessions.any { it.epochDay == epoch } ||
                            uiState.habitLogs.any { it.epochDay == epoch && it.status == "COMPLETED" }
                        val isCurrent = day == uiState.currentDayNumber
                        val isSelected = day == selectedDay

                        val bg = when {
                            isSelected -> ElectricBlue
                            hasActivity -> EmeraldOk.copy(alpha = 0.28f)
                            day < uiState.currentDayNumber -> NavyElevated
                            else -> NavyDeep
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(bg)
                                .clickable { selectedDay = day },
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                color = androidx.compose.ui.graphics.Color.Transparent,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(
                                    width = if (isCurrent) 1.5.dp else 1.dp,
                                    color = if (isCurrent) CyanGlow else NavyBorder
                                ),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "$day",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isSelected) TextIce else if (hasActivity) EmeraldOk else TextSlate
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Life60Card(borderColor = CyanGlow.copy(alpha = 0.5f)) {
                val date = LocalDate.ofEpochDay(selectedEpoch)
                Text("दिन $selectedDay / 60 (${date.dayOfMonth}/${date.monthValue}/${date.year})", style = MaterialTheme.typography.titleMedium, color = CyanGlow)
                Spacer(Modifier.height(8.dp))
                ReportLine("अध्ययन समय", "$dayStudyMins मिनट")
                ReportLine("व्यायाम पूर्ण", if (dayWorkouts > 0) "हाँ ✓" else "नहीं")
                ReportLine("ध्यान सत्र", "$dayMeditations बार")
                ReportLine("पूर्ण आदतें", "$dayHabitsDone")
                if (dayReview != null) {
                    Spacer(Modifier.height(6.dp))
                    Text("दैनिक समीक्षा नोट: ${dayReview.tomorrowImprovement}", style = MaterialTheme.typography.bodySmall, color = EmeraldOk)
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun ScreenTimeDashboardTab(
    uiState: Life60UiState,
    onRefresh: () -> Unit,
    onSaveManual: (Int, Int, Int, String) -> Unit
) {
    val context = LocalContext.current
    val report = uiState.screenTimeReport
    val todayEpoch = LocalDate.now().toEpochDay()
    val todayManual = uiState.screenTimeLogs.firstOrNull { it.epochDay == todayEpoch }
    val scrollGoal = uiState.profile?.dailyScrollGoalMinutes ?: 45

    var manualTotalText by remember(todayManual) { mutableStateOf((todayManual?.manualTotalMinutes ?: 0).toString()) }
    var manualScrollText by remember(todayManual) { mutableStateOf((todayManual?.manualScrollingMinutes ?: 0).toString()) }
    var goalText by remember(scrollGoal) { mutableStateOf(scrollGoal.toString()) }
    var noteText by remember(todayManual) { mutableStateOf(todayManual?.note ?: "") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(Modifier.height(6.dp)) }

        item {
            Life60Card(borderColor = if (report.hasUsagePermission) EmeraldOk.copy(alpha = 0.5f) else AmberWarn.copy(alpha = 0.6f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = CyanGlow)
                        Spacer(Modifier.width(8.dp))
                        Text("स्क्रीन-टाइम जागरूकता", style = MaterialTheme.typography.titleMedium, color = TextIce)
                    }
                    OutlinedButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, contentDescription = "रिफ्रेश", modifier = Modifier.size(16.dp))
                    }
                }
                Spacer(Modifier.height(8.dp))

                if (!report.hasUsagePermission) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = AmberWarn, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "अन्य ऐप्स का वास्तविक उपयोग समय देखने के लिए Android 'Usage Access' अनुमति आवश्यक है। बिना अनुमति के LIFE 60 कोई नकली डेटा नहीं दिखाता। आप चाहें तो अनुमति दें या नीचे मैनुअल ट्रैकर का उपयोग करें।",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSlate
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { ScreenTimeManager.openUsageAccessSettings(context) },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                        modifier = Modifier.testTag("open_usage_access_btn")
                    ) {
                        Text("Usage Access अनुमति दें")
                    }
                } else {
                    Text(
                        text = "आज कुल स्क्रीन-टाइम: ${report.todayTotalMinutes} मिनट  •  कल: ${report.yesterdayTotalMinutes} मिनट",
                        style = MaterialTheme.typography.titleSmall,
                        color = CyanGlow
                    )
                    Spacer(Modifier.height(6.dp))
                    val diff = report.todayTotalMinutes - report.yesterdayTotalMinutes
                    Text(
                        text = if (diff <= 0) "कल से ${-diff} मिनट कम — बढ़िया नियंत्रण!" else "कल से $diff मिनट अधिक — स्क्रॉलिंग थोड़ा कम करें।",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (diff <= 0) EmeraldOk else AmberWarn
                    )
                }
            }
        }

        if (report.hasUsagePermission) {
            item {
                Life60Card {
                    Text("ऐप के अनुसार उपयोग (आज)", style = MaterialTheme.typography.titleMedium, color = TextIce)
                    Spacer(Modifier.height(8.dp))
                    if (report.topApps.isEmpty()) {
                        Text("आज अभी तक कोई ऐप उपयोग डेटा उपलब्ध नहीं है।", style = MaterialTheme.typography.bodySmall, color = TextSlate)
                    } else {
                        val maxMins = report.topApps.maxOf { it.minutesUsed }.coerceAtLeast(1)
                        report.topApps.forEach { appEntry ->
                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(appEntry.appName, style = MaterialTheme.typography.bodySmall, color = TextIce)
                                    Text("${appEntry.minutesUsed} मिनट", style = MaterialTheme.typography.labelSmall, color = CyanGlow)
                                }
                                Spacer(Modifier.height(3.dp))
                                LinearProgressIndicator(
                                    progress = { appEntry.minutesUsed.toFloat() / maxMins },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = ElectricBlue,
                                    trackColor = NavyElevated
                                )
                            }
                        }
                    }
                }
            }
        }

        // Manual screen time tracking fallback / goal setting
        item {
            Life60Card {
                Text("मैनुअल स्क्रीन-टाइम व स्क्रॉलिंग लक्ष्य", style = MaterialTheme.typography.titleMedium, color = TextIce)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "अनुमति न होने पर या अपने स्क्रॉलिंग लक्ष्य पर नज़र रखने के लिए दैनिक समय दर्ज करें।",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSlate
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = manualTotalText,
                    onValueChange = { manualTotalText = it.filter { c -> c.isDigit() }.take(4) },
                    label = { Text("आज का कुल मोबाइल समय (मिनट)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = manualScrollText,
                    onValueChange = { manualScrollText = it.filter { c -> c.isDigit() }.take(4) },
                    label = { Text("रील्स / स्क्रॉलिंग में बिताया समय (मिनट)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = goalText,
                    onValueChange = { goalText = it.filter { c -> c.isDigit() }.take(4) },
                    label = { Text("दैनिक स्क्रॉलिंग सीमा लक्ष्य (मिनट)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("ध्यान भटकाव टिप्पणी") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        onSaveManual(
                            manualTotalText.toIntOrNull() ?: 0,
                            manualScrollText.toIntOrNull() ?: 0,
                            goalText.toIntOrNull() ?: 45,
                            noteText
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                ) {
                    Text("स्क्रीन-टाइम सहेजें")
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}
