package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.MasterEngines
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.LocalNexoraClay
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import java.util.TimeZone

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Onboarding2Screen(
    initialProfile: UserOnboardingProfile,
    initialName: String,
    initialAccent: AccentPreset,
    initialSurfaceStyle: UiSurfaceStyle,
    initialDarkTheme: Boolean,
    onPreviewSurfaceStyle: (UiSurfaceStyle) -> Unit,
    onComplete: (
        profile: UserOnboardingProfile,
        accentPreset: AccentPreset,
        surfaceStyle: UiSurfaceStyle,
        darkTheme: Boolean
    ) -> Unit
) {
    val clay = LocalNexoraClay.current
    var step by remember { mutableIntStateOf(0) } // 0=Welcome, 1..7=Steps
    var draft by remember(initialName, initialProfile) {
        mutableStateOf(
            initialProfile.copy(
                preferredName = initialProfile.preferredName.ifBlank { initialName },
                timezone = initialProfile.timezone.ifBlank { TimeZone.getDefault().id }
            )
        )
    }
    var selectedAccent by remember(initialAccent) { mutableStateOf(initialAccent) }
    var selectedSurface by remember(initialSurfaceStyle) { mutableStateOf(initialSurfaceStyle) }
    var darkTheme by remember(initialDarkTheme) { mutableStateOf(initialDarkTheme) }

    var customInterest by remember { mutableStateOf("") }
    var customAmbition by remember { mutableStateOf("") }
    var customChallenge by remember { mutableStateOf("") }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("onboarding2_screen"),
        color = clay.bg.copy(alpha = 0.96f)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            LiquidGlassBackdrop()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                // Header Progress Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NexoraLogoMark(size = 28.dp)
                        Column {
                            Text("NEXORA LIFE OS 2.0", style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                            Text(
                                if (step == 0) "Personal Operating System" else "Step $step of 7",
                                style = MaterialTheme.typography.labelSmall,
                                color = clay.accent
                            )
                        }
                    }
                    ClayTagBadge(
                        text = selectedSurface.label,
                        color = clay.coderTeal
                    )
                }

                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { if (step == 0) 0.08f else (step / 7f).coerceIn(0.1f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = clay.accent,
                    trackColor = clay.cardElevated
                )
                Spacer(Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    AnimatedContent(
                        targetState = step,
                        transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                        label = "onboardingStep"
                    ) { currentStep ->
                        when (currentStep) {
                            0 -> {
                                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    ClayCard(elevated = true, accentGlow = clay.accent) {
                                        LuxuryCrownBadge(text = "WELCOME TO NEXORA LIFE OS")
                                        Spacer(Modifier.height(10.dp))
                                        Text(
                                            text = "Your life. Your ambitions. Your personal operating system.",
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = clay.textPrimary
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = "NEXORA adapts to your goals, rhythm, interests, and challenges instead of forcing everyone into the same generic planner.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = clay.textMuted
                                        )
                                        Spacer(Modifier.height(12.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            ClayTagBadge(text = "Private Cloud Sync", color = StatusSuccess)
                                            ClayTagBadge(text = "5 Morphism Looks", color = clay.coderTeal)
                                            ClayTagBadge(text = "Calm AI Co-Pilot", color = StatusInfo)
                                        }
                                    }
                                    ClayCard {
                                        Text("What this quick 7-step setup builds for you:", style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                                        Spacer(Modifier.height(8.dp))
                                        listOf(
                                            "Tailored dashboard layout & priority widgets",
                                            "Editable starter goals, habits, tasks & timeline blocks",
                                            "Your chosen surface effect (Liquid Glass, Clay, Skeuo, Neu, Liquid Morphism)",
                                            "AI privacy controls you can inspect or clear anytime"
                                        ).forEach { line ->
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(vertical = 3.dp)
                                            ) {
                                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = clay.accent, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(8.dp))
                                                Text(line, style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                                            }
                                        }
                                    }
                                }
                            }

                            1 -> {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    ClayCard(elevated = true, accentGlow = clay.accent) {
                                        ClayTagBadge(text = "STEP 1 — ABOUT YOU", color = clay.accent)
                                        Spacer(Modifier.height(8.dp))
                                        Text("Tell NEXORA who it is serving", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                                        Spacer(Modifier.height(10.dp))
                                        OutlinedTextField(
                                            value = draft.preferredName,
                                            onValueChange = { draft = draft.copy(preferredName = it) },
                                            label = { Text("Preferred Display Name") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth().testTag("onb_name_input")
                                        )
                                        Spacer(Modifier.height(10.dp))
                                        Text("Age Range (Optional)", style = MaterialTheme.typography.labelMedium, color = clay.textMuted)
                                        Spacer(Modifier.height(6.dp))
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            listOf("Under 13", "13–17", "18–24", "25–34", "35+", "Skip").forEach { age ->
                                                val value = if (age == "Skip") "" else age
                                                ClayFilterChip(
                                                    selected = draft.ageRange == value,
                                                    onClick = { draft = draft.copy(ageRange = value) },
                                                    label = age
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(10.dp))
                                        Text("Current Education or Occupation Stage", style = MaterialTheme.typography.labelMedium, color = clay.textMuted)
                                        Spacer(Modifier.height(6.dp))
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            listOf(
                                                "Middle School",
                                                "High School",
                                                "College / University",
                                                "Developer / Engineer",
                                                "Creator / Designer",
                                                "Founder / Entrepreneur"
                                            ).forEach { stage ->
                                                ClayFilterChip(
                                                    selected = draft.educationStage == stage,
                                                    onClick = { draft = draft.copy(educationStage = stage) },
                                                    label = stage
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(10.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedTextField(
                                                value = draft.country,
                                                onValueChange = { draft = draft.copy(country = it) },
                                                label = { Text("Country") },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                            OutlinedTextField(
                                                value = draft.language,
                                                onValueChange = { draft = draft.copy(language = it) },
                                                label = { Text("Language") },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        OutlinedTextField(
                                            value = draft.timezone,
                                            onValueChange = { draft = draft.copy(timezone = it) },
                                            label = { Text("Time Zone") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Spacer(Modifier.height(10.dp))
                                        Text("General Daily Availability", style = MaterialTheme.typography.labelMedium, color = clay.textMuted)
                                        Spacer(Modifier.height(6.dp))
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            listOf("30–45 mins", "1–2 hours", "2–3 hours", "3+ hours").forEach { avail ->
                                                ClayFilterChip(
                                                    selected = draft.dailyAvailability == avail,
                                                    onClick = { draft = draft.copy(dailyAvailability = avail) },
                                                    label = avail
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            2 -> {
                                ClayCard(elevated = true, accentGlow = clay.coderTeal) {
                                    ClayTagBadge(text = "STEP 2 — YOUR INTERESTS", color = clay.coderTeal)
                                    Spacer(Modifier.height(8.dp))
                                    Text("Pick everything that excites your curiosity", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                                    Text("${draft.interests.size} selected", style = MaterialTheme.typography.labelSmall, color = clay.accent)
                                    Spacer(Modifier.height(10.dp))
                                    val allInterests = remember(draft.interests) {
                                        (MasterEngines.onboardingInterests() + draft.interests).distinct()
                                    }
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        allInterests.forEach { item ->
                                            val active = item in draft.interests
                                            ClayFilterChip(
                                                selected = active,
                                                onClick = {
                                                    val next = if (active) draft.interests - item else draft.interests + item
                                                    draft = draft.copy(interests = next)
                                                },
                                                label = item
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(12.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = customInterest,
                                            onValueChange = { customInterest = it },
                                            label = { Text("Custom interest") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        ClayPillButton(text = "+ Add", onClick = {
                                            val clean = customInterest.trim()
                                            if (clean.isNotEmpty() && clean !in draft.interests) {
                                                draft = draft.copy(interests = draft.interests + clean)
                                                customInterest = ""
                                            }
                                        })
                                    }
                                }
                            }

                            3 -> {
                                ClayCard(elevated = true, accentGlow = clay.accent) {
                                    ClayTagBadge(text = "STEP 3 — YOUR AMBITIONS", color = clay.accent)
                                    Spacer(Modifier.height(8.dp))
                                    Text("What are you building toward this year?", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                                    Text("${draft.ambitions.size} selected", style = MaterialTheme.typography.labelSmall, color = clay.accent)
                                    Spacer(Modifier.height(10.dp))
                                    val allAmbitions = remember(draft.ambitions) {
                                        (MasterEngines.onboardingAmbitions() + draft.ambitions).distinct()
                                    }
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        allAmbitions.forEach { item ->
                                            val active = item in draft.ambitions
                                            ClayFilterChip(
                                                selected = active,
                                                onClick = {
                                                    val next = if (active) draft.ambitions - item else draft.ambitions + item
                                                    draft = draft.copy(ambitions = next)
                                                },
                                                label = item
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(12.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = customAmbition,
                                            onValueChange = { customAmbition = it },
                                            label = { Text("Custom ambition") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        ClayPillButton(text = "+ Add", onClick = {
                                            val clean = customAmbition.trim()
                                            if (clean.isNotEmpty() && clean !in draft.ambitions) {
                                                draft = draft.copy(ambitions = draft.ambitions + clean)
                                                customAmbition = ""
                                            }
                                        })
                                    }
                                }
                            }

                            4 -> {
                                ClayCard(elevated = true, accentGlow = StatusSuccess) {
                                    ClayTagBadge(text = "STEP 4 — CALM SUPPORT", color = StatusSuccess)
                                    Spacer(Modifier.height(8.dp))
                                    Text("Where can NEXORA remove friction for you?", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                                    Text("Zero judgment — naming bottlenecks helps NEXORA keep your load sustainable.", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                                    Spacer(Modifier.height(10.dp))
                                    val allChallenges = remember(draft.challenges) {
                                        (MasterEngines.onboardingChallenges() + draft.challenges).distinct()
                                    }
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        allChallenges.forEach { item ->
                                            val active = item in draft.challenges
                                            ClayFilterChip(
                                                selected = active,
                                                onClick = {
                                                    val next = if (active) draft.challenges - item else draft.challenges + item
                                                    draft = draft.copy(challenges = next)
                                                },
                                                label = item
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(12.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = customChallenge,
                                            onValueChange = { customChallenge = it },
                                            label = { Text("Other challenge") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        ClayPillButton(text = "+ Add", onClick = {
                                            val clean = customChallenge.trim()
                                            if (clean.isNotEmpty() && clean !in draft.challenges) {
                                                draft = draft.copy(challenges = draft.challenges + clean)
                                                customChallenge = ""
                                            }
                                        })
                                    }
                                }
                            }

                            5 -> {
                                ClayCard(elevated = true, accentGlow = StatusInfo) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        ClayTagBadge(text = "STEP 5 — OPTIONAL ROUTINE", color = StatusInfo)
                                        TextButton(onClick = { step = 6 }) { Text("Skip Routine ->") }
                                    }
                                    Text("Protect sleep, hobbies & family time", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                                    Spacer(Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = draft.wakeTimeNote,
                                            onValueChange = { draft = draft.copy(wakeTimeNote = it) },
                                            label = { Text("Wake Time") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = draft.sleepTimeNote,
                                            onValueChange = { draft = draft.copy(sleepTimeNote = it) },
                                            label = { Text("Sleep Target") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = draft.schoolOrWorkHours,
                                        onValueChange = { draft = draft.copy(schoolOrWorkHours = it) },
                                        label = { Text("School / Work Hours") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = draft.studyWorkAvailability,
                                        onValueChange = { draft = draft.copy(studyWorkAvailability = it) },
                                        label = { Text("Best Deep Focus Window") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = draft.hobbiesTimeNote,
                                            onValueChange = { draft = draft.copy(hobbiesTimeNote = it) },
                                            label = { Text("Hobbies") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = draft.familyTimeNote,
                                            onValueChange = { draft = draft.copy(familyTimeNote = it) },
                                            label = { Text("Family Time") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = draft.breakFrequency,
                                        onValueChange = { draft = draft.copy(breakFrequency = it) },
                                        label = { Text("Preferred Break Frequency") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            6 -> {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    ClayCard(elevated = true, accentGlow = clay.metallicGold) {
                                        ClayTagBadge(text = "STEP 6 — LOOK & PREFERENCES", color = clay.metallicGold)
                                        Spacer(Modifier.height(8.dp))
                                        Text("Choose your live surface effect & planning rhythm", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                                        Spacer(Modifier.height(10.dp))

                                        Text("UI Surface Effect (Switches Live!)", style = MaterialTheme.typography.labelMedium, color = clay.textMuted)
                                        Spacer(Modifier.height(6.dp))
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            items(UiSurfaceStyle.entries) { style ->
                                                val selected = selectedSurface == style
                                                ClayCard(
                                                    onClick = {
                                                        selectedSurface = style
                                                        onPreviewSurfaceStyle(style)
                                                    },
                                                    accentGlow = if (selected) clay.accent else null,
                                                    modifier = Modifier.width(172.dp).testTag("onb_surface_${style.name}")
                                                ) {
                                                    ClayTagBadge(text = if (selected) "ACTIVE" else "EFFECT", color = if (selected) clay.accent else clay.textMuted)
                                                    Spacer(Modifier.height(6.dp))
                                                    Text(style.label, style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                                                    Text(style.tagline, style = MaterialTheme.typography.labelSmall, color = clay.textMuted, maxLines = 2)
                                                }
                                            }
                                        }

                                        Spacer(Modifier.height(12.dp))
                                        Text("Dashboard Detail Mode", style = MaterialTheme.typography.labelMedium, color = clay.textMuted)
                                        Spacer(Modifier.height(6.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            listOf("Minimal", "Detailed").forEach { mode ->
                                                ClayFilterChip(
                                                    selected = draft.dashboardDetailMode == mode,
                                                    onClick = { draft = draft.copy(dashboardDetailMode = mode) },
                                                    label = mode
                                                )
                                            }
                                        }

                                        Spacer(Modifier.height(10.dp))
                                        Text("Planning Style", style = MaterialTheme.typography.labelMedium, color = clay.textMuted)
                                        Spacer(Modifier.height(6.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            listOf("Simple", "Balanced", "Advanced").forEach { pStyle ->
                                                ClayFilterChip(
                                                    selected = draft.planningStyle == pStyle,
                                                    onClick = { draft = draft.copy(planningStyle = pStyle) },
                                                    label = pStyle
                                                )
                                            }
                                        }

                                        Spacer(Modifier.height(10.dp))
                                        Text("Accent Glow", style = MaterialTheme.typography.labelMedium, color = clay.textMuted)
                                        Spacer(Modifier.height(6.dp))
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            items(AccentPreset.entries) { preset ->
                                                val chosen = selectedAccent == preset
                                                Box(
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(preset.hex))
                                                        .border(if (chosen) 3.dp else 1.dp, if (chosen) clay.textPrimary else Color.Transparent, CircleShape)
                                                        .clickable { selectedAccent = preset }
                                                )
                                            }
                                        }

                                        Spacer(Modifier.height(10.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("Dark Command Theme", style = MaterialTheme.typography.bodyMedium, color = clay.textPrimary)
                                            Switch(checked = darkTheme, onCheckedChange = { darkTheme = it })
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("Gentle Notifications", style = MaterialTheme.typography.bodyMedium, color = clay.textPrimary)
                                            Switch(
                                                checked = draft.notificationsPreferred,
                                                onCheckedChange = { draft = draft.copy(notificationsPreferred = it) }
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("AI Personalization Suggestions", style = MaterialTheme.typography.bodyMedium, color = clay.textPrimary)
                                            Switch(
                                                checked = draft.aiSuggestionsEnabled,
                                                onCheckedChange = { draft = draft.copy(aiSuggestionsEnabled = it) }
                                            )
                                        }
                                    }
                                }
                            }

                            else -> {
                                val predictedFocus = remember(draft) { MasterEngines.determineProfileFocus(draft) }
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    ClayCard(elevated = true, accentGlow = clay.accent) {
                                        LuxuryCrownBadge(text = "STEP 7 — READY TO LAUNCH")
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = "Your Personal NEXORA Blueprint",
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = clay.textPrimary
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = "Commander: ${draft.preferredName.ifBlank { initialName }}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = clay.accent
                                        )
                                        Text(
                                            text = "Detected Focus Profile: ${predictedFocus.label}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = clay.textPrimary
                                        )
                                        Text(
                                            text = "Surface Style: ${selectedSurface.label} • ${draft.dashboardDetailMode} Mode • ${draft.planningStyle} Planning",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = clay.textMuted
                                        )
                                        Spacer(Modifier.height(10.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            ClayTagBadge(text = "${draft.interests.size} Interests", color = clay.coderTeal)
                                            ClayTagBadge(text = "${draft.ambitions.size} Ambitions", color = StatusSuccess)
                                            ClayTagBadge(text = "${draft.challenges.size} Supports", color = StatusInfo)
                                        }
                                        Spacer(Modifier.height(12.dp))
                                        Text(
                                            text = "We will tailor your Dashboard widgets, starter editable goals, calm habits, and daily blocks without adding any fake stats or scores.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = clay.textMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (step > 0) {
                        ClayPillButton(
                            text = "Back",
                            onClick = { step = (step - 1).coerceAtLeast(0) },
                            filled = false,
                            icon = { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            modifier = Modifier.weight(0.38f)
                        )
                    }
                    when (step) {
                        0 -> ClayPillButton(
                            text = "Begin 7-Step Personalization",
                            onClick = { step = 1 },
                            icon = { Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            modifier = Modifier.weight(1f).testTag("onb_start_btn")
                        )
                        in 1..6 -> ClayPillButton(
                            text = "Continue (Step $step/7)",
                            onClick = { step += 1 },
                            icon = { Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            modifier = Modifier.weight(0.62f).testTag("onb_next_btn")
                        )
                        else -> ClayPillButton(
                            text = "Generate My Personal NEXORA",
                            onClick = {
                                onComplete(draft, selectedAccent, selectedSurface, darkTheme)
                            },
                            icon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            modifier = Modifier.weight(0.62f).testTag("onb_generate_btn")
                        )
                    }
                }
            }
        }
    }
}
