package com.example.data

import android.util.Log
import com.example.model.*
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import java.util.UUID

enum class AiQuickAction(val label: String, val promptHint: String, val isStressSupport: Boolean = false) {
    STRESS_SOS("Calm Stress SOS", "Guide me through immediate nervous system calm and grounding right now.", true),
    THOUGHT_REFRAME("Reframe Anxious Thought", "Help me gently reframe overwhelm or self-doubt using calm cognitive logic.", true),
    EXAM_BREATHER("Pre-Exam Calm Plan", "Give me a grounded pre-exam breathing & bite-sized confidence plan.", true),
    THOUGHT_EXPERIMENT("Einstein Thought Exp.", "Design a vivid Einstein-style Gedankenexperiment for my current goal or study topic."),
    FIRST_PRINCIPLES("First-Principles Audit", "Strip my active project down to physical truths and delete unnecessary steps."),
    FEYNMAN_CHECK("Feynman Clarity Check", "Test how simply I understand my latest topic and point out jargon gaps."),
    DAILY_PLAN("Build My Day Plan", "Create an optimal 90-minute focus & recovery schedule for today."),
    STUDY_COACH("Quiz & Explain Topic", "Help me master my due spaced-revision chapters with active recall."),
    PROJECT_BREAKDOWN("Architect Next Sprint", "Break down my active Nexora / ImpactOS project into crisp engineering steps."),
    WEEKLY_INSIGHT("Reflect & Recharge", "Analyze my momentum, tasks, and wellbeing for gentle next steps.")
}

data class AiChatMessage(
    val id: String = "ai_${UUID.randomUUID()}",
    val isUser: Boolean,
    val text: String,
    val isSamplePreview: Boolean = false,
    val isError: Boolean = false,
    val suggestedTaskTitle: String? = null,
    val suggestedTaskCategory: LifeCategory = LifeCategory.ACADEMICS,
    val suggestedIdeaTitle: String? = null,
    val suggestedGoalTitle: String? = null,
    val suggestedFlashcardFront: String? = null,
    val suggestedFlashcardBack: String? = null
)

interface AiRepository {
    val isLiveFirebaseAi: Boolean
    val noticeBanner: String
    suspend fun sendPrompt(prompt: String, state: NexoraState): AiChatMessage
    suspend fun sendPromptStreaming(
        prompt: String,
        state: NexoraState,
        history: List<AiChatMessage> = emptyList(),
        deepReasoning: Boolean = false,
        onPartialText: (String) -> Unit
    ): AiChatMessage
    suspend fun runQuickAction(
        action: AiQuickAction,
        state: NexoraState,
        history: List<AiChatMessage> = emptyList(),
        deepReasoning: Boolean = false,
        onPartialText: (String) -> Unit = {}
    ): AiChatMessage
}

/**
 * Live Firebase AI Logic implementation powered by Gemini 4 Hydrogen with automatic
 * Gemini 3.5 Flash-Lite failover, multi-turn conversation memory, and App Check attestation.
 */
class FirebaseNexoraAiRepository : AiRepository {
    override val isLiveFirebaseAi: Boolean = true
    override val noticeBanner: String =
        "Live Gemini AI Active — Multi-turn memory, Deep Reasoning toggle & full Life OS telemetry."

