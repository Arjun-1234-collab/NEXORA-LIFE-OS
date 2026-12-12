package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.SampleData
import com.example.model.LifeCategory
import com.example.model.NexoraState
import com.example.ui.components.*
import com.example.ui.theme.LocalNexoraClay
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.viewmodel.NexoraViewModel

@Composable
fun SanctuaryAndHabitsScreen(
    state: NexoraState,
    viewModel: NexoraViewModel,
    initialTab: Int = 0, // 0=Stress Sanctuary, 1=Habit Matrix, 2=Flashcards Vault
    onOpenStressAi: () -> Unit
) {
    val clay = LocalNexoraClay.current
    var tab by remember(initialTab) { mutableIntStateOf(initialTab) }

    // Sanctuary state
    var breathPattern by remember { mutableStateOf(BreathingPattern.RELAX_478) }
    var breathingActive by remember { mutableStateOf(false) }
    val groundingSteps = remember {
        listOf(
            "5 things you can softly see around you",
            "4 physical textures you can feel right now",
            "3 gentle sounds in the room or outside",
            "2 calm scents or fresh air breaths",
            "1 kind reminder: you are safe to go slow"
        )
    }
    var groundingChecked by remember { mutableStateOf(setOf<Int>()) }
    var stressLevel by remember { mutableIntStateOf(2) }
    var stressTrigger by remember { mutableStateOf("") }
    var calmNote by remember { mutableStateOf("") }

    // Habit dialog state
    var showAddHabit by remember { mutableStateOf(false) }
    var habitTitle by remember { mutableStateOf("") }
    var habitCategory by remember { mutableStateOf(LifeCategory.WELLBEING) }

    // Flashcards & Vault state
    var selectedDeck by remember { mutableStateOf("All") }
    var activeCardIndex by remember { mutableIntStateOf(0) }
    var cardFlipped by remember { mutableStateOf(false) }
    var showAddCard by remember { mutableStateOf(false) }
    var cardDeck by remember { mutableStateOf("Math & Physics") }
    var cardFront by remember { mutableStateOf("") }
    var cardBack by remember { mutableStateOf("") }
    var vaultDraft by remember(state.vaultNotes) { mutableStateOf(state.vaultNotes) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("sanctuary_habits_screen"),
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
                    LuxuryCrownBadge(text = "LUXURY WELLNESS & MASTERY")
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = when (tab) {
                            0 -> "Mental Stress Sanctuary"
                            1 -> "Habit & Streak Matrix"
                            else -> "Flashcards & Vault"
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        color = clay.textPrimary
                    )
                }
            }
        }

        item {
            ClaySegmentedControl(
                options = listOf("Stress Calm", "Habits", "Flashcards"),
                selectedIndex = tab,
                onSelect = { tab = it }
            )
        }

        when (tab) {
            0 -> {
                item {
                    ClayCard(elevated = true, accentGlow = clay.metallicGold) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Guided Nervous System Reset", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                                Text("Follow the liquid-glass orb to slow your pulse.", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                            }
                            ClayPillButton(
                                text = "AI Calm Coach",
                                onClick = onOpenStressAi,
                                icon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.testTag("sanctuary_ai_coach_btn")
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(BreathingPattern.entries) { p ->
                                ClayFilterChip(
                                    selected = breathPattern == p,
                                    onClick = { breathPattern = p },
                                    label = p.label
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            BreathingOrbCanvas(pattern = breathPattern, isActive = breathingActive)
                        }
                        Spacer(Modifier.height(12.dp))
                        ClayPillButton(
                            text = if (breathingActive) "Pause Breathing Session" else "Start Guided Breathing",
                            onClick = { breathingActive = !breathingActive },
                            icon = {
                                Icon(
                                    imageVector = if (breathingActive) Icons.Default.Pause else Icons.Default.Spa,
                                    contentDescription = null
                                )
                            },
                            modifier = Modifier.fillMaxWidth().testTag("breathing_toggle_btn")
                        )
                    }
                }

                item {
                    ClayCard(accentGlow = StatusSuccess) {
                        Text("5-4-3-2-1 Sensory Grounding", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        Text("Tap each anchor slowly to step out of anxious overthinking.", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                        Spacer(Modifier.height(8.dp))
                        groundingSteps.forEachIndexed { idx, label ->
                            val checked = idx in groundingChecked
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        groundingChecked = if (checked) groundingChecked - idx else groundingChecked + idx
                                    }
                                    .padding(vertical = 4.dp)
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        groundingChecked = if (checked) groundingChecked - idx else groundingChecked + idx
                                    }
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (checked) StatusSuccess else clay.textPrimary
                                )
                            }
                        }
                    }
                }

                item {
                    ClayCard {
                        Text("Stress Load & Calm Reset Log", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        Spacer(Modifier.height(8.dp))
                        Text("Current Stress Level: $stressLevel / 5", style = MaterialTheme.typography.labelMedium, color = clay.accent)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                            (1..5).forEach { lvl ->
                                ClayFilterChip(
                                    selected = stressLevel == lvl,
                                    onClick = { stressLevel = lvl },
                                    label = "$lvl"
                                )
                            }
                        }
                        OutlinedTextField(
                            value = stressTrigger,
                            onValueChange = { stressTrigger = it },
                            label = { Text("What's weighing on your mind?") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = calmNote,
                            onValueChange = { calmNote = it },
                            label = { Text("One gentle next step") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        ClayPillButton(
                            text = "Save Calm Check-In",
                            onClick = {
                                viewModel.addStressCheckIn(stressLevel, stressTrigger, groundingChecked.size >= 3, calmNote)
                                stressTrigger = ""
                                calmNote = ""
                            },
                            modifier = Modifier.fillMaxWidth().testTag("save_stress_checkin_btn")
                        )
                    }
                }

                items(state.stressCheckIns, key = { it.id }) { sc ->
                    ClayCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ClayTagBadge(
                                text = "Stress ${sc.stressLevel}/5",
                                color = if (sc.stressLevel >= 4) StatusWarning else StatusSuccess
                            )
                            if (sc.groundingDone) {
                                ClayTagBadge(text = "Grounded", color = clay.metallicGold)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        if (sc.trigger.isNotBlank()) {
                            Text("Trigger: ${sc.trigger}", style = MaterialTheme.typography.bodyMedium, color = clay.textPrimary)
                        }
                        if (sc.calmNote.isNotBlank()) {
                            Text("Calm Shift: ${sc.calmNote}", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                        }
                    }
                }
            }

            1 -> {
                val today = SampleData.todayStr()
                val last7 = (6 downTo 0).map { SampleData.offsetDateStr(-it) }
                item {
                    val doneToday = state.habits.count { today in it.completedDates }
                    ClayCard(elevated = true, accentGlow = clay.metallicGold) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Today's Keystone Rituals", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                                Text(
                                    "$doneToday / ${state.habits.size} completed today • ${state.habits.sumOf { it.streak }} total streak days",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = clay.textMuted
                                )
                            }
                            ClayPillButton(
                                text = "+ Habit",
                                onClick = { showAddHabit = true },
                                modifier = Modifier.testTag("add_habit_btn")
                            )
                        }
                    }
                }

                items(state.habits, key = { it.id }) { habit ->
                    val completedToday = today in habit.completedDates
                    ClayCard(
                        onClick = { viewModel.toggleHabitToday(habit.id) },
                        accentGlow = if (completedToday) StatusSuccess else null
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ClayTagBadge(text = habit.category.label, color = categoryColor(habit.category))
                                    ClayTagBadge(text = "${habit.streak}d streak", color = clay.metallicGold)
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(habit.title, style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = completedToday,
                                    onCheckedChange = { viewModel.toggleHabitToday(habit.id) }
                                )
                                IconButton(onClick = { viewModel.deleteHabit(habit.id) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete habit", tint = clay.textMuted)
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("7-Day Matrix", style = MaterialTheme.typography.labelSmall, color = clay.textMuted)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                last7.forEach { d ->
                                    val hit = d in habit.completedDates
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(if (hit) StatusSuccess else clay.cardElevated)
                                            .border(
                                                1.dp,
                                                if (hit) clay.champagneTint.copy(alpha = 0.7f) else clay.textMuted.copy(alpha = 0.3f),
                                                CircleShape
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                val decks = listOf("All") + state.flashcards.map { it.deck }.distinct()
                val deckCards = state.flashcards.filter { selectedDeck == "All" || it.deck == selectedDeck }
                val safeCard = deckCards.getOrNull(activeCardIndex.coerceIn(0, (deckCards.size - 1).coerceAtLeast(0)))

                item {
                    ClayCard(elevated = true, accentGlow = clay.metallicGold) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("3D Active Recall Vault", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                                Text("${state.flashcards.size} cards across ${decks.size - 1} decks", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                            }
                            ClayPillButton(
                                text = "+ Card",
                                onClick = { showAddCard = true },
                                modifier = Modifier.testTag("add_flashcard_btn")
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(decks) { d ->
                                ClayFilterChip(
                                    selected = selectedDeck == d,
                                    onClick = {
                                        selectedDeck = d
                                        activeCardIndex = 0
                                        cardFlipped = false
                                    },
                                    label = d
                                )
                            }
                        }
                    }
                }

                if (safeCard != null) {
                    item {
                        val rotation by animateFloatAsState(
                            targetValue = if (cardFlipped) 180f else 0f,
                            animationSpec = tween(420),
                            label = "cardFlip"
                        )
                        val showBack = rotation > 90f
                        ClayCard(
                            elevated = true,
                            accentGlow = if (showBack) StatusSuccess else clay.metallicGold,
                            onClick = { cardFlipped = !cardFlipped },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 190.dp)
                                .graphicsLayer {
                                    rotationY = rotation
                                    cameraDistance = 12f * density
                                }
                                .testTag("flashcard_flip_surface")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        if (showBack) rotationY = 180f
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        ClayTagBadge(
                                            text = if (showBack) "ANSWER • ${safeCard.deck}" else "QUESTION • ${safeCard.deck}",
                                            color = if (showBack) StatusSuccess else clay.metallicGold
                                        )
                                        ClayTagBadge(text = "Mastery ${safeCard.masteryCount}x", color = clay.accent)
                                    }
                                    Spacer(Modifier.height(20.dp))
                                    Text(
                                        text = if (showBack) safeCard.back else safeCard.front,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = clay.textPrimary,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(Modifier.height(16.dp))
                                    Text(
                                        text = "Tap card to flip",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = clay.textMuted
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ClayPillButton(
                                text = "Review Again",
                                onClick = {
                                    viewModel.recordFlashcardReview(safeCard.id, false)
                                    cardFlipped = false
                                    activeCardIndex = (activeCardIndex + 1) % deckCards.size
                                },
                                filled = false,
                                modifier = Modifier.weight(1f)
                            )
                            ClayPillButton(
                                text = "Mastered +1",
                                onClick = {
                                    viewModel.recordFlashcardReview(safeCard.id, true)
                                    cardFlipped = false
                                    activeCardIndex = (activeCardIndex + 1) % deckCards.size
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                item {
                    ClayCard {
                        Text("Knowledge Vault Scratchpad", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = vaultDraft,
                            onValueChange = { vaultDraft = it },
                            minLines = 4,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        ClayPillButton(
                            text = "Save Vault Notes",
                            onClick = { viewModel.saveVaultNotes(vaultDraft) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }

    if (showAddHabit) {
        ClayGlassDialog(
            onDismissRequest = { showAddHabit = false },
            title = { Text("New Keystone Habit") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = habitTitle,
                        onValueChange = { habitTitle = it },
                        label = { Text("Habit Ritual") },
                        placeholder = { Text("e.g., 15m Evening Reading") },
                        singleLine = true
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(LifeCategory.entries) { c ->
                            ClayFilterChip(selected = habitCategory == c, onClick = { habitCategory = c }, label = c.label)
                        }
                    }
                }
            },
            confirmButton = {
                ClayPillButton(text = "Add Habit", onClick = {
                    if (habitTitle.isNotBlank()) {
                        viewModel.addHabit(habitTitle, habitCategory)
                        habitTitle = ""
                        showAddHabit = false
                    }
                })
            },
            dismissButton = { TextButton(onClick = { showAddHabit = false }) { Text("Cancel") } }
        )
    }

    if (showAddCard) {
        ClayGlassDialog(
            onDismissRequest = { showAddCard = false },
            title = { Text("New Knowledge Flashcard") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = cardDeck, onValueChange = { cardDeck = it }, label = { Text("Deck Name") }, singleLine = true)
                    OutlinedTextField(value = cardFront, onValueChange = { cardFront = it }, label = { Text("Front Question / Concept") })
                    OutlinedTextField(value = cardBack, onValueChange = { cardBack = it }, label = { Text("Back Answer / Insight") })
                }
            },
            confirmButton = {
                ClayPillButton(text = "Save Card", onClick = {
                    if (cardFront.isNotBlank() && cardBack.isNotBlank()) {
                        viewModel.addFlashcard(cardDeck, cardFront, cardBack)
                        cardFront = ""; cardBack = ""
                        showAddCard = false
                    }
                })
            },
            dismissButton = { TextButton(onClick = { showAddCard = false }) { Text("Cancel") } }
        )
    }
}
