package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.MasterEngines
import com.example.data.NexoraPlannerEngine
import com.example.data.SampleData
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.LocalNexoraClay
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.viewmodel.NexoraViewModel
import com.example.viewmodel.PomodoroRuntimeState
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    state: NexoraState,
    pomodoro: PomodoroRuntimeState,
    viewModel: NexoraViewModel,
    cloudSyncStatus: String = "Synced to Google Cloud",
    onNavigate: (String) -> Unit,
    onOpenQuickAdd: () -> Unit
) {
    val clay = LocalNexoraClay.current
    val platformConfig by viewModel.platformConfig.collectAsStateWithLifecycle()
    var customizingWidgets by remember { mutableStateOf(false) }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val clockFmt = remember { SimpleDateFormat("hh:mm:ss a", Locale.US) }
    val dateFmt = remember { SimpleDateFormat("EEEE, MMM d, yyyy", Locale.US) }
    val cal = remember(nowMillis / 60_000L) { Calendar.getInstance() }
    val greeting = remember(cal.get(Calendar.HOUR_OF_DAY)) {
        when (cal.get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good Morning"
            in 12..16 -> "Good Afternoon"
            in 17..21 -> "Good Evening"
            else -> "Quiet Night"
        }
    }
    val motivation = remember(state.habits.size, state.tasks.size) {
        val pool = MasterEngines.nonPressuringMotivations()
        pool[(cal.get(Calendar.DAY_OF_YEAR) % pool.size)]
    }

    val visibleWidgets = remember(state.settings.widgetOrder, state.settings.hiddenWidgets) {
        state.settings.widgetOrder.filterNot { it in state.settings.hiddenWidgets }
    }
    val cardSpacing = if (state.settings.extended.compactCards) 10.dp else 16.dp
    val weeklyMetrics = remember(state) { MasterEngines.computeRealWeeklyMetrics(state) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(cardSpacing)
    ) {
        if (platformConfig.maintenanceMode && platformConfig.maintenanceBanner.isNotBlank()) {
            item {
                ClayCard(elevated = true, accentGlow = StatusWarning) {
                    ClayTagBadge(text = "SYSTEM MAINTENANCE NOTICE", color = StatusWarning)
                    Spacer(Modifier.height(4.dp))
                    Text(platformConfig.maintenanceBanner, style = MaterialTheme.typography.bodySmall, color = clay.textPrimary)
                }
            }
        }
        if (platformConfig.announcementTitle.isNotBlank() || platformConfig.announcementMessage.isNotBlank()) {
            item {
                ClayCard(elevated = true, accentGlow = StatusInfo) {
                    ClayTagBadge(text = "PLATFORM ANNOUNCEMENT", color = StatusInfo)
                    if (platformConfig.announcementTitle.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(platformConfig.announcementTitle, style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                    }
                    if (platformConfig.announcementMessage.isNotBlank()) {
                        Text(platformConfig.announcementMessage, style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                    }
                }
            }
        }

        // Hero Smart Command Centre Banner
        item {
            FluidEntrance(delayMillis = 0) {
                ClayCard(
                    elevated = true,
                    accentGlow = clay.accent,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(232.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_nexora_hero_1796840703727),
                            contentDescription = "Nexora Command Center Banner",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0xFF040A12).copy(alpha = 0.45f),
                                            Color(0xFF060E18).copy(alpha = 0.95f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    LuxuryCrownBadge(text = "NEXORA LIFE OS 2.0")
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "${state.userProfile.recommendedFocus.label} • ${state.settings.surfaceStyle.label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = clay.calmMint
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = clockFmt.format(Date(nowMillis)),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = Color.White
                                        )
                                        Text(
                                            text = dateFmt.format(Date(nowMillis)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.78f)
                                        )
                                    }
                                    FilledTonalIconButton(
                                        onClick = { customizingWidgets = !customizingWidgets },
                                        modifier = Modifier.testTag("customize_widgets_button")
                                    ) {
                                        Icon(
                                            imageVector = if (customizingWidgets) Icons.Default.Check else Icons.Default.Tune,
                                            contentDescription = "Customize Dashboard Widgets"
                                        )
                                    }
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(
                                    text = "$greeting, ${state.settings.userName}",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val openCount = state.tasks.count { it.status != TaskStatus.DONE }
                                val streakMax = state.habits.maxOfOrNull { it.streak } ?: 0
                                TypingCodeTicker(
                                    statusText = "open=$openCount // focus=${weeklyMetrics.focusMinutesTotal}m // streak=${streakMax}d // study=${weeklyMetrics.studySessionsCount}"
                                )
                                Text(
                                    text = motivation,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Widget Configurator Panel
        if (customizingWidgets) {
            item {
                ClayCard(elevated = true, accentGlow = clay.accent) {
                    Text(
                        text = "Customize Dashboard Layout (Show, Hide & Reorder)",
                        style = MaterialTheme.typography.titleMedium,
                        color = clay.textPrimary
                    )
                    Spacer(Modifier.height(8.dp))
                    state.settings.widgetOrder.forEachIndexed { idx, w ->
                        val isVisible = w !in state.settings.hiddenWidgets
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Switch(
                                    checked = isVisible,
                                    onCheckedChange = { viewModel.toggleWidgetVisibility(w) }
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = w.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = clay.textPrimary
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = { viewModel.moveWidget(w, -1) },
                                    enabled = idx > 0
                                ) {
                                    Icon(Icons.Default.ArrowUpward, contentDescription = "Move widget up")
                                }
                                IconButton(
                                    onClick = { viewModel.moveWidget(w, 1) },
                                    enabled = idx < state.settings.widgetOrder.lastIndex
                                ) {
                                    Icon(Icons.Default.ArrowDownward, contentDescription = "Move widget down")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Dynamic Configurable Widgets
        items(visibleWidgets, key = { it.name }) { widgetId ->
            FluidEntrance(delayMillis = 30) {
                when (widgetId) {
                    DashboardWidgetId.CODE_ZEN_PULSE -> {
                        ClayCard(
                            onClick = { onNavigate("code_lab") },
                            elevated = true,
                            accentGlow = clay.coderTeal
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    ClayTagBadge(text = "CODE & ZEN FLOW", color = clay.coderTeal)
                                    Spacer(Modifier.height(6.dp))
                                    Text("Ambient Wave & Algorithm Studio", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                                    Text(
                                        text = "${state.codeSnippets.size} snippets • ${state.shipLogs.size} ship logs • $cloudSyncStatus",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = clay.textMuted
                                    )
                                }
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open Code & Zen Lab", tint = clay.coderTeal)
                            }
                            Spacer(Modifier.height(10.dp))
                            FluidWaveformCanvas(
                                isPlaying = true,
                                intensity = 0.65f,
                                speedMultiplier = 1.0f,
                                primaryColor = clay.coderTeal,
                                secondaryColor = clay.calmMint,
                                modifier = Modifier.height(68.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    ClayPillButton(
                                        text = "Open Code Lab",
                                        onClick = { onNavigate("code_lab") },
                                        modifier = Modifier.testTag("dash_open_code_lab")
                                    )
                                }
                                item {
                                    ClayPillButton(
                                        text = "Stress Sanctuary",
                                        onClick = { onNavigate("sanctuary") },
                                        filled = false
                                    )
                                }
                            }
                        }
                    }

                    DashboardWidgetId.POMODORO_STATUS -> {
                        val mins = pomodoro.remainingSeconds / 60
                        val secs = pomodoro.remainingSeconds % 60
                        val formatted = String.format(Locale.US, "%02d:%02d", mins, secs)
                        ClayCard(
                            onClick = { onNavigate("focus") },
                            accentGlow = if (pomodoro.isRunning) clay.accent else null
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    ClayTagBadge(
                                        text = if (pomodoro.isRunning) "POMODORO RUNNING" else "FOCUS LAB",
                                        color = clay.accent
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = pomodoro.sessionLabel,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = clay.textPrimary
                                    )
                                    Text(
                                        text = "$formatted • ${pomodoro.mode.label} • ${weeklyMetrics.focusSessionsCount} sessions logged",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = clay.textMuted
                                    )
                                }
                                ClayPillButton(
                                    text = if (pomodoro.isRunning) "Pause" else "Start",
                                    onClick = { viewModel.togglePomodoroRun() },
                                    modifier = Modifier.testTag("dash_pomo_toggle")
                                )
                            }
                        }
                    }

                    DashboardWidgetId.WEEKLY_PROGRESS -> {
                        val total = state.tasks.size
                        val done = state.tasks.count { it.status == TaskStatus.DONE }
                        val taskRatio = if (total > 0) done.toFloat() / total.toFloat() else 0f
                        val avgGoal = weeklyMetrics.avgGoalProgress / 100f
                        val streakMax = state.habits.maxOfOrNull { it.streak } ?: 0
                        ClayCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Weekly Progress Summary", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                                ClayTagBadge(text = "${streakMax}d Best Streak", color = clay.calmMint)
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                ProgressRingCanvas(
                                    progress = taskRatio,
                                    label = "${(taskRatio * 100).toInt()}%",
                                    subLabel = "Tasks ($done/$total)",
                                    accent = clay.accent
                                )
                                ProgressRingCanvas(
                                    progress = avgGoal,
                                    label = "${weeklyMetrics.avgGoalProgress}%",
                                    subLabel = "Goals (${state.goals.size})",
                                    accent = StatusSuccess
                                )
                            }
                        }
                    }

                    DashboardWidgetId.QUICK_ACTIONS -> {
                        val today = SampleData.todayStr()
                        ClayCard {
                            Text("Quick Command Actions", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                            Spacer(Modifier.height(10.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                item {
                                    ClayPillButton(
                                        text = "+ Quick Add",
                                        onClick = onOpenQuickAdd,
                                        modifier = Modifier.testTag("dash_quick_add")
                                    )
                                }
                                item {
                                    ClayPillButton(
                                        text = "Study Command",
                                        onClick = { onNavigate("academics") },
                                        accentOverride = StatusInfo
                                    )
                                }
                                item {
                                    ClayPillButton(
                                        text = "IIT Roadmap",
                                        onClick = { onNavigate("iit_roadmap") },
                                        filled = false
                                    )
                                }
                                item {
                                    ClayPillButton(
                                        text = "Knowledge Vault",
                                        onClick = { onNavigate("knowledge_vault") },
                                        filled = false
                                    )
                                }
                                item {
                                    ClayPillButton(
                                        text = "Idea Incubator",
                                        onClick = { onNavigate("idea_incubator") },
                                        filled = false
                                    )
                                }
                                item {
                                    ClayPillButton(
                                        text = "Skill Tree",
                                        onClick = { onNavigate("skill_tree") },
                                        filled = false
                                    )
                                }
                                item {
                                    ClayPillButton(
                                        text = "Ask AI Co-Pilot",
                                        onClick = { onNavigate("ai") },
                                        filled = false,
                                        modifier = Modifier.testTag("dash_open_ai")
                                    )
                                }
                                item {
                                    ClayPillButton(
                                        text = "Financial Lab",
                                        onClick = { onNavigate("financial_lab") },
                                        filled = false
                                    )
                                }
                                item {
                                    ClayPillButton(
                                        text = "About Me & Looks",
                                        onClick = { onNavigate("about_me") },
                                        filled = false
                                    )
                                }
                                item {
                                    ClayPillButton(
                                        text = "Membership",
                                        onClick = { onNavigate("membership") },
                                        filled = false
                                    )
                                }
                                if (viewModel.isOwner) {
                                    item {
                                        ClayPillButton(
                                            text = "Owner Console",
                                            onClick = { onNavigate("owner_console") },
                                            accentOverride = clay.metallicGold
                                        )
                                    }
                                }
                            }
                            if (state.habits.isNotEmpty()) {
                                Spacer(Modifier.height(10.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(state.habits.take(5), key = { it.id }) { h ->
                                        val doneToday = today in h.completedDates
                                        ClayFilterChip(
                                            selected = doneToday,
                                            onClick = { viewModel.toggleHabitToday(h.id) },
                                            label = "${if (doneToday) "✓ " else ""}${h.title.take(18)} (${h.streak}d)"
                                        )
                                    }
                                }
                            }
                        }
                    }

                    DashboardWidgetId.STUDY_PROGRESS -> {
                        val totalChapters = state.chapters.size
                        val understood = state.chapters.count { it.masteryState == ChapterMasteryState.UNDERSTOOD }
                        val dueCount = state.chapters.count {
                            it.nextReviewDate.isNotEmpty() && it.nextReviewDate <= SampleData.todayStr() && it.masteryState != ChapterMasteryState.UNDERSTOOD
                        }
                        val pct = if (totalChapters > 0) (understood * 100) / totalChapters else 0
                        ClayCard(onClick = { onNavigate("academics") }, accentGlow = StatusInfo) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    ClayTagBadge(text = "CLASS 7 STUDY PROGRESS", color = StatusInfo)
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = if (totalChapters == 0) "Tap to load Class 7 Syllabus" else "$pct% Understood ($understood/$totalChapters chapters)",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = clay.textPrimary
                                    )
                                    Text(
                                        text = "$dueCount revisions due • ${state.studySessions.size} sessions • ${state.mistakes.count { !it.resolved }} open doubts/errors",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = clay.textMuted
                                    )
                                }
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open Study Command", tint = StatusInfo)
                            }
                            if (totalChapters > 0) {
                                Spacer(Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { pct / 100f },
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                    color = StatusInfo,
                                    trackColor = clay.cardElevated
                                )
                            }
                        }
                    }

                    DashboardWidgetId.UPCOMING_DEADLINES -> {
                        val today = SampleData.todayStr()
                        val soonTasks = state.tasks.filter { it.status != TaskStatus.DONE && it.dueDate.isNotEmpty() }.sortedBy { it.dueDate }.take(3)
                        val soonExams = state.exams.filter { it.examDate >= today }.sortedBy { it.examDate }.take(2)
                        ClayCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Upcoming Deadlines & Events", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                                TextButton(onClick = { onNavigate("planner") }) { Text("Calendar") }
                            }
                            if (soonTasks.isEmpty() && soonExams.isEmpty()) {
                                Text("No upcoming deadlines logged yet.", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                            } else {
                                soonExams.forEach { ex ->
                                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Exam: ${ex.subject} — ${ex.title}", style = MaterialTheme.typography.bodySmall, color = StatusWarning, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(ex.examDate, style = MaterialTheme.typography.labelSmall, color = clay.textMuted)
                                    }
                                }
                                soonTasks.forEach { t ->
                                    val overdue = t.dueDate < today
                                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(t.title, style = MaterialTheme.typography.bodySmall, color = clay.textPrimary, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        ClayTagBadge(text = if (overdue) "Overdue ${t.dueDate}" else t.dueDate, color = if (overdue) com.example.ui.theme.StatusDanger else clay.accent)
                                    }
                                }
                            }
                        }
                    }

                    DashboardWidgetId.PROJECT_PULSE -> {
                        ClayCard(onClick = { onNavigate("subsystems") }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("NEXORA Divisions Progress", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                                ClayTagBadge(text = "Avg ${weeklyMetrics.avgDivisionProgress}%", color = clay.accent)
                            }
                            Spacer(Modifier.height(8.dp))
                            if (state.subsystems.isEmpty()) {
                                Text("0 divisions active yet. Tap to initialize NEXORA OS, AI, Robotics, Mobility & Smart Systems.", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                            } else {
                                state.subsystems.take(5).forEach { sub ->
                                    val pct = if (sub.milestones.isEmpty()) 0 else (sub.milestones.count { it.done } * 100) / sub.milestones.size
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(sub.name, style = MaterialTheme.typography.bodySmall, color = clay.textPrimary, modifier = Modifier.weight(1f))
                                        Text("$pct% • ${sub.status.label}", style = MaterialTheme.typography.labelSmall, color = clay.accent)
                                    }
                                }
                            }
                        }
                    }

                    DashboardWidgetId.TODAY_TIMELINE -> {
                        val todayBlocks = state.timelineBlocks.filter { it.dayOfWeek == 0 || it.eventDate == SampleData.todayStr() }.sortedBy { it.startMinutes }
                        ClayCard(onClick = { onNavigate("planner") }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Today's Timetable", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open Planner", tint = clay.accent)
                            }
                            Spacer(Modifier.height(8.dp))
                            if (todayBlocks.isEmpty()) {
                                Text("No blocks scheduled for today yet. Tap to open Calendar & Planner.", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                            } else {
                                todayBlocks.take(4).forEach { block ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = block.completed,
                                            onCheckedChange = { viewModel.toggleTimelineComplete(block.id) }
                                        )
                                        Text(
                                            text = NexoraPlannerEngine.formatMinutes(block.startMinutes),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = clay.accent,
                                            modifier = Modifier.width(50.dp)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(if (block.colorHex != 0L) Color(block.colorHex) else categoryColor(block.category))
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = block.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (block.completed) clay.textMuted else clay.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "${block.durationMinutes}m",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = clay.textMuted
                                        )
                                    }
                                }
                            }
                        }
                    }

                    DashboardWidgetId.PRIORITY_TASKS -> {
                        val openTasks = state.tasks.filter { it.status != TaskStatus.DONE }.sortedByDescending { it.priority.weight }.take(3)
                        ClayCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Today's Priorities", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                                TextButton(onClick = { onNavigate("tasks") }) {
                                    Text("View All")
                                }
                            }
                            if (openTasks.isEmpty()) {
                                Text("All clear! Add a gentle priority when ready.", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                            } else {
                                openTasks.forEach { task ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = task.status == TaskStatus.DONE,
                                            onCheckedChange = { viewModel.cycleTaskStatus(task.id) }
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = task.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = clay.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${task.category.label} • ${task.estimateMinutes}m",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = clay.textMuted
                                            )
                                        }
                                        ClayTagBadge(
                                            text = task.priority.label,
                                            color = if (task.priority == TaskPriority.HIGH) StatusWarning else categoryColor(task.category)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    DashboardWidgetId.GOAL_PROGRESS -> {
                        ClayCard(onClick = { onNavigate("goals") }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Current Goals", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open Goals", tint = clay.accent)
                            }
                            Spacer(Modifier.height(10.dp))
                            if (state.goals.isEmpty()) {
                                Text(
                                    text = "Baseline is at 0%. Tap to define your first goal.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = clay.textMuted
                                )
                            } else {
                                state.goals.take(3).forEach { goal ->
                                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(goal.title, style = MaterialTheme.typography.bodyMedium, color = clay.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                            Text("${goal.progressPercent}%", style = MaterialTheme.typography.labelMedium, color = clay.accent)
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        LinearProgressIndicator(
                                            progress = { goal.progressPercent / 100f },
                                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                            color = clay.accent,
                                            trackColor = clay.cardElevated
                                        )
                                    }
                                }
                            }
                        }
                    }

                    DashboardWidgetId.WEEKLY_OVERVIEW -> {
                        val days = listOf("Mon" to 1, "Tue" to 2, "Wed" to 3, "Thu" to 4, "Fri" to 5, "Sat" to 6, "Sun" to 7)
                        ClayCard(onClick = { onNavigate("planner") }) {
                            Text("7-Day Workload Strip", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                days.forEach { (name, dow) ->
                                    val mins = state.timelineBlocks.filter { it.dayOfWeek == dow }.sumOf { it.durationMinutes }
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(clay.cardElevated)
                                            .padding(horizontal = 8.dp, vertical = 10.dp)
                                    ) {
                                        Text(name, style = MaterialTheme.typography.labelSmall, color = clay.textMuted)
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = String.format(Locale.US, "%.1fh", mins / 60f),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (mins > 0) clay.accent else clay.textMuted
                                        )
                                    }
                                }
                            }
                        }
                    }

                    DashboardWidgetId.ACTIVITY_FEED -> {
                        ClayCard {
                            Text("Activity & Wins Feed", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                            Spacer(Modifier.height(8.dp))
                            if (state.activityFeed.isEmpty()) {
                                Text("Every completed step appears here — start with one small win!", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                            } else {
                                state.activityFeed.take(4).forEach { act ->
                                    Row(
                                        modifier = Modifier.padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = clay.accent, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(act.message, style = MaterialTheme.typography.bodySmall, color = clay.textPrimary, modifier = Modifier.weight(1f))
                                        ClayTagBadge(text = act.category, color = clay.textMuted)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
