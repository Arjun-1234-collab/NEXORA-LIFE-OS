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
import com.example.data.SampleData
import com.example.data.StarterGuidesCatalog
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.LocalNexoraClay
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.viewmodel.NexoraViewModel
import java.util.Locale

@Composable
fun LifeAndResourcesScreen(
    state: NexoraState,
    viewModel: NexoraViewModel,
    initialTab: Int = 0
) {
    val clay = LocalNexoraClay.current
    val context = LocalContext.current
    var tab by remember(initialTab) { mutableIntStateOf(initialTab) } // 0=Life Balance, 1=Personal, 2=Budget, 3=Resources & Links

    var personalTab by remember { mutableStateOf(PersonalLifeTab.FAMILY) }
    var resourceCategory by remember { mutableStateOf<String?>(null) }
    var difficultyFilter by remember { mutableStateOf<String?>(null) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var showOfficialWebLinks by remember { mutableStateOf(false) }
    var linkSearch by remember { mutableStateOf("") }
    var openGuideResource by remember { mutableStateOf<ExternalResource?>(null) }

    var showWellbeingDialog by remember { mutableStateOf(false) }
    var showPersonalDialog by remember { mutableStateOf(false) }
    var showBudgetDialog by remember { mutableStateOf(false) }
    var editingResource by remember { mutableStateOf<ExternalResource?>(null) }
    var showAddResource by remember { mutableStateOf(false) }

    val officialWebLinks = remember { StarterGuidesCatalog.officialWebLinks() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("life_resources_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = when (tab) {
                    0 -> "Life Balance Centre"
                    1 -> "Personal Life Hub"
                    2 -> "Budget Simulator"
                    else -> "Learning Library & Web Portals"
                },
                style = MaterialTheme.typography.headlineSmall,
                color = clay.textPrimary
            )
        }

        item {
            ClaySegmentedControl(
                options = listOf("Balance", "Personal", "Budget", "Resources"),
                selectedIndex = tab,
                onSelect = { tab = it }
            )
        }

        when (tab) {
            0 -> {
                val today = SampleData.todayStr()
                val todayBal = state.lifeBalanceLogs.firstOrNull { it.date == today }
                item(key = "balance_${todayBal?.id ?: "none"}") {
                    var sleepOk by remember(todayBal) { mutableStateOf(todayBal?.sleepRoutineOk ?: false) }
                    var hydrationOk by remember(todayBal) { mutableStateOf(todayBal?.hydrationOk ?: false) }
                    var breaksOk by remember(todayBal) { mutableStateOf(todayBal?.breakReminderOk ?: false) }
                    var outdoorMins by remember(todayBal) { mutableStateOf((todayBal?.outdoorMinutes ?: 30).toString()) }
                    var readingMins by remember(todayBal) { mutableStateOf((todayBal?.readingMinutes ?: 20).toString()) }
                    var hobbyNote by remember(todayBal) { mutableStateOf(todayBal?.hobbyNote ?: "") }
                    var familyNote by remember(todayBal) { mutableStateOf(todayBal?.familyFriendsNote ?: "") }
                    var relaxNote by remember(todayBal) { mutableStateOf(todayBal?.relaxationNote ?: "") }

                    ClayCard(elevated = true, accentGlow = StatusSuccess) {
                        ClayTagBadge(text = "CALM, NON-COMPETITIVE CARE", color = StatusSuccess)
                        Spacer(Modifier.height(6.dp))
                        Text("Daily Life Balance Routine", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        Text("No streaks, no scores, no guilt—just gentle check-ins to protect sleep, movement, hobbies, and loved ones.", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = sleepOk, onCheckedChange = { sleepOk = it })
                            Text("Steady sleep wind-down routine", style = MaterialTheme.typography.bodySmall, color = clay.textPrimary)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = hydrationOk, onCheckedChange = { hydrationOk = it })
                            Text("Hydration & nourished meals", style = MaterialTheme.typography.bodySmall, color = clay.textPrimary)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = breaksOk, onCheckedChange = { breaksOk = it })
                            Text("Restful screen breaks respected", style = MaterialTheme.typography.bodySmall, color = clay.textPrimary)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = outdoorMins,
                                onValueChange = { outdoorMins = it.filter { c -> c.isDigit() } },
                                label = { Text("Outdoor mins") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = readingMins,
                                onValueChange = { readingMins = it.filter { c -> c.isDigit() } },
                                label = { Text("Reading mins") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(value = hobbyNote, onValueChange = { hobbyNote = it }, label = { Text("Hobbies & Play") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(value = familyNote, onValueChange = { familyNote = it }, label = { Text("Family & Friends Moment") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(value = relaxNote, onValueChange = { relaxNote = it }, label = { Text("Relaxation & Unplugging") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(10.dp))
                        ClayPillButton(
                            text = "Save Today's Balance",
                            onClick = {
                                viewModel.saveTodayLifeBalance(
                                    sleepOk = sleepOk,
                                    hydrationOk = hydrationOk,
                                    breaksOk = breaksOk,
                                    outdoorMinutes = outdoorMins.toIntOrNull() ?: 0,
                                    hobbyNote = hobbyNote,
                                    readingMinutes = readingMins.toIntOrNull() ?: 0,
                                    familyFriendsNote = familyNote,
                                    relaxationNote = relaxNote
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                item {
                    ClayPillButton(
                        text = "+ Daily Energy & Gratitude Check-In",
                        onClick = { showWellbeingDialog = true },
                        filled = false,
                        modifier = Modifier.fillMaxWidth().testTag("add_wellbeing_btn")
                    )
                }
                item {
                    val moods = state.wellbeingEntries.takeLast(7).map { it.mood }
                    val energies = state.wellbeingEntries.takeLast(7).map { it.energy }
                    ClayCard {
                        Text("Mood (Accent) vs Energy (Amber) Trend", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        Spacer(Modifier.height(10.dp))
                        if (moods.size < 2) {
                            Text("Log at least 2 check-ins to visualize your gentle trend line.", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                        } else {
                            WellbeingTrendCanvas(moods = moods, energies = energies)
                        }
                    }
                }
                items(state.wellbeingEntries.reversed(), key = { it.id }) { wb ->
                    ClayCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            ClayTagBadge(text = wb.date, color = clay.accent)
                            Text("Mood ${wb.mood}/5 • Energy ${wb.energy}/5 • ${wb.sleepHours}h", style = MaterialTheme.typography.labelSmall, color = StatusSuccess)
                        }
                        Spacer(Modifier.height(6.dp))
                        if (wb.gratitude.isNotBlank()) {
                            Text("Grateful for: ${wb.gratitude}", style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                        }
                        if (wb.reflection.isNotBlank()) {
                            Text(wb.reflection, style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                        }
                    }
                }
            }

            1 -> {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PersonalLifeTab.entries) { pt ->
                            ClayFilterChip(
                                selected = personalTab == pt,
                                onClick = { personalTab = pt },
                                label = pt.label
                            )
                        }
                    }
                }
                item {
                    ClayPillButton(
                        text = "+ Add ${personalTab.label} Moment",
                        onClick = { showPersonalDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                val filtered = state.personalLifeItems.filter { it.tab == personalTab }
                if (filtered.isEmpty()) {
                    item {
                        ClayCard { Text("No entries in ${personalTab.label} yet.", style = MaterialTheme.typography.bodySmall, color = clay.textMuted) }
                    }
                } else {
                    items(filtered, key = { it.id }) { item ->
                        ClayCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = item.done, onCheckedChange = { viewModel.togglePersonalLifeDone(item.id) })
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                                    Text(item.detail, style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                                }
                                if (item.targetDate.isNotBlank()) {
                                    ClayTagBadge(text = item.targetDate, color = clay.accent)
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                val totals = BudgetBucket.entries.associateWith { bucket ->
                    state.budgetEntries.filter { it.bucket == bucket }.sumOf { it.amount }
                }
                val grand = totals.values.sum()
                item {
                    ClayCard(elevated = true, accentGlow = clay.accent) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Total Allocated: $${String.format(Locale.US, "%.2f", grand)}", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                                Text("Monthly Target Limit: $${String.format(Locale.US, "%.0f", state.monthlyBudgetLimit)}", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                            }
                            ClayPillButton(text = "+ Entry", onClick = { showBudgetDialog = true })
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Adjust Limit:", style = MaterialTheme.typography.labelSmall, color = clay.textMuted)
                            ClayFilterChip(selected = false, onClick = { viewModel.setMonthlyBudgetLimit(state.monthlyBudgetLimit - 25.0) }, label = "-$25")
                            ClayFilterChip(selected = false, onClick = { viewModel.setMonthlyBudgetLimit(state.monthlyBudgetLimit + 25.0) }, label = "+$25")
                        }
                        Spacer(Modifier.height(10.dp))
                        BudgetAllocationBar(totalsByBucket = totals)
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            BudgetBucket.entries.forEach { b ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(b.label, style = MaterialTheme.typography.labelSmall, color = clay.textMuted)
                                    Text("$${String.format(Locale.US, "%.0f", totals[b] ?: 0.0)}", style = MaterialTheme.typography.labelMedium, color = clay.accent)
                                }
                            }
                        }
                    }
                }
                items(state.budgetEntries, key = { it.id }) { be ->
                    ClayCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(be.title, style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                                Text("${be.bucket.label} • ${be.date}", style = MaterialTheme.typography.labelSmall, color = clay.textMuted)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("$${String.format(Locale.US, "%.2f", be.amount)}", style = MaterialTheme.typography.titleMedium, color = clay.accent)
                                IconButton(onClick = { viewModel.deleteBudgetEntry(be.id) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete budget entry", tint = StatusDanger)
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                item {
                    ClayCard(elevated = true, accentGlow = clay.accent) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                ClayTagBadge(
                                    text = if (showOfficialWebLinks) "20 VERIFIED LEARNING PORTALS" else "${state.resources.size} IN-APP GUIDES",
                                    color = clay.accent
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    if (showOfficialWebLinks) "Official Trusted Learning Websites" else "Offline Study Codex & Custom Links",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = clay.textPrimary
                                )
                                Text(
                                    if (showOfficialWebLinks) "Tap any official site below to open safely in your browser" else "Tap any offline guide to read inside Nexora, or switch to Web Portals",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = clay.textMuted
                                )
                            }
                            ClayPillButton(text = "+ Link", onClick = { showAddResource = true })
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ClayFilterChip(
                                selected = !showOfficialWebLinks,
                                onClick = { showOfficialWebLinks = false; resourceCategory = null },
                                label = "Offline Guides (${state.resources.size})"
                            )
                            ClayFilterChip(
                                selected = showOfficialWebLinks,
                                onClick = { showOfficialWebLinks = true; resourceCategory = null },
                                label = "Official Websites (${officialWebLinks.size})"
                            )
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = linkSearch,
                        onValueChange = { linkSearch = it },
                        placeholder = { Text("Search Khan Academy, NCERT, Python, Linux, AI, NASA...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                val q = linkSearch.trim().lowercase()
                if (showOfficialWebLinks) {
                    val webCats = officialWebLinks.map { it.category }.distinct()
                    val filteredWeb = officialWebLinks
                        .filter { resourceCategory == null || it.category == resourceCategory }
                        .filter { q.isEmpty() || it.title.lowercase().contains(q) || it.category.lowercase().contains(q) || it.description.lowercase().contains(q) }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                ClayFilterChip(selected = resourceCategory == null, onClick = { resourceCategory = null }, label = "All (${officialWebLinks.size})")
                            }
                            items(webCats) { c ->
                                ClayFilterChip(selected = resourceCategory == c, onClick = { resourceCategory = if (resourceCategory == c) null else c }, label = c)
                            }
                        }
                    }
                    items(filteredWeb, key = { it.id }) { site ->
                        ClayCard(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(site.url)))
                                }
                            },
                            accentGlow = StatusInfo
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ClayTagBadge(text = site.category, color = StatusInfo)
                                    ClayTagBadge(text = "HTTPS PORTAL", color = StatusSuccess)
                                }
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open ${site.title}", tint = clay.accent)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(site.title, style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                            Text(site.description, style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                            Spacer(Modifier.height(2.dp))
                            Text(site.url, style = MaterialTheme.typography.labelSmall, color = clay.accent)
                        }
                    }
                } else {
                    val cats = state.resources.map { it.category }.distinct()
                    val shown = state.resources
                        .filter { !favoritesOnly || it.isFavorite }
                        .filter { resourceCategory == null || it.category == resourceCategory }
                        .filter { res ->
                            difficultyFilter == null || StarterGuidesCatalog.guideMeta(res.id).difficulty == difficultyFilter
                        }
                        .filter {
                            q.isEmpty() || it.title.lowercase().contains(q) ||
                                it.category.lowercase().contains(q) ||
                                it.description.lowercase().contains(q)
                        }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    ClayFilterChip(
                                        selected = favoritesOnly,
                                        onClick = { favoritesOnly = !favoritesOnly },
                                        label = "★ Saved (${state.resources.count { it.isFavorite }})"
                                    )
                                }
                                item {
                                    ClayFilterChip(
                                        selected = resourceCategory == null,
                                        onClick = { resourceCategory = null },
                                        label = "All (${state.resources.size})"
                                    )
                                }
                                items(cats) { c ->
                                    ClayFilterChip(
                                        selected = resourceCategory == c,
                                        onClick = { resourceCategory = if (resourceCategory == c) null else c },
                                        label = c
                                    )
                                }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Beginner", "Intermediate", "Advanced").forEach { diff ->
                                    item {
                                        ClayFilterChip(
                                            selected = difficultyFilter == diff,
                                            onClick = { difficultyFilter = if (difficultyFilter == diff) null else diff },
                                            label = diff
                                        )
                                    }
                                }
                            }
                        }
                    }
                    items(shown, key = { it.id }) { res ->
                        val isHttp = res.url.startsWith("http")
                        val meta = StarterGuidesCatalog.guideMeta(res.id)
                        ClayCard(
                            onClick = {
                                if (isHttp) {
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(res.url))) }
                                } else {
                                    openGuideResource = res
                                }
                            },
                            accentGlow = if (res.isFavorite) clay.metallicGold else clay.accent
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ClayTagBadge(text = res.category, color = clay.accent)
                                    if (!isHttp) {
                                        ClayTagBadge(text = meta.difficulty, color = StatusInfo)
                                        ClayTagBadge(text = meta.accessTag, color = if (meta.accessTag == "Pro Track") clay.metallicGold else StatusSuccess)
                                    } else {
                                        ClayTagBadge(text = "WEB LINK", color = StatusSuccess)
                                    }
                                }
                                Row {
                                    IconButton(onClick = { viewModel.toggleResourceFavorite(res.id) }) {
                                        Icon(
                                            imageVector = if (res.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                            contentDescription = "Bookmark guide",
                                            tint = if (res.isFavorite) clay.metallicGold else clay.textMuted
                                        )
                                    }
                                    IconButton(onClick = { editingResource = res }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit guide")
                                    }
                                    IconButton(onClick = { viewModel.deleteResource(res.id) }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete guide", tint = StatusDanger)
                                    }
                                }
                            }
                            Text(res.title, style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                            Text(res.description, style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                if (isHttp) "Tap to open ${res.url} ->" else "Tap to open takeaways & interactive action ->",
                                style = MaterialTheme.typography.labelSmall,
                                color = clay.accent
                            )
                        }
                    }
                }
            }
        }
    }

    openGuideResource?.let { res ->
        val currentRes = state.resources.firstOrNull { it.id == res.id } ?: res
        InAppKnowledgeReaderDialog(
            title = currentRes.title,
            category = currentRes.category,
            description = currentRes.description,
            keyTakeaways = currentRes.keyTakeaways,
            practicePrompt = currentRes.practicePrompt,
            internalSlug = currentRes.url,
            isFavorite = currentRes.isFavorite,
            onToggleFavorite = { viewModel.toggleResourceFavorite(currentRes.id) },
            onMintFlashcard = {
                viewModel.addFlashcard(
                    deck = currentRes.category,
                    front = "Key insight from ${currentRes.title}?",
                    back = currentRes.keyTakeaways.firstOrNull() ?: currentRes.description
                )
            },
            onAddStudyTask = {
                viewModel.addTask(
                    title = "Practice: ${currentRes.title}",
                    notes = currentRes.practicePrompt.ifBlank { currentRes.description },
                    category = LifeCategory.ACADEMICS,
                    priority = TaskPriority.MEDIUM,
                    dueDate = SampleData.todayStr(),
                    estimateMinutes = 25
                )
            },
            onDismiss = { openGuideResource = null }
        )
    }

    if (showWellbeingDialog) {
        var energy by remember { mutableIntStateOf(4) }
        var mood by remember { mutableIntStateOf(4) }
        var sleep by remember { mutableStateOf("8.0") }
        var gratitude by remember { mutableStateOf("") }
        var reflection by remember { mutableStateOf("") }
        ClayGlassDialog(
            onDismissRequest = { showWellbeingDialog = false },
            title = { Text("Daily Energy & Gratitude Check-In") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Energy (1–5):")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..5).forEach { v -> ClayFilterChip(selected = energy == v, onClick = { energy = v }, label = "$v") }
                    }
                    Text("Mood (1–5):")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..5).forEach { v -> ClayFilterChip(selected = mood == v, onClick = { mood = v }, label = "$v") }
                    }
                    OutlinedTextField(value = sleep, onValueChange = { sleep = it }, label = { Text("Sleep Hours") }, singleLine = true)
                    OutlinedTextField(value = gratitude, onValueChange = { gratitude = it }, label = { Text("One thing I appreciate") })
                    OutlinedTextField(value = reflection, onValueChange = { reflection = it }, label = { Text("Gentle reflection") })
                }
            },
            confirmButton = {
                ClayPillButton(text = "Save", onClick = {
                    viewModel.addWellbeingEntry(energy, mood, sleep.toFloatOrNull() ?: 8f, gratitude, reflection)
                    showWellbeingDialog = false
                })
            },
            dismissButton = { TextButton(onClick = { showWellbeingDialog = false }) { Text("Cancel") } }
        )
    }

    if (showPersonalDialog) {
        var title by remember { mutableStateOf("") }
        var detail by remember { mutableStateOf("") }
        var date by remember { mutableStateOf("") }
        ClayGlassDialog(
            onDismissRequest = { showPersonalDialog = false },
            title = { Text("Add ${personalTab.label} Entry") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(value = detail, onValueChange = { detail = it }, label = { Text("Details") })
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Target Date (optional)") }, singleLine = true)
                }
            },
            confirmButton = {
                ClayPillButton(text = "Add", onClick = {
                    if (title.isNotBlank()) {
                        viewModel.addPersonalLifeItem(personalTab, title, detail, date)
                        showPersonalDialog = false
                    }
                })
            },
            dismissButton = { TextButton(onClick = { showPersonalDialog = false }) { Text("Cancel") } }
        )
    }

    if (showBudgetDialog) {
        var title by remember { mutableStateOf("") }
        var amount by remember { mutableStateOf("") }
        var bucket by remember { mutableStateOf(BudgetBucket.NEEDS) }
        ClayGlassDialog(
            onDismissRequest = { showBudgetDialog = false },
            title = { Text("Add Budget Entry") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Item / Purpose") }, singleLine = true)
                    OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("Amount ($)") }, singleLine = true)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(BudgetBucket.entries) { b ->
                            ClayFilterChip(selected = bucket == b, onClick = { bucket = b }, label = b.label)
                        }
                    }
                }
            },
            confirmButton = {
                ClayPillButton(text = "Save", onClick = {
                    val amt = amount.toDoubleOrNull() ?: 0.0
                    if (title.isNotBlank() && amt > 0) {
                        viewModel.addBudgetEntry(title, amt, bucket)
                        showBudgetDialog = false
                    }
                })
            },
            dismissButton = { TextButton(onClick = { showBudgetDialog = false }) { Text("Cancel") } }
        )
    }

    if (showAddResource || editingResource != null) {
        val existing = editingResource
        var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
        var url by remember(existing) { mutableStateOf(existing?.url ?: "https://") }
        var cat by remember(existing) { mutableStateOf(existing?.category ?: "Study & Academics") }
        var desc by remember(existing) { mutableStateOf(existing?.description ?: "") }
        ClayGlassDialog(
            onDismissRequest = {
                showAddResource = false
                editingResource = null
            },
            title = { Text(if (existing == null) "Add External Resource" else "Edit External Resource") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Website Title") }, singleLine = true)
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("URL") }, singleLine = true)
                    OutlinedTextField(value = cat, onValueChange = { cat = it }, label = { Text("Category") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") })
                }
            },
            confirmButton = {
                ClayPillButton(text = "Save", onClick = {
                    if (title.isNotBlank() && url.isNotBlank()) {
                        viewModel.addOrUpdateResource(existing?.id, title, url, cat, desc)
                        showAddResource = false
                        editingResource = null
                    }
                })
            },
            dismissButton = {
                TextButton(onClick = {
                    showAddResource = false
                    editingResource = null
                }) { Text("Cancel") }
            }
        )
    }
}
