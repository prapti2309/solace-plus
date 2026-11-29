package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.navigation.Screen
import com.example.ui.components.AmbientSanctuaryCanvas
import com.example.ui.components.MemoryPermissionDialog
import com.example.ui.components.SolaceBottomNav
import com.example.ui.screens.auth.AuthScreen
import com.example.ui.screens.chat.ChatScreen
import com.example.ui.screens.checkin.CheckInScreen
import com.example.ui.screens.home.HomeScreen
import com.example.ui.screens.insights.InsightsScreen
import com.example.ui.screens.journal.JournalScreen
import com.example.ui.screens.regulation.RegulationScreen
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.theme.LocalMoodColors
import com.example.ui.theme.SolaceTheme
import com.example.ui.viewmodel.ChatViewModel
import com.example.ui.viewmodel.SolaceViewModel
import kotlinx.coroutines.launch

@Composable
fun SolaceApp(
    viewModel: SolaceViewModel = remember { SolaceViewModel() },
    chatViewModel: ChatViewModel = remember { ChatViewModel(viewModel.repository) },
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()

    val activeMoodTheme by viewModel.activeMoodTheme.collectAsState()
    val userPreferences by viewModel.userPreferences.collectAsState()
    val latestMood by viewModel.latestMood.collectAsState()
    val allMoods by viewModel.allMoods.collectAsState()
    val allJournals by viewModel.allJournals.collectAsState()
    val allMessages by viewModel.allMessages.collectAsState()
    val isAiThinking by viewModel.isAiThinking.collectAsState()
    val currentRegulationMode by viewModel.currentRegulationMode.collectAsState()

    val currentUser by viewModel.currentUser.collectAsState()
    val selectedChatbotRole by viewModel.selectedChatbotRole.collectAsState()

    val screenSaver = remember {
        Saver<Screen, String>(
            save = { it.route },
            restore = { Screen.fromRoute(it) }
        )
    }
    var currentScreen by rememberSaveable(stateSaver = screenSaver) {
        mutableStateOf(Screen.Home)
    }

    LaunchedEffect(userPreferences.isLoggedIn) {
        if (!userPreferences.isLoggedIn) {
            if (currentScreen != Screen.Auth) {
                currentScreen = Screen.Auth
            }
        } else if (currentScreen == Screen.Auth) {
            currentScreen = Screen.Home
        }
    }

    var selectedRegulationActivityId by remember { mutableStateOf<String?>("box_breathing") }
    var selectedJournalEntryId by remember { mutableStateOf<Long?>(null) }

    val isSystemDark = isSystemInDarkTheme()
    val isEffectiveDark = when (userPreferences.appearanceMode.lowercase()) {
        "dark" -> true
        "light" -> false
        else -> isSystemDark
    }

    SolaceTheme(
        activeMood = activeMoodTheme,
        darkTheme = isEffectiveDark
    ) {
        val moodColors = LocalMoodColors.current

        AmbientSanctuaryCanvas(
            activeMood = activeMoodTheme,
            modifier = modifier.fillMaxSize()
        ) {
            val isBottomNavVisible = when (currentScreen) {
                Screen.Home,
                Screen.CheckIn,
                Screen.Companion,
                Screen.Journal,
                Screen.Insights -> true
                Screen.Regulation,
                Screen.Settings,
                Screen.Auth -> false
            }

            Scaffold(
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    AnimatedVisibility(
                        visible = isBottomNavVisible,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        SolaceBottomNav(
                            currentScreen = currentScreen,
                            onNavigate = { destination ->
                                currentScreen = destination
                            }
                        )
                    }
                }
            ) { paddingValues ->
                val bottomPadding = if (isBottomNavVisible) {
                    paddingValues.calculateBottomPadding()
                } else {
                    0.dp
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = bottomPadding)
                ) {
                    Crossfade(
                        targetState = currentScreen,
                        label = "ScreenCrossfade"
                    ) { targetScreen ->
                        when (targetScreen) {
                            Screen.Auth -> {
                                AuthScreen(
                                    onLoginSuccess = { currentScreen = Screen.Home },
                                    onLoginWithPassword = { email, password ->
                                        viewModel.loginWithPassword(email, password)
                                    },
                                    onRegisterWithPassword = { name, email, password ->
                                        viewModel.registerWithPassword(name, email, password)
                                    },
                                    onContinueAsGuest = {
                                        viewModel.continueAsGuest()
                                        currentScreen = Screen.Home
                                    }
                                )
                            }

                            Screen.Home -> {
                                HomeScreen(
                                    userName = userPreferences.userName,
                                    latestMood = latestMood,
                                    weeklyMoods = allMoods,
                                    onQuickCheckIn = { mood ->
                                        viewModel.saveMoodCheckIn(
                                            mood = mood.title,
                                            valence = mood.defaultValence,
                                            intensity = 4,
                                            tags = listOf("Morning quiet"),
                                            note = ""
                                        )
                                    },
                                    onQuickMoodPreview = { moodTitle ->
                                        viewModel.setPreviewMood(moodTitle)
                                    },
                                    onNavigate = { screen ->
                                        if (screen == Screen.Regulation) {
                                            selectedRegulationActivityId = "box_breathing"
                                        }
                                        currentScreen = screen
                                    },
                                    onOpenSettings = { currentScreen = Screen.Settings }
                                )
                            }

                            Screen.CheckIn -> {
                                CheckInScreen(
                                    userName = userPreferences.userName,
                                    onSaveCheckIn = { mood, valence, intensity, tags, note ->
                                        viewModel.saveMoodCheckIn(mood, valence, intensity, tags, note)
                                        currentScreen = Screen.Home
                                    },
                                    onMoodPreview = { moodTitle ->
                                        viewModel.setPreviewMood(moodTitle)
                                    },
                                    onOpenSettings = { currentScreen = Screen.Settings }
                                )
                            }

                            Screen.Companion -> {
                                ChatScreen(
                                    viewModel = chatViewModel,
                                    onBack = { currentScreen = Screen.Home }
                                )
                            }

                            Screen.Journal -> {
                                JournalScreen(
                                    userName = userPreferences.userName,
                                    entries = allJournals,
                                    onSaveEntry = { title, content, associatedMood, tags ->
                                        viewModel.saveJournal(
                                            title = title,
                                            content = content,
                                            associatedMood = associatedMood,
                                            tags = tags
                                        )
                                    },
                                    onDeleteEntry = { id ->
                                        viewModel.deleteJournal(id)
                                        if (selectedJournalEntryId == id) {
                                            selectedJournalEntryId = null
                                        }
                                    },
                                    onOpenSettings = { currentScreen = Screen.Settings },
                                    selectedEntryId = selectedJournalEntryId,
                                    onSelectEntry = { id -> selectedJournalEntryId = id }
                                )
                            }

                            Screen.Insights -> {
                                InsightsScreen(
                                    userName = userPreferences.userName,
                                    moods = allMoods,
                                    onStartRegulation = { activity ->
                                        selectedRegulationActivityId = activity.id
                                        viewModel.selectRegulationActivity(activity)
                                        currentScreen = Screen.Regulation
                                    },
                                    onOpenSettings = { currentScreen = Screen.Settings }
                                )
                            }

                            Screen.Regulation -> {
                                RegulationScreen(
                                    initialActivityId = selectedRegulationActivityId,
                                    onBack = { currentScreen = Screen.Home },
                                    onCompleteSession = { activity, rating, note ->
                                        viewModel.saveRegulationSession(
                                            activityId = activity.id,
                                            activityTitle = activity.title,
                                            category = activity.category,
                                            durationSeconds = activity.durationSeconds,
                                            rating = rating,
                                            note = note
                                        )
                                    }
                                )
                            }

                            Screen.Settings -> {
                                SettingsScreen(
                                    userPreferences = userPreferences,
                                    onUpdateName = { name ->
                                        viewModel.updateSanctuaryName(name)
                                    },
                                    onUpdatePinnedTheme = { pinned ->
                                        viewModel.updatePinnedTheme(pinned)
                                    },
                                    onSetAppearanceMode = { mode ->
                                        viewModel.updateAppearanceMode(mode)
                                    },
                                    onToggleDarkMode = { isDark ->
                                        viewModel.updateAppearanceMode(if (isDark) "dark" else "light")
                                    },
                                    onToggleAiConsent = { consent ->
                                        viewModel.updateAiPersonalisationConsent(consent)
                                    },
                                    onToggleMemorySaving = { allowed ->
                                        viewModel.updateMemoryPermission(asked = true, allowed = allowed)
                                    },
                                    onSaveCustomGeminiApiKey = { key ->
                                        viewModel.updateCustomGeminiApiKey(key)
                                    },
                                    onExportDataJson = {
                                        var json = ""
                                        coroutineScope.launch {
                                            json = viewModel.exportDataJson()
                                        }
                                        json
                                    },
                                    onClearAllData = {
                                        viewModel.clearAllData()
                                        currentScreen = Screen.Home
                                    },
                                    onBack = { currentScreen = Screen.Home },
                                    currentUser = currentUser,
                                    onSignInWithGoogle = {
                                        viewModel.loginWithPassword("google_user@solace.app", "")
                                    },
                                    onSignOut = {
                                        viewModel.signOut()
                                        currentScreen = Screen.Auth
                                    },
                                    onNavigateToAuth = { currentScreen = Screen.Auth },
                                    onDeleteAccount = {
                                        viewModel.clearAllData()
                                        viewModel.signOut()
                                        currentScreen = Screen.Auth
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (!userPreferences.memorySavingPermissionAsked) {
                MemoryPermissionDialog(
                    onAllow = {
                        viewModel.updateMemoryPermission(asked = true, allowed = true)
                    },
                    onDeny = {
                        viewModel.updateMemoryPermission(asked = true, allowed = false)
                    }
                )
            }
        }
    }
}
