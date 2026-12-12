package com.example.ui.screens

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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.MathBlitzMode
import com.example.data.PolymathEngine
import com.example.model.NexoraState
import com.example.ui.components.*
import com.example.ui.theme.LocalNexoraClay
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.viewmodel.NexoraViewModel
import kotlinx.coroutines.delay
import kotlin.random.Random

@Composable
fun ArenaScreen(
    state: NexoraState,
    viewModel: NexoraViewModel
) {
    val clay = LocalNexoraClay.current
    var tab by remember { mutableIntStateOf(0) } // 0=Speed-Math, 1=Logic Sparring, 2=Memory Grid

    // Speed-Math State
    var mathMode by remember { mutableStateOf(MathBlitzMode.ARITHMETIC) }
    var challenge by remember(mathMode) { mutableStateOf(PolymathEngine.generateMathChallenge(mathMode)) }
    var streak by remember { mutableIntStateOf(0) }
    var showHint by remember { mutableStateOf(false) }
    var mathFeedback by remember { mutableStateOf<String?>(null) }
    var blitzRunning by remember { mutableStateOf(false) }
    var blitzSeconds by remember { mutableIntStateOf(45) }

    LaunchedEffect(blitzRunning) {
        if (!blitzRunning) return@LaunchedEffect
        while (blitzSeconds > 0 && blitzRunning) {
            delay(1000)
            blitzSeconds -= 1
        }
        if (blitzSeconds <= 0) {
            blitzRunning = false
            mathFeedback = "Blitz Complete! Final streak: $streak"
        }
    }

    // Logic Sparring State
    val logicBank = remember { PolymathEngine.logicChallengesLibrary() }
    var logicIdx by remember { mutableIntStateOf(0) }
    var selectedLogicOption by remember { mutableStateOf<Int?>(null) }

    // 3x3 Memory Grid State
    var memoryLevel by remember { mutableIntStateOf(3) }
    var sequence by remember { mutableStateOf(listOf(0, 4, 8)) }
    var litCell by remember { mutableStateOf<Int?>(null) }
    var isShowingSeq by remember { mutableStateOf(false) }
    var userStep by remember { mutableIntStateOf(0) }
    var memoryStatus by remember { mutableStateOf("Tap 'Start Sequence' to watch the 3D crystal pattern") }

    LaunchedEffect(isShowingSeq, sequence) {
        if (!isShowingSeq) return@LaunchedEffect
        memoryStatus = "Watch carefully (${sequence.size} steps)..."
        delay(300)
        for (cell in sequence) {
            litCell = cell
            delay(460)
            litCell = null
            delay(180)
        }
        isShowingSeq = false
        userStep = 0
        memoryStatus = "Your turn! Tap ${sequence.size} crystal pads in exact order."
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("arena_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ClayCard(elevated = true, accentGlow = clay.metallicGold) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        LuxuryCrownBadge(text = "QUANTUM IQ & SPEED-MATH ARENA")
                        Spacer(Modifier.height(6.dp))
                        Text("Train Fast Intuition & Reasoning", style = MaterialTheme.typography.headlineSmall, color = clay.textPrimary)
                        Text(
                            text = "${state.arenaStats.xp} XP • Best Streak ${state.arenaStats.bestStreak} • Memory Lv.${state.arenaStats.memoryHighLevel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = clay.textMuted
                        )
                    }
                    ProgressRingCanvas(
                        progress = if (state.arenaStats.xp == 0) 0f else ((state.arenaStats.xp % 500) / 500f).coerceIn(0.08f, 1f),
                        label = "Lv.${1 + state.arenaStats.xp / 500}",
                        subLabel = "${state.arenaStats.mathSolved + state.arenaStats.logicSolved} solved",
                        ringSize = 86.dp,
                        accent = clay.metallicGold
                    )
                }
            }
        }

        item {
            ClaySegmentedControl(
                options = listOf("Speed-Math", "Logic Arena", "Memory 3x3"),
                selectedIndex = tab,
                onSelect = { tab = it }
            )
        }

        when (tab) {
            0 -> {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(MathBlitzMode.entries) { m ->
                            ClayFilterChip(
                                selected = mathMode == m,
                                onClick = {
                                    mathMode = m
                                    showHint = false
                                    mathFeedback = null
                                },
                                label = m.label
                            )
                        }
                    }
                }

                item {
                    ClayCard(elevated = true, accentGlow = clay.accent) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ClayTagBadge(text = "STREAK: $streak", color = clay.metallicGold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                ClayTagBadge(
                                    text = if (blitzRunning) "TIME: ${blitzSeconds}s" else "45s BLITZ",
                                    color = if (blitzSeconds <= 10 && blitzRunning) StatusDanger else clay.accent
                                )
                                ClayFilterChip(
                                    selected = blitzRunning,
                                    onClick = {
                                        if (blitzRunning) blitzRunning = false
                                        else {
                                            blitzSeconds = 45
                                            streak = 0
                                            blitzRunning = true
                                            mathFeedback = null
                                        }
                                    },
                                    label = if (blitzRunning) "Stop" else "Start Blitz"
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = challenge.prompt,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = clay.textPrimary
                        )
                        Spacer(Modifier.height(14.dp))

                        val rows = challenge.options.chunked(2)
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            rows.forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    pair.forEach { option ->
                                        ClayPillButton(
                                            text = "$option",
                                            onClick = {
                                                if (option == challenge.correctAnswer) {
                                                    val nextStreak = streak + 1
                                                    streak = nextStreak
                                                    val xpGain = 10 + (nextStreak * 3).coerceAtMost(30)
                                                    viewModel.recordArenaProgress(xpGain, nextStreak, isMath = true)
                                                    mathFeedback = "Correct! +$xpGain XP (${nextStreak}x streak)"
                                                    showHint = false
                                                    challenge = PolymathEngine.generateMathChallenge(mathMode)
                                                } else {
                                                    streak = 0
                                                    mathFeedback = "Answer was ${challenge.correctAnswer}. ${challenge.hint}"
                                                    challenge = PolymathEngine.generateMathChallenge(mathMode)
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = { showHint = !showHint }) {
                                Text(if (showHint) "Hide Shortcut" else "Show Mental Trick")
                            }
                            TextButton(onClick = {
                                showHint = false
                                challenge = PolymathEngine.generateMathChallenge(mathMode)
                            }) {
                                Text("Skip ->")
                            }
                        }
                        if (showHint) {
                            Text(challenge.hint, style = MaterialTheme.typography.bodySmall, color = clay.metallicGold)
                        }
                        if (mathFeedback != null) {
                            Spacer(Modifier.height(6.dp))
                            ClayTagBadge(
                                text = mathFeedback!!,
                                color = if (mathFeedback!!.startsWith("Correct")) StatusSuccess else StatusWarning
                            )
                        }
                    }
                }
            }

            1 -> {
                val q = logicBank[logicIdx % logicBank.size]
                item {
                    ClayCard(elevated = true, accentGlow = clay.accent) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ClayTagBadge(text = "${q.category} • #${logicIdx + 1}/${logicBank.size}", color = clay.accent)
                            Text("Solved: ${state.arenaStats.logicSolved}", style = MaterialTheme.typography.labelSmall, color = clay.textMuted)
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(q.question, style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        Spacer(Modifier.height(12.dp))

                        q.options.forEachIndexed { idx, opt ->
                            val picked = selectedLogicOption == idx
                            val isCorrect = idx == q.correctIndex
                            val borderGlow = when {
                                selectedLogicOption == null -> null
                                isCorrect -> StatusSuccess
                                picked -> StatusDanger
                                else -> null
                            }
                            ClayCard(
                                onClick = {
                                    if (selectedLogicOption == null) {
                                        selectedLogicOption = idx
                                        if (idx == q.correctIndex) {
                                            viewModel.recordArenaProgress(xpEarned = 25, newStreak = state.arenaStats.bestStreak, isLogic = true)
                                        }
                                    }
                                },
                                accentGlow = borderGlow,
                                contentPadding = PaddingValues(12.dp),
                                modifier = Modifier.padding(vertical = 4.dp)
                            ) {
                                Text(opt, style = MaterialTheme.typography.bodyMedium, color = clay.textPrimary)
                            }
                        }

                        if (selectedLogicOption != null) {
                            Spacer(Modifier.height(10.dp))
                            ClayCard(contentPadding = PaddingValues(12.dp), accentGlow = StatusSuccess) {
                                Text(
                                    text = if (selectedLogicOption == q.correctIndex) "Sharp Reasoning! (+25 XP)" else "Deep Insight:",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selectedLogicOption == q.correctIndex) StatusSuccess else StatusWarning
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(q.explanation, style = MaterialTheme.typography.bodySmall, color = clay.textPrimary)
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ClayPillButton(
                                    text = "+ Mint Card",
                                    onClick = { viewModel.addFlashcard("Logic & Physics", q.question, q.explanation) },
                                    filled = false,
                                    modifier = Modifier.weight(1f)
                                )
                                ClayPillButton(
                                    text = "Next Challenge ->",
                                    onClick = {
                                        selectedLogicOption = null
                                        logicIdx = (logicIdx + 1) % logicBank.size
                                    },
                                    modifier = Modifier.weight(1f)
                                )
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
                            Column {
                                Text("3D Crystal Working Memory", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                                Text("Current Length: $memoryLevel • Best: ${state.arenaStats.memoryHighLevel}", style = MaterialTheme.typography.labelSmall, color = clay.accent)
                            }
                            ClayPillButton(
                                text = "Start Sequence",
                                onClick = {
                                    sequence = List(memoryLevel) { Random.nextInt(9) }
                                    isShowingSeq = true
                                }
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(memoryStatus, style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                        Spacer(Modifier.height(14.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            for (row in 0 until 3) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    for (col in 0 until 3) {
                                        val idx = row * 3 + col
                                        val active = litCell == idx
                                        val padShape = RoundedCornerShape(20.dp)
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(78.dp)
                                                .clip(padShape)
                                                .background(
                                                    if (active) Brush.verticalGradient(listOf(clay.champagneTint, clay.accent))
                                                    else Brush.verticalGradient(listOf(clay.cardElevated, clay.glassSurface))
                                                )
                                                .border(
                                                    width = if (active) 2.dp else 1.2.dp,
                                                    color = if (active) clay.metallicGold else clay.glassHighlight.copy(alpha = 0.45f),
                                                    shape = padShape
                                                )
                                                .clickable(enabled = !isShowingSeq) {
                                                    if (userStep < sequence.size) {
                                                        if (idx == sequence[userStep]) {
                                                            userStep += 1
                                                            if (userStep == sequence.size) {
                                                                val cleared = memoryLevel
                                                                viewModel.recordArenaProgress(xpEarned = cleared * 6, newStreak = state.arenaStats.bestStreak, memoryLevel = cleared)
                                                                memoryLevel = (memoryLevel + 1).coerceAtMost(9)
                                                                memoryStatus = "Sequence Cleared (+${cleared * 6} XP)! Tap Start for Length $memoryLevel."
                                                                userStep = 0
                                                            } else {
                                                                memoryStatus = "Step $userStep/${sequence.size} locked!"
                                                            }
                                                        } else {
                                                            memoryStatus = "Mismatch! Resetting to Length 3 — tap Start Sequence."
                                                            memoryLevel = 3
                                                            userStep = 0
                                                        }
                                                    }
                                                }
                                        ) {
                                            Text(
                                                text = "${idx + 1}",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = if (active) clay.bg else clay.textPrimary
                                            )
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
}
