package com.example.data.repository

import com.example.data.local.entity.ChatMessageEntity
import com.example.data.local.entity.JournalEntryEntity
import com.example.data.local.entity.MoodEntryEntity
import com.example.data.local.entity.RegulationSessionEntity
import com.example.data.local.entity.SafetyStateEntity
import com.example.data.local.entity.UserAccountEntity
import com.example.data.local.entity.UserPreferencesEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Clock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class SolaceRepository {

    private val _moods = MutableStateFlow<List<MoodEntryEntity>>(emptyList())
    val allMoodEntries: Flow<List<MoodEntryEntity>> = _moods.asStateFlow()
    val latestMoodEntry: Flow<MoodEntryEntity?> = _moods.map { it.maxByOrNull { m -> m.timestamp } }

    private val _journals = MutableStateFlow<List<JournalEntryEntity>>(emptyList())
    val allJournalEntries: Flow<List<JournalEntryEntity>> = _journals.map { list -> list.filter { !it.isDeleted } }

    private val _chatMessages = MutableStateFlow<List<ChatMessageEntity>>(emptyList())
    val allChatMessages: Flow<List<ChatMessageEntity>> = _chatMessages.asStateFlow()

    private val _safetyState = MutableStateFlow<SafetyStateEntity?>(SafetyStateEntity())
    val activeSafetyState: Flow<SafetyStateEntity?> = _safetyState.asStateFlow()

    private val _regulationSessions = MutableStateFlow<List<RegulationSessionEntity>>(emptyList())
    val allRegulationSessions: Flow<List<RegulationSessionEntity>> = _regulationSessions.asStateFlow()

    private val _userPreferences = MutableStateFlow(UserPreferencesEntity())
    val userPreferences: Flow<UserPreferencesEntity?> = _userPreferences.asStateFlow()

    private val _accounts = MutableStateFlow<Map<String, UserAccountEntity>>(emptyMap())

    private var currentIdCounter = 1000L

    private fun currentTime(): Long = Clock.System.now().toEpochMilliseconds()

    suspend fun saveMoodEntry(
        mood: String,
        valence: Int,
        intensity: Int,
        tags: String,
        note: String
    ): Long {
        val id = ++currentIdCounter
        val entry = MoodEntryEntity(
            id = id,
            mood = mood,
            valence = valence,
            intensity = intensity,
            tags = tags,
            note = note,
            timestamp = currentTime()
        )
        _moods.value = listOf(entry) + _moods.value
        return id
    }

    suspend fun deleteMoodEntry(id: Long) {
        _moods.value = _moods.value.filter { it.id != id }
    }

    fun getJournalEntryById(id: Long): Flow<JournalEntryEntity?> {
        return _journals.map { list -> list.firstOrNull { it.id == id && !it.isDeleted } }
    }

    suspend fun saveJournalEntry(
        id: Long = 0,
        title: String,
        content: String,
        associatedMood: String? = null,
        tags: String = ""
    ): Long {
        val wordCount = content.trim().split("\\s+".toRegex()).filter { it.isNotBlank() }.size
        val effectiveId = if (id == 0L) ++currentIdCounter else id
        val now = currentTime()

        val existing = _journals.value.firstOrNull { it.id == effectiveId }
        val entry = JournalEntryEntity(
            id = effectiveId,
            title = title.ifBlank { "Gentle Reflection" },
            content = content,
            associatedMood = associatedMood,
            tags = tags,
            wordCount = wordCount,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
            isDeleted = false
        )

        _journals.value = listOf(entry) + _journals.value.filter { it.id != effectiveId }
        return effectiveId
    }

    suspend fun deleteJournalEntry(id: Long) {
        _journals.value = _journals.value.map {
            if (it.id == id) it.copy(isDeleted = true) else it
        }
    }

    suspend fun getSafetyStateSync(conversationId: String = "active_session"): SafetyStateEntity? {
        return _safetyState.value
    }

    suspend fun saveSafetyState(state: SafetyStateEntity) {
        _safetyState.value = state.copy(updatedAt = currentTime())
    }

    suspend fun clearSafetyState(conversationId: String = "active_session") {
        _safetyState.value = SafetyStateEntity(conversationId = conversationId, updatedAt = currentTime())
    }

    suspend fun saveChatMessage(
        senderRole: String,
        content: String,
        regulationMode: String = "LISTEN",
        contextAnchor: String? = null,
        riskLevel: String? = null
    ): Long {
        val id = ++currentIdCounter
        val message = ChatMessageEntity(
            id = id,
            senderRole = senderRole,
            content = content,
            regulationMode = regulationMode,
            contextAnchor = contextAnchor,
            riskLevel = riskLevel,
            timestamp = currentTime()
        )
        _chatMessages.value = _chatMessages.value + message
        return id
    }

    suspend fun clearChatHistory() {
        _chatMessages.value = emptyList()
    }

    suspend fun saveRegulationSession(
        activityId: String,
        activityTitle: String,
        category: String,
        durationSeconds: Int,
        rating: Int = 5,
        note: String = ""
    ): Long {
        val id = ++currentIdCounter
        val session = RegulationSessionEntity(
            id = id,
            activityId = activityId,
            activityTitle = activityTitle,
            category = category,
            durationSeconds = durationSeconds,
            rating = rating,
            note = note,
            timestamp = currentTime()
        )
        _regulationSessions.value = listOf(session) + _regulationSessions.value
        return id
    }

    suspend fun updateSanctuaryName(name: String) {
        _userPreferences.value = _userPreferences.value.copy(userName = name.trim().ifBlank { "Sanctuary" })
    }

    suspend fun updateAppearanceMode(mode: String) {
        val isDark = mode.equals("dark", ignoreCase = true)
        _userPreferences.value = _userPreferences.value.copy(appearanceMode = mode, isDarkMode = isDark)
    }

    suspend fun updatePinnedTheme(theme: String?) {
        _userPreferences.value = _userPreferences.value.copy(pinnedTheme = theme)
    }

    suspend fun updateAiConsent(consent: Boolean) {
        _userPreferences.value = _userPreferences.value.copy(aiPersonalisationConsent = consent)
    }

    suspend fun updateMemoryPermission(asked: Boolean, allowed: Boolean) {
        _userPreferences.value = _userPreferences.value.copy(
            memorySavingPermissionAsked = asked,
            allowMemorySaving = allowed
        )
    }

    suspend fun updateCustomGeminiApiKey(key: String) {
        _userPreferences.value = _userPreferences.value.copy(customGeminiApiKey = key.trim())
    }

    suspend fun setLoginState(isLoggedIn: Boolean, email: String = "", name: String = "") {
        _userPreferences.value = _userPreferences.value.copy(
            isLoggedIn = isLoggedIn,
            userEmail = email,
            userName = if (name.isNotBlank()) name else _userPreferences.value.userName
        )
    }

    suspend fun getAccountByEmail(email: String): UserAccountEntity? {
        return _accounts.value[email.trim().lowercase()]
    }

    suspend fun createAccount(email: String, name: String, passwordHash: String) {
        val cleanEmail = email.trim().lowercase()
        val account = UserAccountEntity(
            email = cleanEmail,
            displayName = name.trim(),
            passwordHash = passwordHash,
            createdAt = currentTime()
        )
        _accounts.value = _accounts.value + (cleanEmail to account)
    }

    suspend fun exportAllDataAsJson(): String {
        val prefs = _userPreferences.value
        val root = buildJsonObject {
            put("exportedAt", currentTime())
            put("sanctuaryUser", prefs.userName)
            put("appearanceMode", prefs.appearanceMode)
            put("moodEntriesCount", _moods.value.size)
            put("journalEntriesCount", _journals.value.size)
            put("chatMessagesCount", _chatMessages.value.size)
            put("regulationSessionsCount", _regulationSessions.value.size)
        }
        return Json.encodeToString(kotlinx.serialization.json.JsonObject.serializer(), root)
    }

    suspend fun clearAllLocalData() {
        _moods.value = emptyList()
        _journals.value = emptyList()
        _chatMessages.value = emptyList()
        _regulationSessions.value = emptyList()
        _safetyState.value = SafetyStateEntity()
    }

    suspend fun migrateLegacyDefaultName(legacyName: String, newName: String) {
        if (_userPreferences.value.userName.equals(legacyName, ignoreCase = true)) {
            _userPreferences.value = _userPreferences.value.copy(userName = newName)
        }
    }
}
