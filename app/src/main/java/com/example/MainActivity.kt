package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.system.NotificationHelper
import com.example.system.ReminderScheduler
import com.example.ui.components.ActiveTimerBanner
import com.example.ui.screens.HabitsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MeditationScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.StudyScreen
import com.example.ui.screens.WorkoutScreen
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.Life60Theme
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyElevated
import com.example.ui.theme.NavySurface
import com.example.ui.theme.TextIce
import com.example.ui.theme.TextSlate
import com.example.ui.viewmodel.Life60ViewModel

enum class Life60Tab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", "होम", Icons.Filled.Home, Icons.Outlined.Home),
    STUDY("study", "अध्ययन", Icons.Filled.MenuBook, Icons.Outlined.MenuBook),
    WORKOUT("workout", "व्यायाम", Icons.Filled.FitnessCenter, Icons.Outlined.FitnessCenter),
    MEDITATION("meditation", "ध्यान", Icons.Filled.SelfImprovement, Icons.Outlined.SelfImprovement),
    HABITS("habits", "आदतें", Icons.Filled.CheckCircle, Icons.Outlined.CheckCircle),
    PROGRESS("progress", "प्रगति", Icons.Filled.Analytics, Icons.Outlined.Analytics),
    PROFILE("profile", "प्रोफ़ाइल", Icons.Filled.Person, Icons.Outlined.Person)
}

class MainActivity : ComponentActivity() {