    private val systemPrompt = content {
        text(
            "You are the NEXORA LIFE OS Executive & Polymath Co-Pilot ('Plan Your Life. Build Your Future.'). " +
                "You support mental calm & stress relief (4-7-8 breathing, CBT cognitive reframing, grounding), " +
                "Class 7 balanced mastery (Feynman simplicity, 1-1-3-7-30 spaced repetition, curiosity without JEE pressure), " +
                "NEXORA Lab divisions (OS/Linux, AI/Python, Robotics, Mobility, Smart Systems), " +
                "Floppy Pixels creator production, ImpactOS, and first-principles thinking. " +
                "Be warm, calm, concise, crystal-clear, encouraging, and practical. " +
                "At the very end (optional, max 1-2 tags), you may include one action tag on its own line if genuinely helpful:\n" +
                "SUGGESTED_TASK: <concise task title>\n" +
                "SUGGESTED_IDEA: <concise idea title>\n" +
                "SUGGESTED_GOAL: <concise goal title>\n" +
                "SUGGESTED_FLASHCARD: <short question> | <short answer>"
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemPrompt
        )

    private val primaryQuickModel by lazy { createModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val primaryDeepModel by lazy { createModel("gemini-4-hydrogen", ThinkingLevel.MEDIUM) }
    private val fallbackModel by lazy { createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(deepReasoning: Boolean, block: suspend (GenerativeModel) -> T): T {
        val primary = if (deepReasoning) primaryDeepModel else primaryQuickModel
        try {
            return withTimeout(if (deepReasoning) 40_000L else PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun buildContextPrompt(userPrompt: String, state: NexoraState): String {
        val privacy = state.aiPrivacy
        val profile = state.userProfile
        if (!privacy.aiPersonalizationEnabled || !profile.aiSuggestionsEnabled) {
            return buildString {
                appendLine("Personalization Privacy Mode: Disabled by user. Do not rely on saved personal goals, interests, or routine.")
                appendLine()
                append("User Request: ")
                append(userPrompt)
            }
        }

        val today = SampleData.todayStr()
        return buildString {
            appendLine("User: ${state.settings.userName} | Focus Mode: ${profile.recommendedFocus.label} | Today: $today")
            if (profile.educationStage.isNotBlank()) {
                appendLine("Stage: ${profile.educationStage} | Language: ${profile.language.ifBlank { "English" }}")
            }
            if (privacy.shareInterestsWithAi && (profile.interests.isNotEmpty() || profile.ambitions.isNotEmpty())) {
                appendLine("Interests: ${profile.interests.take(6).joinToString(", ").ifBlank { "general" }} | Ambitions: ${profile.ambitions.take(4).joinToString(", ").ifBlank { "none" }}")
            }
            if (privacy.shareGoalsWithAi) {
                val openTasks = state.tasks.filter { it.status != TaskStatus.DONE }.take(6)
                    .joinToString("; ") { "${it.title} [${it.priority.label}, due ${it.dueDate}]" }
                val activeGoals = state.goals.take(4).joinToString("; ") { "${it.title} (${it.progressPercent}%)" }
                appendLine("Tasks (${state.tasks.count { it.status != TaskStatus.DONE }} open / ${state.tasks.size} total): ${openTasks.ifBlank { "none" }}")
                appendLine("Goals: ${activeGoals.ifBlank { "none" }}")
            }
            if (privacy.shareProjectsWithAi) {
                val dueChapters = state.chapters.filter {
                    it.nextReviewDate.isNotEmpty() && it.nextReviewDate <= today && it.masteryState != ChapterMasteryState.UNDERSTOOD
                }.take(5).joinToString("; ") { "${it.subject}: ${it.title} [${it.masteryState.label}]" }
                val divisions = state.subsystems.joinToString("; ") { "${it.name} (${it.status.label})" }
                appendLine("Study Due Revisions: ${dueChapters.ifBlank { "none" }} | NEXORA Divisions: ${divisions.ifBlank { "none" }}")
            }
            if (privacy.shareRoutineWithAi) {
                val latestStress = state.stressCheckIns.maxByOrNull { it.timestampMillis }
                val focusMins = state.pomodoroSessions.sumOf { it.durationMinutes }
                appendLine("Availability: ${profile.dailyAvailability} | Focus logged: ${focusMins}m | Latest Stress Log: ${latestStress?.let { "${it.stressLevel}/5 (${it.trigger})" } ?: "none"}")
            }
            appendLine()
            append("User Request: ")
            append(userPrompt)
        }
    }

    private fun buildChatHistory(history: List<AiChatMessage>): List<Content> =
        history
            .filter { !it.isError && it.text.isNotBlank() }
            .takeLast(10)
            .map { msg ->
                content(role = if (msg.isUser) "user" else "model") {
                    text(msg.text)
                }
            }

    override suspend fun sendPrompt(prompt: String, state: NexoraState): AiChatMessage =
        sendPromptStreaming(prompt, state, emptyList(), false) {}

    override suspend fun sendPromptStreaming(
        prompt: String,
        state: NexoraState,
        history: List<AiChatMessage>,
        deepReasoning: Boolean,
        onPartialText: (String) -> Unit
    ): AiChatMessage {
        val fullPrompt = buildContextPrompt(prompt, state)
        val priorContents = buildChatHistory(history)
        return try {
            val fullText = runWithFallback(deepReasoning) { model ->
                val buffer = StringBuilder()
                val chat = model.startChat(history = priorContents)
                chat.sendMessageStream(fullPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        onPartialText(buffer.toString())
                    }
                }
                buffer.toString()
            }
            if (fullText.isBlank()) {
                AiChatMessage(
                    isUser = false,
                    text = "Gemini returned an empty response. Please try rephrasing your question.",
                    isError = true
                )
            } else {
                parseStructuredReply(prompt, fullText)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini streaming timed out after fallback attempt", e)
            AiChatMessage(
                isUser = false,
                text = "Request timed out while waiting for Gemini. Please check your connection and try again.",
                isError = true
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini AI request failed", e)
            AiChatMessage(
                isUser = false,
                text = e.localizedMessage ?: "Gemini AI failed to respond.",
                isError = true
            )
        }
    }

    private fun parseStructuredReply(prompt: String, raw: String): AiChatMessage {
        var taskTitle: String? = null
        var ideaTitle: String? = null
        var goalTitle: String? = null
        var fcFront: String? = null
        var fcBack: String? = null

        val keptLines = mutableListOf<String>()
        raw.lines().forEach { line ->
            val trimmed = line.trim()
            when {
                trimmed.startsWith("SUGGESTED_TASK:", ignoreCase = true) ->
                    taskTitle = trimmed.substringAfter(":").trim().takeIf { it.isNotBlank() }
                trimmed.startsWith("SUGGESTED_IDEA:", ignoreCase = true) ->
                    ideaTitle = trimmed.substringAfter(":").trim().takeIf { it.isNotBlank() }
                trimmed.startsWith("SUGGESTED_GOAL:", ignoreCase = true) ->
                    goalTitle = trimmed.substringAfter(":").trim().takeIf { it.isNotBlank() }
                trimmed.startsWith("SUGGESTED_FLASHCARD:", ignoreCase = true) -> {
                    val payload = trimmed.substringAfter(":").trim()
                    val parts = payload.split("|", limit = 2)
                    if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                        fcFront = parts[0].trim()
                        fcBack = parts[1].trim()
                    }
                }
                else -> keptLines.add(line)
            }
        }

        val lower = prompt.lowercase()
        val cat = when {
            "stress" in lower || "calm" in lower || "anxi" in lower || "breath" in lower -> LifeCategory.WELLBEING
            "code" in lower || "robot" in lower || "invent" in lower || "project" in lower -> LifeCategory.PROJECTS
            "floppy" in lower || "video" in lower -> LifeCategory.CREATOR
            else -> LifeCategory.ACADEMICS
        }

        return AiChatMessage(
            isUser = false,
            text = keptLines.joinToString("\n").trim(),
            isSamplePreview = false,
            suggestedTaskTitle = taskTitle,
            suggestedTaskCategory = cat,
            suggestedIdeaTitle = ideaTitle,
            suggestedGoalTitle = goalTitle,
            suggestedFlashcardFront = fcFront,
            suggestedFlashcardBack = fcBack
        )
    }

    override suspend fun runQuickAction(
        action: AiQuickAction,
        state: NexoraState,
        history: List<AiChatMessage>,
        deepReasoning: Boolean,
        onPartialText: (String) -> Unit
    ): AiChatMessage = sendPromptStreaming("${action.label}: ${action.promptHint}", state, history, deepReasoning, onPartialText)

    private companion object {
        const val TAG = "NexoraGeminiAI"
        const val PRIMARY_TIMEOUT_MS = 25_000L
        const val FALLBACK_TIMEOUT_MS = 35_000L
        val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded"
        )
    }
}

/**
 * Local fallback preview kept strictly for offline unit tests.
 */
class PlaceholderNexoraAiRepository : AiRepository {
    override val isLiveFirebaseAi: Boolean = false
    override val noticeBanner: String =
        "Preview Mode: Live Gemini AI requires Firebase AI Logic."

    override suspend fun sendPrompt(prompt: String, state: NexoraState): AiChatMessage =
        sendPromptStreaming(prompt, state, emptyList(), false) {}

    override suspend fun sendPromptStreaming(
        prompt: String,
        state: NexoraState,
        history: List<AiChatMessage>,
        deepReasoning: Boolean,
        onPartialText: (String) -> Unit
    ): AiChatMessage {
        val openTasks = state.tasks.filter { it.status != TaskStatus.DONE }
        val topTask = openTasks.maxByOrNull { it.priority.weight }
        val text = "[Sample AI Preview]\n\nScanned ${openTasks.size} open tasks, ${state.chapters.size} chapters, and ${state.arenaStats.xp} Arena XP."
        onPartialText(text)
        return AiChatMessage(
            isUser = false,
            text = text,
            isSamplePreview = true,
            suggestedTaskTitle = topTask?.title ?: "25m Focus Sprint",
            suggestedTaskCategory = topTask?.category ?: LifeCategory.ACADEMICS
        )
    }

    override suspend fun runQuickAction(
        action: AiQuickAction,
        state: NexoraState,
        history: List<AiChatMessage>,
        deepReasoning: Boolean,
        onPartialText: (String) -> Unit
    ): AiChatMessage = sendPromptStreaming(action.promptHint, state, history, deepReasoning, onPartialText)
}
