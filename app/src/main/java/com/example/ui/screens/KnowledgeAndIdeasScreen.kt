package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.LocalNexoraClay
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.viewmodel.NexoraViewModel

@Composable
fun KnowledgeAndIdeasScreen(
    state: NexoraState,
    viewModel: NexoraViewModel,
    initialTab: Int = 0 // 0=Knowledge Vault, 1=Idea Incubator
) {
    val clay = LocalNexoraClay.current
    val context = LocalContext.current
    var tab by remember(initialTab) { mutableIntStateOf(initialTab) }

    var noteSearch by remember { mutableStateOf("") }
    var noteCatFilter by remember { mutableStateOf<KnowledgeCategory?>(null) }
    var noteFavOnly by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<KnowledgeNote?>(null) }
    var showAddNote by remember { mutableStateOf(false) }
    var inspectingNote by remember { mutableStateOf<KnowledgeNote?>(null) }

    var ideaCatFilter by remember { mutableStateOf<IdeaCategory?>(null) }
    var showAddIdea by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("knowledge_ideas_screen"),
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
                    Text(
                        if (tab == 0) "Personal Knowledge Vault" else "Idea Incubator",
                        style = MaterialTheme.typography.headlineSmall,
                        color = clay.textPrimary
                    )
                    Text(
                        if (tab == 0) "Organized notes, tags, favorites & linked insights" else "Capture sparks & promote ideas straight into Projects or Goals",
                        style = MaterialTheme.typography.bodySmall,
                        color = clay.textMuted
                    )
                }
                ClayPillButton(
                    text = if (tab == 0) "+ Note" else "+ Idea",
                    onClick = { if (tab == 0) showAddNote = true else showAddIdea = true },
                    modifier = Modifier.testTag("knowledge_ideas_add_btn")
                )
            }
        }

        item {
            ClaySegmentedControl(
                options = listOf("Knowledge Vault", "Idea Incubator"),
                selectedIndex = tab,
                onSelect = { tab = it }
            )
        }

        if (tab == 0) {
            // Recently Accessed strip
            val recentNotes = state.knowledgeNotes.sortedByDescending { it.lastAccessedMillis }.take(4)
            if (recentNotes.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Recently Accessed", style = MaterialTheme.typography.labelMedium, color = clay.accent)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(recentNotes, key = { "rec_${it.id}" }) { rn ->
                                ClayFilterChip(
                                    selected = inspectingNote?.id == rn.id,
                                    onClick = {
                                        viewModel.touchKnowledgeNote(rn.id)
                                        inspectingNote = rn
                                    },
                                    label = rn.title
                                )
                            }
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = noteSearch,
                    onValueChange = { noteSearch = it },
                    placeholder = { Text("Search knowledge notes, Linux commands, tags...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        ClayFilterChip(selected = noteFavOnly, onClick = { noteFavOnly = !noteFavOnly }, label = "★ Favorites")
                    }
                    item {
                        ClayFilterChip(selected = noteCatFilter == null, onClick = { noteCatFilter = null }, label = "All (${state.knowledgeNotes.size})")
                    }
                    items(KnowledgeCategory.entries) { cat ->
                        ClayFilterChip(
                            selected = noteCatFilter == cat,
                            onClick = { noteCatFilter = if (noteCatFilter == cat) null else cat },
                            label = cat.label
                        )
                    }
                }
            }

            val q = noteSearch.trim().lowercase()
            val shownNotes = state.knowledgeNotes
                .filter { !noteFavOnly || it.isFavorite }
                .filter { noteCatFilter == null || it.category == noteCatFilter }
                .filter {
                    q.isEmpty() || it.title.lowercase().contains(q) ||
                        it.content.lowercase().contains(q) ||
                        it.tags.any { tag -> tag.lowercase().contains(q) }
                }

            if (shownNotes.isEmpty()) {
                item {
                    ClayCard {
                        Text("No knowledge notes match yet. Tap '+ Note' to store study summaries, Linux commands, coding patterns, or websites.", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                    }
                }
            } else {
                items(shownNotes, key = { it.id }) { note ->
                    ClayCard(
                        onClick = {
                            viewModel.touchKnowledgeNote(note.id)
                            inspectingNote = note
                        },
                        accentGlow = if (note.isFavorite) clay.metallicGold else clay.accent
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ClayTagBadge(text = note.category.label, color = clay.accent)
                            Row {
                                IconButton(onClick = { viewModel.toggleKnowledgeFavorite(note.id) }) {
                                    Icon(
                                        imageVector = if (note.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                        contentDescription = "Favorite note",
                                        tint = if (note.isFavorite) clay.metallicGold else clay.textMuted
                                    )
                                }
                                IconButton(onClick = { editingNote = note }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit note")
                                }
                                IconButton(onClick = { viewModel.deleteKnowledgeNote(note.id) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete note", tint = StatusDanger)
                                }
                            }
                        }
                        Text(note.title, style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        if (note.content.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(note.content, style = MaterialTheme.typography.bodySmall, color = clay.textMuted, maxLines = 3)
                        }
                        if (note.tags.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(note.tags) { t -> ClayTagBadge(text = "#$t", color = StatusInfo) }
                            }
                        }
                    }
                }
            }
        } else {
            // IDEA INCUBATOR
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        ClayFilterChip(selected = ideaCatFilter == null, onClick = { ideaCatFilter = null }, label = "All (${state.ideas.size})")
                    }
                    items(IdeaCategory.entries) { cat ->
                        ClayFilterChip(
                            selected = ideaCatFilter == cat,
                            onClick = { ideaCatFilter = if (ideaCatFilter == cat) null else cat },
                            label = cat.label
                        )
                    }
                }
            }

            val shownIdeas = state.ideas.filter { ideaCatFilter == null || it.category == ideaCatFilter }
            if (shownIdeas.isEmpty()) {
                item {
                    ClayCard(elevated = true, accentGlow = clay.accent) {
                        Text("Idea Incubator Ready", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text("Capture inventions, apps, AI tools, or sustainability sparks and promote them in 1 tap into active NEXORA projects or long-term goals.", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                    }
                }
            } else {
                items(shownIdeas, key = { it.id }) { idea ->
                    ClayCard(elevated = true, accentGlow = if (idea.status == IdeaStatus.PROMOTED) StatusSuccess else clay.accent) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ClayTagBadge(text = idea.category.label, color = clay.accent)
                                ClayTagBadge(text = idea.difficulty, color = StatusInfo)
                                ClayTagBadge(text = idea.status.label, color = if (idea.status == IdeaStatus.PROMOTED) StatusSuccess else clay.textMuted)
                            }
                            IconButton(onClick = { viewModel.deleteIdea(idea.id) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete idea", tint = StatusDanger)
                            }
                        }
                        Text(idea.title, style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        if (idea.problemSolved.isNotBlank()) {
                            Text("Problem: ${idea.problemSolved}", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                        }
                        if (idea.possibleSolution.isNotBlank()) {
                            Text("Solution: ${idea.possibleSolution}", style = MaterialTheme.typography.bodySmall, color = clay.textPrimary)
                        }
                        if (idea.firstStep.isNotBlank()) {
                            Text("First step: ${idea.firstStep}", style = MaterialTheme.typography.labelSmall, color = StatusSuccess)
                        }
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(IdeaStatus.entries) { st ->
                                ClayFilterChip(
                                    selected = idea.status == st,
                                    onClick = { viewModel.updateIdeaStatus(idea.id, st) },
                                    label = st.label
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ClayPillButton(
                                text = "-> Project",
                                onClick = { viewModel.convertIdeaToProject(idea) },
                                modifier = Modifier.weight(1f)
                            )
                            ClayPillButton(
                                text = "-> Goal",
                                onClick = { viewModel.convertIdeaToGoal(idea) },
                                filled = false,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }

    inspectingNote?.let { note ->
        val related = state.knowledgeNotes.filter {
            it.id != note.id && (it.category == note.category || it.tags.any { t -> t in note.tags })
        }.take(4)
        ClayGlassDialog(
            onDismissRequest = { inspectingNote = null },
            title = { Text(note.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ClayTagBadge(text = note.category.label, color = clay.accent)
                    Text(note.content.ifBlank { "No content written yet." }, style = MaterialTheme.typography.bodyMedium)
                    if (note.tags.isNotEmpty()) {
                        Text("Tags: ${note.tags.joinToString(", ")}", style = MaterialTheme.typography.labelSmall, color = StatusInfo)
                    }
                    if (note.url.startsWith("http")) {
                        TextButton(onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(note.url)))
                            }
                        }) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open Link: ${note.url}")
                        }
                    }
                    if (related.isNotEmpty()) {
                        HorizontalDivider()
                        Text("Related Notes", style = MaterialTheme.typography.labelMedium, color = clay.accent)
                        related.forEach { rel ->
                            Text("• ${rel.title} (${rel.category.label})", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = { ClayPillButton(text = "Close", onClick = { inspectingNote = null }) }
        )
    }

    if (showAddNote || editingNote != null) {
        val ex = editingNote
        var title by remember(ex) { mutableStateOf(ex?.title ?: "") }
        var category by remember(ex) { mutableStateOf(ex?.category ?: KnowledgeCategory.STUDY_NOTES) }
        var content by remember(ex) { mutableStateOf(ex?.content ?: "") }
        var tags by remember(ex) { mutableStateOf(ex?.tags?.joinToString(", ") ?: "") }
        var url by remember(ex) { mutableStateOf(ex?.url ?: "") }

        ClayGlassDialog(
            onDismissRequest = { showAddNote = false; editingNote = null },
            title = { Text(if (ex == null) "New Knowledge Note" else "Edit Knowledge Note") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(KnowledgeCategory.entries) { c ->
                            ClayFilterChip(selected = category == c, onClick = { category = c }, label = c.label)
                        }
                    }
                    OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Content / Commands / Takeaways") }, minLines = 3)
                    OutlinedTextField(value = tags, onValueChange = { tags = it }, label = { Text("Tags (comma-separated)") }, singleLine = true)
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("Reference URL (optional)") }, singleLine = true)
                }
            },
            confirmButton = {
                ClayPillButton(text = "Save", onClick = {
                    if (title.isNotBlank()) {
                        if (ex == null) viewModel.addKnowledgeNote(title, category, content, tags, url)
                        else viewModel.updateKnowledgeNote(ex.id, title, category, content, tags, url)
                        showAddNote = false
                        editingNote = null
                    }
                })
            },
            dismissButton = { TextButton(onClick = { showAddNote = false; editingNote = null }) { Text("Cancel") } }
        )
    }

    if (showAddIdea) {
        var title by remember { mutableStateOf("") }
        var category by remember { mutableStateOf(IdeaCategory.TECHNOLOGY) }
        var problem by remember { mutableStateOf("") }
        var solution by remember { mutableStateOf("") }
        var difficulty by remember { mutableStateOf("Medium") }
        var skills by remember { mutableStateOf("") }
        var firstStep by remember { mutableStateOf("") }

        ClayGlassDialog(
            onDismissRequest = { showAddIdea = false },
            title = { Text("Capture New Idea") },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 380.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Idea Title") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(IdeaCategory.entries) { c ->
                                ClayFilterChip(selected = category == c, onClick = { category = c }, label = c.label)
                            }
                        }
                    }
                    item { OutlinedTextField(value = problem, onValueChange = { problem = it }, label = { Text("Problem It Solves") }, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(value = solution, onValueChange = { solution = it }, label = { Text("Possible Solution") }, modifier = Modifier.fillMaxWidth()) }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Easy", "Medium", "Stretch").forEach { d ->
                                ClayFilterChip(selected = difficulty == d, onClick = { difficulty = d }, label = d)
                            }
                        }
                    }
                    item { OutlinedTextField(value = skills, onValueChange = { skills = it }, label = { Text("Skills Required (comma-separated)") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(value = firstStep, onValueChange = { firstStep = it }, label = { Text("Smallest First Step") }, modifier = Modifier.fillMaxWidth()) }
                }
            },
            confirmButton = {
                ClayPillButton(text = "Save Idea", onClick = {
                    if (title.isNotBlank()) {
                        viewModel.addIdea(title, category, problem, solution, difficulty, skills, firstStep)
                        showAddIdea = false
                    }
                })
            },
            dismissButton = { TextButton(onClick = { showAddIdea = false }) { Text("Cancel") } }
        )
    }
}
