package com.example.ui.viewmodel

import com.example.data.ai.ChatbotRole
import com.example.data.ai.ConversationOrchestrator
import com.example.data.ai.ResponseType
import com.example.data.local.entity.ChatMessageEntity
import com.example.data.local.entity.UserPreferencesEntity
import com.example.data.repository.SolaceRepository
import com.example.data.safety.ConversationContext
import com.example.data.safety.RiskLevel
import com.example.data.safety.RiskState
import com.example.data.safety.SafetyStateManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ChatUiState {
    data object Idle : ChatUiState
    data object Loading : ChatUiState
    data class Streaming(val partialResponse: String) : ChatUiState
    data class Error(val message: String) : ChatUiState
}

class ChatViewModel(
    private val repository: SolaceRepository = SolaceRepository()
) {
    val viewModelScope = CoroutineScope(Dispatchers.Default)
    private val safetyStateManager = SafetyStateManager(repository)
    private val orchestrator = ConversationOrchestrator()

    val userPreferences: StateFlow<UserPreferencesEntity> = repository.userPreferences
        .combine(MutableStateFlow(Unit)) { prefs, _ -> prefs ?: UserPreferencesEntity() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserPreferencesEntity()
        )

    private val _ephemeralMessages = MutableStateFlow<List<ChatMessageEntity>>(emptyList())

    val messages: StateFlow<List<ChatMessageEntity>> = combine(
        repository.allChatMessages,
        _ephemeralMessages,
        userPreferences
    ) { dbMessages, ephemeralList, prefs ->
        if (prefs.allowMemorySaving) dbMessages else ephemeralList
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _uiState = MutableStateFlow<ChatUiState>(ChatUiState.Idle)
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private val _selectedRole = MutableStateFlow(ChatbotRole.SANCTUARY_COMPANION)
    val selectedRole: StateFlow<ChatbotRole> = _selectedRole.asStateFlow()

    private val _riskState = MutableStateFlow(RiskState())
    val riskState: StateFlow<RiskState> = _riskState.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                val restoredState = safetyStateManager.getInitialState()
                _riskState.value = restoredState
            } catch (_: Exception) {}
        }
    }

    fun selectRole(role: ChatbotRole) {
        _selectedRole.value = role
    }

    fun sendMessage(
        text: String,
        currentMood: String? = null,
        recentJournalSnippet: String? = null
    ) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return

        val role = _selectedRole.value
        val prefs = userPreferences.value
        val allowSave = prefs.allowMemorySaving
        val customKey = prefs.customGeminiApiKey

        val regMode = when (role) {
            ChatbotRole.SANCTUARY_COMPANION -> "LISTEN"
            ChatbotRole.SOMATIC_GUIDE -> "CALM"
            ChatbotRole.THOUGHT_CLARIFIER -> "UNDERSTAND"
            ChatbotRole.WISDOM_MIRROR -> "REFLECT"
        }

        viewModelScope.launch {
            val userMsg = ChatMessageEntity(
                senderRole = "user",
                content = trimmed,
                regulationMode = regMode,
                timestamp = kotlinx.datetime.Clock.System.now().toEpochMilliseconds()
            )
            if (allowSave) {
                repository.saveChatMessage("user", trimmed, regMode)
            } else {
                _ephemeralMessages.value = _ephemeralMessages.value + userMsg
            }

            _uiState.value = ChatUiState.Loading

            val history = messages.value.map { it.senderRole to it.content }
            val context = ConversationContext(
                conversationId = "active_session",
                messageHistory = history,
                currentState = _riskState.value,
                userName = prefs.userName,
                country = "IN"
            )

            val turnResult = orchestrator.processTurn(
                rawMessage = trimmed,
                context = context,
                customApiKey = customKey
            )

            _riskState.value = turnResult.updatedRiskState
            if (allowSave) {
                safetyStateManager.persistState(turnResult.updatedRiskState)
            }

            val reply = turnResult.replyText
            val words = reply.split(" ")
            var accumulated = ""
            for (i in words.indices step 3) {
                val chunk = words.subList(i, minOf(i + 3, words.size)).joinToString(" ") + " "
                accumulated += chunk
                _uiState.value = ChatUiState.Streaming(accumulated)
                delay(35)
            }

            val assistantMsg = ChatMessageEntity(
                senderRole = "assistant",
                content = reply,
                regulationMode = regMode,
                riskLevel = turnResult.riskLevel.id,
                timestamp = kotlinx.datetime.Clock.System.now().toEpochMilliseconds()
            )
            if (allowSave) {
                repository.saveChatMessage("assistant", reply, regMode, riskLevel = turnResult.riskLevel.id)
            } else {
                _ephemeralMessages.value = _ephemeralMessages.value + assistantMsg
            }

            _uiState.value = ChatUiState.Idle
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearChatHistory()
            _ephemeralMessages.value = emptyList()
            safetyStateManager.resetState()
            _riskState.value = RiskState()
            _uiState.value = ChatUiState.Idle
        }
    }

    fun answerSafetyQuestion(
        answer: String,
        selectedRole: ChatbotRole,
        userName: String
    ) {
        sendMessage(answer)
    }

    fun handleConfirmation(
        confirmationType: String,
        selectedRole: ChatbotRole,
        userName: String
    ) {
        sendMessage("I am safe and receiving support.")
    }

    fun resetRiskState() {
        viewModelScope.launch {
            safetyStateManager.resetState()
            _riskState.value = RiskState()
        }
    }
}
