package com.example.ui.screens

import androidx.compose.foundation.background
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
import com.example.model.NexoraState
import com.example.model.PomodoroMode
import com.example.ui.components.*
import com.example.ui.theme.LocalNexoraClay
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.viewmodel.NexoraViewModel
import com.example.viewmodel.PomodoroRuntimeState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FocusScreen(
    state: NexoraState,
    pomodoro: PomodoroRuntimeState,
    viewModel: NexoraViewModel
) {
    val clay = LocalNexoraClay.current
    val mins = pomodoro.remainingSeconds / 60
    val secs = pomodoro.remainingSeconds % 60
    val timeStr = String.format(Locale.US, "%02d:%02d", mins, secs)
    val fraction = if (pomodoro.totalSeconds > 0) pomodoro.remainingSeconds.toFloat() / pomodoro.totalSeconds.toFloat() else 1f

    var ambientFocusMode by remember { mutableStateOf(false) }
    var selectedSubject by remember { mutableStateOf("Mathematics") }
    var distractionDraft by remember { mutableStateOf("") }

    val todayStr = remember { SampleData.todayStr() }
    val todaySessions = remember(state.pomodoroSessions, todayStr) {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        state.pomodoroSessions.filter {
            it.mode == PomodoroMode.FOCUS && sdf.format(Date(it.completedAtMillis)) == todayStr
        }
    }
    val todayFocusMins = remember(todaySessions) { todaySessions.sumOf { it.durationMinutes } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("focus_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Pomodoro & Focus Lab", style = MaterialTheme.typography.headlineSmall, color = clay.textPrimary)
                    Text("Custom focus & break durations, ambient mode & Distraction Notebook", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                }
                ClayFilterChip(
                    selected = ambientFocusMode,
                    onClick = { ambientFocusMode = !ambientFocusMode },
                    label = if (ambientFocusMode) "Ambient On" else "Ambient"
                )
            }
        }

        // Daily Focus Stats Row
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                ClayCard(modifier = Modifier.weight(1f), accentGlow = clay.accent) {
                    Text("Today's Sessions", style = MaterialTheme.typography.labelSmall, color = clay.textMuted)
                    Text("${todaySessions.size}", style = MaterialTheme.typography.headlineSmall, color = clay.accent)
                }
                ClayCard(modifier = Modifier.weight(1f), accentGlow = StatusInfo) {
                    Text("Today's Focus", style = MaterialTheme.typography.labelSmall, color = clay.textMuted)
                    Text("${todayFocusMins}m", style = MaterialTheme.typography.headlineSmall, color = StatusInfo)
                }
                ClayCard(modifier = Modifier.weight(1f), accentGlow = StatusSuccess) {
                    Text("Total Logged", style = MaterialTheme.typography.labelSmall, color = clay.textMuted)
                    Text("${state.pomodoroSessions.size}", style = MaterialTheme.typography.headlineSmall, color = StatusSuccess)
                }
            }
        }

        item {
            ClaySegmentedControl(
                options = PomodoroMode.entries.map { it.label },
                selectedIndex = PomodoroMode.entries.indexOf(pomodoro.mode),
                onSelect = { viewModel.selectPomodoroMode(PomodoroMode.entries[it]) }
            )
        }

        item {
            ClayCard(
                elevated = true,
                accentGlow = if (pomodoro.isRunning || ambientFocusMode) clay.accent else null
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (ambientFocusMode) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            BreathingOrbCanvas(
                                pattern = BreathingPattern.BOX_4444,
                                isActive = pomodoro.isRunning
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = timeStr,
                                style = MaterialTheme.typography.headlineLarge,
                                color = clay.accent
                            )
                            Text(
                                text = "${selectedSubject} • ${pomodoro.mode.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = clay.textMuted
                            )
                        }
                    } else {
                        PomodoroRingCanvas(
                            fractionRemaining = fraction,
                            timeFormatted = timeStr,
                            modeLabel = pomodoro.mode.label,
                            isRunning = pomodoro.isRunning
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    Text("Subject / Focus Tag", style = MaterialTheme.typography.labelMedium, color = clay.accent, modifier = Modifier.align(Alignment.Start))
                    Spacer(Modifier.height(4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        items(listOf("Mathematics", "Science", "Coding", "Linux / OS", "Floppy Pixels", "Reading", "Deep Build")) { subj ->
                            ClayFilterChip(
                                selected = selectedSubject == subj,
                                onClick = {
                                    selectedSubject = subj
                                    viewModel.updatePomodoroLabel("$subj — Focus Sprint")
                                },
                                label = subj
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = pomodoro.sessionLabel,
                        onValueChange = { viewModel.updatePomodoroLabel(it) },
                        label = { Text("Current Focus Intention") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ClayPillButton(
                            text = if (pomodoro.isRunning) "Pause" else "Start Focus",
                            onClick = { viewModel.togglePomodoroRun() },
                            icon = {
                                Icon(
                                    imageVector = if (pomodoro.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = null
                                )
                            },
                            modifier = Modifier.weight(1f).testTag("pomo_start_pause_btn")
                        )
                        ClayPillButton(
                            text = "Reset",
                            onClick = { viewModel.resetPomodoro() },
                            filled = false,
                            modifier = Modifier.testTag("pomo_reset_btn")
                        )
                    }

                    if (!ambientFocusMode) {
                        Spacer(Modifier.height(12.dp))
                        Text("Focus Presets & Custom Breaks", style = MaterialTheme.typography.labelMedium, color = clay.textMuted, modifier = Modifier.align(Alignment.Start))
                        Spacer(Modifier.height(4.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            items(listOf(15, 25, 45, 60, 90)) { presetMins ->
                                ClayFilterChip(
                                    selected = state.settings.focusMinutes == presetMins,
                                    onClick = { viewModel.setCustomFocusMinutes(presetMins) },
                                    label = "${presetMins}m"
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("Focus: ${state.settings.focusMinutes}m", style = MaterialTheme.typography.labelSmall, color = clay.textPrimary, modifier = Modifier.align(Alignment.Start))
                        Slider(
                            value = state.settings.focusMinutes.toFloat(),
                            onValueChange = { viewModel.setCustomFocusMinutes(it.toInt()) },
                            valueRange = 5f..90f
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Short Break: ${state.settings.shortBreakMinutes}m", style = MaterialTheme.typography.labelSmall, color = clay.textPrimary)
                                Slider(
                                    value = state.settings.shortBreakMinutes.toFloat(),
                                    onValueChange = { m ->
                                        viewModel.updateSettings { it.copy(shortBreakMinutes = m.toInt().coerceIn(3, 15)) }
                                    },
                                    valueRange = 3f..15f
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Long Break: ${state.settings.longBreakMinutes}m", style = MaterialTheme.typography.labelSmall, color = clay.textPrimary)
                                Slider(
                                    value = state.settings.longBreakMinutes.toFloat(),
                                    onValueChange = { m ->
                                        viewModel.updateSettings { it.copy(longBreakMinutes = m.toInt().coerceIn(10, 30)) }
                                    },
                                    valueRange = 10f..30f
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Completion Sound Chime", style = MaterialTheme.typography.bodyMedium, color = clay.textPrimary)
                            Switch(
                                checked = state.settings.soundChimeEnabled,
                                onCheckedChange = { enabled ->
                                    viewModel.updateSettings { it.copy(soundChimeEnabled = enabled) }
                                }
                            )
                        }
                    }
                }
            }
        }

        // Distraction Notebook (available even in Ambient mode so thoughts can be parked cleanly)
        item {
            ClayCard(accentGlow = StatusInfo) {
                Text("Distraction Notebook", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                Text("Park stray thoughts or chores here for later without breaking your study flow.", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = distractionDraft,
                        onValueChange = { distractionDraft = it },
                        placeholder = { Text("Jot thought to handle after this timer...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("distraction_input")
                    )
                    Spacer(Modifier.width(8.dp))
                    ClayPillButton(
                        text = "Park",
                        onClick = {
                            if (distractionDraft.isNotBlank()) {
                                viewModel.addDistractionNote(distractionDraft, selectedSubject)
                                distractionDraft = ""
                            }
                        },
                        modifier = Modifier.testTag("distraction_add_btn")
                    )
                }
                if (state.distractionNotes.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    state.distractionNotes.forEach { dn ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = dn.resolved,
                                onCheckedChange = { viewModel.toggleDistractionResolved(dn.id) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(dn.text, style = MaterialTheme.typography.bodySmall, color = clay.textPrimary)
                                Text(dn.subjectTag, style = MaterialTheme.typography.labelSmall, color = clay.textMuted)
                            }
                            IconButton(onClick = { viewModel.deleteDistractionNote(dn.id) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete distraction note", tint = StatusDanger)
                            }
                        }
                    }
                }
            }
        }

        if (!ambientFocusMode) {
            // Focus History Bar Visualization
            item {
                val recent = state.pomodoroSessions.take(7).reversed()
                val maxMin = (recent.maxOfOrNull { it.durationMinutes } ?: 25).coerceAtLeast(25)
                ClayCard {
                    Text("Recent Focus Momentum", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                    Spacer(Modifier.height(10.dp))
                    if (recent.isEmpty()) {
                        Text("Complete a focus sprint to see your chart grow.", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            recent.forEach { sess ->
                                val barH = ((sess.durationMinutes.toFloat() / maxMin.toFloat()) * 78f).coerceAtLeast(12f)
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("${sess.durationMinutes}m", style = MaterialTheme.typography.labelSmall, color = clay.textMuted)
                                    Spacer(Modifier.height(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .width(24.dp)
                                            .height(barH.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(clay.accent)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            items(state.pomodoroSessions, key = { it.id }) { session ->
                ClayCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(session.label, style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                            if (session.reflectionNote.isNotBlank()) {
                                Text(session.reflectionNote, style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            ClayTagBadge(text = "${session.durationMinutes}m", color = clay.accent)
                            Spacer(Modifier.height(4.dp))
                            Text("Focus ${session.focusRating}/5", style = MaterialTheme.typography.labelSmall, color = clay.textMuted)
                        }
                    }
                }
            }
        }
    }

    if (pomodoro.pendingReflectionMode != null) {
        var rating by remember { mutableIntStateOf(4) }
        var note by remember { mutableStateOf("") }
        ClayGlassDialog(
            onDismissRequest = { viewModel.dismissPomodoroReflection() },
            title = { Text("Session Complete!") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Great work completing ${pomodoro.pendingReflectionDuration}m of ${pomodoro.pendingReflectionMode.label}. How calm and steady was your focus?")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..5).forEach { r ->
                            ClayFilterChip(selected = rating == r, onClick = { rating = r }, label = "$r")
                        }
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Gentle Reflection (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                ClayPillButton(text = "Save Session", onClick = { viewModel.savePomodoroReflection(rating, note) })
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissPomodoroReflection() }) { Text("Skip") }
            }
        )
    }
}
