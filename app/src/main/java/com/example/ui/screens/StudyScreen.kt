package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.SubjectType
import com.example.data.local.SyllabusTopicEntity
import com.example.data.local.UploadedDocumentEntity
import com.example.system.ActiveTimerKind
import com.example.system.TimerForegroundService
import com.example.ui.components.Life60Card
import com.example.ui.components.PdfInAppViewerDialog
import com.example.ui.components.SubjectChip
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudyScreen(
    uiState: Life60UiState,
    onUploadPdf: (Uri, SubjectType, String) -> Unit,
    onParsePastedText: (String, SubjectType) -> Unit,
    onConfirmParsedTopics: (List<SyllabusTopicEntity>) -> Unit,
    onDismissParsed: () -> Unit,
    onAddManualTopic: (SubjectType, String, String, String, Int, String, String) -> Unit,
    onUpdateTopic: (SyllabusTopicEntity) -> Unit,
    onDeleteTopic: (SyllabusTopicEntity) -> Unit,
    onDeleteDoc: (UploadedDocumentEntity) -> Unit,
    onToggleCompleted: (SyllabusTopicEntity) -> Unit,
    onToggleRevised: (SyllabusTopicEntity) -> Unit,
    onTogglePractice: (SyllabusTopicEntity) -> Unit,
    onSaveNotes: (SyllabusTopicEntity, String) -> Unit,
    onStartTimer: (SyllabusTopicEntity) -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onStopAndSaveTimer: (SyllabusTopicEntity, String) -> Unit,
    onRescheduleMissed: () -> Unit
) {
    var selectedSubTab by rememberSaveable { mutableIntStateOf(0) }
    var selectedSubject by rememberSaveable { mutableStateOf(SubjectType.PHYSICS) }
    var filterSubject by rememberSaveable { mutableStateOf<SubjectType?>(null) }
    var selectedScheduleDay by rememberSaveable { mutableIntStateOf(uiState.currentDayNumber) }

    var showManualDialog by remember { mutableStateOf(false) }
    var editingTopic by remember { mutableStateOf<SyllabusTopicEntity?>(null) }
    var showPasteDialog by remember { mutableStateOf(false) }
    var viewingDoc by remember { mutableStateOf<UploadedDocumentEntity?>(null) }
    var pendingUploadType by remember { mutableStateOf("SYLLABUS") }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onUploadPdf(uri, selectedSubject, pendingUploadType)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = selectedSubTab,
            containerColor = NavySurface,
            contentColor = CyanGlow
        ) {
            Tab(
                selected = selectedSubTab == 0,
                onClick = { selectedSubTab = 0 },
                text = { Text("आज की पढ़ाई (${uiState.todayTopics.size})", maxLines = 1) }
            )
            Tab(
                selected = selectedSubTab == 1,
                onClick = { selectedSubTab = 1 },
                text = { Text("पाठ्यक्रम व PDF", maxLines = 1) }
            )
            Tab(
                selected = selectedSubTab == 2,
                onClick = { selectedSubTab = 2 },
                text = { Text("60-दिन योजना", maxLines = 1) }
            )
        }

        when (selectedSubTab) {
            0 -> TodayStudyTasksTab(
                uiState = uiState,
                onToggleCompleted = onToggleCompleted,
                onToggleRevised = onToggleRevised,
                onTogglePractice = onTogglePractice,
                onSaveNotes = onSaveNotes,
                onStartTimer = onStartTimer,
                onPauseTimer = onPauseTimer,
                onResumeTimer = onResumeTimer,
                onStopAndSaveTimer = onStopAndSaveTimer,
                onRescheduleMissed = onRescheduleMissed,
                onGoToSyllabus = { selectedSubTab = 1 }
            )
            1 -> SyllabusAndPdfTab(
                uiState = uiState,
                selectedSubject = selectedSubject,
                onSelectUploadSubject = { selectedSubject = it },
                filterSubject = filterSubject,
                onFilterSubject = { filterSubject = it },
                onPickSyllabusPdf = {
                    pendingUploadType = "SYLLABUS"
                    pdfPickerLauncher.launch(arrayOf("application/pdf"))
                },
                onPickTextbookPdf = {
                    pendingUploadType = "TEXTBOOK"
                    pdfPickerLauncher.launch(arrayOf("application/pdf"))
                },
                onOpenPasteDialog = { showPasteDialog = true },
                onOpenAddTopicDialog = { showManualDialog = true },
                onEditTopic = { editingTopic = it },
                onDeleteTopic = onDeleteTopic,
                onOpenDoc = { viewingDoc = it },
                onDeleteDoc = onDeleteDoc
            )
            2 -> SixtyDayScheduleTab(
                uiState = uiState,
                selectedDay = selectedScheduleDay,
                onSelectDay = { selectedScheduleDay = it },
                onReschedule = onRescheduleMissed
            )
        }
    }

    if (showManualDialog || editingTopic != null) {
        AddOrEditTopicDialog(
            initialSubject = editingTopic?.let { SubjectType.fromKey(it.subjectKey) } ?: selectedSubject,
            existingTopic = editingTopic,
            onDismiss = {
                showManualDialog = false
                editingTopic = null
            },
            onSave = { subj, chap, top, sub, mins, diff, prio ->
                val existing = editingTopic
                if (existing != null) {
                    onUpdateTopic(
                        existing.copy(
                            subjectKey = subj.key,
                            chapterName = chap,
                            topicName = top,
                            subtopicName = sub,
                            estimatedMinutes = mins,
                            difficulty = diff,
                            priority = prio
                        )
                    )
                } else {
                    onAddManualTopic(subj, chap, top, sub, mins, diff, prio)
                }
                showManualDialog = false
                editingTopic = null
            }
        )
    }

    if (showPasteDialog) {
        PasteSyllabusDialog(
            selectedSubject = selectedSubject,
            onDismiss = { showPasteDialog = false },
            onParse = { text, subj ->
                onParsePastedText(text, subj)
                showPasteDialog = false
            }
        )
    }

    val pendingParsed = uiState.pendingParsedSyllabus
    if (pendingParsed != null && pendingParsed.topics.isNotEmpty()) {
        ReviewExtractedTopicsDialog(
            subject = uiState.pendingParsedSubject,
            extractedTopics = pendingParsed.topics,
            onDismiss = onDismissParsed,
            onConfirm = onConfirmParsedTopics
        )
    }

    val docToView = viewingDoc
    if (docToView != null) {
        PdfInAppViewerDialog(
            filePath = docToView.localPath,
            title = docToView.fileName,
            onDismiss = { viewingDoc = null }
        )
    }
}

