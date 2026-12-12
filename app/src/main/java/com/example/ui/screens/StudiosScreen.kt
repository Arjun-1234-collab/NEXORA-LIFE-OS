package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
fun StudiosScreen(
    state: NexoraState,
    viewModel: NexoraViewModel,
    initialTab: Int = 0
) {
    val clay = LocalNexoraClay.current
    var tab by remember(initialTab) { mutableIntStateOf(initialTab) } // 0=Floppy Pixels, 1=ImpactOS, 2=Comm & Leadership

    var showAddEpisode by remember { mutableStateOf(false) }
    var editingEpisode by remember { mutableStateOf<FloppyEpisode?>(null) }
    var showAddBacklog by remember { mutableStateOf(false) }
    var showAddDataSource by remember { mutableStateOf(false) }
    var showAddPresentation by remember { mutableStateOf(false) }
    var showAddReading by remember { mutableStateOf(false) }
    var practiceSkillTarget by remember { mutableStateOf<CommSkill?>(null) }
    var inspectingSource by remember { mutableStateOf<DataSourceRecord?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("studios_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = when (tab) {
                    0 -> "Floppy Pixels Creator Studio"
                    1 -> "ImpactOS Studio"
                    else -> "Communication & Leadership"
                },
                style = MaterialTheme.typography.headlineSmall,
                color = clay.textPrimary
            )
            Text(
                text = when (tab) {
                    0 -> "Retro Tech. Future Thinking. — 9-stage production pipeline"
                    1 -> "Learn. Act. Impact. — global impact web platform workspace"
                    else -> "Skills tracker, presentation builder, explanation pad & reading log"
                },
                style = MaterialTheme.typography.bodySmall,
                color = clay.accent
            )
        }

        item {
            ClaySegmentedControl(
                options = listOf("Floppy Pixels", "ImpactOS", "Leadership"),
                selectedIndex = tab,
                onSelect = { tab = it }
            )
        }

        when (tab) {
            0 -> {
                val publishedCount = state.floppyEpisodes.count { it.stage == VideoStage.PUBLISH }
                val monthlyGoal = state.settings.extended.monthlyVideoGoal
                item {
                    ClayCard(elevated = true, accentGlow = clay.accent) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                ClayTagBadge(text = "RETRO TECH. FUTURE THINKING.", color = clay.accent)
                                Spacer(Modifier.height(6.dp))
                                Text("Monthly Goal: $publishedCount / $monthlyGoal Published", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                                Text("${state.floppyEpisodes.size} total episodes across 9 production stages", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                ClayFilterChip(
                                    selected = false,
                                    onClick = { viewModel.updateExtendedSettings { it.copy(monthlyVideoGoal = (it.monthlyVideoGoal - 1).coerceAtLeast(1)) } },
                                    label = "-1"
                                )
                                ClayFilterChip(
                                    selected = false,
                                    onClick = { viewModel.updateExtendedSettings { it.copy(monthlyVideoGoal = (it.monthlyVideoGoal + 1).coerceAtMost(12)) } },
                                    label = "+1"
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ClayPillButton(
                                text = "+ New Episode",
                                onClick = { showAddEpisode = true },
                                modifier = Modifier.weight(1f).testTag("add_floppy_btn")
                            )
                            ClayPillButton(
                                text = "2015 MacBook Starter",
                                onClick = { viewModel.seedStarterFloppyEpisode() },
                                filled = false,
                                modifier = Modifier.weight(1f).testTag("seed_floppy_btn")
                            )
                        }
                    }
                }

                items(state.floppyEpisodes, key = { it.id }) { ep ->
                    ClayCard(elevated = true, accentGlow = clay.accent) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ClayTagBadge(text = "STAGE ${ep.stage.ordinal + 1}/9: ${ep.stage.label.uppercase()}", color = clay.accent)
                            Text("Target ${ep.targetDate.ifEmpty { "TBD" }}", style = MaterialTheme.typography.labelSmall, color = clay.textMuted)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(ep.title, style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        Text("Topic: ${ep.retroTopic}", style = MaterialTheme.typography.bodySmall, color = StatusInfo)
                        if (ep.scriptNotes.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(ep.scriptNotes, style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                        }
                        Spacer(Modifier.height(8.dp))
                        // 9-Stage Production Pipeline Chips
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(VideoStage.entries) { st ->
                                ClayFilterChip(
                                    selected = ep.stage == st,
                                    onClick = { viewModel.setEpisodeStage(ep.id, st) },
                                    label = st.label
                                )
                            }
                        }
                        if (ep.storyboardScenes.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            Text("Storyboard (${ep.storyboardScenes.size} scenes) • Thumbnails (${ep.thumbnailIdeas.size})", style = MaterialTheme.typography.labelSmall, color = StatusSuccess)
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ClayPillButton(
                                text = "Open Production Desk",
                                onClick = { editingEpisode = ep },
                                modifier = Modifier.weight(1f)
                            )
                            ClayPillButton(
                                text = "Next ->",
                                onClick = { viewModel.advanceEpisodeStage(ep.id) },
                                filled = false
                            )
                        }
                    }
                }

                item {
                    var journalDraft by remember(state.settings.extended.floppyJournal) { mutableStateOf(state.settings.extended.floppyJournal) }
                    ClayCard {
                        Text("Creator Improvement Journal", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        Text("Log pacing tweaks, lighting wins, audio clarity notes, and storytelling insights.", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = journalDraft,
                            onValueChange = { journalDraft = it },
                            minLines = 3,
                            label = { Text("What will make the next episode sharper?") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        ClayPillButton(
                            text = "Save Creator Journal",
                            onClick = { viewModel.updateExtendedSettings { it.copy(floppyJournal = journalDraft) } },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            1 -> {
                val meta = state.settings.extended.impactMeta
                item {
                    var teamDraft by remember(meta.teamMembers) { mutableStateOf(meta.teamMembers) }
                    var uiDraft by remember(meta.uiIdeas) { mutableStateOf(meta.uiIdeas) }
                    var feedbackDraft by remember(meta.testingFeedback) { mutableStateOf(meta.testingFeedback) }
                    var presentationDraft by remember(meta.presentationPlan) { mutableStateOf(meta.presentationPlan) }
                    var innovationDraft by remember(meta.innovationJournal) { mutableStateOf(meta.innovationJournal) }

                    ClayCard(elevated = true, accentGlow = clay.accent) {
                        ClayTagBadge(text = "LEARN. ACT. IMPACT.", color = StatusSuccess)
                        Spacer(Modifier.height(6.dp))
                        Text("ImpactOS Project Overview & Team", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        Text("Plan features, interface concepts, prototype checks, testing notes, and your launch pitch.", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = teamDraft, onValueChange = { teamDraft = it }, label = { Text("Team & Roles") }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(value = uiDraft, onValueChange = { uiDraft = it }, label = { Text("UI & Visualization Ideas") }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(value = feedbackDraft, onValueChange = { feedbackDraft = it }, label = { Text("Testing Feedback") }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(value = presentationDraft, onValueChange = { presentationDraft = it }, label = { Text("Presentation & Demo Plan") }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(value = innovationDraft, onValueChange = { innovationDraft = it }, label = { Text("Innovation Journal") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        ClayPillButton(
                            text = "Save ImpactOS Workspace",
                            onClick = {
                                viewModel.updateImpactMeta(
                                    meta.copy(
                                        teamMembers = teamDraft,
                                        uiIdeas = uiDraft,
                                        testingFeedback = feedbackDraft,
                                        presentationPlan = presentationDraft,
                                        innovationJournal = innovationDraft
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                item {
                    ClayCard {
                        Text("Prototype & Engineering Roadmap", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        Spacer(Modifier.height(6.dp))
                        if (state.impactRoadmap.isEmpty()) {
                            Text("No roadmap steps yet.", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                        }
                        state.impactRoadmap.forEach { step ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = step.done, onCheckedChange = { viewModel.toggleImpactRoadmap(step.id) })
                                Text(step.text, style = MaterialTheme.typography.bodySmall, color = clay.textPrimary)
                            }
                        }
                    }
                }
                item {
                    ClayCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Feature Backlog", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                            TextButton(onClick = { showAddBacklog = true }) { Text("+ Item") }
                        }
                        state.impactBacklog.forEach { item ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = item.done, onCheckedChange = { viewModel.toggleImpactBacklog(item.id) })
                                Text("${item.title} (${item.impactArea})", style = MaterialTheme.typography.bodySmall, color = clay.textPrimary)
                            }
                        }
                    }
                }
                item {
                    ClayCard(accentGlow = StatusSuccess) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Data Source Register", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                            TextButton(onClick = { showAddDataSource = true }) { Text("+ Source") }
                        }
                        state.impactDataSources.forEach { ds ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ds.name, style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                                    Text(ds.notes, style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                                }
                                IconButton(onClick = { inspectingSource = ds }) {
                                    Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = "Inspect dataset inside app", tint = clay.accent)
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                item {
                    ClayCard {
                        Text("Skills Confidence Tracker", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        Spacer(Modifier.height(8.dp))
                        state.commSkills.forEach { skill ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(skill.name, style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                                    Text("Confidence ${skill.confidence}/5 • ${skill.practiceCount} sessions", style = MaterialTheme.typography.labelSmall, color = clay.accent)
                                    if (skill.lastPracticeNote.isNotBlank()) {
                                        Text(skill.lastPracticeNote, style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                                    }
                                }
                                ClayPillButton(text = "Log", onClick = { practiceSkillTarget = skill }, filled = false)
                            }
                        }
                    }
                }

                item {
                    var padText by remember(state.explanationPad) { mutableStateOf(state.explanationPad) }
                    ClayCard(accentGlow = clay.accent) {
                        Text("Simple Explanation Practice Pad", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        Text("Explain a complex concept in plain language a 10-year-old would love.", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = padText,
                            onValueChange = { padText = it },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        ClayPillButton(text = "Save Explanation", onClick = { viewModel.saveExplanationPad(padText) }, modifier = Modifier.fillMaxWidth())
                    }
                }

                item {
                    ClayCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Presentation Builder", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                            TextButton(onClick = { showAddPresentation = true }) { Text("+ Draft") }
                        }
                        state.presentations.forEach { pr ->
                            ClayCard(modifier = Modifier.padding(vertical = 4.dp), contentPadding = PaddingValues(12.dp)) {
                                Text("${pr.title} (${pr.audience})", style = MaterialTheme.typography.titleSmall, color = clay.accent)
                                Text("Hook: ${pr.hook}", style = MaterialTheme.typography.bodySmall, color = clay.textPrimary)
                                Text("Core: ${pr.coreMessage}", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                                Text("Demo: ${pr.storyOrDemo}", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                                Text("CTA: ${pr.callToAction}", style = MaterialTheme.typography.bodySmall, color = StatusSuccess)
                            }
                        }
                    }
                }

                item {
                    ClayCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Reading Log", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                            TextButton(onClick = { showAddReading = true }) { Text("+ Book") }
                        }
                        state.readingLog.forEach { r ->
                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                Text("${r.title} — ${r.author}", style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                                Text(r.takeaway, style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                            }
                        }
                    }
                }
            }
        }
    }

    // Episode Full Production Desk Modal
    editingEpisode?.let { ep ->
        val liveEp = state.floppyEpisodes.firstOrNull { it.id == ep.id } ?: ep
        var research by remember(liveEp.id) { mutableStateOf(liveEp.researchNotes) }
        var script by remember(liveEp.id) { mutableStateOf(liveEp.scriptNotes) }
        var newScene by remember(liveEp.id) { mutableStateOf("") }
        var newThumb by remember(liveEp.id) { mutableStateOf("") }
        var targetDate by remember(liveEp.id) { mutableStateOf(liveEp.targetDate) }
        var reflection by remember(liveEp.id) { mutableStateOf(liveEp.reflectionNote) }

        ClayGlassDialog(
            onDismissRequest = { editingEpisode = null },
            title = { Text(liveEp.title) },
            text = {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        OutlinedTextField(value = targetDate, onValueChange = { targetDate = it }, label = { Text("Publish Target Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        OutlinedTextField(value = research, onValueChange = { research = it }, label = { Text("Research & Benchmark Notes") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        OutlinedTextField(value = script, onValueChange = { script = it }, label = { Text("Script & Hook Notes") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        Text("Storyboard Scenes", style = MaterialTheme.typography.labelMedium, color = clay.accent)
                        liveEp.storyboardScenes.forEach { sc ->
                            Text("• $sc", style = MaterialTheme.typography.bodySmall)
                        }
                        OutlinedTextField(value = newScene, onValueChange = { newScene = it }, label = { Text("Add Storyboard Scene") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        Text("Thumbnail Ideas", style = MaterialTheme.typography.labelMedium, color = clay.accent)
                        liveEp.thumbnailIdeas.forEach { th ->
                            Text("• $th", style = MaterialTheme.typography.bodySmall)
                        }
                        OutlinedTextField(value = newThumb, onValueChange = { newThumb = it }, label = { Text("Add Thumbnail Concept") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        Text("Voice-Over Checklist", style = MaterialTheme.typography.labelMedium, color = clay.accent)
                        liveEp.voiceOverChecklist.forEach { item ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = item.done, onCheckedChange = { viewModel.toggleFloppyChecklist(liveEp.id, true, item.id) })
                                Text(item.text, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    item {
                        Text("Editing Checklist", style = MaterialTheme.typography.labelMedium, color = clay.accent)
                        liveEp.editingChecklist.forEach { item ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = item.done, onCheckedChange = { viewModel.toggleFloppyChecklist(liveEp.id, false, item.id) })
                                Text(item.text, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    item {
                        OutlinedTextField(value = reflection, onValueChange = { reflection = it }, label = { Text("Post-Edit Improvement Note") }, modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = {
                ClayPillButton(text = "Save Desk", onClick = {
                    viewModel.updateFloppyEpisodeDetails(
                        epId = liveEp.id,
                        researchNotes = research,
                        scriptNotes = script,
                        storyboardLine = newScene.takeIf { it.isNotBlank() },
                        thumbnailIdea = newThumb.takeIf { it.isNotBlank() },
                        reflectionNote = reflection,
                        targetDate = targetDate
                    )
                    editingEpisode = null
                })
            },
            dismissButton = { TextButton(onClick = { editingEpisode = null }) { Text("Close") } }
        )
    }

    inspectingSource?.let { ds ->
        InAppKnowledgeReaderDialog(
            title = ds.name,
            category = "ImpactOS Dataset",
            description = ds.notes.ifBlank { "Verified open global impact dataset tracked inside ImpactOS." },
            keyTakeaways = listOf(
                "Source URI: ${ds.url}",
                "Verification Status: ${if (ds.verified) "Verified Reliable Source" else "Pending Verification"}",
                "Use clear per-capita normalization and accessible axis labels when visualizing."
            ),
            practicePrompt = "Turn one insight from ${ds.name} into an Impact Backlog task or 3D Flashcard.",
            internalSlug = "nexora://impactos/${ds.id}",
            isFavorite = false,
            onMintFlashcard = {
                viewModel.addFlashcard("ImpactOS Data", "What makes ${ds.name} trustworthy?", ds.notes.ifBlank { ds.url })
            },
            onAddStudyTask = {
                viewModel.addTask("Analyze ${ds.name}", ds.notes, LifeCategory.PROJECTS, TaskPriority.MEDIUM, SampleData.todayStr(), 30)
            },
            onDismiss = { inspectingSource = null }
        )
    }

    if (showAddEpisode) {
        var title by remember { mutableStateOf("") }
        var topic by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        var date by remember { mutableStateOf(SampleData.offsetDateStr(14)) }
        ClayGlassDialog(
            onDismissRequest = { showAddEpisode = false },
            title = { Text("New Floppy Pixels Episode") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Episode Title") }, singleLine = true)
                    OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Retro-Tech Topic") }, singleLine = true)
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Target Date (YYYY-MM-DD)") }, singleLine = true)
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Hook / Script Notes") })
                }
            },
            confirmButton = {
                ClayPillButton(text = "Create", onClick = {
                    if (title.isNotBlank()) {
                        viewModel.addFloppyEpisode(title, topic, notes, date)
                        showAddEpisode = false
                    }
                })
            },
            dismissButton = { TextButton(onClick = { showAddEpisode = false }) { Text("Cancel") } }
        )
    }

    if (showAddBacklog) {
        var title by remember { mutableStateOf("") }
        var area by remember { mutableStateOf("Climate") }
        ClayGlassDialog(
            onDismissRequest = { showAddBacklog = false },
            title = { Text("Add ImpactOS Backlog Item") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Feature or Dataset Task") }, singleLine = true)
                    OutlinedTextField(value = area, onValueChange = { area = it }, label = { Text("Impact Area") }, singleLine = true)
                }
            },
            confirmButton = {
                ClayPillButton(text = "Add", onClick = {
                    if (title.isNotBlank()) {
                        viewModel.addImpactBacklog(title, area)
                        showAddBacklog = false
                    }
                })
            },
            dismissButton = { TextButton(onClick = { showAddBacklog = false }) { Text("Cancel") } }
        )
    }

    if (showAddDataSource) {
        var name by remember { mutableStateOf("") }
        var url by remember { mutableStateOf("https://") }
        var notes by remember { mutableStateOf("") }
        ClayGlassDialog(
            onDismissRequest = { showAddDataSource = false },
            title = { Text("Register Verified Data Source") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Dataset Name") }, singleLine = true)
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("URL") }, singleLine = true)
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("License / Reliability Notes") })
                }
            },
            confirmButton = {
                ClayPillButton(text = "Save", onClick = {
                    if (name.isNotBlank()) {
                        viewModel.addImpactDataSource(name, url, notes)
                        showAddDataSource = false
                    }
                })
            },
            dismissButton = { TextButton(onClick = { showAddDataSource = false }) { Text("Cancel") } }
        )
    }

    practiceSkillTarget?.let { sk ->
        var conf by remember { mutableIntStateOf(sk.confidence) }
        var note by remember { mutableStateOf("") }
        ClayGlassDialog(
            onDismissRequest = { practiceSkillTarget = null },
            title = { Text("Log Practice: ${sk.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Updated confidence (1–5):")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..5).forEach { c -> ClayFilterChip(selected = conf == c, onClick = { conf = c }, label = "$c") }
                    }
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("What worked well?") })
                }
            },
            confirmButton = {
                ClayPillButton(text = "Save", onClick = {
                    viewModel.logCommPractice(sk.id, conf, note)
                    practiceSkillTarget = null
                })
            },
            dismissButton = { TextButton(onClick = { practiceSkillTarget = null }) { Text("Cancel") } }
        )
    }

    if (showAddPresentation) {
        var title by remember { mutableStateOf("") }
        var audience by remember { mutableStateOf("") }
        var hook by remember { mutableStateOf("") }
        var core by remember { mutableStateOf("") }
        var demo by remember { mutableStateOf("") }
        var cta by remember { mutableStateOf("") }
        ClayGlassDialog(
            onDismissRequest = { showAddPresentation = false },
            title = { Text("New Presentation Draft") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(value = audience, onValueChange = { audience = it }, label = { Text("Audience") }, singleLine = true)
                    OutlinedTextField(value = hook, onValueChange = { hook = it }, label = { Text("Opening Hook") })
                    OutlinedTextField(value = core, onValueChange = { core = it }, label = { Text("Core Message") })
                    OutlinedTextField(value = demo, onValueChange = { demo = it }, label = { Text("Story / Demo") })
                    OutlinedTextField(value = cta, onValueChange = { cta = it }, label = { Text("Call to Action") })
                }
            },
            confirmButton = {
                ClayPillButton(text = "Save Draft", onClick = {
                    if (title.isNotBlank()) {
                        viewModel.addPresentation(title, audience, hook, core, demo, cta)
                        showAddPresentation = false
                    }
                })
            },
            dismissButton = { TextButton(onClick = { showAddPresentation = false }) { Text("Cancel") } }
        )
    }

    if (showAddReading) {
        var title by remember { mutableStateOf("") }
        var author by remember { mutableStateOf("") }
        var takeaway by remember { mutableStateOf("") }
        ClayGlassDialog(
            onDismissRequest = { showAddReading = false },
            title = { Text("Add Reading Log") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Book / Article") }, singleLine = true)
                    OutlinedTextField(value = author, onValueChange = { author = it }, label = { Text("Author") }, singleLine = true)
                    OutlinedTextField(value = takeaway, onValueChange = { takeaway = it }, label = { Text("Key Takeaway") })
                }
            },
            confirmButton = {
                ClayPillButton(text = "Save", onClick = {
                    if (title.isNotBlank()) {
                        viewModel.addReadingEntry(title, author, takeaway)
                        showAddReading = false
                    }
                })
            },
            dismissButton = { TextButton(onClick = { showAddReading = false }) { Text("Cancel") } }
        )
    }
}
