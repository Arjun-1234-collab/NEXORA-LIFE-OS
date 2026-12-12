package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.FullSourceExporter
import com.example.data.MasterEngines
import com.example.data.NexoraPlannerEngine
import com.example.data.SampleData
import com.example.model.AccentPreset
import com.example.model.NexoraState
import com.example.model.UiSurfaceStyle
import com.example.ui.components.*
import com.example.ui.theme.LocalNexoraClay
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.viewmodel.NexoraViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ReviewsAndSettingsScreen(
    state: NexoraState,
    viewModel: NexoraViewModel,
    initialTab: Int = 0,
    onOpenHelp: () -> Unit,
    onSignOut: () -> Unit = {},
    onNavigate: (String) -> Unit = {}
) {
    val clay = LocalNexoraClay.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cloudSyncStatus by viewModel.cloudSyncStatus.collectAsStateWithLifecycle()
    val isCloudSyncError by viewModel.isCloudSyncError.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    var tab by remember(initialTab) { mutableIntStateOf(initialTab) } // 0=Weekly Review Engine, 1=Settings & Backup

    var periodType by remember { mutableStateOf("WEEKLY") }
    var wentWell by remember { mutableStateOf("") }
    var difficult by remember { mutableStateOf("") }
    var learned by remember { mutableStateOf("") }
    var improve by remember { mutableStateOf("") }
    var mattersNext by remember { mutableStateOf("") }

    var confirmReset by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    var healthDialog by remember { mutableStateOf(false) }

    val jsonExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = viewModel.exportJsonString()
                context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
            }
        }
    }

    val csvExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            val csv = viewModel.exportCsvString()
            context.contentResolver.openOutputStream(uri)?.use { it.write(csv.toByteArray()) }
        }
    }

    val jsonImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!text.isNullOrBlank()) viewModel.importJsonString(text)
            }
        }
    }

    val icsExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/calendar")
    ) { uri ->
        if (uri != null) {
            val ics = viewModel.exportIcsString()
            context.contentResolver.openOutputStream(uri)?.use { it.write(ics.toByteArray()) }
        }
    }

    val fullCodeMdLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        FullSourceExporter.writeFullSourceToOutputStream(context, out)
                    } ?: Result.failure(IllegalStateException("Unable to open destination file"))
                }
                res.onSuccess { written ->
                    viewModel.notifyMessage("Saved Full Code (.MD) — ${FullSourceExporter.formatReadableBytes(written)}")
                }.onFailure { err ->
                    viewModel.notifyMessage("Full code export failed: ${err.localizedMessage ?: "Unknown error"}")
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("reviews_settings_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = if (tab == 0) "Weekly Review Engine" else "Settings, Backup & Preferences",
                style = MaterialTheme.typography.headlineSmall,
                color = clay.textPrimary
            )
        }

        item {
            ClaySegmentedControl(
                options = listOf("Weekly Review", "Settings & Backup"),
                selectedIndex = tab,
                onSelect = { tab = it }
            )
        }

        if (tab == 0) {
            item {
                val metrics = remember(state) { MasterEngines.computeRealWeeklyMetrics(state) }
                ClayCard(elevated = true, accentGlow = StatusInfo) {
                    ClayTagBadge(text = "LIVE REAL WORKSPACE TELEMETRY", color = StatusInfo)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Tasks Completed: ${metrics.tasksCompleted} / ${metrics.tasksTotal} • Goals Finished: ${metrics.completedGoalsCount} (Avg ${metrics.avgGoalProgress}%)",
                        style = MaterialTheme.typography.bodySmall,
                        color = clay.textPrimary
                    )
                    Text(
                        "Study Sessions: ${metrics.studySessionsCount} (${metrics.studyMinutesTotal}m) • Focus Timer: ${metrics.focusSessionsCount} (${metrics.focusMinutesTotal}m)",
                        style = MaterialTheme.typography.bodySmall,
                        color = clay.textPrimary
                    )
                    Text(
                        "Divisions Avg Progress: ${metrics.avgDivisionProgress}% • Upcoming Deadlines: ${metrics.upcomingDeadlinesCount}",
                        style = MaterialTheme.typography.bodySmall,
                        color = clay.textMuted
                    )
                    if (metrics.subjectsCovered.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text("Subjects Touched: ${metrics.subjectsCovered.joinToString(", ")}", style = MaterialTheme.typography.labelSmall, color = clay.accent)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("Engine Suggestion: ${metrics.suggestion}", style = MaterialTheme.typography.bodySmall, color = StatusSuccess)
                }
            }

            item {
                ClayCard(elevated = true, accentGlow = clay.accent) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ClayFilterChip(selected = periodType == "WEEKLY", onClick = { periodType = "WEEKLY" }, label = "Weekly Review")
                        ClayFilterChip(selected = periodType == "MONTHLY", onClick = { periodType = "MONTHLY" }, label = "Monthly Review")
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(value = wentWell, onValueChange = { wentWell = it }, label = { Text("1. What went well?") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(value = difficult, onValueChange = { difficult = it }, label = { Text("2. What was difficult?") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(value = learned, onValueChange = { learned = it }, label = { Text("3. What did I learn?") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(value = improve, onValueChange = { improve = it }, label = { Text("4. What should improve?") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(value = mattersNext, onValueChange = { mattersNext = it }, label = { Text("5. What matters next week?") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(10.dp))
                    ClayPillButton(
                        text = "Save $periodType Review",
                        onClick = {
                            val combinedWins = buildString {
                                if (wentWell.isNotBlank()) append("Went well: $wentWell")
                                if (learned.isNotBlank()) append("\nLearned: $learned")
                            }.trim()
                            val combinedLessons = buildString {
                                if (difficult.isNotBlank()) append("Difficult: $difficult")
                                if (improve.isNotBlank()) append("\nImprove: $improve")
                            }.trim()
                            viewModel.saveReview(periodType, SampleData.todayStr(), combinedWins, combinedLessons, mattersNext)
                            wentWell = ""; difficult = ""; learned = ""; improve = ""; mattersNext = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            items(state.reviews, key = { it.id }) { rev ->
                ClayCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ClayTagBadge(text = rev.periodType, color = clay.accent)
                        Text(rev.periodLabel, style = MaterialTheme.typography.labelSmall, color = clay.textMuted)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(rev.autoSummary, style = MaterialTheme.typography.bodySmall, color = StatusSuccess)
                    if (rev.wins.isNotBlank()) Text(rev.wins, style = MaterialTheme.typography.bodySmall, color = clay.textPrimary)
                    if (rev.lessons.isNotBlank()) Text(rev.lessons, style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                    if (rev.nextFocus.isNotBlank()) Text("Next: ${rev.nextFocus}", style = MaterialTheme.typography.bodySmall, color = clay.accent)
                }
            }
        } else {
            item {
                ClayCard(elevated = true, accentGlow = clay.metallicGold) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            LuxuryCrownBadge(text = "GOOGLE ACCOUNT & CLOUD SYNC")
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = viewModel.userDisplayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = clay.textPrimary
                            )
                            Text(
                                text = viewModel.userEmail ?: "Signed in with Google",
                                style = MaterialTheme.typography.bodySmall,
                                color = clay.textMuted
                            )
                        }
                        if (isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.5.dp,
                                color = clay.accent
                            )
                        } else {
                            ClayTagBadge(
                                text = if (isCloudSyncError) "SYNC ISSUE" else "CLOUD SAVED",
                                color = if (isCloudSyncError) StatusDanger else StatusSuccess
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = cloudSyncStatus,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isCloudSyncError) StatusDanger else StatusSuccess
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ClayPillButton(
                            text = "Save Snapshot",
                            onClick = { viewModel.saveSnapshotToCloudNow() },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_cloud_now_btn")
                        )
                        ClayPillButton(
                            text = "Restore Cloud",
                            onClick = { viewModel.restoreCompressedCloudBackup() },
                            filled = false,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("restore_cloud_backup_btn")
                        )
                    }
                    if (state.lastCompressedBytes > 0) {
                        Spacer(Modifier.height(6.dp))
                        ClayTagBadge(
                            text = "GZIP COMPACT: ${state.lastCompressedBytes} B (${state.lastCompressedSavedPercent}% saved)",
                            color = StatusSuccess
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ClayPillButton(
                            text = "About Me",
                            onClick = { onNavigate("about_me") },
                            filled = false,
                            modifier = Modifier.weight(1f)
                        )
                        ClayPillButton(
                            text = "Membership",
                            onClick = { onNavigate("membership") },
                            filled = false,
                            modifier = Modifier.weight(1f)
                        )
                        ClayPillButton(
                            text = "Sign Out",
                            onClick = onSignOut,
                            filled = false,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sign_out_btn")
                        )
                    }
                    if (viewModel.isOwner) {
                        Spacer(Modifier.height(8.dp))
                        ClayPillButton(
                            text = "Open Owner Control Centre",
                            onClick = { onNavigate("owner_console") },
                            accentOverride = clay.metallicGold,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item {
                var nameDraft by remember(state.settings.userName) { mutableStateOf(state.settings.userName) }
                ClayCard(elevated = true) {
                    Text("Appearance & Accessibility", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = nameDraft,
                            onValueChange = { nameDraft = it },
                            label = { Text("Commander Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        ClayPillButton(text = "Save", onClick = {
                            viewModel.updateSettings { it.copy(userName = nameDraft.trim().ifEmpty { "Commander" }) }
                        })
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Dark Command Theme", style = MaterialTheme.typography.bodyMedium, color = clay.textPrimary)
                        Switch(
                            checked = state.settings.darkTheme,
                            onCheckedChange = { dark -> viewModel.updateSettings { it.copy(darkTheme = dark) } }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Large Accessible Text Mode", style = MaterialTheme.typography.bodyMedium, color = clay.textPrimary)
                        Switch(
                            checked = state.settings.extended.largeTextMode,
                            onCheckedChange = { v -> viewModel.updateExtendedSettings { it.copy(largeTextMode = v) } }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Calendar Starts on Monday", style = MaterialTheme.typography.bodyMedium, color = clay.textPrimary)
                        Switch(
                            checked = state.settings.extended.calendarFirstDayMon,
                            onCheckedChange = { v -> viewModel.updateExtendedSettings { it.copy(calendarFirstDayMon = v) } }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Gentle Reminders & Digest", style = MaterialTheme.typography.bodyMedium, color = clay.textPrimary)
                        Switch(
                            checked = state.settings.extended.notificationsEnabled,
                            onCheckedChange = { v -> viewModel.updateExtendedSettings { it.copy(notificationsEnabled = v) } }
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("UI Surface Effect (Switches Live)", style = MaterialTheme.typography.labelMedium, color = clay.textMuted)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(UiSurfaceStyle.entries) { style ->
                            val selected = state.settings.surfaceStyle == style
                            ClayCard(
                                onClick = { viewModel.updateSurfaceStyle(style) },
                                elevated = selected,
                                accentGlow = if (selected) clay.accent else null,
                                modifier = Modifier.width(168.dp).testTag("settings_surface_${style.name}")
                            ) {
                                ClayTagBadge(
                                    text = if (selected) "ACTIVE" else "INSTANT",
                                    color = if (selected) clay.accent else StatusSuccess
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(style.label, style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                                Text(style.tagline, style = MaterialTheme.typography.labelSmall, color = clay.textMuted, maxLines = 2)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Accent Glow", style = MaterialTheme.typography.labelMedium, color = clay.textMuted)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(AccentPreset.entries) { preset ->
                            val selected = state.settings.accentPreset == preset
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Color(preset.hex))
                                    .border(if (selected) 3.dp else 1.dp, if (selected) clay.textPrimary else Color.Transparent, CircleShape)
                                    .clickable { viewModel.updateSettings { it.copy(accentPreset = preset) } }
                            )
                        }
                    }
                }
            }

            item {
                ClayCard {
                    Text("Timer & Workload Preferences", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                    Spacer(Modifier.height(6.dp))
                    Text("Default Focus Duration: ${state.settings.focusMinutes}m", style = MaterialTheme.typography.bodySmall, color = clay.textPrimary)
                    Slider(
                        value = state.settings.focusMinutes.toFloat(),
                        onValueChange = { viewModel.setCustomFocusMinutes(it.toInt()) },
                        valueRange = 5f..90f
                    )
                    Text("Short Break: ${state.settings.shortBreakMinutes}m • Long Break: ${state.settings.longBreakMinutes}m", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Slider(
                            value = state.settings.shortBreakMinutes.toFloat(),
                            onValueChange = { m -> viewModel.updateSettings { it.copy(shortBreakMinutes = m.toInt().coerceIn(3, 15)) } },
                            valueRange = 3f..15f,
                            modifier = Modifier.weight(1f)
                        )
                        Slider(
                            value = state.settings.longBreakMinutes.toFloat(),
                            onValueChange = { m -> viewModel.updateSettings { it.copy(longBreakMinutes = m.toInt().coerceIn(10, 30)) } },
                            valueRange = 10f..30f,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text("Daily Task Focus Limit: ${state.settings.dailyTaskLimit} tasks", style = MaterialTheme.typography.bodySmall, color = clay.textPrimary)
                    Slider(
                        value = state.settings.dailyTaskLimit.toFloat(),
                        onValueChange = { lim -> viewModel.updateSettings { it.copy(dailyTaskLimit = lim.toInt().coerceIn(1, 12)) } },
                        valueRange = 1f..12f
                    )
                }
            }

            item {
                ClayCard {
                    Text("Portable Backups (JSON, CSV & ICS)", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                    Text("Your Life OS saves to private Google Cloud Firestore + local Room cache. Export JSON, CSV, or ICS anytime.", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ClayPillButton(
                            text = "Export JSON",
                            onClick = { jsonExportLauncher.launch("nexora-backup-${SampleData.todayStr()}.json") },
                            modifier = Modifier.weight(1f)
                        )
                        ClayPillButton(
                            text = "Restore JSON",
                            onClick = { jsonImportLauncher.launch(arrayOf("application/json", "*/*")) },
                            filled = false,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ClayPillButton(
                            text = "Export .CSV",
                            onClick = { csvExportLauncher.launch("nexora-report-${SampleData.todayStr()}.csv") },
                            filled = false,
                            modifier = Modifier.weight(1f)
                        )
                        ClayPillButton(
                            text = "Export .ICS",
                            onClick = { icsExportLauncher.launch("nexora-schedule-${SampleData.todayStr()}.ics") },
                            filled = false,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    ClayPillButton(
                        text = "Share JSON Backup",
                        onClick = {
                            scope.launch {
                                val json = viewModel.exportJsonString()
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Nexora Life OS Backup")
                                    putExtra(Intent.EXTRA_TEXT, json)
                                }
                                context.startActivity(Intent.createChooser(send, "Share Nexora JSON Backup"))
                            }
                        },
                        filled = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    ClayTagBadge(text = "COMPLETE APP SOURCE ARCHIVE (.MD)", color = clay.coderTeal)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Download or share the complete verbatim source code document (Kotlin, Gradle, XML, Firestore rules, blueprints & tests).",
                        style = MaterialTheme.typography.bodySmall,
                        color = clay.textMuted
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ClayPillButton(
                            text = "Export Full Code (.MD)",
                            onClick = {
                                fullCodeMdLauncher.launch("nexora-life-os-2.0-full-source-${SampleData.todayStr()}.md")
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_full_source_md_btn")
                        )
                        ClayPillButton(
                            text = "Share Code (.MD)",
                            onClick = {
                                scope.launch {
                                    val fileName = "nexora-life-os-2.0-full-source-${SampleData.todayStr()}.md"
                                    val intentRes = withContext(Dispatchers.IO) {
                                        FullSourceExporter.buildShareFullSourceIntent(context, fileName)
                                    }
                                    intentRes.onSuccess { sendIntent ->
                                        context.startActivity(Intent.createChooser(sendIntent, "Share NEXORA Full Source (.MD)"))
                                    }.onFailure { err ->
                                        viewModel.notifyMessage("Share failed: ${err.localizedMessage ?: "Check file provider"}")
                                    }
                                }
                            },
                            filled = false,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("share_full_source_md_btn")
                        )
                    }
                }
            }

            item {
                var byokDraft by remember(state.settings.byokEndpointNote) { mutableStateOf(state.settings.byokEndpointNote) }
                ClayCard {
                    Text("AI Co-Pilot & Personal Prompt Note", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                    Text("Nexora AI Studio connects via Firebase AI Logic with App Check. Store any optional personal preference note below.", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = byokDraft,
                        onValueChange = { byokDraft = it },
                        label = { Text("Optional Personal AI Preference Note") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    TextButton(onClick = { viewModel.updateSettings { it.copy(byokEndpointNote = byokDraft) } }) {
                        Text("Save Local Note")
                    }
                }
            }

            item {
                ClayCard {
                    Text("Help, Diagnostics & Data Reset", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onOpenHelp, modifier = Modifier.weight(1f)) { Text("Help Guide") }
                        OutlinedButton(onClick = { viewModel.reopenOnboarding() }, modifier = Modifier.weight(1f)) { Text("Wizard") }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { healthDialog = true }, modifier = Modifier.weight(1f)) { Text("Health Check") }
                        OutlinedButton(
                            onClick = {
                                val report = NexoraPlannerEngine.generateSanitizedDebugReport(state)
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Nexora Diagnostic Report")
                                    putExtra(Intent.EXTRA_TEXT, report)
                                }
                                context.startActivity(Intent.createChooser(send, "Export Sanitized Debug Report"))
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Debug Report") }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { confirmClear = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusDanger),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("reset_zero_save_btn")
                        ) { Text("Reset to 0 & Save") }
                        OutlinedButton(
                            onClick = { confirmReset = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusWarning),
                            modifier = Modifier.weight(1f)
                        ) { Text("Demo Showcase") }
                    }
                }
            }

            item {
                ClayCard(accentGlow = clay.accent) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        NexoraLogoMark(size = 36.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("NEXORA LIFE OS", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                            Text("Plan Your Life. Build Your Future.", style = MaterialTheme.typography.bodySmall, color = clay.accent)
                            Text("Personal operating system for Class 7 study, calm focus, tech divisions & lifelong growth.", style = MaterialTheme.typography.labelSmall, color = clay.textMuted)
                        }
                    }
                }
            }
        }
    }

    if (healthDialog) {
        val report = remember(state) { NexoraPlannerEngine.runHealthCheck(state) }
        ClayGlassDialog(
            onDismissRequest = { healthDialog = false },
            title = { Text("Data Health Check") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(report.summary, style = MaterialTheme.typography.titleSmall)
                    report.checks.forEach { (label, ok) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (ok) Icons.Default.CheckCircle else Icons.Default.Warning,
                                contentDescription = null,
                                tint = if (ok) StatusSuccess else StatusWarning,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(label, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = { ClayPillButton(text = "Done", onClick = { healthDialog = false }) }
        )
    }

    if (confirmReset) {
        ClayGlassDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Load Demo Showcase?") },
            text = { Text("This populates starter sample tasks, academic chapters, 5 divisions, and example entries so you can explore every dashboard feature.") },
            confirmButton = {
                ClayPillButton(text = "Load Demo", onClick = {
                    viewModel.resetToSampleData()
                    confirmReset = false
                })
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel") } }
        )
    }

    if (confirmClear) {
        ClayGlassDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Reset Everything to 0 & Save?") },
            text = { Text("This resets XP, streaks, focus sessions, tasks, goals, notes, and budget to 0 and saves the clean baseline to your Google Cloud.") },
            confirmButton = {
                ClayPillButton(
                    text = "Reset to 0 & Save",
                    onClick = {
                        viewModel.resetAllToZeroAndSave()
                        confirmClear = false
                    },
                    accentOverride = StatusDanger
                )
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancel") } }
        )
    }
}
