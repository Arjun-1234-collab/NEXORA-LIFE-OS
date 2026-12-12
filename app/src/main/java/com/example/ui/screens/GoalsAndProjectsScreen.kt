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
import com.example.data.SampleData
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.LocalNexoraClay
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.viewmodel.NexoraViewModel

@Composable
fun GoalsAndProjectsScreen(
    state: NexoraState,
    viewModel: NexoraViewModel,
    initialTab: Int = 0
) {
    val clay = LocalNexoraClay.current
    var tab by remember(initialTab) { mutableIntStateOf(initialTab) } // 0=Goals, 1=NEXORA Tech Lab
    var showAddGoal by remember { mutableStateOf(false) }
    var showAddSubsystem by remember { mutableStateOf(false) }
    var checkInGoal by remember { mutableStateOf<GoalItem?>(null) }
    var addMilestoneGoal by remember { mutableStateOf<GoalItem?>(null) }
    var selectedSubsystemId by remember(state.subsystems.size) { mutableStateOf(state.subsystems.firstOrNull()?.id ?: "sub_os") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("goals_projects_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(if (tab == 0) "Long-Term Goals" else "NEXORA Technology Lab", style = MaterialTheme.typography.headlineSmall, color = clay.textPrimary)
                    Text(
                        if (tab == 0) "Milestones, linked tasks & gentle encouragement" else "NEXORA OS, AI, Robotics, Mobility & Smart Systems",
                        style = MaterialTheme.typography.bodySmall,
                        color = clay.textMuted
                    )
                }
                if (tab == 0) {
                    ClayPillButton(text = "+ Goal", onClick = { showAddGoal = true }, modifier = Modifier.testTag("add_goal_btn"))
                } else {
                    ClayPillButton(text = "+ Division", onClick = { showAddSubsystem = true }, modifier = Modifier.testTag("add_subsystem_btn"))
                }
            }
        }

        item {
            ClaySegmentedControl(
                options = listOf("Goals", "NEXORA Lab"),
                selectedIndex = tab,
                onSelect = { tab = it }
            )
        }

        if (tab == 0) {
            item {
                val avg = if (state.goals.isNotEmpty()) state.goals.map { it.progressPercent }.average().toInt() else 0
                ClayCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Overall Goal Trajectory", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                            Text("Small, steady steps compound into mastery.", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                        }
                        ProgressRingCanvas(
                            progress = avg / 100f,
                            label = "$avg%",
                            subLabel = "${state.goals.size} Goals",
                            ringSize = 90.dp,
                            accent = StatusSuccess
                        )
                    }
                }
            }

            if (state.goals.isEmpty()) {
                item {
                    ClayCard(elevated = true, accentGlow = clay.accent) {
                        Text("Zero-Baseline Goals Ready", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Your long-term goal tracker starts cleanly at 0%. Add your first mission to track milestones and weekly check-ins.",
                            style = MaterialTheme.typography.bodySmall,
                            color = clay.textMuted
                        )
                        Spacer(Modifier.height(10.dp))
                        ClayPillButton(
                            text = "+ Create First Goal",
                            onClick = { showAddGoal = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            items(state.goals, key = { it.id }) { goal ->
                val linkedTasks = state.tasks.count { it.linkedGoalId == goal.id }
                ClayCard(elevated = true, accentGlow = clay.accent) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ClayTagBadge(text = "${goal.status.label} • Target ${goal.targetDate}", color = clay.accent)
                        Text("${goal.progressPercent}%", style = MaterialTheme.typography.titleMedium, color = clay.accent)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(goal.title, style = MaterialTheme.typography.titleLarge, color = clay.textPrimary)
                    Text("Why: ${goal.reason}", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                    if (linkedTasks > 0) {
                        Spacer(Modifier.height(4.dp))
                        Text("$linkedTasks linked tasks active", style = MaterialTheme.typography.labelSmall, color = StatusSuccess)
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { goal.progressPercent / 100f },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = clay.accent,
                        trackColor = clay.cardElevated
                    )
                    Slider(
                        value = goal.progressPercent.toFloat(),
                        onValueChange = { viewModel.updateGoalProgressManual(goal.id, it.toInt()) },
                        valueRange = 0f..100f
                    )
                    goal.milestones.forEach { m ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = m.done,
                                onCheckedChange = { viewModel.toggleGoalMilestone(goal.id, m.id) }
                            )
                            Text(m.text, style = MaterialTheme.typography.bodySmall, color = clay.textPrimary)
                        }
                    }
                    if (goal.checkIns.isNotEmpty()) {
                        val latest = goal.checkIns.first()
                        Spacer(Modifier.height(6.dp))
                        ClayCard(contentPadding = PaddingValues(10.dp), accentGlow = StatusSuccess) {
                            Text("Latest Check-in (${latest.date}): ${latest.note}", style = MaterialTheme.typography.bodySmall, color = clay.textPrimary)
                            Text(latest.encouragingFeedback, style = MaterialTheme.typography.labelSmall, color = StatusSuccess)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ClayPillButton(text = "+ Milestone", onClick = { addMilestoneGoal = goal }, filled = false, modifier = Modifier.weight(1f))
                        ClayPillButton(text = "Weekly Check-In", onClick = { checkInGoal = goal }, modifier = Modifier.weight(1f))
                    }
                }
            }
        } else {
            // NEXORA Technology Lab Overview Card
            item {
                val avgDivPct = if (state.subsystems.isEmpty()) 0 else state.subsystems.map { sub ->
                    if (sub.milestones.isEmpty()) 0 else (sub.milestones.count { it.done } * 100) / sub.milestones.size
                }.average().toInt()
                ClayCard(accentGlow = StatusInfo) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("5 Core Engineering Divisions", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                            Text(
                                "${state.subsystems.size} active divisions • $avgDivPct% overall milestone progress",
                                style = MaterialTheme.typography.bodySmall,
                                color = clay.textMuted
                            )
                        }
                        if (state.subsystems.size < 5) {
                            ClayPillButton(
                                text = "Load 5 Divisions",
                                onClick = { viewModel.seedFiveNexoraSubsystems() },
                                modifier = Modifier.testTag("seed_divisions_btn")
                            )
                        }
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.subsystems) { sub ->
                        ClayFilterChip(
                            selected = selectedSubsystemId == sub.id,
                            onClick = { selectedSubsystemId = sub.id },
                            label = sub.name.removePrefix("NEXORA ").removePrefix("Nexora ")
                        )
                    }
                }
            }

            val currentSub = state.subsystems.firstOrNull { it.id == selectedSubsystemId } ?: state.subsystems.firstOrNull()
            if (currentSub == null) {
                item {
                    ClayCard(elevated = true, accentGlow = clay.accent) {
                        Text("NEXORA Lab Ready at 0 Baseline", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Initialize all 5 core divisions (NEXORA OS, NEXORA AI, NEXORA ROBOTICS, NEXORA MOBILITY, NEXORA SMART SYSTEMS) with roadmaps, terminal notebooks & milestones, or create a custom division.",
                            style = MaterialTheme.typography.bodySmall,
                            color = clay.textMuted
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ClayPillButton(
                                text = "Initialize 5 Divisions",
                                onClick = { viewModel.seedFiveNexoraSubsystems() },
                                modifier = Modifier.weight(1f)
                            )
                            ClayPillButton(
                                text = "+ Custom Division",
                                onClick = { showAddSubsystem = true },
                                filled = false,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            } else {
                item(key = currentSub.id) {
                    var ideaDraft by remember(currentSub.id) { mutableStateOf("") }
                    var notesDraft by remember(currentSub.id) { mutableStateOf(currentSub.notes) }
                    var milestoneDraft by remember(currentSub.id) { mutableStateOf("") }
                    var quickTaskDraft by remember(currentSub.id) { mutableStateOf("") }

                    val divPct = if (currentSub.milestones.isEmpty()) 0 else (currentSub.milestones.count { it.done } * 100) / currentSub.milestones.size
                    val divisionTasks = remember(state.tasks, currentSub.name) {
                        state.tasks.filter {
                            it.category == LifeCategory.PROJECTS &&
                                (it.title.contains(currentSub.name, ignoreCase = true) ||
                                    it.notes.contains(currentSub.name, ignoreCase = true))
                        }
                    }

                    ClayCard(elevated = true, accentGlow = clay.accent) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(currentSub.name, style = MaterialTheme.typography.headlineSmall, color = clay.textPrimary)
                                Text(currentSub.tagline, style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                            }
                            ProgressRingCanvas(
                                progress = divPct / 100f,
                                label = "$divPct%",
                                subLabel = currentSub.status.label,
                                ringSize = 68.dp,
                                accent = clay.accent
                            )
                        }

                        Spacer(Modifier.height(10.dp))
                        Text("Learning Roadmap & Timeline", style = MaterialTheme.typography.labelMedium, color = clay.accent)
                        Text(currentSub.learningPath, style = MaterialTheme.typography.bodySmall, color = clay.textPrimary)
                        Spacer(Modifier.height(10.dp))

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(SubsystemStatus.entries) { st ->
                                ClayFilterChip(
                                    selected = currentSub.status == st,
                                    onClick = { viewModel.addSubsystemIdeaOrNote(currentSub.id, null, null, st) },
                                    label = st.label
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Text("Project Milestones ($divPct%)", style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                        currentSub.milestones.forEach { m ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = m.done,
                                    onCheckedChange = { viewModel.toggleSubsystemMilestone(currentSub.id, m.id) }
                                )
                                Text(m.text, style = MaterialTheme.typography.bodySmall, color = clay.textPrimary)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = milestoneDraft,
                                onValueChange = { milestoneDraft = it },
                                label = { Text("Add Milestone") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = {
                                if (milestoneDraft.isNotBlank()) {
                                    viewModel.addSubsystemMilestone(currentSub.id, milestoneDraft)
                                    milestoneDraft = ""
                                }
                            }) { Icon(Icons.Default.AddCircle, contentDescription = "Add subsystem milestone", tint = clay.accent) }
                        }

                        Spacer(Modifier.height(10.dp))
                        Text("Division Tasks (${divisionTasks.size})", style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                        divisionTasks.forEach { t ->
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Checkbox(
                                    checked = t.status == TaskStatus.DONE,
                                    onCheckedChange = { viewModel.cycleTaskStatus(t.id) }
                                )
                                Text(t.title, style = MaterialTheme.typography.bodySmall, color = clay.textPrimary, modifier = Modifier.weight(1f))
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = quickTaskDraft,
                                onValueChange = { quickTaskDraft = it },
                                label = { Text("Add ${currentSub.name} Task") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = {
                                if (quickTaskDraft.isNotBlank()) {
                                    viewModel.addTask(
                                        title = "[${currentSub.name}] $quickTaskDraft",
                                        notes = "Division: ${currentSub.name}",
                                        category = LifeCategory.PROJECTS,
                                        priority = TaskPriority.MEDIUM,
                                        dueDate = SampleData.todayStr(),
                                        estimateMinutes = 30
                                    )
                                    quickTaskDraft = ""
                                }
                            }) { Icon(Icons.Default.AddTask, contentDescription = "Add division task", tint = StatusSuccess) }
                        }

                        Spacer(Modifier.height(10.dp))
                        Text("Concepts, Designs & Idea Sandbox", style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                        currentSub.ideas.forEach { idea ->
                            Text("• $idea", style = MaterialTheme.typography.bodySmall, color = clay.textMuted, modifier = Modifier.padding(vertical = 2.dp))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = ideaDraft,
                                onValueChange = { ideaDraft = it },
                                label = { Text("Spark Concept or Experiment") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = {
                                if (ideaDraft.isNotBlank()) {
                                    viewModel.addSubsystemIdeaOrNote(currentSub.id, ideaDraft, null, null)
                                    ideaDraft = ""
                                }
                            }) { Icon(Icons.Default.Lightbulb, contentDescription = "Save idea", tint = clay.accent) }
                        }

                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = notesDraft,
                            onValueChange = { notesDraft = it },
                            label = {
                                Text(
                                    if (currentSub.name.contains("OS", ignoreCase = true))
                                        "Terminal Command Notebook, Package & Dev Log"
                                    else "Experiment, Research & Development Notes"
                                )
                            },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        ClayPillButton(
                            text = "Save Division Notebook",
                            onClick = { viewModel.addSubsystemIdeaOrNote(currentSub.id, null, notesDraft, null) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }

    if (showAddGoal) {
        var title by remember { mutableStateOf("") }
        var reason by remember { mutableStateOf("") }
        var date by remember { mutableStateOf(SampleData.offsetDateStr(30)) }
        ClayGlassDialog(
            onDismissRequest = { showAddGoal = false },
            title = { Text("New Long-Term Goal") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Goal Title") }, singleLine = true)
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Why does this matter?") })
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Target Date (YYYY-MM-DD)") }, singleLine = true)
                }
            },
            confirmButton = {
                ClayPillButton(text = "Create Goal", onClick = {
                    if (title.isNotBlank()) {
                        viewModel.addGoal(title, reason, date)
                        showAddGoal = false
                    }
                })
            },
            dismissButton = { TextButton(onClick = { showAddGoal = false }) { Text("Cancel") } }
        )
    }

    checkInGoal?.let { g ->
        var note by remember { mutableStateOf("") }
        ClayGlassDialog(
            onDismissRequest = { checkInGoal = null },
            title = { Text("Gentle Weekly Check-In") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(g.title, style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("What small step moved forward?") })
                }
            },
            confirmButton = {
                ClayPillButton(text = "Save Check-In", onClick = {
                    if (note.isNotBlank()) {
                        viewModel.addGoalCheckIn(g.id, note)
                        checkInGoal = null
                    }
                })
            },
            dismissButton = { TextButton(onClick = { checkInGoal = null }) { Text("Cancel") } }
        )
    }

    addMilestoneGoal?.let { g ->
        var text by remember { mutableStateOf("") }
        ClayGlassDialog(
            onDismissRequest = { addMilestoneGoal = null },
            title = { Text("Add Milestone") },
            text = {
                OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Milestone Step") }, singleLine = true)
            },
            confirmButton = {
                ClayPillButton(text = "Add", onClick = {
                    if (text.isNotBlank()) {
                        viewModel.addGoalMilestone(g.id, text)
                        addMilestoneGoal = null
                    }
                })
            },
            dismissButton = { TextButton(onClick = { addMilestoneGoal = null }) { Text("Cancel") } }
        )
    }

    if (showAddSubsystem) {
        var name by remember { mutableStateOf("") }
        var tagline by remember { mutableStateOf("") }
        var path by remember { mutableStateOf("") }
        ClayGlassDialog(
            onDismissRequest = { showAddSubsystem = false },
            title = { Text("New NEXORA Division") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Division Name") }, singleLine = true)
                    OutlinedTextField(value = tagline, onValueChange = { tagline = it }, label = { Text("Core Purpose") })
                    OutlinedTextField(value = path, onValueChange = { path = it }, label = { Text("Learning Roadmap") })
                }
            },
            confirmButton = {
                ClayPillButton(text = "Create Division", onClick = {
                    if (name.isNotBlank()) {
                        viewModel.addCustomSubsystem(name, tagline, path)
                        showAddSubsystem = false
                    }
                })
            },
            dismissButton = { TextButton(onClick = { showAddSubsystem = false }) { Text("Cancel") } }
        )
    }
}
