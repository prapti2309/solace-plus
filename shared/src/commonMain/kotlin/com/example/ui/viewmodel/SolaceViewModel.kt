package com.example.ui.viewmodel

import com.example.data.ai.ChatbotRole
import com.example.data.ai.SolaceAiService
import com.example.data.local.entity.ChatMessageEntity
import com.example.data.local.entity.JournalEntryEntity
import com.example.data.local.entity.MoodEntryEntity
import com.example.data.local.entity.RegulationSessionEntity
import com.example.data.local.entity.UserPreferencesEntity
import com.example.data.model.RegulationActivity
import com.example.data.model.RegulationMode
import com.example.data.repository.SolaceRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SolaceViewModel(
    val repository: SolaceRepository = SolaceRepository()
) {
    val viewModelScope = CoroutineScope(Dispatchers.Default)
    private val aiService = SolaceAiService()

    // Current user state (String email or null)
    private val _currentUserEmail = MutableStateFlow<String?>(null)
    val currentUser: StateFlow<String?> = _currentUserEmail.asStateFlow()

    // Preferences
    val userPreferences: StateFlow<UserPreferencesEntity> = repository.userPreferences
        .combine(MutableStateFlow(Unit)) { prefs, _ -> prefs ?: UserPreferencesEntity() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserPreferencesEntity()
        )

    // Moods
    val allMoods: StateFlow<List<MoodEntryEntity>> = repository.allMoodEntries
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val latestMood: StateFlow<MoodEntryEntity?> = repository.latestMoodEntry
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    private val _previewMood = MutableStateFlow<String?>(null)
    val previewMood: StateFlow<String?> = _previewMood.asStateFlow()

    fun setPreviewMood(mood: String?) {
        _previewMood.value = mood
    }

    val activeMoodTheme: StateFlow<String> = combine(userPreferences, latestMood, _previewMood) { prefs, latest, preview ->
        preview ?: prefs.pinnedTheme ?: latest?.mood ?: "Calm"
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = "Calm"
    )

    // Journals
    val allJournals: StateFlow<List<JournalEntryEntity>> = repository.allJournalEntries
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Chat
    val allMessages: StateFlow<List<ChatMessageEntity>> = repository.allChatMessages
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _isAiThinking = MutableStateFlow(false)
    val isAiThinking: StateFlow<Boolean> = _isAiThinking.asStateFlow()

    private val _streamingAiChunk = MutableStateFlow<String?>(null)
    val streamingAiChunk: StateFlow<String?> = _streamingAiChunk.asStateFlow()

    private val _currentRegulationMode = MutableStateFlow(RegulationMode.LISTEN)
    val currentRegulationMode: StateFlow<RegulationMode> = _currentRegulationMode.asStateFlow()

    private val _selectedChatbotRole = MutableStateFlow(ChatbotRole.SANCTUARY_COMPANION)
    val selectedChatbotRole: StateFlow<ChatbotRole> = _selectedChatbotRole.asStateFlow()

    fun selectChatbotRole(role: ChatbotRole) {
        _selectedChatbotRole.value = role
    }

    // Regulation Sessions
    val allRegulationSessions: StateFlow<List<RegulationSessionEntity>> = repository.allRegulationSessions
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _selectedRegulationActivity = MutableStateFlow<RegulationActivity?>(null)
    val selectedRegulationActivity: StateFlow<RegulationActivity?> = _selectedRegulationActivity.asStateFlow()

    fun selectRegulationActivity(activity: RegulationActivity?) {
        _selectedRegulationActivity.value = activity
    }

    fun setRegulationMode(mode: RegulationMode) {
        _currentRegulationMode.value = mode
        when (mode) {
            RegulationMode.LISTEN -> _selectedChatbotRole.value = ChatbotRole.SANCTUARY_COMPANION
            RegulationMode.UNDERSTAND -> _selectedChatbotRole.value = ChatbotRole.THOUGHT_CLARIFIER
            RegulationMode.CALM -> _selectedChatbotRole.value = ChatbotRole.SOMATIC_GUIDE
            RegulationMode.REFLECT -> _selectedChatbotRole.value = ChatbotRole.WISDOM_MIRROR
            RegulationMode.REFOCUS -> _selectedChatbotRole.value = ChatbotRole.SOMATIC_GUIDE
            RegulationMode.GRATITUDE -> _selectedChatbotRole.value = ChatbotRole.WISDOM_MIRROR
        }
    }

    fun saveMoodCheckIn(
        mood: String,
        valence: Int,
        intensity: Int,
        tags: List<String>,
        note: String
    ) {
        _previewMood.value = null
        viewModelScope.launch {
            repository.saveMoodEntry(
                mood = mood,
                valence = valence,
                intensity = intensity,
                tags = tags.joinToString(", "),
                note = note
            )
        }
    }

    fun deleteMood(id: Long) {
        viewModelScope.launch {
            repository.deleteMoodEntry(id)
        }
    }

    fun saveJournal(
        id: Long = 0,
        title: String,
        content: String,
        associatedMood: String? = null,
        tags: List<String> = emptyList()
    ) {
        viewModelScope.launch {
            repository.saveJournalEntry(
                id = id,
                title = title,
                content = content,
                associatedMood = associatedMood,
                tags = tags.joinToString(", ")
            )
        }
    }

    fun deleteJournal(id: Long) {
        viewModelScope.launch {
            repository.deleteJournalEntry(id)
        }
    }

    fun saveRegulationSession(
        activityId: String,
        activityTitle: String,
        category: String,
        durationSeconds: Int,
        rating: Int = 5,
        note: String = ""
    ) {
        viewModelScope.launch {
            repository.saveRegulationSession(
                activityId = activityId,
                activityTitle = activityTitle,
                category = category,
                durationSeconds = durationSeconds,
                rating = rating,
                note = note
            )
        }
    }

    fun loginWithPassword(email: String, password: String):Boolean {
        viewModelScope.launch {
            repository.setLoginState(isLoggedIn = true, email = email, name = email.substringBefore("@"))
            _currentUserEmail.value = email
        }
        return true
    }

    fun registerWithPassword(name: String, email: String, password: String): Boolean {
        viewModelScope.launch {
            repository.createAccount(email, name, password)
            repository.setLoginState(isLoggedIn = true, email = email, name = name)
            _currentUserEmail.value = email
        }
        return true
    }

    fun continueAsGuest() {
        viewModelScope.launch {
            repository.setLoginState(isLoggedIn = true, email = "guest@solace.local", name = "Sanctuary Guest")
            _currentUserEmail.value = "guest@solace.local"
        }
    }

    fun signOut() {
        viewModelScope.launch {
            repository.setLoginState(isLoggedIn = false)
            _currentUserEmail.value = null
        }
    }

    fun updateAppearanceMode(mode: String) {
        viewModelScope.launch {
            repository.updateAppearanceMode(mode)
        }
    }

    fun updatePinnedTheme(theme: String?) {
        viewModelScope.launch {
            repository.updatePinnedTheme(theme)
        }
    }

    fun updateSanctuaryName(name: String) {
        viewModelScope.launch {
            repository.updateSanctuaryName(name)
        }
    }

    fun updateAiPersonalisationConsent(consent: Boolean) {
        viewModelScope.launch {
            repository.updateAiConsent(consent)
        }
    }

    fun updateMemoryPermission(asked: Boolean, allowed: Boolean) {
        viewModelScope.launch {
            repository.updateMemoryPermission(asked, allowed)
        }
    }

    fun updateCustomGeminiApiKey(key: String) {
        viewModelScope.launch {
            repository.updateCustomGeminiApiKey(key)
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllLocalData()
        }
    }

    suspend fun exportDataJson(): String {
        return repository.exportAllDataAsJson()
    }
}
