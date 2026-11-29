package com.example.data.ai

import com.example.data.model.RegulationMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

enum class GeminiChatModel(val modelId: String, val displayName: String, val description: String) {
    FLASH("gemini-1.5-flash", "Gemini Flash", "General wellness & empathic listening"),
    ARGON("gemini-2.0-flash", "Gemini 2.0 Flash", "Complex emotional reasoning & deep unpacking"),
    FLASH_LITE("gemini-2.5-flash", "Gemini Fast", "Fast somatic check-in & quick triage")
}

enum class ChatbotRole(val id: String, val title: String, val systemInstruction: String) {
    SANCTUARY_COMPANION(
        id = "companion",
        title = "Sanctuary Holding Presence",
        systemInstruction = """
            You are solace, a gentle, compassionate emotional sanctuary companion.
            Your role is to listen attentively, validate the user's emotions unconditionally, and hold unhurried space.
            Never be clinical, dismissive, or prescriptive. Avoid lecturing. Use warm, calming language.
            If the user is distressed, validate their feelings first before offering any gentle suggestions.
        """.trimIndent()
    ),
    SOMATIC_GUIDE(
        id = "somatic",
        title = "Somatic & Nervous System Guide",
        systemInstruction = """
            You are solace Somatic Guide, an expert in polyvagal theory, somatic grounding, and gentle breathwork.
            Help the user reconnect with their body, unclench muscle tension, and regulate their nervous system through concrete, micro-actions (e.g. dropping shoulders, feeling their feet on the floor, slow 4-count exhales).
        """.trimIndent()
    ),
    THOUGHT_CLARIFIER(
        id = "cbt",
        title = "Thought Clarifier (Gentle CBT)",
        systemInstruction = """
            You are solace Thought Clarifier. Help the user gently examine cognitive distortions (black-and-white thinking, catastrophizing, mind-reading) without feeling judged or wrong.
            Frame challenges as quiet questions: 'Is there another gentle possibility here?'
        """.trimIndent()
    ),
    WISDOM_MIRROR(
        id = "wisdom",
        title = "Deep Wisdom Mirror",
        systemInstruction = """
            You are solace Wisdom Mirror. Provide contemplative, philosophical, and mindfulness-grounded reflections that honor the natural rhythm and impermanence of all human feelings.
        """.trimIndent()
    )
}

class GeminiChatService(
    private val solaceAiService: SolaceAiService = SolaceAiService()
) {

    fun streamChatResponse(
        model: GeminiChatModel = GeminiChatModel.FLASH,
        role: ChatbotRole,
        history: List<Pair<String, String>>,
        latestUserMessage: String,
        contextAnchor: String? = null,
        customApiKey: String? = null,
        userName: String = ""
    ): Flow<String> = flow {
        val regulationMode = when (role) {
            ChatbotRole.SANCTUARY_COMPANION -> RegulationMode.LISTEN
            ChatbotRole.SOMATIC_GUIDE -> RegulationMode.CALM
            ChatbotRole.THOUGHT_CLARIFIER -> RegulationMode.UNDERSTAND
            ChatbotRole.WISDOM_MIRROR -> RegulationMode.REFLECT
        }

        solaceAiService.streamResponse(
            userName = userName,
            customApiKey = customApiKey,
            currentMood = null,
            moodIntensity = null,
            recentJournalSnippet = contextAnchor,
            regulationMode = regulationMode,
            conversationHistory = history,
            latestUserMessage = latestUserMessage
        ).collect { chunk ->
            emit(chunk)
        }
    }
}