@Composable
private fun TodayStudyTasksTab(
    uiState: Life60UiState,
    onToggleCompleted: (SyllabusTopicEntity) -> Unit,
    onToggleRevised: (SyllabusTopicEntity) -> Unit,
    onTogglePractice: (SyllabusTopicEntity) -> Unit,
    onSaveNotes: (SyllabusTopicEntity, String) -> Unit,
    onStartTimer: (SyllabusTopicEntity) -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onStopAndSaveTimer: (SyllabusTopicEntity, String) -> Unit,
    onRescheduleMissed: () -> Unit,
    onGoToSyllabus: () -> Unit
) {
    val todayTasks = uiState.todayTopics
    val plannedTodayMins = todayTasks.sumOf { it.estimatedMinutes }
    val actualTodayMins = todayTasks.sumOf { it.actualMinutesSpent }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(Modifier.height(6.dp)) }

        item {
            Life60Card(borderColor = ElectricBlue.copy(alpha = 0.5f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "दिन ${uiState.currentDayNumber} / 60 • आज का अध्ययन",
                            style = MaterialTheme.typography.titleMedium,
                            color = CyanGlow
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "नियोजित: ${plannedTodayMins} मिनट  |  वास्तविक अध्ययन: ${actualTodayMins} मिनट",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSlate
                        )
                    }
                    TextButton(onClick = onRescheduleMissed) {
                        Text("पुनर्व्यवस्थित")
                    }
                }
            }
        }

        if (uiState.topics.isEmpty()) {
            item {
                MissingSyllabusPromptCard(onGoToSyllabus = onGoToSyllabus)
            }
        } else if (todayTasks.isEmpty()) {
            item {
                Life60Card {
                    Text(
                        text = "आज के लिए कोई बकाया टॉपिक नहीं है! 🎉",
                        style = MaterialTheme.typography.titleMedium,
                        color = EmeraldOk
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "आप 60-दिन योजना टैब में अगले दिनों के टॉपिक देख सकते हैं या पुराने विषयों का दोहराव कर सकते हैं।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSlate
                    )
                }
            }
        } else {
            items(todayTasks, key = { it.id }) { topic ->
                TodayTaskCard(
                    topic = topic,
                    timerState = uiState.timerState,
                    onToggleCompleted = { onToggleCompleted(topic) },
                    onToggleRevised = { onToggleRevised(topic) },
                    onTogglePractice = { onTogglePractice(topic) },
                    onSaveNotes = { notes -> onSaveNotes(topic, notes) },
                    onStartTimer = { onStartTimer(topic) },
                    onPauseTimer = onPauseTimer,
                    onResumeTimer = onResumeTimer,
                    onStopAndSaveTimer = { notes -> onStopAndSaveTimer(topic, notes) }
                )
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun TodayTaskCard(
    topic: SyllabusTopicEntity,
    timerState: com.example.system.ActiveTimerState,
    onToggleCompleted: () -> Unit,
    onToggleRevised: () -> Unit,
    onTogglePractice: () -> Unit,
    onSaveNotes: (String) -> Unit,
    onStartTimer: () -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onStopAndSaveTimer: (String) -> Unit
) {
    val subject = SubjectType.fromKey(topic.subjectKey)
    val isThisTimerActive = timerState.isRunning &&
        timerState.kind == ActiveTimerKind.STUDY &&
        timerState.itemId == topic.id

    var notesText by remember(topic.id, topic.notes) { mutableStateOf(topic.notes) }
    var showNotes by remember { mutableStateOf(topic.notes.isNotBlank()) }

    Life60Card(
        borderColor = if (topic.isCompleted) EmeraldOk.copy(alpha = 0.6f)
        else if (isThisTimerActive) CyanGlow
        else subject.accentColor().copy(alpha = 0.35f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SubjectChip(subject = subject)
            Surface(
                color = NavyElevated,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = topic.studyPhase,
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanGlow,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = topic.subtopicName,
            style = MaterialTheme.typography.titleMedium,
            color = TextIce
        )
        Text(
            text = "${topic.chapterName} • ${topic.topicName}",
            style = MaterialTheme.typography.bodySmall,
            color = TextSlate
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "लक्ष्य: ${topic.estimatedMinutes} मिनट • कठिनाई: ${topic.difficulty}",
                style = MaterialTheme.typography.labelMedium,
                color = TextSlate
            )
            Text(
                text = "अध्ययन किया: ${topic.actualMinutesSpent} मिनट",
                style = MaterialTheme.typography.labelMedium,
                color = EmeraldOk
            )
        }

        if (isThisTimerActive) {
            Spacer(Modifier.height(10.dp))
            Surface(
                color = NavyElevated,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CyanGlow.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("सक्रिय टाइमर", style = MaterialTheme.typography.labelSmall, color = CyanGlow)
                        Text(
                            text = TimerForegroundService.formatSeconds(timerState.remainingSeconds),
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextIce
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(onClick = if (timerState.isPaused) onResumeTimer else onPauseTimer) {
                            Icon(
                                imageVector = if (timerState.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                contentDescription = if (timerState.isPaused) "जारी रखें" else "रोकें",
                                tint = CyanGlow
                            )
                        }
                        Button(
                            onClick = { onStopAndSaveTimer(notesText) },
                            colors = ButtonDefaults.buttonColors(containerColor = RoseAlert)
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = "समाप्त करें", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("सेव व रोकें")
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!isThisTimerActive) {
                Button(
                    onClick = onStartTimer,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("शुरू करें", maxLines = 1)
                }
            }
            Button(
                onClick = onToggleCompleted,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (topic.isCompleted) EmeraldOk else NavyElevated,
                    contentColor = if (topic.isCompleted) NavyDeep else TextIce
                )
            ) {
                Icon(
                    imageVector = if (topic.isCompleted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(if (topic.isCompleted) "पूर्ण ✓" else "पूर्ण करें", maxLines = 1)
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = topic.isRevised,
                onClick = onToggleRevised,
                label = { Text("दोहराव ${if (topic.isRevised) "✓" else ""}") }
            )
            FilterChip(
                selected = topic.isPracticeDone,
                onClick = onTogglePractice,
                label = { Text("प्रश्न अभ्यास ${if (topic.isPracticeDone) "✓" else ""}") }
            )
            FilterChip(
                selected = showNotes,
                onClick = { showNotes = !showNotes },
                label = { Text("नोट्स") }
            )
        }

        if (showNotes) {
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = notesText,
                onValueChange = { notesText = it },
                label = { Text("मुख्य बिंदु / सूत्र / नोट्स") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = { onSaveNotes(notesText) },
                modifier = Modifier.align(Alignment.End)
            ) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("नोट्स सहेजें")
            }
        }
    }
}

@Composable
private fun MissingSyllabusPromptCard(onGoToSyllabus: () -> Unit) {
    Life60Card(borderColor = AmberWarn.copy(alpha = 0.6f)) {
        Text(
            text = "आधिकारिक RBSE 2026-27 पाठ्यक्रम अभी अपलोड नहीं है",
            style = MaterialTheme.typography.titleMedium,
            color = AmberWarn
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "LIFE 60 कभी भी मनगढ़ंत या अनुमानित पाठ्यक्रम नहीं बनाता। कृपया अपनी आधिकारिक RBSE कक्षा 12 पाठ्यक्रम PDF अपलोड करें या सटीक अध्याय व टॉपिक दर्ज करें — इसके तुरंत बाद आपकी 60-दिन की समय-सारिणी बन जाएगी।",
            style = MaterialTheme.typography.bodyMedium,
            color = TextIce
        )
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = onGoToSyllabus,
            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
        ) {
            Icon(Icons.Default.UploadFile, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("पाठ्यक्रम PDF अपलोड / जोड़ें")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SyllabusAndPdfTab(
    uiState: Life60UiState,
    selectedSubject: SubjectType,
    onSelectUploadSubject: (SubjectType) -> Unit,
    filterSubject: SubjectType?,
    onFilterSubject: (SubjectType?) -> Unit,
    onPickSyllabusPdf: () -> Unit,
    onPickTextbookPdf: () -> Unit,
    onOpenPasteDialog: () -> Unit,
    onOpenAddTopicDialog: () -> Unit,
    onEditTopic: (SyllabusTopicEntity) -> Unit,
    onDeleteTopic: (SyllabusTopicEntity) -> Unit,
    onOpenDoc: (UploadedDocumentEntity) -> Unit,
    onDeleteDoc: (UploadedDocumentEntity) -> Unit
) {
    val summary = uiState.syllabusSummary
    val visibleTopics = remember(uiState.topics, filterSubject) {
        if (filterSubject == null) uiState.topics
        else uiState.topics.filter { it.subjectKey == filterSubject.key }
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
                Text(
                    text = "RBSE 2026-27 पाठ्यक्रम व पुस्तक प्रबंधन",
                    style = MaterialTheme.typography.titleMedium,
                    color = CyanGlow
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "संरचना: विषय → अध्याय → टॉपिक → उप-टॉपिक। पहले नीचे से विषय चुनें, फिर उसकी आधिकारिक PDF अपलोड करें या टेक्स्ट जोड़ें।",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSlate
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SubjectType.entries.forEach { subj ->
                        FilterChip(
                            selected = selectedSubject == subj,
                            onClick = { onSelectUploadSubject(subj) },
                            label = { Text("${subj.emoji} ${subj.shortName}") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricBlue,
                                selectedLabelColor = TextIce
                            )
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onPickSyllabusPdf,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                        modifier = Modifier.testTag("upload_syllabus_pdf_btn")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("पाठ्यक्रम PDF अपलोड")
                    }
                    OutlinedButton(onClick = onPickTextbookPdf) {
                        Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("पाठ्यपुस्तक PDF")
                    }
                    OutlinedButton(onClick = onOpenPasteDialog) {
                        Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("टेक्स्ट पेस्ट करें")
                    }
                    OutlinedButton(
                        onClick = onOpenAddTopicDialog,
                        modifier = Modifier.testTag("add_manual_topic_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("टॉपिक जोड़ें")
                    }
                }
            }
        }

        // Auto-calculated Syllabus Summary
        item {
            Life60Card {
                Text("स्वचालित गणना (Syllabus Stats)", style = MaterialTheme.typography.titleMedium, color = TextIce)
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    StatMiniBox("अध्याय", "${summary.totalChapters}")
                    StatMiniBox("टॉपिक", "${summary.totalTopics}")
                    StatMiniBox("उप-टॉपिक", "${summary.totalSubtopics}")
                    StatMiniBox("कुल घंटे", "${summary.totalEstimatedHours}")
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "दैनिक औसत लक्ष्य: ${summary.dailyTopicsTarget} उप-टॉपिक / दिन  •  पूर्ण: ${summary.completedTopics}/${summary.totalSubtopics}",
                    style = MaterialTheme.typography.bodySmall,
                    color = CyanGlow
                )
                Spacer(Modifier.height(10.dp))
                SubjectType.entries.forEach { subj ->
                    val subjList = uiState.topics.filter { it.subjectKey == subj.key }
                    if (subjList.isNotEmpty()) {
                        val done = subjList.count { it.isCompleted }
                        val ratio = done.toFloat() / subjList.size
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${subj.emoji} ${subj.shortName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextIce,
                                modifier = Modifier.width(104.dp)
                            )
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = subj.accentColor(),
                                trackColor = NavyElevated
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "$done/${subjList.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSlate
                            )
                        }
                    }
                }
            }
        }

        // Uploaded PDFs list
        if (uiState.uploadedDocs.isNotEmpty()) {
            item {
                Life60Card {
                    Text("अपलोड किए गए दस्तावेज़ (${uiState.uploadedDocs.size})", style = MaterialTheme.typography.titleMedium, color = TextIce)
                    Spacer(Modifier.height(8.dp))
                    uiState.uploadedDocs.forEach { doc ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onOpenDoc(doc) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Book, contentDescription = null, tint = CyanGlow)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(doc.fileName, style = MaterialTheme.typography.bodyMedium, color = TextIce, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = "${SubjectType.fromKey(doc.subjectKey).hindiName} • ${if (doc.docType == "SYLLABUS") "पाठ्यक्रम" else "पाठ्यपुस्तक"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSlate
                                )
                            }
                            IconButton(onClick = { onDeleteDoc(doc) }) {
                                Icon(Icons.Default.Delete, contentDescription = "हटाएं", tint = RoseAlert)
                            }
                        }
                    }
                }
            }
        }

        // Filter row for browsing topics
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = filterSubject == null,
                    onClick = { onFilterSubject(null) },
                    label = { Text("सभी विषय (${uiState.topics.size})") }
                )
                SubjectType.entries.forEach { subj ->
                    val count = uiState.topics.count { it.subjectKey == subj.key }
                    FilterChip(
                        selected = filterSubject == subj,
                        onClick = { onFilterSubject(subj) },
                        label = { Text("${subj.shortName} ($count)") }
                    )
                }
            }
        }

        if (visibleTopics.isEmpty()) {
            item {
                Life60Card {
                    Text(
                        text = "अभी कोई टॉपिक दर्ज नहीं है। ऊपर दिए गए 'पाठ्यक्रम PDF अपलोड', 'टेक्स्ट पेस्ट करें' या 'टॉपिक जोड़ें' बटन का उपयोग करें।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSlate
                    )
                }
            }
        } else {
            val groupedByChapter = visibleTopics.groupBy { "${it.subjectKey} — ${it.chapterName}" }
            groupedByChapter.forEach { (chapterKey, chapterTopics) ->
                item(key = "chap_$chapterKey") {
                    Life60Card {
                        Text(
                            text = chapterKey,
                            style = MaterialTheme.typography.titleMedium,
                            color = CyanGlow
                        )
                        Spacer(Modifier.height(8.dp))
                        chapterTopics.forEach { topic ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${topic.topicName} → ${topic.subtopicName}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (topic.isCompleted) EmeraldOk else TextIce
                                    )
                                    Text(
                                        text = "दिन ${topic.plannedDayNumber} • ${topic.estimatedMinutes} मि • ${topic.difficulty} • प्राथमिकता: ${topic.priority}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSlate
                                    )
                                }
                                IconButton(onClick = { onEditTopic(topic) }) {
                                    Icon(Icons.Default.Edit, contentDescription = "संपादित करें", tint = CyanGlow)
                                }
                                IconButton(onClick = { onDeleteTopic(topic) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "हटाएं", tint = RoseAlert)
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun StatMiniBox(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = CyanGlow, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSlate)
    }
}

@Composable
private fun SixtyDayScheduleTab(
    uiState: Life60UiState,
    selectedDay: Int,
    onSelectDay: (Int) -> Unit,
    onReschedule: () -> Unit
) {
    val dayTopics = remember(uiState.topics, selectedDay) {
        uiState.topics.filter { it.plannedDayNumber == selectedDay }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("60-दिवसीय दैनिक समय-सारिणी", style = MaterialTheme.typography.titleMedium, color = TextIce)
            OutlinedButton(onClick = onReschedule) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("पुनः संतुलित करें")
            }
        }
        Spacer(Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items((1..60).toList()) { day ->
                val count = uiState.topics.count { it.plannedDayNumber == day }
                val isSelected = selectedDay == day
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) ElectricBlue else NavySurface,
                    border = BorderStroke(
                        1.dp,
                        if (day == uiState.currentDayNumber) CyanGlow else NavyBorder
                    ),
                    onClick = { onSelectDay(day) }
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("दिन $day", style = MaterialTheme.typography.labelLarge, color = TextIce)
                        Text("$count कार्य", style = MaterialTheme.typography.labelSmall, color = if (isSelected) TextIce else TextSlate)
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))

        if (dayTopics.isEmpty()) {
            Life60Card {
                Text(
                    text = if (uiState.topics.isEmpty()) {
                        "पाठ्यक्रम जोड़ने के बाद यहाँ दिन $selectedDay की समय-सारिणी दिखेगी।"
                    } else if (selectedDay % 7 == 0) {
                        "दिन $selectedDay: साप्ताहिक दोहराव, नोट्स समेकन और स्वयं-परीक्षण दिवस।"
                    } else {
                        "दिन $selectedDay के लिए कोई अतिरिक्त नया टॉपिक निर्धारित नहीं है — इस दिन पिछले अध्यायों का अभ्यास करें।"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSlate
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(dayTopics, key = { it.id }) { topic ->
                    val subj = SubjectType.fromKey(topic.subjectKey)
                    Life60Card(borderColor = subj.accentColor().copy(alpha = 0.4f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SubjectChip(subj)
                            Text(
                                text = if (topic.isCompleted) "पूर्ण ✓" else "${topic.estimatedMinutes} मि",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (topic.isCompleted) EmeraldOk else CyanGlow
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(topic.subtopicName, style = MaterialTheme.typography.titleMedium, color = TextIce)
                        Text("${topic.chapterName} • ${topic.studyPhase}", style = MaterialTheme.typography.bodySmall, color = TextSlate)
                    }
                }
            }
        }
    }
}

@Composable
private fun AddOrEditTopicDialog(
    initialSubject: SubjectType,
    existingTopic: SyllabusTopicEntity?,
    onDismiss: () -> Unit,
    onSave: (SubjectType, String, String, String, Int, String, String) -> Unit
) {
    var subject by remember { mutableStateOf(initialSubject) }
    var chapter by remember { mutableStateOf(existingTopic?.chapterName ?: "") }
    var topic by remember { mutableStateOf(existingTopic?.topicName ?: "") }
    var subtopic by remember { mutableStateOf(existingTopic?.subtopicName ?: "") }
    var minutesText by remember { mutableStateOf((existingTopic?.estimatedMinutes ?: 45).toString()) }
    var difficulty by remember { mutableStateOf(existingTopic?.difficulty ?: "मध्यम") }
    var priority by remember { mutableStateOf(existingTopic?.priority ?: "उच्च") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NavySurface,
        title = { Text(if (existingTopic == null) "नया RBSE टॉपिक जोड़ें" else "टॉपिक संपादित करें", color = TextIce) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SubjectType.entries.forEach { s ->
                        FilterChip(selected = subject == s, onClick = { subject = s }, label = { Text(s.shortName) })
                    }
                }
                OutlinedTextField(value = chapter, onValueChange = { chapter = it }, label = { Text("अध्याय का नाम") }, singleLine = true)
                OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("टॉपिक का नाम") }, singleLine = true)
                OutlinedTextField(value = subtopic, onValueChange = { subtopic = it }, label = { Text("उप-टॉपिक (Subtopic)") }, singleLine = true)
                OutlinedTextField(
                    value = minutesText,
                    onValueChange = { minutesText = it.filter { c -> c.isDigit() }.take(3) },
                    label = { Text("अनुमानित समय (मिनट)") },
                    singleLine = true
                )
                Text("कठिनाई स्तर:", style = MaterialTheme.typography.labelMedium, color = TextSlate)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("आसान", "मध्यम", "कठिन").forEach { d ->
                        FilterChip(selected = difficulty == d, onClick = { difficulty = d }, label = { Text(d) })
                    }
                }
                Text("प्राथमिकता:", style = MaterialTheme.typography.labelMedium, color = TextSlate)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("उच्च", "मध्यम", "कम").forEach { p ->
                        FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (chapter.isNotBlank() && topic.isNotBlank()) {
                        onSave(
                            subject,
                            chapter,
                            topic,
                            subtopic.ifBlank { topic },
                            minutesText.toIntOrNull() ?: 45,
                            difficulty,
                            priority
                        )
                    }
                },
                enabled = chapter.isNotBlank() && topic.isNotBlank()
            ) { Text("सहेजें") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("रद्द करें") }
        }
    )
}