    private var pendingDeepRoute by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingDeepRoute = intent?.getStringExtra("open_route")
        setContent {
            Life60Theme {
                Life60Root(
                    deepLinkRoute = pendingDeepRoute,
                    onConsumeDeepLink = { pendingDeepRoute = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        pendingDeepRoute = intent.getStringExtra("open_route")
    }
}

@Composable
fun Life60Root(
    deepLinkRoute: String?,
    onConsumeDeepLink: () -> Unit,
    viewModel: Life60ViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var isEditingOnboarding by rememberSaveable { mutableStateOf(false) }
    var currentTab by rememberSaveable { mutableStateOf(Life60Tab.HOME) }
    var openReviewFromNotif by rememberSaveable { mutableStateOf(false) }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            ReminderScheduler.scheduleAllFromDatabase(context)
        }
    }

    LaunchedEffect(uiState.profile?.onboardingCompleted) {
        if (uiState.profile?.onboardingCompleted == true &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationHelper.hasNotificationPermission(context)
        ) {
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(deepLinkRoute) {
        if (deepLinkRoute != null) {
            when (deepLinkRoute) {
                "home_review" -> {
                    currentTab = Life60Tab.HOME
                    openReviewFromNotif = true
                }
                else -> {
                    Life60Tab.entries.firstOrNull { it.route == deepLinkRoute }?.let {
                        currentTab = it
                    }
                }
            }
            onConsumeDeepLink()
        }
    }

    LaunchedEffect(uiState.statusBannerMessage) {
        val msg = uiState.statusBannerMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    if (uiState.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = CyanGlow)
        }
        return
    }

    val onboardingDone = uiState.profile?.onboardingCompleted == true

    if (!onboardingDone || isEditingOnboarding) {
        if (isEditingOnboarding) {
            BackHandler { isEditingOnboarding = false }
        }
        OnboardingScreen(
            initialProfile = uiState.profile,
            isEditingExisting = isEditingOnboarding,
            onCancelEdit = if (isEditingOnboarding) { { isEditingOnboarding = false } } else null,
            onComplete = { completedProfile ->
                if (isEditingOnboarding) {
                    viewModel.updateProfile(completedProfile)
                    isEditingOnboarding = false
                } else {
                    viewModel.completeOnboarding(completedProfile)
                }
            }
        )
        return
    }

    if (currentTab != Life60Tab.HOME) {
        BackHandler { currentTab = Life60Tab.HOME }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = NavyDeep,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = NavyElevated,
                        contentColor = TextIce
                    )
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = NavySurface,
                        tonalElevation = 4.dp
                    ) {
                        Life60Tab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                modifier = Modifier.testTag("nav_tab_${tab.route}"),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        fontSize = 9.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Clip
                                    )
                                },
                                alwaysShowLabel = true,
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = CyanGlow,
                                    selectedTextColor = CyanGlow,
                                    indicatorColor = ElectricBlue.copy(alpha = 0.25f),
                                    unselectedIconColor = TextSlate,
                                    unselectedTextColor = TextSlate
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .statusBarsPadding()
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = NavySurface
                    ) {
                        Life60Tab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = CyanGlow,
                                    selectedTextColor = CyanGlow,
                                    indicatorColor = ElectricBlue.copy(alpha = 0.25f),
                                    unselectedIconColor = TextSlate,
                                    unselectedTextColor = TextSlate
                                )
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                    ActiveTimerBanner(
                        timerState = uiState.timerState,
                        onPause = viewModel::pauseTimer,
                        onResume = viewModel::resumeTimer,
                        onStop = viewModel::stopTimer,
                        onOpenRoute = { route ->
                            Life60Tab.entries.firstOrNull { it.route == route }?.let {
                                currentTab = it
                            }
                        }
                    )

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        when (currentTab) {
                            Life60Tab.HOME -> HomeScreen(
                                uiState = uiState,
                                openReviewImmediately = openReviewFromNotif,
                                onConsumeOpenReview = { openReviewFromNotif = false },
                                onNavigateToTab = { route ->
                                    Life60Tab.entries.firstOrNull { it.route == route }?.let {
                                        currentTab = it
                                    }
                                },
                                onSaveDailyReview = viewModel::saveDailyReview
                            )
                            Life60Tab.STUDY -> StudyScreen(
                                uiState = uiState,
                                onUploadPdf = viewModel::uploadPdfDocument,
                                onParsePastedText = viewModel::parsePastedSyllabusText,
                                onConfirmParsedTopics = viewModel::confirmAndSaveParsedTopics,
                                onDismissParsed = viewModel::dismissPendingParsed,
                                onAddManualTopic = viewModel::addManualTopic,
                                onUpdateTopic = viewModel::updateTopic,
                                onDeleteTopic = viewModel::deleteTopic,
                                onDeleteDoc = viewModel::deleteUploadedDoc,
                                onToggleCompleted = viewModel::toggleTopicCompleted,
                                onToggleRevised = viewModel::toggleTopicRevised,
                                onTogglePractice = viewModel::toggleTopicPractice,
                                onSaveNotes = viewModel::saveTopicNotes,
                                onStartTimer = viewModel::startStudyTimer,
                                onPauseTimer = viewModel::pauseTimer,
                                onResumeTimer = viewModel::resumeTimer,
                                onStopAndSaveTimer = viewModel::finishAndSaveStudyTimer,
                                onRescheduleMissed = viewModel::rescheduleMissedTopicsNow
                            )
                            Life60Tab.WORKOUT -> WorkoutScreen(
                                uiState = uiState,
                                onStartExerciseTimer = viewModel::startWorkoutExerciseTimer,
                                onStartRestTimer = viewModel::startWorkoutRestTimer,
                                onPauseTimer = viewModel::pauseTimer,
                                onResumeTimer = viewModel::resumeTimer,
                                onStopTimer = viewModel::stopTimer,
                                onConfirmWorkoutCompleted = viewModel::confirmWorkoutCompleted
                            )
                            Life60Tab.MEDITATION -> MeditationScreen(
                                uiState = uiState,
                                onStartMeditation = viewModel::startMeditationTimer,
                                onPauseTimer = viewModel::pauseTimer,
                                onResumeTimer = viewModel::resumeTimer,
                                onStopTimer = viewModel::stopTimer,
                                onSaveSession = viewModel::saveMeditationSession
                            )
                            Life60Tab.HABITS -> HabitsScreen(
                                uiState = uiState,
                                onSaveHabit = viewModel::saveHabit,
                                onDeleteHabit = viewModel::deleteHabit,
                                onCompleteHabit = viewModel::completeHabitToday,
                                onLogBadHabitOccurrence = viewModel::logBadHabitOccurrence
                            )
                            Life60Tab.PROGRESS -> ProgressScreen(
                                uiState = uiState,
                                onRefreshScreenTime = viewModel::refreshDeviceScreenTime,
                                onSaveManualScreenTime = viewModel::saveManualScreenTime
                            )
                            Life60Tab.PROFILE -> ProfileScreen(
                                uiState = uiState,
                                onEditOnboarding = { isEditingOnboarding = true },
                                onUpdateProfile = viewModel::updateProfile,
                                onExportBackup = viewModel::exportBackup,
                                onImportBackup = viewModel::importBackup,
                                onShowMessage = viewModel::showBanner
                            )
                        }
                    }
                }
            }
        }
    }
}
