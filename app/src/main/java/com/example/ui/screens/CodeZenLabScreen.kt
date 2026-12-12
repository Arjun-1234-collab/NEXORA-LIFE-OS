package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.model.LifeCategory
import com.example.model.NexoraState
import com.example.model.TaskPriority
import com.example.model.TaskStatus
import com.example.ui.components.*
import com.example.ui.theme.LocalNexoraClay
import com.example.ui.theme.NexoraCodeTextStyle
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.viewmodel.NexoraViewModel
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun CodeZenLabScreen(
    state: NexoraState,
    viewModel: NexoraViewModel,
    onNavigate: (String) -> Unit
) {
    val clay = LocalNexoraClay.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    var subTab by remember { mutableIntStateOf(0) } // 0=Flow Desk, 1=DSA & Big-O, 2=Snippet Vault, 3=Ship & Git

    // Sub-tab 0: Flow Desk & Terminal
    var soundscape by remember { mutableStateOf(CalmSoundscapeMode.RAIN_LOFI) }
    var wavePlaying by remember { mutableStateOf(true) }
    var waveIntensity by remember { mutableFloatStateOf(soundscape.baseIntensity) }
    var waveTempo by remember { mutableFloatStateOf(soundscape.baseSpeed) }
    var eyeRestActive by remember { mutableStateOf(false) }
    var eyeRestSecs by remember { mutableIntStateOf(20) }

    var terminalInput by remember { mutableStateOf("") }
    var terminalLogs by remember {
        mutableStateOf(
            listOf(
                "nexora://zen-shell v3.0 connected [Firebase + Room]",
                "Type 'help' for live workspace commands (task, ship, status, focus, xp, clear)."
            )
        )
    }

    LaunchedEffect(eyeRestActive) {
        if (!eyeRestActive) {
            eyeRestSecs = 20
            return@LaunchedEffect
        }
        while (eyeRestSecs > 0 && eyeRestActive) {
            delay(1000)
            eyeRestSecs -= 1
        }
        if (eyeRestSecs <= 0) {
            eyeRestActive = false
            terminalLogs = (terminalLogs + "✓ 20-20-20 eye rest complete — vision refreshed!").takeLast(12)
        }
    }

    // Sub-tab 1: DSA & Big-O Lab
    var sortAlgo by remember { mutableStateOf(SortAlgorithm.INSERTION) }
    var rawBars by remember { mutableStateOf(listOf(64, 28, 86, 42, 19, 73, 55, 92, 34, 68)) }
    val sortSteps = remember(rawBars, sortAlgo) { CodeLabEngine.buildSortSteps(rawBars, sortAlgo) }
    var stepIndex by remember(sortSteps) { mutableIntStateOf(0) }
    var sortPlaying by remember { mutableStateOf(false) }
    var sortSpeedMs by remember { mutableIntStateOf(240) }
    var bigON by remember { mutableIntStateOf(256) }
    val patternBank = remember { CodeLabEngine.codingPatternLibrary() }
    var patternIdx by remember { mutableIntStateOf(0) }
    var selectedPatternOpt by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(sortPlaying, sortSteps, sortSpeedMs) {
        if (!sortPlaying) return@LaunchedEffect
        while (sortPlaying && stepIndex < sortSteps.lastIndex) {
            delay(sortSpeedMs.toLong())
            stepIndex += 1
        }
        sortPlaying = false
    }

    // Sub-tab 2: Snippet Vault
    var langFilter by remember { mutableStateOf("All") }
    var showAddSnippet by remember { mutableStateOf(false) }

    // Sub-tab 3: Ship & Git Log
    var shipTitle by remember { mutableStateOf("") }
    var shipStack by remember { mutableStateOf("Kotlin / Compose") }
    var shipCalm by remember { mutableIntStateOf(5) }
    var shipNote by remember { mutableStateOf("") }
    val checklistLabels = remember {
        listOf(
            "Edge cases & null states gracefully handled",
            "Functions stay small, readable & pure where possible",
            "Secrets safe & database permissions verified",
            "Posture relaxed, hydrated & zero burnout"
        )
    }
    var shipChecklist by remember { mutableStateOf(setOf(0, 2)) }

    fun executeTerminalCommand(raw: String) {
        val cmd = raw.trim()
        if (cmd.isEmpty()) return
        val lower = cmd.lowercase()
        val output = when {
            lower == "help" -> listOf(
                "$ $cmd",
                "Commands: status | task <title> | ship <note> | focus | xp | calm | clear"
            )
            lower == "clear" -> {
                terminalLogs = listOf("nexora://zen-shell cleared. Stay calm & keep shipping.")
                return
            }
            lower == "status" -> {
                val open = state.tasks.count { it.status != TaskStatus.DONE }
                listOf(
                    "$ $cmd",
                    "-> Open Tasks: $open | Snippets: ${state.codeSnippets.size} | Ships: ${state.shipLogs.size} | XP: ${state.arenaStats.xp}"
                )
            }
            lower == "xp" -> listOf("$ $cmd", "-> Arena XP: ${state.arenaStats.xp} | Streak: ${state.arenaStats.bestStreak}")
            lower == "focus" -> {
                onNavigate("focus")
                listOf("$ $cmd", "-> Launching Focus Timer Studio...")
            }
            lower == "calm" -> {
                onNavigate("sanctuary")
                listOf("$ $cmd", "-> Opening Stress Calm Sanctuary...")
            }
            lower.startsWith("task ") -> {
                val title = cmd.substring(5).trim()
                if (title.isNotBlank()) {
                    viewModel.addTask(title, "Added via Code & Zen Terminal", LifeCategory.PROJECTS, TaskPriority.HIGH, SampleData.todayStr(), 30)
                    listOf("$ $cmd", "✓ Committed task [$title] -> Cloud Sync queued")
                } else listOf("$ $cmd", "! Usage: task <your coding task>")
            }
            lower.startsWith("ship ") -> {
                val title = cmd.substring(5).trim()
                if (title.isNotBlank()) {
                    viewModel.addShipLog(title, "Terminal CLI", 5, "Quick terminal commit")
                    listOf("$ $cmd", "✓ Shipped [$title] & saved to Git Log!")
                } else listOf("$ $cmd", "! Usage: ship <what you built>")
            }
            else -> listOf("$ $cmd", "Unknown command '$cmd'. Type 'help' for valid commands.")
        }
        terminalLogs = (terminalLogs + output).takeLast(14)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("code_zen_lab_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            FluidEntrance(delayMillis = 0) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LuxuryCrownBadge(text = "CALM CODER SANCTUARY")
                        TypingCodeTicker(statusText = "flow=${if (wavePlaying) "active" else "idle"} // commits=${state.shipLogs.size}")
                    }
                    Text("Code & Zen Lab", style = MaterialTheme.typography.headlineSmall, color = clay.textPrimary)
                    Text(
                        "Fluid wave focus desk, animated algorithms, persistent snippet vault & calm ship log",
                        style = MaterialTheme.typography.bodySmall,
                        color = clay.textMuted
                    )
                }
            }
        }

        item {
            ClaySegmentedControl(
                options = listOf("Flow Desk", "DSA & Big-O", "Snippets", "Ship Log"),
                selectedIndex = subTab,
                onSelect = { subTab = it }
            )
        }

        when (subTab) {
            // --- SUB-TAB 0: FLOW DESK & TERMINAL ---
            0 -> {
                item {
                    FluidEntrance(delayMillis = 40) {
                        ClayCard(elevated = true, accentGlow = clay.coderTeal) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(soundscape.label, style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                                    Text(soundscape.subtitle, style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                                }
                                ClayPillButton(
                                    text = if (wavePlaying) "Pause" else "Flow",
                                    onClick = { wavePlaying = !wavePlaying },
                                    icon = {
                                        Icon(
                                            if (wavePlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            FluidWaveformCanvas(
                                isPlaying = wavePlaying,
                                intensity = waveIntensity,
                                speedMultiplier = waveTempo,
                                primaryColor = clay.coderTeal,
                                secondaryColor = clay.calmMint
                            )
                            Spacer(Modifier.height(10.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(CalmSoundscapeMode.entries) { mode ->
                                    ClayFilterChip(
                                        selected = soundscape == mode,
                                        onClick = {
                                            soundscape = mode
                                            waveIntensity = mode.baseIntensity
                                            waveTempo = mode.baseSpeed
                                        },
                                        label = mode.label
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Text("Wave Amplitude ${(waveIntensity * 100).roundToInt()}% • Flow Tempo ${String.format(java.util.Locale.US, "%.1fx", waveTempo)}", style = MaterialTheme.typography.labelSmall, color = clay.coderTeal)
                            Slider(value = waveIntensity, onValueChange = { waveIntensity = it }, valueRange = 0.2f..1.1f)
                            Slider(value = waveTempo, onValueChange = { waveTempo = it }, valueRange = 0.5f..2.0f)
                        }
                    }
                }

                item {
                    FluidEntrance(delayMillis = 80) {
                        ClayCard(accentGlow = clay.calmMint) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    ClayTagBadge(text = "20-20-20 EYE CARE", color = clay.calmMint)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        if (eyeRestActive) "Look 20ft away • ${eyeRestSecs}s left" else "Protect deep vision between sprints",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = clay.textPrimary
                                    )
                                }
                                ClayPillButton(
                                    text = if (eyeRestActive) "${eyeRestSecs}s" else "20s Rest",
                                    onClick = { eyeRestActive = !eyeRestActive },
                                    filled = eyeRestActive
                                )
                            }
                        }
                    }
                }

                item {
                    FluidEntrance(delayMillis = 120) {
                        ClayCard(elevated = true) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("nexora> Live Command Shell", style = MaterialTheme.typography.titleMedium, color = clay.coderTeal)
                                ClayTagBadge(text = "CONNECTED", color = StatusSuccess)
                            }
                            Spacer(Modifier.height(8.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(clay.codeSurface)
                                    .border(1.dp, clay.coderTeal.copy(alpha = 0.30f), RoundedCornerShape(16.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                terminalLogs.forEach { line ->
                                    Text(
                                        text = line,
                                        style = NexoraCodeTextStyle,
                                        color = when {
                                            line.startsWith("✓") -> clay.calmMint
                                            line.startsWith("!") -> StatusWarning
                                            line.startsWith("$") -> clay.champagneTint
                                            else -> clay.coderTeal
                                        }
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = terminalInput,
                                    onValueChange = { terminalInput = it },
                                    placeholder = { Text("Try: task Fix BFS bug  or  status") },
                                    singleLine = true,
                                    textStyle = NexoraCodeTextStyle,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("code_terminal_input")
                                )
                                Spacer(Modifier.width(8.dp))
                                FilledIconButton(
                                    onClick = {
                                        executeTerminalCommand(terminalInput)
                                        terminalInput = ""
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Run command")
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(listOf("status", "help", "task Code Refactor", "ship Fluid UI", "xp")) { presetCmd ->
                                    ClayFilterChip(
                                        selected = false,
                                        onClick = { executeTerminalCommand(presetCmd) },
                                        label = presetCmd
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // --- SUB-TAB 1: DSA & BIG-O LAB ---
            1 -> {
                val curStep = sortSteps.getOrElse(stepIndex) { SortStep(rawBars) }
                item {
                    FluidEntrance(delayMillis = 40) {
                        ClayCard(elevated = true, accentGlow = clay.coderTeal) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Algorithm Fluid Visualizer", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                                ClayTagBadge(text = "${sortAlgo.timeComplexity} • ${sortAlgo.spaceComplexity}", color = clay.coderTeal)
                            }
                            Spacer(Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(SortAlgorithm.entries) { alg ->
                                    ClayFilterChip(
                                        selected = sortAlgo == alg,
                                        onClick = {
                                            sortPlaying = false
                                            sortAlgo = alg
                                            stepIndex = 0
                                        },
                                        label = alg.label
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(curStep.note, style = NexoraCodeTextStyle, color = clay.calmMint)
                            Spacer(Modifier.height(10.dp))

                            // Animated Fluid Sorting Bars
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(145.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(clay.codeSurface)
                                    .border(1.dp, clay.coderTeal.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
                                    .padding(horizontal = 10.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                curStep.bars.forEachIndexed { idx, value ->
                                    val isActive = idx in curStep.activePair
                                    val isSorted = idx in curStep.sortedIndices
                                    val barFraction by animateFloatAsState(
                                        targetValue = (value / 100f).coerceIn(0.14f, 1f),
                                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 340f),
                                        label = "sortBar_$idx"
                                    )
                                    val barColor by animateColorAsState(
                                        targetValue = when {
                                            isActive -> clay.metallicGold
                                            isSorted -> clay.calmMint
                                            else -> clay.coderTeal
                                        },
                                        label = "sortColor_$idx"
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                        verticalArrangement = Arrangement.Bottom,
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text("$value", style = MaterialTheme.typography.labelSmall, color = clay.textMuted, maxLines = 1)
                                        Spacer(Modifier.height(3.dp))
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .fillMaxHeight(barFraction * 0.80f)
                                                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                                .background(
                                                    Brush.verticalGradient(listOf(barColor, barColor.copy(alpha = 0.45f)))
                                                )
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Step $stepIndex/${sortSteps.lastIndex} • Comparisons: ${curStep.comparisons} • Writes: ${curStep.swaps}",
                                style = MaterialTheme.typography.labelSmall,
                                color = clay.textMuted
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ClayPillButton(
                                    text = if (sortPlaying) "Pause" else "Play",
                                    onClick = {
                                        if (stepIndex >= sortSteps.lastIndex) stepIndex = 0
                                        sortPlaying = !sortPlaying
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                ClayPillButton(
                                    text = "Step",
                                    onClick = {
                                        sortPlaying = false
                                        if (stepIndex < sortSteps.lastIndex) stepIndex += 1
                                    },
                                    filled = false,
                                    modifier = Modifier.weight(1f)
                                )
                                ClayPillButton(
                                    text = "Shuffle",
                                    onClick = {
                                        sortPlaying = false
                                        rawBars = CodeLabEngine.generateRandomBars(10)
                                        stepIndex = 0
                                    },
                                    filled = false,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                item {
                    val rows = remember(bigON) { CodeLabEngine.computeBigORows(bigON) }
                    FluidEntrance(delayMillis = 80) {
                        ClayCard {
                            Text("Big-O Scaling Simulator (n = $bigON)", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                            Slider(
                                value = bigON.toFloat(),
                                onValueChange = { bigON = it.roundToInt() },
                                valueRange = 16f..4096f
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                rows.forEach { row ->
                                    val barW by animateFloatAsState(row.barFraction, label = row.complexity)
                                    Column {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("${row.complexity} — ${row.label}", style = MaterialTheme.typography.labelSmall, color = clay.textPrimary)
                                            Text("${row.operations} ops", style = MaterialTheme.typography.labelSmall, color = clay.coderTeal)
                                        }
                                        Spacer(Modifier.height(3.dp))
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(8.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(clay.codeSurface)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(barW)
                                                    .fillMaxHeight()
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(if (row.complexity == "O(n²)") StatusWarning else clay.coderTeal)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    val q = patternBank[patternIdx % patternBank.size]
                    FluidEntrance(delayMillis = 120) {
                        ClayCard(elevated = true, accentGlow = clay.calmMint) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ClayTagBadge(text = "${q.category} • #${patternIdx + 1}/${patternBank.size}", color = clay.calmMint)
                                Text("Pattern Drills", style = MaterialTheme.typography.labelSmall, color = clay.textMuted)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(q.question, style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                            Spacer(Modifier.height(10.dp))
                            q.options.forEachIndexed { idx, opt ->
                                val isCorrect = idx == q.correctIndex
                                val picked = selectedPatternOpt == idx
                                val glow = when {
                                    selectedPatternOpt == null -> null
                                    isCorrect -> StatusSuccess
                                    picked -> StatusDanger
                                    else -> null
                                }
                                ClayCard(
                                    onClick = {
                                        if (selectedPatternOpt == null) {
                                            selectedPatternOpt = idx
                                            if (isCorrect) {
                                                viewModel.recordArenaProgress(xpEarned = 15, newStreak = state.arenaStats.bestStreak, isLogic = true)
                                            }
                                        }
                                    },
                                    accentGlow = glow,
                                    contentPadding = PaddingValues(12.dp),
                                    modifier = Modifier.padding(vertical = 4.dp)
                                ) {
                                    Text(opt, style = MaterialTheme.typography.bodySmall, color = clay.textPrimary)
                                }
                            }
                            AnimatedVisibility(
                                visible = selectedPatternOpt != null,
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically()
                            ) {
                                Column {
                                    Spacer(Modifier.height(8.dp))
                                    Text(q.explanation, style = MaterialTheme.typography.bodySmall, color = clay.calmMint)
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        ClayPillButton(
                                            text = "+ Mint Card",
                                            onClick = { viewModel.addFlashcard("DSA Patterns", q.question, q.explanation) },
                                            filled = false,
                                            modifier = Modifier.weight(1f)
                                        )
                                        ClayPillButton(
                                            text = "Next Pattern ->",
                                            onClick = {
                                                selectedPatternOpt = null
                                                patternIdx = (patternIdx + 1) % patternBank.size
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // --- SUB-TAB 2: SNIPPET VAULT ---
            2 -> {
                item {
                    FluidEntrance(delayMillis = 40) {
                        ClayCard(elevated = true, accentGlow = clay.coderTeal) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Cloud Code Snippet Vault", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                                    Text("Store clean algorithms & templates synced to your Google account", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                                }
                                ClayPillButton(
                                    text = "+ Snippet",
                                    onClick = { showAddSnippet = true },
                                    modifier = Modifier.testTag("add_snippet_btn")
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(listOf("All", "Kotlin", "Python", "TypeScript", "C++")) { lang ->
                                    ClayFilterChip(selected = langFilter == lang, onClick = { langFilter = lang }, label = lang)
                                }
                            }
                        }
                    }
                }

                val filteredSnippets = state.codeSnippets.filter { langFilter == "All" || it.language.equals(langFilter, ignoreCase = true) }
                if (filteredSnippets.isEmpty()) {
                    item {
                        ClayCard(accentGlow = clay.calmMint) {
                            Text("Snippet Vault starts clean at 0", style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                            Spacer(Modifier.height(4.dp))
                            Text("Create your own snippet or 1-tap import any starter template below:", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                            Spacer(Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                CodeLabEngine.starterCodeTemplates().forEach { tpl ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(clay.codeSurface)
                                            .clickable {
                                                viewModel.addCodeSnippet(tpl.title, tpl.language, tpl.code, tpl.notes, tpl.complexity)
                                            }
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(tpl.title, style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                                            Text("${tpl.language} • ${tpl.complexity}", style = MaterialTheme.typography.labelSmall, color = clay.coderTeal)
                                        }
                                        ClayTagBadge(text = "+ Import", color = clay.calmMint)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(filteredSnippets, key = { it.id }) { snip ->
                        ClayCard(elevated = true, accentGlow = clay.coderTeal) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    ClayTagBadge(text = snip.language, color = clay.coderTeal)
                                    ClayTagBadge(text = snip.complexity, color = clay.metallicGold)
                                }
                                Row {
                                    IconButton(onClick = {
                                        clipboard.setText(AnnotatedString(snip.code))
                                    }) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy code", tint = clay.coderTeal)
                                    }
                                    IconButton(onClick = { viewModel.deleteCodeSnippet(snip.id) }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete snippet", tint = clay.textMuted)
                                    }
                                }
                            }
                            Text(snip.title, style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                            if (snip.notes.isNotBlank()) {
                                Text(snip.notes, style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                            }
                            Spacer(Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(clay.codeSurface)
                                    .border(1.dp, clay.coderTeal.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                                    .padding(12.dp)
                            ) {
                                Text(snip.code, style = NexoraCodeTextStyle, color = clay.coderTeal)
                            }
                        }
                    }
                }
            }

            // --- SUB-TAB 3: SHIP & GIT LOG ---
            else -> {
                item {
                    FluidEntrance(delayMillis = 40) {
                        ClayCard(elevated = true, accentGlow = clay.calmMint) {
                            val totalActivity = state.shipLogs.size + state.pomodoroSessions.size + state.tasks.count { it.status == TaskStatus.DONE }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Calm Ship Velocity Grid", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                                ClayTagBadge(text = "$totalActivity builds", color = clay.calmMint)
                            }
                            Spacer(Modifier.height(10.dp))
                            // 12x4 responsive fluid contribution matrix
                            val cols = 12
                            val rows = 4
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                for (r in 0 until rows) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        for (c in 0 until cols) {
                                            val cellIdx = (cols - 1 - c) * rows + (rows - 1 - r)
                                            val lit = cellIdx < totalActivity
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(14.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(
                                                        if (lit) clay.calmMint.copy(alpha = if (cellIdx % 2 == 0) 0.88f else 0.62f)
                                                        else clay.codeSurface
                                                    )
                                                    .border(
                                                        0.8.dp,
                                                        if (lit) clay.coderTeal.copy(alpha = 0.6f) else clay.textMuted.copy(alpha = 0.16f),
                                                        RoundedCornerShape(4.dp)
                                                    )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    FluidEntrance(delayMillis = 80) {
                        val readyPct = (shipChecklist.size * 100) / checklistLabels.size
                        ClayCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Zen PR & Release Checklist", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                                Text("$readyPct%", style = MaterialTheme.typography.labelMedium, color = clay.calmMint)
                            }
                            Spacer(Modifier.height(6.dp))
                            checklistLabels.forEachIndexed { idx, label ->
                                val checked = idx in shipChecklist
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { shipChecklist = if (checked) shipChecklist - idx else shipChecklist + idx }
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { shipChecklist = if (checked) shipChecklist - idx else shipChecklist + idx }
                                    )
                                    Text(label, style = MaterialTheme.typography.bodySmall, color = clay.textPrimary)
                                }
                            }
                        }
                    }
                }

                item {
                    FluidEntrance(delayMillis = 120) {
                        ClayCard(elevated = true, accentGlow = clay.coderTeal) {
                            Text("Log Coding Ship / Commit", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = shipTitle,
                                onValueChange = { shipTitle = it },
                                label = { Text("What did you ship or solve?") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = shipStack,
                                onValueChange = { shipStack = it },
                                label = { Text("Stack / Repo") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                            Text("Calmness Rating: $shipCalm/5", style = MaterialTheme.typography.labelSmall, color = clay.calmMint)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                                items((1..5).toList()) { n ->
                                    ClayFilterChip(selected = shipCalm == n, onClick = { shipCalm = n }, label = "$n★")
                                }
                            }
                            OutlinedTextField(
                                value = shipNote,
                                onValueChange = { shipNote = it },
                                label = { Text("Key engineering insight") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                            ClayPillButton(
                                text = "Commit & Save to Cloud",
                                onClick = {
                                    if (shipTitle.isNotBlank()) {
                                        viewModel.addShipLog(shipTitle, shipStack, shipCalm, shipNote)
                                        shipTitle = ""
                                        shipNote = ""
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                items(state.shipLogs, key = { it.id }) { log ->
                    ClayCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ClayTagBadge(text = log.stack, color = clay.coderTeal)
                                ClayTagBadge(text = "${log.calmRating}/5 Calm", color = clay.calmMint)
                            }
                            IconButton(onClick = { viewModel.deleteShipLog(log.id) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete ship log", tint = clay.textMuted)
                            }
                        }
                        Text(log.title, style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                        if (log.breakthrough.isNotBlank()) {
                            Text(log.breakthrough, style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                        }
                        Text(log.date, style = MaterialTheme.typography.labelSmall, color = clay.textMuted)
                    }
                }
            }
        }
    }

    if (showAddSnippet) {
        var title by remember { mutableStateOf("") }
        var language by remember { mutableStateOf("Kotlin") }
        var complexity by remember { mutableStateOf("O(n)") }
        var code by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        ClayGlassDialog(
            onDismissRequest = { showAddSnippet = false },
            title = { Text("Save Code Snippet") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = language, onValueChange = { language = it }, label = { Text("Language") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = complexity, onValueChange = { complexity = it }, label = { Text("Big-O") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it },
                        label = { Text("Code") },
                        textStyle = NexoraCodeTextStyle,
                        minLines = 4
                    )
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Invariant / Notes") }, singleLine = true)
                }
            },
            confirmButton = {
                ClayPillButton(text = "Save Snippet", onClick = {
                    if (title.isNotBlank() && code.isNotBlank()) {
                        viewModel.addCodeSnippet(title, language, code, notes, complexity)
                        showAddSnippet = false
                    }
                })
            },
            dismissButton = { TextButton(onClick = { showAddSnippet = false }) { Text("Cancel") } }
        )
    }
}
