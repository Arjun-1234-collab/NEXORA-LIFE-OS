package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.GeniusEngine
import com.example.data.NexoraPlannerEngine
import com.example.model.NexoraState
import com.example.model.PomodoroMode
import com.example.model.TaskStatus
import com.example.ui.components.*
import com.example.ui.theme.LocalNexoraClay
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.viewmodel.NexoraViewModel
import java.util.Locale

@Composable
fun FocusAnalyticsScreen(
    state: NexoraState,
    viewModel: NexoraViewModel,
    onNavigate: (String) -> Unit
) {
    val clay = LocalNexoraClay.current
    var subTab by remember { mutableIntStateOf(0) } // 0=Telemetry, 1=Ultradian Lab, 2=Guardrails
    var wakeHour by remember(state.settings.wakeHour) { mutableIntStateOf(state.settings.wakeHour) }
    var dailyInterruptions by remember { mutableIntStateOf(3) }
    val guardrailProtocols = remember {
        listOf(
            "Place phone in another room during 90m Wave I",
            "Close every browser tab except the single active problem",
            "Keep 500ml water + paper scratchpad beside workspace",
            "Write next micro-action before stepping away for break"
        )
    }
    var checkedProtocols by remember { mutableStateOf(setOf(0, 2)) }
    val windows = remember(wakeHour) { GeniusEngine.computeUltradianWindows(wakeHour) }

    val focusSessions = remember(state.pomodoroSessions) {
        state.pomodoroSessions.filter { it.mode == PomodoroMode.FOCUS }
    }
    val totalFocusMins = remember(focusSessions) { focusSessions.sumOf { it.durationMinutes } }
    val avgRating = remember(focusSessions) {
        if (focusSessions.isEmpty()) 0.0 else focusSessions.map { it.focusRating }.average()
    }
    val completedBlocks = remember(state.timelineBlocks) {
        state.timelineBlocks.count { it.dayOfWeek == 0 && it.completed }
    }
    val deepWorkIndex = remember(totalFocusMins, avgRating, completedBlocks, state.tasks) {
        val doneTasks = state.tasks.count { it.status == TaskStatus.DONE }
        if (totalFocusMins == 0 && completedBlocks == 0 && doneTasks == 0) {
            0
        } else {
            ((totalFocusMins / 4) + (avgRating * 10).toInt() + completedBlocks * 8 + doneTasks * 5).coerceIn(1, 99)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("focus_analytics_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                LuxuryCrownBadge(text = "DEEP WORK TELEMETRY")
                Spacer(Modifier.height(6.dp))
                Text("Deep Focus Analytics", style = MaterialTheme.typography.headlineSmall, color = clay.textPrimary)
                Text("Track ultradian 90-min energy waves, session quality & focus protection", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
            }
        }

        item {
            ClaySegmentedControl(
                options = listOf("Telemetry", "Ultradian Lab", "Guardrails"),
                selectedIndex = subTab,
                onSelect = { subTab = it }
            )
        }

        when (subTab) {
            0 -> {
                item {
                    ClayCard(elevated = true, accentGlow = clay.metallicGold) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ProgressRingCanvas(
                                progress = deepWorkIndex / 100f,
                                label = "$deepWorkIndex",
                                subLabel = "Flow Index",
                                accent = clay.metallicGold
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                ClayTagBadge(text = "${totalFocusMins}m Focus Logged", color = clay.accent)
                                ClayTagBadge(
                                    text = String.format(Locale.US, "Avg Quality %.1f/5", avgRating),
                                    color = StatusSuccess
                                )
                                ClayTagBadge(text = "${focusSessions.size} Deep Sprints", color = clay.metallicGold)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        ClayPillButton(
                            text = "Open Pomodoro Studio",
                            onClick = { onNavigate("focus") },
                            icon = { Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                item {
                    val recent = focusSessions.take(8).reversed()
                    ClayCard {
                        Text("Focus Session Intensity & Quality", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        Text("Gold bars show duration; dots reflect your 1–5 calm focus rating.", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                        Spacer(Modifier.height(12.dp))
                        if (recent.isEmpty()) {
                            Text("Log at least 1 Pomodoro sprint to visualize your intensity curve.", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                        } else {
                            val maxMins = recent.maxOf { it.durationMinutes }.coerceAtLeast(25)
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(clay.cardElevated.copy(alpha = 0.5f))
                                    .border(1.dp, clay.glassHighlight.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                                    .padding(14.dp)
                            ) {
                                val slotW = size.width / recent.size.coerceAtLeast(1)
                                recent.forEachIndexed { idx, sess ->
                                    val barW = (slotW * 0.45f).coerceAtMost(28.dp.toPx())
                                    val barH = (sess.durationMinutes.toFloat() / maxMins.toFloat()) * (size.height * 0.78f)
                                    val left = idx * slotW + (slotW - barW) / 2f
                                    val top = size.height - barH
                                    drawRoundRect(
                                        brush = Brush.verticalGradient(listOf(clay.metallicGold, clay.accent)),
                                        topLeft = Offset(left, top),
                                        size = Size(barW, barH),
                                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                    )
                                    val dotY = size.height - ((sess.focusRating / 5f) * (size.height * 0.85f))
                                    drawCircle(
                                        color = StatusSuccess,
                                        radius = 4.5.dp.toPx(),
                                        center = Offset(left + barW / 2f, dotY)
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    val todayPlannedMins = state.timelineBlocks.filter { it.dayOfWeek == 0 }.sumOf { it.durationMinutes }
                    val completedPlannedMins = state.timelineBlocks.filter { it.dayOfWeek == 0 && it.completed }.sumOf { it.durationMinutes }
                    ClayCard {
                        Text("Timeline Execution Ratio", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "$completedPlannedMins / ${todayPlannedMins.coerceAtLeast(1)} planned minutes checked off today",
                            style = MaterialTheme.typography.bodySmall,
                            color = clay.textMuted
                        )
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { (completedPlannedMins.toFloat() / todayPlannedMins.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)),
                            color = clay.metallicGold,
                            trackColor = clay.cardElevated
                        )
                    }
                }
            }

            1 -> {
                item {
                    ClayCard(elevated = true, accentGlow = clay.accent) {
                        Text("Ultradian 90-Min Rhythm Planner", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        Text("Human focus naturally peaks in 90-minute cycles followed by 20-minute restoration. Pick your wake time:", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                        Spacer(Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items((5..10).toList()) { h ->
                                ClayFilterChip(
                                    selected = wakeHour == h,
                                    onClick = { wakeHour = h },
                                    label = "${h}:00 AM"
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        ClayPillButton(
                            text = "Apply Ultradian Waves to Today",
                            onClick = { viewModel.applyUltradianScheduleToToday(wakeHour) },
                            modifier = Modifier.fillMaxWidth().testTag("apply_ultradian_btn")
                        )
                    }
                }

                items(windows) { win ->
                    ClayCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(win.label, style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                                Text(win.focusType, style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                ClayTagBadge(text = NexoraPlannerEngine.formatMinutes(win.startMinutes), color = clay.metallicGold)
                                Spacer(Modifier.height(4.dp))
                                Text("${win.durationMinutes}m", style = MaterialTheme.typography.labelSmall, color = clay.accent)
                            }
                        }
                    }
                }
            }

            else -> {
                val lostMinutes = dailyInterruptions * 23
                item {
                    ClayCard(elevated = true, accentGlow = StatusWarning) {
                        Text("Context-Switch Cost Estimator", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        Text("Research shows each mid-flow phone or tab interruption costs ~23 minutes of deep attention recovery.", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                        Spacer(Modifier.height(10.dp))
                        Text("Interruptions per day: $dailyInterruptions", style = MaterialTheme.typography.labelMedium, color = clay.accent)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                            items(listOf(0, 1, 2, 3, 5, 8, 12)) { count ->
                                ClayFilterChip(
                                    selected = dailyInterruptions == count,
                                    onClick = { dailyInterruptions = count },
                                    label = "$count"
                                )
                            }
                        }
                        ClayTagBadge(
                            text = if (lostMinutes == 0) "0m Lost — Pure Flow State!" else "~${lostMinutes}m/day Focus Tax (~${String.format(Locale.US, "%.1f", lostMinutes * 7 / 60f)}h/week)",
                            color = if (lostMinutes > 70) StatusDanger else StatusSuccess
                        )
                    }
                }

                item {
                    ClayCard {
                        Text("Zero-Friction Focus Protocol", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        Spacer(Modifier.height(8.dp))
                        guardrailProtocols.forEachIndexed { idx, rule ->
                            val isChecked = idx in checkedProtocols
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        checkedProtocols = if (isChecked) checkedProtocols - idx else checkedProtocols + idx
                                    }
                                    .padding(vertical = 4.dp)
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = {
                                        checkedProtocols = if (isChecked) checkedProtocols - idx else checkedProtocols + idx
                                    }
                                )
                                Text(rule, style = MaterialTheme.typography.bodyMedium, color = clay.textPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}