@Composable
private fun PasteSyllabusDialog(
    selectedSubject: SubjectType,
    onDismiss: () -> Unit,
    onParse: (String, SubjectType) -> Unit
) {
    var subj by remember { mutableStateOf(selectedSubject) }
    var rawText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NavySurface,
        title = { Text("आधिकारिक पाठ्यक्रम टेक्स्ट पेस्ट करें", color = TextIce) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SubjectType.entries.forEach { s ->
                        FilterChip(selected = subj == s, onClick = { subj = s }, label = { Text(s.shortName) })
                    }
                }
                OutlinedTextField(
                    value = rawText,
                    onValueChange = { rawText = it },
                    label = { Text("अध्याय, टॉपिक और उप-टॉपिक यहाँ पेस्ट करें") },
                    placeholder = { Text("उदा:\nअध्याय 1: वैद्युत आवेश तथा क्षेत्र\n- कूलॉम का नियम\n- गाउस का नियम") },
                    minLines = 5,
                    maxLines = 9,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onParse(rawText, subj) },
                enabled = rawText.trim().length >= 5
            ) { Text("निकालें और देखें") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("रद्द करें") }
        }
    )
}

@Composable
private fun ReviewExtractedTopicsDialog(
    subject: SubjectType,
    extractedTopics: List<SyllabusTopicEntity>,
    onDismiss: () -> Unit,
    onConfirm: (List<SyllabusTopicEntity>) -> Unit
) {
    var selectedMap by remember(extractedTopics) {
        mutableStateOf(extractedTopics.indices.toSet())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NavySurface,
        title = { Text("${subject.hindiName}: ${extractedTopics.size} टॉपिक मिले", color = CyanGlow) },
        text = {
            Column(modifier = Modifier.height(340.dp)) {
                Text(
                    text = "PDF से निकाले गए वास्तविक टॉपिक चुनें और 60-दिन योजना में जोड़ें:",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSlate
                )
                Spacer(Modifier.height(8.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(extractedTopics.size) { idx ->
                        val item = extractedTopics[idx]
                        val checked = idx in selectedMap
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedMap = if (checked) selectedMap - idx else selectedMap + idx
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    selectedMap = if (checked) selectedMap - idx else selectedMap + idx
                                }
                            )
                            Column {
                                Text(item.subtopicName, style = MaterialTheme.typography.bodyMedium, color = TextIce)
                                Text("${item.chapterName} • ${item.topicName}", style = MaterialTheme.typography.bodySmall, color = TextSlate)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val chosen = extractedTopics.filterIndexed { index, _ -> index in selectedMap }
                    onConfirm(chosen)
                },
                enabled = selectedMap.isNotEmpty()
            ) { Text("${selectedMap.size} जोड़ें") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("रद्द करें") }
        }
    )
}
