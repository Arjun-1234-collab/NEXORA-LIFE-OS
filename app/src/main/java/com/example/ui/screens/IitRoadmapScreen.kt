package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.NexoraState
import com.example.ui.components.*
import com.example.ui.theme.LocalNexoraClay
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.viewmodel.NexoraViewModel

@Composable
fun IitRoadmapScreen(
    state: NexoraState,
    viewModel: NexoraViewModel
) {
    val clay = LocalNexoraClay.current
    var selectedStageId by remember(state.iitRoadmap.size) {
        mutableStateOf(state.iitRoadmap.firstOrNull()?.id ?: "iit_c7")
    }
    var newMilestoneDraft by remember { mutableStateOf("") }

    val totalMilestones = state.iitRoadmap.sumOf { it.milestones.size }
    val doneMilestones = state.iitRoadmap.sumOf { s -> s.milestones.count { it.done } }
    val overallPct = if (totalMilestones > 0) (doneMilestones * 100) / totalMilestones else 0

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("iit_roadmap_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ClayCard(elevated = true, accentGlow = clay.accent) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        ClayTagBadge(text = "BALANCED MULTI-YEAR PATH", color = StatusSuccess)
                        Spacer(Modifier.height(6.dp))
                        Text("IIT Bombay Roadmap", style = MaterialTheme.typography.headlineSmall, color = clay.textPrimary)
                        Text(
                            "Curiosity first in Class 7, steady foundations in Classes 8–10, and structured JEE prep in Classes 11–12—never stressful cramming.",
                            style = MaterialTheme.typography.bodySmall,
                            color = clay.textMuted
                        )
                    }
                    ProgressRingCanvas(
                        progress = overallPct / 100f,
                        label = "$overallPct%",
                        subLabel = "$doneMilestones/$totalMilestones",
                        ringSize = 80.dp,
                        accent = StatusSuccess
                    )
                }
                if (state.iitRoadmap.isEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    ClayPillButton(
                        text = "Load Class 7–12 IIT Bombay Roadmap",
                        onClick = { viewModel.seedIitRoadmap() },
                        modifier = Modifier.fillMaxWidth().testTag("seed_iit_roadmap_btn")
                    )
                }
            }
        }

        if (state.iitRoadmap.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.iitRoadmap, key = { it.id }) { stage ->
                        ClayFilterChip(
                            selected = selectedStageId == stage.id,
                            onClick = { selectedStageId = stage.id },
                            label = stage.gradeLabel
                        )
                    }
                }
            }

            val current = state.iitRoadmap.firstOrNull { it.id == selectedStageId } ?: state.iitRoadmap.first()
            val stageDone = current.milestones.count { it.done }
            val stageTotal = current.milestones.size
            val stagePct = if (stageTotal > 0) (stageDone * 100) / stageTotal else 0

            item(key = current.id) {
                var reflectionDraft by remember(current.id, current.reflectionNote) { mutableStateOf(current.reflectionNote) }

                ClayCard(elevated = true, accentGlow = StatusInfo) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ClayTagBadge(text = current.gradeLabel.uppercase(), color = clay.accent)
                        Text("$stageDone / $stageTotal milestones ($stagePct%)", style = MaterialTheme.typography.labelSmall, color = StatusSuccess)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(current.title, style = MaterialTheme.typography.titleLarge, color = clay.textPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text(current.description, style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { stagePct / 100f },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = StatusSuccess,
                        trackColor = clay.cardElevated
                    )

                    Spacer(Modifier.height(12.dp))
                    Text("Milestones", style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                    current.milestones.forEach { m ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = m.done,
                                onCheckedChange = { viewModel.toggleIitMilestone(current.id, m.id) }
                            )
                            Text(m.text, style = MaterialTheme.typography.bodySmall, color = clay.textPrimary)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newMilestoneDraft,
                            onValueChange = { newMilestoneDraft = it },
                            label = { Text("Add Custom Milestone") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = {
                            if (newMilestoneDraft.isNotBlank()) {
                                viewModel.addIitMilestone(current.id, newMilestoneDraft)
                                newMilestoneDraft = ""
                            }
                        }) {
                            Icon(Icons.Default.AddCircle, contentDescription = "Add milestone", tint = clay.accent)
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text("Skills to Build", style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                    Spacer(Modifier.height(4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(current.skillsToLearn) { sk ->
                            ClayTagBadge(text = sk, color = StatusInfo)
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text("Recommended Resources", style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                    current.readingResources.forEach { res ->
                        Text("• $res", style = MaterialTheme.typography.bodySmall, color = clay.textMuted, modifier = Modifier.padding(vertical = 2.dp))
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = reflectionDraft,
                        onValueChange = { reflectionDraft = it },
                        label = { Text("${current.gradeLabel} Reflection Note") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    ClayPillButton(
                        text = "Save Stage Reflection",
                        onClick = { viewModel.saveIitReflection(current.id, reflectionDraft) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Achievement History integration from Achievement Museum
        item {
            ClayCard {
                Text("Academic & Milestone Highlights", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                Spacer(Modifier.height(6.dp))
                val schoolWins = state.achievements.take(5)
                if (schoolWins.isEmpty()) {
                    Text("Celebrate completed school wins and milestones in the Achievement Museum—they appear here automatically.", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                } else {
                    schoolWins.forEach { ach ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ach.title, style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                                Text("${ach.category.label} • ${ach.date}", style = MaterialTheme.typography.labelSmall, color = clay.accent)
                            }
                            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = StatusSuccess)
                        }
                    }
                }
            }
        }
    }
}
