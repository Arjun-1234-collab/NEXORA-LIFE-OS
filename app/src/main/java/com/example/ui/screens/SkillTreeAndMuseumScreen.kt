package com.example.ui.screens

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.SampleData
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.LocalNexoraClay
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.viewmodel.NexoraViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun SkillTreeAndMuseumScreen(
    state: NexoraState,
    viewModel: NexoraViewModel,
    initialTab: Int = 0 // 0=Skill Tree, 1=Achievement Museum
) {
    val clay = LocalNexoraClay.current
    var tab by remember(initialTab) { mutableIntStateOf(initialTab) }

    var skillDomainFilter by remember { mutableStateOf<String?>(null) }
    var showAddSkill by remember { mutableStateOf(false) }
    var editingSkill by remember { mutableStateOf<SkillNodeItem?>(null) }

    var museumCategoryFilter by remember { mutableStateOf<AchievementCategory?>(null) }
    var showAddAchievement by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("skill_museum_screen"),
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
                        if (tab == 0) "Skill Tree & Mastery" else "Achievement Museum",
                        style = MaterialTheme.typography.headlineSmall,
                        color = clay.textPrimary
                    )
                    Text(
                        if (tab == 0) "15 core abilities across Beginner -> Intermediate -> Advanced"
                        else "Timeline & showcase of completed projects, certificates & wins",
                        style = MaterialTheme.typography.bodySmall,
                        color = clay.textMuted
                    )
                }
                ClayPillButton(
                    text = if (tab == 0) "+ Skill" else "+ Win",
                    onClick = { if (tab == 0) showAddSkill = true else showAddAchievement = true },
                    modifier = Modifier.testTag("skill_museum_add_btn")
                )
            }
        }

        item {
            ClaySegmentedControl(
                options = listOf("Skill Tree", "Achievement Museum"),
                selectedIndex = tab,
                onSelect = { tab = it }
            )
        }

        if (tab == 0) {
            if (state.skills.isEmpty()) {
                item {
                    ClayCard(elevated = true, accentGlow = clay.accent) {
                        Text("15-Core Polymath Skill Tree", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Load Python, C, Linux, Math, Science, AI, Robotics, Electronics, Communication, Leadership, Writing, Design, Problem-Solving, Research & Entrepreneurship.",
                            style = MaterialTheme.typography.bodySmall,
                            color = clay.textMuted
                        )
                        Spacer(Modifier.height(10.dp))
                        ClayPillButton(
                            text = "Load 15-Core Skill Tree",
                            onClick = { viewModel.seedStarterSkills() },
                            modifier = Modifier.fillMaxWidth().testTag("seed_skills_btn")
                        )
                    }
                }
            } else {
                val domains = state.skills.map { it.domain }.distinct()
                item {
                    val advCount = state.skills.count { it.level == SkillLevel.ADVANCED }
                    val interCount = state.skills.count { it.level == SkillLevel.INTERMEDIATE }
                    ClayCard(accentGlow = StatusSuccess) {
                        Text(
                            "${state.skills.size} Tracked Skills • $advCount Advanced • $interCount Intermediate",
                            style = MaterialTheme.typography.titleSmall,
                            color = clay.textPrimary
                        )
                    }
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            ClayFilterChip(selected = skillDomainFilter == null, onClick = { skillDomainFilter = null }, label = "All")
                        }
                        items(domains) { d ->
                            ClayFilterChip(
                                selected = skillDomainFilter == d,
                                onClick = { skillDomainFilter = if (skillDomainFilter == d) null else d },
                                label = d
                            )
                        }
                    }
                }

                val shownSkills = state.skills.filter { skillDomainFilter == null || it.domain == skillDomainFilter }
                items(shownSkills, key = { it.id }) { sk ->
                    ClayCard(elevated = true, accentGlow = clay.accent) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ClayTagBadge(text = sk.domain, color = StatusInfo)
                                    ClayTagBadge(
                                        text = sk.level.label,
                                        color = when (sk.level) {
                                            SkillLevel.BEGINNER -> clay.textMuted
                                            SkillLevel.INTERMEDIATE -> StatusInfo
                                            SkillLevel.ADVANCED -> StatusSuccess
                                        }
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(sk.name, style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                            }
                            TextButton(onClick = { editingSkill = sk }) { Text("Notes/Level") }
                        }

                        if (sk.learningResources.isNotEmpty()) {
                            Text("Resources: ${sk.learningResources.joinToString(" • ")}", style = MaterialTheme.typography.labelSmall, color = clay.accent)
                        }
                        if (sk.practiceActivities.isNotEmpty()) {
                            Text("Practice: ${sk.practiceActivities.joinToString(" | ")}", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                        }
                        sk.milestones.forEach { m ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = m.done,
                                    onCheckedChange = { viewModel.toggleSkillMilestone(sk.id, m.id) }
                                )
                                Text(m.text, style = MaterialTheme.typography.bodySmall, color = clay.textPrimary)
                            }
                        }
                        if (sk.notes.isNotBlank()) {
                            Text("Notes: ${sk.notes}", style = MaterialTheme.typography.bodySmall, color = StatusSuccess)
                        }
                    }
                }
            }
        } else {
            // ACHIEVEMENT MUSEUM
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        ClayFilterChip(selected = museumCategoryFilter == null, onClick = { museumCategoryFilter = null }, label = "All (${state.achievements.size})")
                    }
                    items(AchievementCategory.entries) { cat ->
                        ClayFilterChip(
                            selected = museumCategoryFilter == cat,
                            onClick = { museumCategoryFilter = if (museumCategoryFilter == cat) null else cat },
                            label = cat.label
                        )
                    }
                }
            }

            val shownAchievements = state.achievements
                .filter { museumCategoryFilter == null || it.category == museumCategoryFilter }
                .sortedByDescending { it.date }

            if (shownAchievements.isEmpty()) {
                item {
                    ClayCard(elevated = true, accentGlow = clay.metallicGold) {
                        Text("Your Achievement Museum Awaits", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text("Record completed projects, school wins, certificates, published videos, and proud personal milestones—with optional photos via Android Photo Picker.", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                    }
                }
            } else {
                items(shownAchievements, key = { it.id }) { ach ->
                    ClayCard(elevated = true, accentGlow = clay.metallicGold) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ClayTagBadge(text = ach.category.label, color = clay.metallicGold)
                                ClayTagBadge(text = ach.date, color = clay.accent)
                            }
                            IconButton(onClick = { viewModel.deleteAchievement(ach.id) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete achievement", tint = StatusDanger)
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(ach.title, style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        if (ach.description.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(ach.description, style = MaterialTheme.typography.bodySmall, color = clay.textPrimary)
                        }
                        if (ach.reflection.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text("Reflection: ${ach.reflection}", style = MaterialTheme.typography.bodySmall, color = StatusSuccess)
                        }
                        if (ach.photoUri.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            MuseumPhotoThumbnail(uriString = ach.photoUri)
                        }
                    }
                }
            }
        }
    }

    if (showAddSkill) {
        var name by remember { mutableStateOf("") }
        var domain by remember { mutableStateOf("Engineering") }
        ClayGlassDialog(
            onDismissRequest = { showAddSkill = false },
            title = { Text("Add Custom Skill") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Skill Name") }, singleLine = true)
                    OutlinedTextField(value = domain, onValueChange = { domain = it }, label = { Text("Domain") }, singleLine = true)
                }
            },
            confirmButton = {
                ClayPillButton(text = "Add", onClick = {
                    if (name.isNotBlank()) {
                        viewModel.addCustomSkill(name, domain)
                        showAddSkill = false
                    }
                })
            },
            dismissButton = { TextButton(onClick = { showAddSkill = false }) { Text("Cancel") } }
        )
    }

    editingSkill?.let { sk ->
        var level by remember(sk) { mutableStateOf(sk.level) }
        var notes by remember(sk) { mutableStateOf(sk.notes) }
        ClayGlassDialog(
            onDismissRequest = { editingSkill = null },
            title = { Text("Update ${sk.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SkillLevel.entries.forEach { lvl ->
                            ClayFilterChip(selected = level == lvl, onClick = { level = lvl }, label = lvl.label)
                        }
                    }
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Progress Notes") }, minLines = 3)
                }
            },
            confirmButton = {
                ClayPillButton(text = "Save", onClick = {
                    viewModel.updateSkillLevelAndNotes(sk.id, level, notes)
                    editingSkill = null
                })
            },
            dismissButton = { TextButton(onClick = { editingSkill = null }) { Text("Cancel") } }
        )
    }

    if (showAddAchievement) {
        val context = LocalContext.current
        var title by remember { mutableStateOf("") }
        var category by remember { mutableStateOf(AchievementCategory.PROJECT) }
        var date by remember { mutableStateOf(SampleData.todayStr()) }
        var desc by remember { mutableStateOf("") }
        var reflection by remember { mutableStateOf("") }
        var pickedUri by remember { mutableStateOf("") }

        val photoPicker = rememberLauncherForActivityResult(
            ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
                pickedUri = uri.toString()
            }
        }

        ClayGlassDialog(
            onDismissRequest = { showAddAchievement = false },
            title = { Text("Archive Achievement") },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 390.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Achievement Title") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(AchievementCategory.entries) { c ->
                                ClayFilterChip(selected = category == c, onClick = { category = c }, label = c.label)
                            }
                        }
                    }
                    item { OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("What did you build or complete?") }, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(value = reflection, onValueChange = { reflection = it }, label = { Text("Reflection / Proud Lesson") }, modifier = Modifier.fillMaxWidth()) }
                    item {
                        ClayPillButton(
                            text = if (pickedUri.isEmpty()) "Attach Photo (Optional)" else "Photo Attached ✓",
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            filled = false,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                ClayPillButton(text = "Save to Museum", onClick = {
                    if (title.isNotBlank()) {
                        viewModel.addAchievement(title, category, date, desc, reflection, pickedUri)
                        showAddAchievement = false
                    }
                })
            },
            dismissButton = { TextButton(onClick = { showAddAchievement = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun MuseumPhotoThumbnail(uriString: String) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = uriString) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(uriString)
                val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, opts)?.asImageBitmap()
                }
            }.getOrNull()
        }
    }
    bitmap?.let { img ->
        Image(
            bitmap = img,
            contentDescription = "Achievement memory photo",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .clip(RoundedCornerShape(14.dp))
        )
    }
}
