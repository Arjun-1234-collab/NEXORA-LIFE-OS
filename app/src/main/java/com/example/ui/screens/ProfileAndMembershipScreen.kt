package com.example.ui.screens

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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.FounderAccess
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.LocalNexoraClay
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.viewmodel.NexoraViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileAndMembershipScreen(
    state: NexoraState,
    viewModel: NexoraViewModel,
    initialTab: Int = 0, // 0 = About Me & Look, 1 = Membership & Billing
    onNavigate: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val clay = LocalNexoraClay.current
    val platformConfig by viewModel.platformConfig.collectAsStateWithLifecycle()
    val hasPremium by viewModel.hasPremiumAccess.collectAsStateWithLifecycle()
    val cloudSyncStatus by viewModel.cloudSyncStatus.collectAsStateWithLifecycle()
    var tab by remember(initialTab) { mutableIntStateOf(initialTab) }

    var confirmDeletePrivacy by remember { mutableStateOf(false) }
    var confirmDeleteAccount by remember { mutableStateOf(false) }
    var accountDeleteError by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("profile_membership_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = if (tab == 0) "About Me & Morphism Studio" else "Membership & Billing",
                style = MaterialTheme.typography.headlineSmall,
                color = clay.textPrimary
            )
            Text(
                text = "Personal identity, instant surface effects, AI privacy & compressed Google Cloud storage.",
                style = MaterialTheme.typography.bodySmall,
                color = clay.textMuted
            )
        }

        item {
            ClaySegmentedControl(
                options = listOf("About Me & Look", "Membership"),
                selectedIndex = tab,
                onSelect = { tab = it }
            )
        }

        if (tab == 0) {
            // Instant 5-Style Morphism Surface Effect Studio
            item {
                ClayCard(elevated = true, accentGlow = clay.coderTeal) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            LuxuryCrownBadge(text = "5-STYLE LIVE MORPHISM STUDIO")
                            Spacer(Modifier.height(4.dp))
                            Text("Tap any look to morph instantly", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        }
                        ClayTagBadge(text = state.settings.surfaceStyle.label, color = clay.accent)
                    }
                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(UiSurfaceStyle.entries) { style ->
                            val selected = state.settings.surfaceStyle == style
                            val unlocked = FounderAccess.canUseSurfaceStyle(style, state, viewModel.isOwner, platformConfig)
                            ClayCard(
                                onClick = { viewModel.updateSurfaceStyle(style) },
                                elevated = selected,
                                accentGlow = if (selected) clay.accent else null,
                                modifier = Modifier
                                    .width(182.dp)
                                    .testTag("surface_card_${style.name}")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ClayTagBadge(
                                        text = when {
                                            selected -> "ACTIVE"
                                            unlocked -> "INSTANT"
                                            else -> "PREMIUM"
                                        },
                                        color = if (selected) clay.accent else if (unlocked) StatusSuccess else clay.metallicGold
                                    )
                                    if (selected) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = clay.accent, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(style.label, style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                                Text(style.tagline, style = MaterialTheme.typography.labelSmall, color = clay.textMuted, maxLines = 2)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Dark Command Mode", style = MaterialTheme.typography.bodyMedium, color = clay.textPrimary)
                        Switch(
                            checked = state.settings.darkTheme,
                            onCheckedChange = { dark -> viewModel.updateSettings { it.copy(darkTheme = dark) } }
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("Accent Glow", style = MaterialTheme.typography.labelMedium, color = clay.textMuted)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(AccentPreset.entries) { preset ->
                            val chosen = state.settings.accentPreset == preset
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color(preset.hex))
                                    .border(if (chosen) 3.dp else 1.dp, if (chosen) clay.textPrimary else Color.Transparent, CircleShape)
                                    .clickable { viewModel.updateSettings { it.copy(accentPreset = preset) } }
                            )
                        }
                    }
                }
            }

            // Personal Identity & Profile Editor
            item {
                var name by remember(state.userProfile.preferredName, state.settings.userName) {
                    mutableStateOf(state.userProfile.preferredName.ifBlank { state.settings.userName })
                }
                var stage by remember(state.userProfile.educationStage) { mutableStateOf(state.userProfile.educationStage) }
                var country by remember(state.userProfile.country) { mutableStateOf(state.userProfile.country) }
                var avail by remember(state.userProfile.dailyAvailability) { mutableStateOf(state.userProfile.dailyAvailability) }

                ClayCard(elevated = true, accentGlow = clay.accent) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("About Me", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                            Text(
                                text = viewModel.userEmail ?: "Signed in with Google",
                                style = MaterialTheme.typography.labelSmall,
                                color = clay.textMuted
                            )
                        }
                        ClayTagBadge(text = state.userProfile.recommendedFocus.label, color = clay.accent)
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Display Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = stage, onValueChange = { stage = it }, label = { Text("Stage / Role") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = country, onValueChange = { country = it }, label = { Text("Country") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = avail, onValueChange = { avail = it }, label = { Text("Daily Availability") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    if (state.userProfile.interests.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            state.userProfile.interests.take(8).forEach { tag ->
                                ClayTagBadge(text = tag, color = clay.coderTeal)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ClayPillButton(
                            text = "Save Profile",
                            onClick = {
                                viewModel.updateProfileDetails(
                                    state.userProfile.copy(
                                        preferredName = name,
                                        educationStage = stage,
                                        country = country,
                                        dailyAvailability = avail
                                    )
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                        ClayPillButton(
                            text = "Re-run 7-Step Wizard",
                            onClick = { viewModel.reopenOnboarding() },
                            filled = false,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // About NEXORA & Founder + Internal In-App Links
            item {
                ClayCard(elevated = true, accentGlow = clay.metallicGold) {
                    LuxuryCrownBadge(text = "ABOUT NEXORA & FOUNDER")
                    Spacer(Modifier.height(8.dp))
                    Text("NEXORA LIFE OS 2.0", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                    Text("Created by Arjun Upadhyay — Plan Your Life. Build Your Future.", style = MaterialTheme.typography.labelMedium, color = clay.metallicGold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "One calm, zero-leakage personal operating system designed for students, programmers, creators, and lifelong builders. Your notes, compressed cloud backups, and goals remain strictly isolated to your Google account.",
                        style = MaterialTheme.typography.bodySmall,
                        color = clay.textMuted
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("In-App NEXORA Portals (Zero Browser Needed):", style = MaterialTheme.typography.labelMedium, color = clay.textPrimary)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item { ClayPillButton(text = "Command Hub", onClick = { onNavigate("more") }) }
                        item { ClayPillButton(text = "88 Offline Guides", onClick = { onNavigate("resources") }, filled = false) }
                        item { ClayPillButton(text = "Code & Zen Lab", onClick = { onNavigate("code_lab") }, filled = false) }
                        item { ClayPillButton(text = "Settings & Exports", onClick = { onNavigate("settings") }, filled = false) }
                        if (viewModel.isOwner) {
                            item { ClayPillButton(text = "Owner Console", onClick = { onNavigate("owner_console") }, accentOverride = clay.metallicGold) }
                        }
                    }
                }
            }

            // AI Privacy & Personalization Controls
            item {
                val p = state.aiPrivacy
                ClayCard(elevated = true, accentGlow = StatusInfo) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            ClayTagBadge(text = "AI PRIVACY & TRANSPARENCY", color = StatusInfo)
                            Spacer(Modifier.height(4.dp))
                            Text("Control what Gemini AI Co-Pilot sees", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        }
                        Switch(
                            checked = p.aiPersonalizationEnabled,
                            onCheckedChange = { enabled -> viewModel.updateAiPrivacy { it.copy(aiPersonalizationEnabled = enabled) } }
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    PrivacyToggleRow("Share Goals with AI", p.shareGoalsWithAi, enabled = p.aiPersonalizationEnabled) { v ->
                        viewModel.updateAiPrivacy { it.copy(shareGoalsWithAi = v) }
                    }
                    PrivacyToggleRow("Share Projects & Subsystems", p.shareProjectsWithAi, enabled = p.aiPersonalizationEnabled) { v ->
                        viewModel.updateAiPrivacy { it.copy(shareProjectsWithAi = v) }
                    }
                    PrivacyToggleRow("Share Routine & Availability", p.shareRoutineWithAi, enabled = p.aiPersonalizationEnabled) { v ->
                        viewModel.updateAiPrivacy { it.copy(shareRoutineWithAi = v) }
                    }
                    PrivacyToggleRow("Share Interests & Focus Profile", p.shareInterestsWithAi, enabled = p.aiPersonalizationEnabled) { v ->
                        viewModel.updateAiPrivacy { it.copy(shareInterestsWithAi = v) }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { confirmDeletePrivacy = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusWarning),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Clear AI Personalization Data")
                    }
                }
            }

            // Compressed Cloud Backup & Self-Service Account Deletion
            item {
                ClayCard(elevated = true, accentGlow = StatusSuccess) {
                    ClayTagBadge(text = "GZIP ULTRA-COMPRESSED CLOUD SYNC", color = StatusSuccess)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (state.lastCompressedBytes > 0) {
                            "Raw: ${state.lastCompressedRawBytes} B  ->  Compressed: ${state.lastCompressedBytes} B (${state.lastCompressedSavedPercent}% space saved)"
                        } else {
                            "Compact GZIP + Base64 snapshots automatically minimize cloud footprint."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = clay.textPrimary
                    )
                    Text("Status: $cloudSyncStatus", style = MaterialTheme.typography.labelSmall, color = clay.textMuted)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ClayPillButton(
                            text = "Save Snapshot",
                            onClick = { viewModel.saveSnapshotToCloudNow() },
                            modifier = Modifier.weight(1f)
                        )
                        ClayPillButton(
                            text = "Restore Cloud",
                            onClick = { viewModel.restoreCompressedCloudBackup() },
                            filled = false,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { confirmDeleteAccount = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusDanger),
                        modifier = Modifier.fillMaxWidth().testTag("delete_my_account_btn")
                    ) {
                        Text("Delete My Account & Cloud Data")
                    }
                }
            }
        } else {
            // MEMBERSHIP & BILLING TAB
            if (viewModel.isOwner) {
                item {
                    ClayCard(elevated = true, accentGlow = clay.metallicGold) {
                        LuxuryCrownBadge(text = "FOUNDER OWNER — ALL PREMIUM ACCESS UNLOCKED")
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Verified Founder Account Active",
                            style = MaterialTheme.typography.titleMedium,
                            color = clay.textPrimary
                        )
                        Text(
                            text = "Signed in as ${viewModel.userEmail}. All Nexora Premium features, all 5 surface effects, and the Owner Control Centre are unlocked server-side with zero billing restrictions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = clay.textMuted
                        )
                        Spacer(Modifier.height(10.dp))
                        ClayPillButton(
                            text = "Open Owner Control Centre",
                            onClick = { onNavigate("owner_console") },
                            accentOverride = clay.metallicGold,
                            icon = { Icon(Icons.Default.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            modifier = Modifier.fillMaxWidth().testTag("open_owner_console_btn")
                        )
                    }
                }
            }

            item {
                val effectivePlan = FounderAccess.effectivePlan(state, viewModel.isOwner)
                val dateFmt = remember { SimpleDateFormat("MMM d, yyyy", Locale.US) }
                var billingCycle by remember { mutableStateOf(state.subscription.billingCycle.ifBlank { "Monthly" }) }
                var parentApproved by remember(state.subscription.parentApprovalConfirmed) {
                    mutableStateOf(state.subscription.parentApprovalConfirmed)
                }

                ClayCard(elevated = true, accentGlow = if (hasPremium) clay.metallicGold else clay.accent) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Current Plan", style = MaterialTheme.typography.labelSmall, color = clay.textMuted)
                            Text(effectivePlan.label, style = MaterialTheme.typography.headlineSmall, color = clay.textPrimary)
                        }
                        ClayTagBadge(
                            text = if (hasPremium) "PREMIUM ACTIVE" else "FREE TIER",
                            color = if (hasPremium) clay.metallicGold else clay.accent
                        )
                    }
                    if (!viewModel.isOwner && state.subscription.trialEndsEpochMillis > 0L && effectivePlan == MembershipPlan.TRIAL) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Trial valid until ${dateFmt.format(Date(state.subscription.trialEndsEpochMillis))}",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusSuccess
                        )
                    }
                    if (!viewModel.isOwner && state.subscription.renewsEpochMillis > 0L && effectivePlan == MembershipPlan.PREMIUM) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${state.subscription.billingCycle} Sandbox period active until ${dateFmt.format(Date(state.subscription.renewsEpochMillis))}",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusSuccess
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    ClayCard(accentGlow = StatusInfo) {
                        ClayTagBadge(text = "SANDBOX / TEST MODE (NO REAL PAYMENT CHARGED)", color = StatusInfo)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "All upgrades below run in Sandbox simulation mode with zero real billing or card storage. Live commercial billing requires a verified server webhook.",
                            style = MaterialTheme.typography.bodySmall,
                            color = clay.textMuted
                        )
                    }

                    if (!viewModel.isOwner) {
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ClayFilterChip(
                                selected = billingCycle == "Monthly",
                                onClick = { billingCycle = "Monthly" },
                                label = "Monthly • ${platformConfig.premiumMonthlyPriceDisplay}"
                            )
                            ClayFilterChip(
                                selected = billingCycle == "Yearly",
                                onClick = { billingCycle = "Yearly" },
                                label = "Yearly • ${platformConfig.premiumYearlyPriceDisplay}"
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(checked = parentApproved, onCheckedChange = { parentApproved = it })
                            Text(
                                text = "Parent/guardian or account holder sandbox confirmation",
                                style = MaterialTheme.typography.bodySmall,
                                color = clay.textPrimary
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ClayPillButton(
                                text = "14-Day Sandbox Trial",
                                onClick = { viewModel.startSandboxTrial() },
                                filled = false,
                                modifier = Modifier.weight(1f).testTag("sandbox_trial_btn")
                            )
                            ClayPillButton(
                                text = "Activate Sandbox Premium",
                                onClick = { viewModel.upgradeSandboxPremium(billingCycle, parentApproved) },
                                modifier = Modifier.weight(1f).testTag("sandbox_upgrade_btn")
                            )
                        }
                        if (effectivePlan == MembershipPlan.PREMIUM || effectivePlan == MembershipPlan.TRIAL) {
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { viewModel.cancelSandboxSubscription() },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusWarning),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Cancel Sandbox Membership")
                            }
                        }
                    }
                }
            }

            item {
                ClayCard {
                    Text("Free Core vs Nexora Premium", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                    Spacer(Modifier.height(8.dp))
                    Text("Free Core (${platformConfig.aiFreeDailyPromptLimit} AI prompts/day)", style = MaterialTheme.typography.titleSmall, color = clay.accent)
                    Text("• Full calendar, tasks, Class 7 Study Command, compressed cloud sync & 88 offline guides", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                    Spacer(Modifier.height(8.dp))
                    Text("Nexora Premium (Sandbox Preview)", style = MaterialTheme.typography.titleSmall, color = clay.metallicGold)
                    Text("• Unlimited daily AI sessions, full multi-horizon Inventor/Codex analytics & priority new themes", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                }
            }

            item {
                ClayCard {
                    Text("Sandbox Billing History", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                    Spacer(Modifier.height(6.dp))
                    if (state.billingHistory.isEmpty()) {
                        Text("No sandbox billing events recorded yet.", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                    } else {
                        state.billingHistory.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.bodyMedium, color = clay.textPrimary)
                                    Text("${item.date} • ${item.modeLabel}", style = MaterialTheme.typography.labelSmall, color = clay.textMuted)
                                }
                                ClayTagBadge(text = item.amountDisplay, color = StatusInfo)
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmDeletePrivacy) {
        ClayGlassDialog(
            onDismissRequest = { confirmDeletePrivacy = false },
            title = { Text("Clear AI Personalization Data?") },
            text = { Text("This removes your saved interests, ambitions, challenges, and routine notes from AI prompt context and disables AI personalization.") },
            confirmButton = {
                ClayPillButton(
                    text = "Clear Data",
                    onClick = {
                        viewModel.deleteAiPersonalizationData()
                        confirmDeletePrivacy = false
                    },
                    accentOverride = StatusWarning
                )
            },
            dismissButton = { TextButton(onClick = { confirmDeletePrivacy = false }) { Text("Cancel") } }
        )
    }

    if (confirmDeleteAccount) {
        ClayGlassDialog(
            onDismissRequest = { confirmDeleteAccount = false },
            title = { Text("Delete Account & All Cloud Data?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("This permanently deletes your Firestore profile, entries, compressed backups, and Firebase account. This cannot be undone.")
                    accountDeleteError?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = StatusDanger)
                    }
                }
            },
            confirmButton = {
                ClayPillButton(
                    text = "Delete Forever",
                    onClick = {
                        viewModel.deleteOwnAccount(
                            onDeleted = {
                                confirmDeleteAccount = false
                                onSignOut()
                            },
                            onError = { err -> accountDeleteError = err }
                        )
                    },
                    accentOverride = StatusDanger
                )
            },
            dismissButton = { TextButton(onClick = { confirmDeleteAccount = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun PrivacyToggleRow(
    title: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val clay = LocalNexoraClay.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall,
            color = if (enabled) clay.textPrimary else clay.textMuted
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}
