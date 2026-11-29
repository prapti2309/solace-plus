package com.example.data.local.entity

import kotlinx.serialization.Serializable

@Serializable
data class MoodEntryEntity(
    val id: Long = 0,
    val mood: String, // Happy, Calm, Neutral, Sad, Anxious, Angry, Overwhelmed
    val valence: Int, // 1..10
    val intensity: Int, // 1..10
    val tags: String, // Comma-separated tags
    val note: String,
    val timestamp: Long = 0L
)

@Serializable
data class JournalEntryEntity(
    val id: Long = 0,
    val title: String,
    val content: String,
    val associatedMood: String? = null,
    val tags: String = "",
    val wordCount: Int = 0,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val isDeleted: Boolean = false
)

@Serializable
data class ChatMessageEntity(
    val id: Long = 0,
    val senderRole: String, // "user", "assistant", "system"
    val content: String,
    val regulationMode: String = "LISTEN",
    val contextAnchor: String? = null,
    val riskLevel: String? = null,
    val timestamp: Long = 0L
)

@Serializable
data class SafetyStateEntity(
    val conversationId: String = "active_session",
    val currentLevel: String = "LEVEL_0_NORMAL",
    val highestLevel: String = "LEVEL_0_NORMAL",
    val conversationState: String = "NORMAL",
    val unresolvedSafetyConcern: Boolean = false,
    val emergencyTriggered: Boolean = false,
    val lastAssessment: String = "",
    val lastScreeningQuestionAsked: String? = null,
    val awaitingScreeningAnswer: Boolean = false,
    val pendingQuestionId: String? = null,
    val lastAnsweredQuestionId: String? = null,
    val lastAnswer: String? = null,
    val questionAnswersJson: String = "",
    val turnCount: Int = 0,
    val helpRecommended: Boolean = false,
    val humanSupportContacted: Boolean = false,
    val safetyConfirmed: Boolean = false,
    val lastConfirmationType: String? = null,
    val updatedAt: Long = 0L
)

@Serializable
data class RegulationSessionEntity(
    val id: Long = 0,
    val activityId: String,
    val activityTitle: String,
    val category: String,
    val durationSeconds: Int,
    val rating: Int = 5, // 1..5 stars
    val note: String = "",
    val timestamp: Long = 0L
)

@Serializable
data class UserPreferencesEntity(
    val id: Int = 1,
    val userName: String = "Sanctuary",
    val userEmail: String = "",
    val isLoggedIn: Boolean = false,
    val pinnedTheme: String? = null, // null for dynamic mood response
    val isDarkMode: Boolean = false,
    val appearanceMode: String = "system", // "system", "light", "dark"
    val reducedMotion: Boolean = false,
    val aiPersonalisationConsent: Boolean = true,
    val memorySavingPermissionAsked: Boolean = false, // Has user been prompted for memory permission?
    val allowMemorySaving: Boolean = true, // User's choice on whether to save AI memories
    val customGeminiApiKey: String = "" // Optional custom Gemini API key entered by user in Settings
)

@Serializable
data class UserAccountEntity(
    val email: String,
    val displayName: String,
    val passwordHash: String,
    val createdAt: Long = 0L
)
