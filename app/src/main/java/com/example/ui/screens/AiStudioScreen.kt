package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AiChatMessage
import com.example.data.AiQuickAction
import com.example.data.SampleData
import com.example.model.IdeaCategory
import com.example.model.TaskPriority
import com.example.ui.components.*
import com.example.ui.theme.LocalNexoraClay
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.viewmodel.NexoraViewModel

@Composable
fun AiStudioScreen(
    aiMessages: List<AiChatMessage>,
    aiLoading: Boolean,
    noticeBanner: String,
    viewModel: NexoraViewModel
) {
    val clay = LocalNexoraClay.current
    val deepReasoning by viewModel.deepReasoningEnabled.collectAsStateWithLifecycle()
    var promptText by remember { mutableStateOf("") }
    var aiModeTab by remember { mutableIntStateOf(0) } // 0=All, 1=Stress Calm, 2=Study & Build
    val listState = rememberLazyListState()

    val filteredActions = remember(aiModeTab) {
        when (aiModeTab) {
            1 -> AiQuickAction.entries.filter { it.isStressSupport }
            2 -> AiQuickAction.entries.filterNot { it.isStressSupport }
            else -> AiQuickAction.entries
        }
    }

    LaunchedEffect(aiMessages.size) {
        if (aiMessages.isNotEmpty()) {
            listState.animateScrollToItem(aiMessages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("ai_studio_screen")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = clay.metallicGold)
                Spacer(Modifier.width(8.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Nexora AI Studio", style = MaterialTheme.typography.headlineSmall, color = clay.textPrimary)
                        LuxuryCrownBadge(text = "CO-PILOT")
                    }
                    Text("Multi-turn stress calm, Class 7 study & builder strategist", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                ClayFilterChip(
                    selected = deepReasoning,
                    onClick = { viewModel.toggleDeepReasoning() },
                    label = if (deepReasoning) "Deep" else "Fast",
                    leadingIcon = { Icon(Icons.Default.Psychology, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("ai_reasoning_toggle")
                )
                IconButton(
                    onClick = { viewModel.clearAiChat() },
                    modifier = Modifier.testTag("ai_clear_btn")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Reset AI conversation", tint = clay.textMuted)
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        val bannerColor = if (viewModel.isLiveFirebaseAi) StatusSuccess else StatusWarning
        ClayCard(
            accentGlow = bannerColor,
            cornerRadius = 20.dp,
            contentPadding = PaddingValues(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (viewModel.isLiveFirebaseAi) Icons.Default.AutoAwesome else Icons.Default.Info,
                    contentDescription = null,
                    tint = bannerColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "$noticeBanner (${if (deepReasoning) "Deep Reasoning ON" else "Fast Mode"})",
                    style = MaterialTheme.typography.bodySmall,
                    color = clay.textPrimary
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        ClaySegmentedControl(
            options = listOf("All Co-Pilot", "Stress Calm AI", "Study & Build"),
            selectedIndex = aiModeTab,
            onSelect = { aiModeTab = it }
        )

        Spacer(Modifier.height(8.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filteredActions) { action ->
                ClayFilterChip(
                    selected = action.isStressSupport && aiModeTab == 1,
                    onClick = { viewModel.runAiQuickAction(action) },
                    label = action.label,
                    leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 6.dp)
        ) {
            items(aiMessages, key = { it.id }) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                ) {
                    ClayCard(
                        elevated = msg.isUser,
                        accentGlow = when {
                            msg.isUser -> clay.accent
                            msg.isError -> StatusDanger
                            else -> null
                        },
                        cornerRadius = 24.dp,
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier.widthIn(max = 330.dp)
                    ) {
                        if (!msg.isUser && msg.isError) {
                            ClayTagBadge(text = "GEMINI NOTICE", color = StatusDanger)
                            Spacer(Modifier.height(6.dp))
                        } else if (!msg.isUser && msg.isSamplePreview) {
                            ClayTagBadge(text = "SAMPLE PREVIEW", color = StatusWarning)
                            Spacer(Modifier.height(6.dp))
                        }
                        Text(
                            text = msg.text.ifBlank { "Connecting to Gemini..." },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (msg.text.isBlank()) clay.textMuted else clay.textPrimary
                        )
                        val hasActions = !msg.isUser && (
                            !msg.suggestedTaskTitle.isNullOrBlank() ||
                                !msg.suggestedIdeaTitle.isNullOrBlank() ||
                                !msg.suggestedGoalTitle.isNullOrBlank() ||
                                (!msg.suggestedFlashcardFront.isNullOrBlank() && !msg.suggestedFlashcardBack.isNullOrBlank())
                            )
                        if (hasActions) {
                            Spacer(Modifier.height(10.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                msg.suggestedTaskTitle?.let { title ->
                                    item {
                                        ClayPillButton(
                                            text = "+ Task: ${title.take(18)}",
                                            onClick = {
                                                viewModel.addTask(
                                                    title = title,
                                                    notes = "Suggested by Nexora AI Co-Pilot",
                                                    category = msg.suggestedTaskCategory,
                                                    priority = TaskPriority.HIGH,
                                                    dueDate = SampleData.todayStr(),
                                                    estimateMinutes = 25
                                                )
                                            },
                                            filled = false
                                        )
                                    }
                                }
                                msg.suggestedIdeaTitle?.let { idea ->
                                    item {
                                        ClayPillButton(
                                            text = "+ Idea: ${idea.take(18)}",
                                            onClick = {
                                                viewModel.addIdea(
                                                    title = idea,
                                                    category = IdeaCategory.TECHNOLOGY,
                                                    problemSolved = "Co-pilot brainstorm",
                                                    possibleSolution = msg.text.take(160),
                                                    difficulty = "Medium",
                                                    requiredSkillsRaw = "Problem-Solving",
                                                    firstStep = "Draft 10-min sketch"
                                                )
                                            },
                                            accentOverride = StatusInfo,
                                            filled = false
                                        )
                                    }
                                }
                                msg.suggestedGoalTitle?.let { goal ->
                                    item {
                                        ClayPillButton(
                                            text = "+ Goal: ${goal.take(18)}",
                                            onClick = {
                                                viewModel.addGoal(
                                                    title = goal,
                                                    reason = "Co-pilot milestone goal",
                                                    targetDate = SampleData.offsetDateStr(30)
                                                )
                                            },
                                            filled = false
                                        )
                                    }
                                }
                                if (!msg.suggestedFlashcardFront.isNullOrBlank() && !msg.suggestedFlashcardBack.isNullOrBlank()) {
                                    item {
                                        ClayPillButton(
                                            text = "+ Flashcard",
                                            onClick = {
                                                viewModel.addFlashcard(
                                                    deck = "AI Study",
                                                    front = msg.suggestedFlashcardFront,
                                                    back = msg.suggestedFlashcardBack
                                                )
                                            },
                                            accentOverride = clay.calmMint,
                                            filled = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (aiLoading) {
                item {
                    ClayCard(cornerRadius = 20.dp, contentPadding = PaddingValues(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = clay.accent)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = if (deepReasoning) "Deep reasoning across your Life OS..." else "Thinking through your Life OS...",
                                style = MaterialTheme.typography.bodySmall,
                                color = clay.textMuted
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        LiquidGlassDock(cornerRadius = 26.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = promptText,
                    onValueChange = { promptText = it },
                    placeholder = { Text("Ask AI to calm stress, plan, quiz, or brainstorm...") },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_prompt_input")
                )
                Spacer(Modifier.width(8.dp))
                FilledIconButton(
                    onClick = {
                        viewModel.sendAiPrompt(promptText)
                        promptText = ""
                    },
                    enabled = promptText.isNotBlank() && !aiLoading,
                    modifier = Modifier.size(48.dp).testTag("ai_send_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send prompt")
                }
            }
        }
    }
}
