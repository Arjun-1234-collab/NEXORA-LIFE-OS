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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.SampleData
import com.example.data.StarterGuidesCatalog
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.LocalNexoraClay
import com.example.viewmodel.DigestNotification
import com.example.viewmodel.NexoraViewModel

@Composable
fun GlobalSearchDialog(
    state: NexoraState,
    onDismiss: () -> Unit,
    onNavigate: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val q = query.trim().lowercase()

    val matches = remember(q, state) {
        if (q.isEmpty()) emptyList()
        else buildList {
            state.tasks.filter { it.title.lowercase().contains(q) || it.notes.lowercase().contains(q) }.forEach {
                add(Triple("Task", it.title, "tasks"))
            }
            state.timelineBlocks.filter { it.title.lowercase().contains(q) || it.notes.lowercase().contains(q) }.forEach {
                add(Triple("Calendar", it.title, "planner"))
            }
            state.chapters.filter { it.title.lowercase().contains(q) || it.subject.lowercase().contains(q) }.forEach {
                add(Triple("Study", "${it.subject}: ${it.title}", "academics"))
            }
            state.studySessions.filter { it.topic.lowercase().contains(q) || it.subject.lowercase().contains(q) }.forEach {
                add(Triple("Session", "${it.subject}: ${it.topic}", "academics"))
            }
            state.iitRoadmap.filter { it.title.lowercase().contains(q) || it.gradeLabel.lowercase().contains(q) }.forEach {
                add(Triple("IIT Path", "${it.gradeLabel}: ${it.title}", "iit_roadmap"))
            }
            state.goals.filter { it.title.lowercase().contains(q) }.forEach {
                add(Triple("Goal", it.title, "goals"))
            }
            state.subsystems.filter { it.name.lowercase().contains(q) || it.tagline.lowercase().contains(q) || it.notes.lowercase().contains(q) }.forEach {
                add(Triple("NEXORA Lab", it.name, "subsystems"))
            }
            state.floppyEpisodes.filter { it.title.lowercase().contains(q) || it.retroTopic.lowercase().contains(q) }.forEach {
                add(Triple("Floppy Pixels", it.title, "floppy"))
            }
            state.knowledgeNotes.filter {
                it.title.lowercase().contains(q) || it.content.lowercase().contains(q) || it.tags.any { tag -> tag.lowercase().contains(q) }
            }.forEach {
                add(Triple("Knowledge", it.title, "knowledge_vault"))
            }
            state.ideas.filter { it.title.lowercase().contains(q) || it.problemSolved.lowercase().contains(q) }.forEach {
                add(Triple("Idea", it.title, "idea_incubator"))
            }
            state.skills.filter { it.name.lowercase().contains(q) || it.domain.lowercase().contains(q) }.forEach {
                add(Triple("Skill", "${it.name} (${it.level.label})", "skill_tree"))
            }
            state.achievements.filter { it.title.lowercase().contains(q) || it.description.lowercase().contains(q) }.forEach {
                add(Triple("Achievement", it.title, "achievements"))
            }
            state.codeSnippets.filter { it.title.lowercase().contains(q) || it.language.lowercase().contains(q) }.forEach {
                add(Triple("Snippet", "${it.title} (${it.language})", "code_lab"))
            }
            state.distractionNotes.filter { it.text.lowercase().contains(q) }.forEach {
                add(Triple("Focus Note", it.text, "focus"))
            }
            state.habits.filter { it.title.lowercase().contains(q) }.forEach {
                add(Triple("Habit", it.title, "habits"))
            }
            state.flashcards.filter { it.front.lowercase().contains(q) || it.deck.lowercase().contains(q) }.forEach {
                add(Triple("Card", it.front, "vault"))
            }
            state.feynmanNotes.filter { it.topic.lowercase().contains(q) }.forEach {
                add(Triple("Feynman", it.topic, "feynman"))
            }
            state.inventions.filter { it.title.lowercase().contains(q) || it.problemStatement.lowercase().contains(q) }.forEach {
                add(Triple("Inventor", it.title, "inventor"))
            }
            state.moonshots.filter { it.title.lowercase().contains(q) || it.horizon.lowercase().contains(q) }.forEach {
                add(Triple("Empire", "${it.horizon}: ${it.title}", "empire"))
            }
            state.resources.filter { it.title.lowercase().contains(q) || it.category.lowercase().contains(q) || it.description.lowercase().contains(q) }.forEach {
                add(Triple("Guide", it.title, "resources"))
            }
            StarterGuidesCatalog.officialWebLinks().filter { it.title.lowercase().contains(q) || it.category.lowercase().contains(q) }.forEach {
                add(Triple("Website", it.title, "resources"))
            }
        }.take(30)
    }

    ClayGlassDialog(
        onDismissRequest = onDismiss,
        title = { Text("Global Search") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search tasks, notes, ideas, skills, websites, code...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(modifier = Modifier.heightIn(max = 280.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (q.isNotEmpty() && matches.isEmpty()) {
                        item { Text("No matches found for \"$query\".", style = MaterialTheme.typography.bodySmall) }
                    } else {
                        items(matches) { (type, title, route) ->
                            ClayCard(
                                onClick = {
                                    onDismiss()
                                    onNavigate(route)
                                },
                                contentPadding = PaddingValues(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    ClayTagBadge(text = type, color = LocalNexoraClay.current.accent)
                                    Spacer(Modifier.width(8.dp))
                                    Text(title, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { ClayPillButton(text = "Close", onClick = onDismiss) }
    )
}

@Composable
fun QuickAddCommandDialog(
    state: NexoraState,
    viewModel: NexoraViewModel,
    onDismiss: () -> Unit
) {
    val modes = remember { listOf("Task", "Event", "Study", "Idea", "Note", "Focus", "Goal") }
    var mode by remember { mutableIntStateOf(0) }
    var title by remember { mutableStateOf("") }
    var extra by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(LifeCategory.ACADEMICS) }

    ClayGlassDialog(
        onDismissRequest = onDismiss,
        title = { Text("Quick-Add Command") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(modes.indices.toList()) { idx ->
                        ClayFilterChip(
                            selected = mode == idx,
                            onClick = { mode = idx },
                            label = modes[idx]
                        )
                    }
                }
                when (mode) {
                    0 -> { // Task
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Task Title") }, singleLine = true)
                        OutlinedTextField(value = extra, onValueChange = { extra = it }, label = { Text("Notes (optional)") })
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(LifeCategory.entries) { c ->
                                ClayFilterChip(selected = category == c, onClick = { category = c }, label = c.label)
                            }
                        }
                    }
                    1 -> { // Event
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Event Title") }, singleLine = true)
                        OutlinedTextField(value = extra, onValueChange = { extra = it }, label = { Text("Date (YYYY-MM-DD, default today)") }, singleLine = true)
                    }
                    2 -> { // Study Topic
                        OutlinedTextField(value = extra, onValueChange = { extra = it }, label = { Text("Subject (e.g., Mathematics)") }, singleLine = true)
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Chapter or Topic Title") }, singleLine = true)
                    }
                    3 -> { // Idea
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Idea Title") }, singleLine = true)
                        OutlinedTextField(value = extra, onValueChange = { extra = it }, label = { Text("Problem It Solves") })
                    }
                    4 -> { // Knowledge Note
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Knowledge Note Title") }, singleLine = true)
                        OutlinedTextField(value = extra, onValueChange = { extra = it }, label = { Text("Summary / Command / Detail") }, minLines = 2)
                    }
                    5 -> { // Focus Intention
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Focus Sprint Intention") }, singleLine = true)
                        OutlinedTextField(value = extra, onValueChange = { extra = it }, label = { Text("Distraction Note to Park (optional)") })
                    }
                    else -> { // Goal
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Goal Title") }, singleLine = true)
                        OutlinedTextField(value = extra, onValueChange = { extra = it }, label = { Text("Why it matters") })
                    }
                }
            }
        },
        confirmButton = {
            ClayPillButton(text = "Save ${modes[mode]}", onClick = {
                when (mode) {
                    0 -> if (title.isNotBlank()) viewModel.addTask(title, extra, category, TaskPriority.MEDIUM, SampleData.todayStr(), 30)
                    1 -> if (title.isNotBlank()) viewModel.addTimelineBlock(
                        title = title,
                        startMinutes = 540,
                        durationMinutes = 45,
                        category = category,
                        dayOfWeek = 0,
                        isTemplate = false,
                        eventDate = extra.trim().ifBlank { SampleData.todayStr() }
                    )
                    2 -> if (title.isNotBlank()) viewModel.addChapter(extra.ifBlank { "Mathematics" }, title, 1, "")
                    3 -> if (title.isNotBlank()) viewModel.addIdea(title, IdeaCategory.TECHNOLOGY, extra, "", "Medium", "", "")
                    4 -> if (title.isNotBlank()) viewModel.addKnowledgeNote(title, KnowledgeCategory.STUDY_NOTES, extra, "")
                    5 -> {
                        if (title.isNotBlank()) viewModel.updatePomodoroLabel(title)
                        if (extra.isNotBlank()) viewModel.addDistractionNote(extra, "Focus")
                    }
                    else -> if (title.isNotBlank()) viewModel.addGoal(title, extra, SampleData.offsetDateStr(30))
                }
                onDismiss()
            })
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun NotificationsTrayDialog(
    notifications: List<DigestNotification>,
    onDismiss: () -> Unit,
    onNavigate: (String) -> Unit
) {
    val clay = LocalNexoraClay.current
    ClayGlassDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nexora Daily Digest") },
        text = {
            if (notifications.isEmpty()) {
                Text("Everything looks calm and balanced! No overdue revisions or schedule conflicts.", style = MaterialTheme.typography.bodyMedium)
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 280.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(notifications, key = { it.id }) { n ->
                        ClayCard(
                            onClick = {
                                onDismiss()
                                when (n.category) {
                                    "Academics", "Exams" -> onNavigate("academics")
                                    "Planner" -> onNavigate("planner")
                                    else -> onNavigate("tasks")
                                }
                            },
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            ClayTagBadge(text = n.category, color = clay.accent)
                            Spacer(Modifier.height(4.dp))
                            Text(n.title, style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                            Text(n.subtitle, style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                        }
                    }
                }
            }
        },
        confirmButton = { ClayPillButton(text = "Got It", onClick = onDismiss) }
    )
}

@Composable
fun HelpGuideDialog(onDismiss: () -> Unit) {
    ClayGlassDialog(
        onDismissRequest = onDismiss,
        title = { Text("NEXORA LIFE OS — Quick Guide") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 340.dp)) {
                item {
                    Text("Plan Your Life. Build Your Future.", style = MaterialTheme.typography.labelLarge, color = LocalNexoraClay.current.accent)
                }
                item {
                    Text("1. Smart Command, Calendar & Tasks", style = MaterialTheme.typography.titleSmall)
                    Text("Customize Dashboard widgets, schedule Monthly/Weekly/Daily events with recurrence, and manage subtasks & deadlines.", style = MaterialTheme.typography.bodySmall)
                }
                item {
                    Text("2. Class 7 Study Command & IIT Bombay Roadmap", style = MaterialTheme.typography.titleSmall)
                    Text("Use the 1-1-3-7-30 revision engine, 7-Step Guided Study Timer, Doubt & Error Archive, and balanced Class 7–12 IIT roadmap.", style = MaterialTheme.typography.bodySmall)
                }
                item {
                    Text("3. NEXORA Technology Lab & Studios", style = MaterialTheme.typography.titleSmall)
                    Text("Build across NEXORA OS, AI, Robotics, Mobility, Smart Systems, 9-stage Floppy Pixels Creator Studio, and ImpactOS.", style = MaterialTheme.typography.bodySmall)
                }
                item {
                    Text("4. Knowledge Vault, Idea Incubator, Skills & Museum", style = MaterialTheme.typography.titleSmall)
                    Text("Organize tagged notes, convert Ideas directly into Projects/Goals, level up 15 core skills, and archive Achievements with photos.", style = MaterialTheme.typography.bodySmall)
                }
                item {
                    Text("5. Educational Financial Lab, AI Studio & Google Cloud", style = MaterialTheme.typography.titleSmall)
                    Text("Explore educational compounding & profit simulators, chat with Live Gemini AI (deep/fast mode + 1-tap Task/Idea/Goal/Flashcard creation), and sync safely with Google Cloud.", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = { ClayPillButton(text = "Close", onClick = onDismiss) }
    )
}

@Composable
fun OnboardingWizardDialog(
    initialName: String,
    initialAccent: AccentPreset,
    onComplete: (String, AccentPreset) -> Unit
) {
    var name by remember { mutableStateOf(if (initialName == "Commander") "" else initialName) }
    var accent by remember { mutableStateOf(initialAccent) }

    ClayGlassDialog(
        onDismissRequest = {},
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NexoraLogoMark(size = 32.dp)
                Spacer(Modifier.width(10.dp))
                Text("Welcome to NEXORA LIFE OS")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Plan Your Life. Build Your Future. Personal OS for study, engineering labs, calm focus, and long-term mastery.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("What should we call you?") },
                    placeholder = { Text("Commander") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Choose your command accent:", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AccentPreset.entries) { preset ->
                        ClayFilterChip(
                            selected = accent == preset,
                            onClick = { accent = preset },
                            label = preset.label,
                            leadingIcon = {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = Color(preset.hex),
                                    modifier = Modifier.size(12.dp)
                                ) {}
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            ClayPillButton(
                text = "Launch NEXORA OS",
                onClick = { onComplete(name.ifBlank { "Commander" }, accent) }
            )
        }
    )
}
