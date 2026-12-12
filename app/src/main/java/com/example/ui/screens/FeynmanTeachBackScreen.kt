package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.GeniusEngine
import com.example.model.NexoraState
import com.example.ui.components.*
import com.example.ui.theme.LocalNexoraClay
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.viewmodel.NexoraViewModel

@Composable
fun FeynmanTeachBackScreen(
    state: NexoraState,
    viewModel: NexoraViewModel
) {
    val clay = LocalNexoraClay.current
    var subTab by remember { mutableIntStateOf(0) } // 0=4-Step Studio, 1=Mental Models, 2=Saved Audits
    var topicDraft by remember { mutableStateOf("") }
    var explanationDraft by remember { mutableStateOf("") }

    val liveAudit = remember(topicDraft, explanationDraft) {
        GeniusEngine.analyzeFeynmanExplanation(topicDraft, explanationDraft)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("feynman_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                LuxuryCrownBadge(text = "EINSTEIN & FEYNMAN CLARITY")
                Spacer(Modifier.height(6.dp))
                Text("Feynman Teach-Back", style = MaterialTheme.typography.headlineSmall, color = clay.textPrimary)
                Text("Master any concept by explaining it without jargon — then mint 3D flashcards", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
            }
        }

        item {
            ClaySegmentedControl(
                options = listOf("4-Step Studio", "Mental Models", "Saved (${state.feynmanNotes.size})"),
                selectedIndex = subTab,
                onSelect = { subTab = it }
            )
        }

        when (subTab) {
            0 -> {
                item {
                    ClayCard(elevated = true, accentGlow = clay.metallicGold) {
                        Text("Step 1 • Pick a Topic or Chapter", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(state.chapters.take(5)) { ch ->
                                ClayFilterChip(
                                    selected = topicDraft == ch.title,
                                    onClick = { topicDraft = ch.title },
                                    label = ch.title
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = topicDraft,
                            onValueChange = { topicDraft = it },
                            label = { Text("Concept / Theory Title") },
                            placeholder = { Text("e.g., Special Relativity, Recursion, Capacitors") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("feynman_topic_input")
                        )
                        Spacer(Modifier.height(10.dp))
                        Text("Step 2 • Teach It to a Curious 10-Year-Old", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = explanationDraft,
                            onValueChange = { explanationDraft = it },
                            label = { Text("Plain-Language Explanation (no buzzwords!)") },
                            minLines = 4,
                            modifier = Modifier.fillMaxWidth().testTag("feynman_explanation_input")
                        )
                    }
                }

                item {
                    ClayCard(
                        accentGlow = when {
                            liveAudit.score >= 80 -> StatusSuccess
                            liveAudit.score >= 50 -> StatusWarning
                            else -> clay.accent
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Step 3 • Live Clarity & Jargon Audit", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                            ClayTagBadge(
                                text = "Clarity ${liveAudit.score}/100",
                                color = if (liveAudit.score >= 80) StatusSuccess else clay.metallicGold
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(liveAudit.strengths, style = MaterialTheme.typography.bodySmall, color = clay.textPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text("Gap Check: ${liveAudit.gapPrompt}", style = MaterialTheme.typography.bodySmall, color = clay.accent)
                        if (liveAudit.flaggedTerms.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(liveAudit.flaggedTerms) { term ->
                                    ClayTagBadge(text = "Simplify: $term", color = StatusDanger)
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        ClayPillButton(
                            text = "Step 4 • Save Clarity Audit",
                            onClick = {
                                if (topicDraft.isNotBlank() && explanationDraft.isNotBlank()) {
                                    viewModel.saveFeynmanNote(topicDraft, explanationDraft)
                                    topicDraft = ""
                                    explanationDraft = ""
                                }
                            },
                            enabled = topicDraft.isNotBlank() && explanationDraft.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().testTag("save_feynman_btn")
                        )
                    }
                }
            }

            1 -> {
                val models = GeniusEngine.mentalModelsLibrary()
                items(models, key = { it.id }) { model ->
                    ClayCard(elevated = model.id == "mm_einstein" || model.id == "mm_musk_fp") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ClayTagBadge(text = model.thinker, color = clay.metallicGold)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(model.name, style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text(model.summary, style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                        Spacer(Modifier.height(10.dp))
                        ClayPillButton(
                            text = "Apply Model in Studio",
                            onClick = {
                                if (topicDraft.isBlank()) topicDraft = model.name
                                explanationDraft = model.promptStarter
                                subTab = 0
                            },
                            filled = false
                        )
                    }
                }
            }

            else -> {
                if (state.feynmanNotes.isEmpty()) {
                    item {
                        ClayCard {
                            Text("No saved Feynman audits yet. Complete one in the 4-Step Studio tab!", style = MaterialTheme.typography.bodyMedium, color = clay.textMuted)
                        }
                    }
                }
                items(state.feynmanNotes, key = { it.id }) { note ->
                    ClayCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ClayTagBadge(
                                text = "Simplicity ${note.simplicityScore}/100",
                                color = if (note.simplicityScore >= 85) StatusSuccess else clay.metallicGold
                            )
                            IconButton(onClick = { viewModel.deleteFeynmanNote(note.id) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Feynman note", tint = clay.textMuted)
                            }
                        }
                        Text(note.topic, style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text(note.simpleExplanation, style = MaterialTheme.typography.bodySmall, color = clay.textPrimary)
                        if (note.gapPrompt.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text("Next polish: ${note.gapPrompt}", style = MaterialTheme.typography.labelSmall, color = clay.accent)
                        }
                        Spacer(Modifier.height(10.dp))
                        ClayPillButton(
                            text = "Export to 3D Flashcards",
                            onClick = { viewModel.convertFeynmanToFlashcard(note) },
                            filled = false,
                            icon = { Icon(Icons.Default.Style, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                    }
                }
            }
        }
    }
}
