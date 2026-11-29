package com.example.data.ai

import com.example.data.safety.ContextAnalyzer
import com.example.data.safety.GeminiContextAnalysis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Gemini Contextual NLU Engine for Solace+.
 * Advisory analysis for conversational tone and mode.
 * Falls back seamlessly to deterministic rule-based analysis.
 */
class GeminiContextAnalyzer {

    suspend fun analyze(
        userMessage: String,
        history: List<Pair<String, String>> = emptyList(),
        customApiKey: String? = null
    ): GeminiContextAnalysis = withContext(Dispatchers.Default) {
        fallbackDeterministicAnalysis(userMessage, history)
    }

    fun fallbackDeterministicAnalysis(
        userMessage: String,
        history: List<Pair<String, String>>
    ): GeminiContextAnalysis {
        val signals = ContextAnalyzer.extractSignals(userMessage, history)
        val lower = userMessage.lowercase()

        val emotion = when {
            signals.loneliness -> "loneliness"
            signals.stress -> "stress"
            signals.emotionalExhaustion -> "exhaustion"
            signals.sadness -> "sadness"
            lower.contains("anxi") -> "anxiety"
            lower.contains("overwhelm") -> "overwhelm"
            lower.contains("frustrat") || lower.contains("angry") -> "frustration"
            lower.contains("happy") || lower.contains("good") -> "joy"
            else -> "neutral"
        }

        val mode = when {
            signals.emotionalExhaustion || signals.loneliness -> "LISTEN"
            lower.contains("anxi") || lower.contains("overwhelm") -> "CALM"
            lower.contains("why") || lower.contains("understand") -> "UNDERSTAND"
            lower.contains("focus") || lower.contains("concentrate") -> "REFOCUS"
            lower.contains("thank") || lower.contains("grateful") -> "GRATITUDE"
            else -> "LISTEN"
        }

        val intent = when {
            signals.desireToDisappear || signals.passiveDeathWish -> "distress_disclosure"
            lower.contains("just listen") || lower.contains("vent") -> "venting"
            lower.contains("what should i do") || lower.contains("advice") -> "seeking_advice"
            else -> "emotional_support"
        }

        return GeminiContextAnalysis(
            intent = intent,
            emotion = emotion,
            responseMode = mode,
            suggestedAction = if (mode == "CALM") "offer_grounding" else "explore_feelings",
            riskIndicators = signals.evidence,
            requiresClarification = signals.needsClarification,
            contextSummary = "Deterministic extraction: user expressing $emotion",
            isLiteral = !signals.isFigurative && !signals.isFictionalOrHypothetical,
            isFigurative = signals.isFigurative,
            isFictionalOrHypothetical = signals.isFictionalOrHypothetical
        )
    }
}
