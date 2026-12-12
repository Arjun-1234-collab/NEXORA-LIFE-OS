package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.MembershipPlan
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

@Composable
fun OwnerConsoleScreen(
    viewModel: NexoraViewModel
) {
    val clay = LocalNexoraClay.current
    if (!viewModel.isOwner) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp)
                .testTag("owner_access_denied"),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ClayCard(elevated = true, accentGlow = StatusDanger) {
                ClayTagBadge(text = "ACCESS RESTRICTED", color = StatusDanger)
                Spacer(Modifier.height(8.dp))
                Text("Owner Control Centre", style = MaterialTheme.typography.titleLarge, color = clay.textPrimary)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Only verified founder accounts (checked server-side in Firestore Security Rules via email_verified) can open this console.",
                    style = MaterialTheme.typography.bodySmall,
                    color = clay.textMuted
                )
            }
        }
        return
    }

    val platformConfig by viewModel.platformConfig.collectAsStateWithLifecycle()
    val directory by viewModel.userDirectory.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val isLoading by viewModel.directoryLoading.collectAsStateWithLifecycle()

    var subTab by remember { mutableIntStateOf(0) } // 0=Overview, 1=Users, 2=Config, 3=Audit
    var userSearch by remember { mutableStateOf("") }
    val dateFmt = remember { SimpleDateFormat("MMM d HH:mm", Locale.US) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("owner_console_screen"),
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
                    LuxuryCrownBadge(text = "FOUNDER OWNER CONTROL CENTRE")
                    Spacer(Modifier.height(4.dp))
                    Text("Platform Governance & Analytics", style = MaterialTheme.typography.headlineSmall, color = clay.textPrimary)
                    Text("Verified Founder: ${viewModel.userEmail.orEmpty()}", style = MaterialTheme.typography.labelSmall, color = clay.metallicGold)
                }
                IconButton(onClick = { viewModel.refreshOwnerConsole() }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh Owner Console", tint = clay.accent)
                }
            }
        }

        item {
            ClaySegmentedControl(
                options = listOf("Overview", "Users", "Config", "Audit"),
                selectedIndex = subTab,
                onSelect = { subTab = it }
            )
        }

        when (subTab) {
            0 -> {
                val totalUsers = directory.size
                val onboarded = directory.count { it.onboardingCompleted }
                val premiumOrTrial = directory.count { it.subscriptionPlan == "PREMIUM" || it.subscriptionPlan == "TRIAL" }
                val ownersCount = directory.count { it.role == "OWNER" }

                item {
                    ClayCard(elevated = true, accentGlow = clay.metallicGold) {
                        ClayTagBadge(text = "LIVE SAAS METRICS", color = clay.metallicGold)
                        Spacer(Modifier.height(8.dp))
                        Text("Registered Directory Accounts: $totalUsers", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        Text("Completed 7-Step Onboarding: $onboarded / $totalUsers", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                        Text("Active Premium / Trial: $premiumOrTrial • Verified Founders: $ownersCount", style = MaterialTheme.typography.bodySmall, color = StatusSuccess)
                        if (isLoading) {
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
                item {
                    ClayCard(accentGlow = StatusInfo) {
                        Text("System Health & Security Rules", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        Spacer(Modifier.height(6.dp))
                        Text("• User Workspace Entries: Zero-trust per-UID isolation (Owners cannot browse users' private entries).", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                        Text("• Founder Allowlist: Server-enforced in Firestore rules with email_verified == true.", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                        Text("• Maintenance Mode: ${if (platformConfig.maintenanceMode) "ON" else "OFF"} • Free Surface Effects: ${if (platformConfig.enableCustomSurfaceEffectsForFree) "ENABLED" else "PREMIUM ONLY"}", style = MaterialTheme.typography.bodySmall, color = clay.accent)
                    }
                }
            }

            1 -> {
                item {
                    OutlinedTextField(
                        value = userSearch,
                        onValueChange = { userSearch = it },
                        placeholder = { Text("Search user name, UID, focus, or plan...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                val q = userSearch.trim().lowercase()
                val shown = directory.filter {
                    q.isEmpty() || it.displayName.lowercase().contains(q) ||
                        it.userId.lowercase().contains(q) ||
                        it.subscriptionPlan.lowercase().contains(q) ||
                        it.focusArea.lowercase().contains(q)
                }
                if (shown.isEmpty()) {
                    item {
                        ClayCard {
                            Text(
                                if (isLoading) "Loading user directory..." else "No matching user accounts in directory.",
                                style = MaterialTheme.typography.bodySmall,
                                color = clay.textMuted
                            )
                        }
                    }
                } else {
                    items(shown, key = { it.userId }) { user ->
                        ClayCard(accentGlow = if (user.role == "OWNER") clay.metallicGold else clay.accent) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(user.displayName.ifBlank { "Member" }, style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                                    Text("UID: ${user.userId.take(12)}… • Focus: ${user.focusArea} • Look: ${user.surfaceStyle}", style = MaterialTheme.typography.labelSmall, color = clay.textMuted)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ClayTagBadge(text = user.role, color = if (user.role == "OWNER") clay.metallicGold else StatusInfo)
                                    ClayTagBadge(text = user.subscriptionPlan, color = StatusSuccess)
                                }
                            }
                            if (user.role != "OWNER") {
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ClayPillButton(
                                        text = "Grant Premium",
                                        onClick = { viewModel.ownerSetUserPlan(user.userId, MembershipPlan.PREMIUM, grantOverride = true) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    ClayPillButton(
                                        text = "Trial",
                                        onClick = { viewModel.ownerSetUserPlan(user.userId, MembershipPlan.TRIAL, grantOverride = true) },
                                        filled = false,
                                        modifier = Modifier.weight(0.7f)
                                    )
                                    ClayPillButton(
                                        text = "Free",
                                        onClick = { viewModel.ownerSetUserPlan(user.userId, MembershipPlan.FREE, grantOverride = false) },
                                        filled = false,
                                        modifier = Modifier.weight(0.7f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                item(key = "cfg_${platformConfig.updatedByEmail}_${platformConfig.maintenanceMode}") {
                    var title by remember(platformConfig.announcementTitle) { mutableStateOf(platformConfig.announcementTitle) }
                    var msg by remember(platformConfig.announcementMessage) { mutableStateOf(platformConfig.announcementMessage) }
                    var maint by remember(platformConfig.maintenanceMode) { mutableStateOf(platformConfig.maintenanceMode) }
                    var maintBanner by remember(platformConfig.maintenanceBanner) { mutableStateOf(platformConfig.maintenanceBanner) }
                    var monthly by remember(platformConfig.premiumMonthlyPriceDisplay) { mutableStateOf(platformConfig.premiumMonthlyPriceDisplay) }
                    var yearly by remember(platformConfig.premiumYearlyPriceDisplay) { mutableStateOf(platformConfig.premiumYearlyPriceDisplay) }
                    var aiLimit by remember(platformConfig.aiFreeDailyPromptLimit) { mutableStateOf(platformConfig.aiFreeDailyPromptLimit.toString()) }
                    var allowTrials by remember(platformConfig.allowSandboxTrials) { mutableStateOf(platformConfig.allowSandboxTrials) }
                    var freeEffects by remember(platformConfig.enableCustomSurfaceEffectsForFree) { mutableStateOf(platformConfig.enableCustomSurfaceEffectsForFree) }

                    ClayCard(elevated = true, accentGlow = clay.metallicGold) {
                        Text("Global Announcements & Feature Flags", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Announcement Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(value = msg, onValueChange = { msg = it }, label = { Text("Announcement Message") }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Maintenance Banner Active", style = MaterialTheme.typography.bodyMedium, color = StatusWarning)
                            Switch(checked = maint, onCheckedChange = { maint = it })
                        }
                        if (maint) {
                            OutlinedTextField(value = maintBanner, onValueChange = { maintBanner = it }, label = { Text("Maintenance Banner Text") }, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(6.dp))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = monthly, onValueChange = { monthly = it }, label = { Text("Monthly Display") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = yearly, onValueChange = { yearly = it }, label = { Text("Yearly Display") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = aiLimit,
                            onValueChange = { aiLimit = it.filter { c -> c.isDigit() } },
                            label = { Text("Free AI Daily Prompt Limit") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Allow Sandbox 14-Day Trials", style = MaterialTheme.typography.bodySmall, color = clay.textPrimary)
                            Switch(checked = allowTrials, onCheckedChange = { allowTrials = it })
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Enable All 5 Morphism Looks for Free Users", style = MaterialTheme.typography.bodySmall, color = clay.textPrimary)
                            Switch(checked = freeEffects, onCheckedChange = { freeEffects = it })
                        }
                        Spacer(Modifier.height(10.dp))
                        ClayPillButton(
                            text = "Publish Platform Config",
                            onClick = {
                                viewModel.savePlatformConfig(
                                    platformConfig.copy(
                                        announcementTitle = title.trim(),
                                        announcementMessage = msg.trim(),
                                        maintenanceMode = maint,
                                        maintenanceBanner = maintBanner.trim(),
                                        premiumMonthlyPriceDisplay = monthly.trim().ifEmpty { "$7 / mo (Sandbox)" },
                                        premiumYearlyPriceDisplay = yearly.trim().ifEmpty { "$59 / yr (Sandbox)" },
                                        aiFreeDailyPromptLimit = (aiLimit.toIntOrNull() ?: 15).coerceIn(0, 1000),
                                        allowSandboxTrials = allowTrials,
                                        enableCustomSurfaceEffectsForFree = freeEffects
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth().testTag("save_platform_config_btn")
                        )
                    }
                }
            }

            else -> {
                if (auditLogs.isEmpty()) {
                    item {
                        ClayCard {
                            Text("No admin audit log entries recorded yet.", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                        }
                    }
                } else {
                    items(auditLogs, key = { it.id }) { log ->
                        ClayCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ClayTagBadge(text = log.action, color = clay.metallicGold)
                                if (log.createdAtMillis > 0L) {
                                    Text(dateFmt.format(Date(log.createdAtMillis)), style = MaterialTheme.typography.labelSmall, color = clay.textMuted)
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(log.details, style = MaterialTheme.typography.bodySmall, color = clay.textPrimary)
                            Text("By ${log.actorEmail} -> ${log.targetId}", style = MaterialTheme.typography.labelSmall, color = clay.textMuted)
                        }
                    }
                }
            }
        }
    }
}
