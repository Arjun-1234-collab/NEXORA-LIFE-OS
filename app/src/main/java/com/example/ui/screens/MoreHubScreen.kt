package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.StarterGuidesCatalog
import com.example.model.NexoraState
import com.example.model.PlatformConfig
import com.example.ui.components.*
import com.example.ui.theme.LocalNexoraClay
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess

data class HubDestination(
    val route: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val icon: ImageVector,
    val group: String
)

@Composable
fun MoreHubScreen(
    state: NexoraState,
    onNavigate: (String) -> Unit,
    isOwner: Boolean = false,
    platformConfig: PlatformConfig = PlatformConfig()
) {
    val clay = LocalNexoraClay.current
    var search by remember { mutableStateOf("") }
    var selectedGroup by remember { mutableStateOf<String?>(null) }

    val groups = listOf(
        "Profile, Membership & System",
        "Command, Focus & AI",
        "Study & Polymath Mastery",
        "Builders & Creators",
        "Mind, Balance & Wealth"
    )

    val allItems = remember(state, isOwner, platformConfig) {
        buildList {
            if (isOwner) {
                add(
                    HubDestination(
                        "owner_console",
                        "OWNER CONTROL CENTRE",
                        "User directory, subscription overrides, feature flags & audit logs",
                        "OWNER ONLY",
                        Icons.Default.AdminPanelSettings,
                        "Profile, Membership & System"
                    )
                )
            }
            add(HubDestination("about_me", "About Me & Morphism Studio", "Profile, 5 instant looks, AI privacy & compressed backups", state.settings.surfaceStyle.label, Icons.Default.AutoFixHigh, "Profile, Membership & System"))
            add(HubDestination("membership", "Membership & Billing", "Free vs Premium comparison, trials & sandbox billing log", if (isOwner) "OWNER UNLOCKED" else state.subscription.effectivePlan().label, Icons.Default.WorkspacePremium, "Profile, Membership & System"))
            add(HubDestination("settings", "Settings & Cloud Sync", "Google Account, timers, exports (.JSON/.CSV/.ICS) & resets", "${state.lastCompressedSavedPercent}% compact", Icons.Default.Settings, "Profile, Membership & System"))
            add(HubDestination("reviews", "Weekly Review Engine", "Real telemetry metrics, 5 prompts & export reports", "${state.reviews.size} saved", Icons.Default.RateReview, "Profile, Membership & System"))

            add(HubDestination("ai", "Nexora AI Studio", "Multi-turn Gemini co-pilot, Deep/Fast & 1-tap actions", "Gemini Live", Icons.Default.AutoAwesome, "Command, Focus & AI"))
            add(HubDestination("focus", "Focus & Distraction Lab", "Custom Pomodoro, ambient mode & Distraction Notebook", "${state.pomodoroSessions.size} sessions", Icons.Default.Timer, "Command, Focus & AI"))
            add(HubDestination("focus_analytics", "Deep Focus Analytics", "Telemetry charts & 90m ultradian waves", "${state.pomodoroSessions.size} sprints", Icons.Default.Insights, "Command, Focus & AI"))
            add(HubDestination("goals", "Long-Term Goals", "Milestones, sliders & gentle weekly check-ins", "${state.goals.size} active", Icons.Default.Flag, "Command, Focus & AI"))

            add(HubDestination("academics", "Class 7 Study Command", "Syllabus %, 1-1-3-7-30 revision, 7-step timer & Error Archive", "${state.chapters.size} chapters", Icons.Default.School, "Study & Polymath Mastery"))
            add(HubDestination("iit_roadmap", "IIT Bombay Roadmap", "Balanced Class 7–12 milestones, skills & reflection", "${state.iitRoadmap.size} stages", Icons.Default.TrackChanges, "Study & Polymath Mastery"))
            add(HubDestination("feynman", "Feynman Teach-Back", "4-step clarity audit, mental models & gap checks", "${state.feynmanNotes.size} audits", Icons.Default.Psychology, "Study & Polymath Mastery"))
            add(HubDestination("knowledge_vault", "Knowledge Vault", "Tagged study, Linux, coding & research notes", "${state.knowledgeNotes.size} notes", Icons.AutoMirrored.Filled.LibraryBooks, "Study & Polymath Mastery"))
            add(HubDestination("resources", "Library & Official Sites", "${state.resources.size} offline guides + ${StarterGuidesCatalog.officialWebLinks().size} verified portals", "${state.resources.size + StarterGuidesCatalog.officialWebLinks().size} links", Icons.Default.Bookmarks, "Study & Polymath Mastery"))
            add(HubDestination("vault", "3D Flashcards", "Active-recall flip decks & quick notes", "${state.flashcards.size} cards", Icons.Default.Style, "Study & Polymath Mastery"))
            add(HubDestination("codex", "Space-Time Codex", "Relativity, rocket delta-v & constants lab", "Physics Lab", Icons.Default.Explore, "Study & Polymath Mastery"))
            add(HubDestination("arena", "Quantum IQ Arena", "Timed speed-math blitz, Bayes logic & memory", "${state.arenaStats.xp} XP", Icons.Default.Bolt, "Study & Polymath Mastery"))

            add(HubDestination("subsystems", "NEXORA Tech Lab", "NEXORA OS, AI, Robotics, Mobility & Smart Systems", "${state.subsystems.size} divisions", Icons.Default.Memory, "Builders & Creators"))
            add(HubDestination("code_lab", "Code & Zen Lab", "Fluid wave desk, animated DSA, snippet vault & ship log", "${state.codeSnippets.size} snippets", Icons.Default.Code, "Builders & Creators"))
            add(HubDestination("inventor", "Inventor Vault", "First principles, 5-step lab & Fermi calculator", "${state.inventions.size} blueprints", Icons.Default.RocketLaunch, "Builders & Creators"))
            add(HubDestination("idea_incubator", "Idea Incubator", "Capture ideas & convert straight to Projects/Goals", "${state.ideas.size} ideas", Icons.Default.Lightbulb, "Builders & Creators"))
            add(HubDestination("skill_tree", "Skill Tree & Mastery", "15 core skills from Beginner to Advanced", "${state.skills.size} skills", Icons.Default.AccountTree, "Builders & Creators"))
            add(HubDestination("floppy", "Floppy Pixels Studio", "Retro Tech. Future Thinking. — 9-stage video desk", "${state.floppyEpisodes.size} episodes", Icons.Default.Videocam, "Builders & Creators"))
            add(HubDestination("impact", "ImpactOS Studio", "Learn. Act. Impact. — roadmap, backlog & datasets", "${state.impactDataSources.size} sources", Icons.Default.Public, "Builders & Creators"))
            add(HubDestination("leadership", "Comm & Leadership", "Skills confidence, presentations & reading log", "${state.commSkills.size} skills", Icons.Default.RecordVoiceOver, "Builders & Creators"))

            add(HubDestination("sanctuary", "Stress Sanctuary", "Breathing orb, grounding & calm check-ins", "${state.stressCheckIns.size} resets", Icons.Default.Spa, "Mind, Balance & Wealth"))
            add(HubDestination("habits", "Habit & Streak Matrix", "7-day crystal dots & daily keystone rituals", "${state.habits.size} habits", Icons.Default.Whatshot, "Mind, Balance & Wealth"))
            add(HubDestination("wellbeing", "Life Balance Centre", "Non-competitive sleep, outdoor, hobbies & family care", "${state.lifeBalanceLogs.size} logs", Icons.Default.Favorite, "Mind, Balance & Wealth"))
            add(HubDestination("personal", "Personal Life", "Family, friends, hobbies & travel moments", "${state.personalLifeItems.size} items", Icons.Default.Diversity3, "Mind, Balance & Wealth"))
            add(HubDestination("achievements", "Achievement Museum", "Projects, school wins, certificates & photos", "${state.achievements.size} wins", Icons.Default.EmojiEvents, "Mind, Balance & Wealth"))
            add(HubDestination("empire", "Empire & Legacy", "10-year moonshots, compounding & 10-10-10 matrix", "${state.moonshots.size} horizons", Icons.Default.Timeline, "Mind, Balance & Wealth"))
            add(HubDestination("budget", "Budget Simulator", "Needs, wants, savings & sharing allocation", "${state.budgetEntries.size} entries", Icons.Default.AccountBalanceWallet, "Mind, Balance & Wealth"))
            add(HubDestination("financial_lab", "Financial Literacy Lab", "Educational interest, profit, vocab & scam safety", "Edu Lab", Icons.Default.Savings, "Mind, Balance & Wealth"))
        }
    }

    val q = search.trim().lowercase()
    val filtered = remember(allItems, q, selectedGroup) {
        allItems.filter { dest ->
            (selectedGroup == null || dest.group == selectedGroup) &&
                (q.isEmpty() || dest.title.lowercase().contains(q) || dest.subtitle.lowercase().contains(q) || dest.group.lowercase().contains(q))
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("more_hub_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ClayCard(elevated = true, accentGlow = if (isOwner) clay.metallicGold else clay.accent) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        LuxuryCrownBadge(text = "NEXORA COMMAND HUB")
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Organized Life OS Modules",
                            style = MaterialTheme.typography.headlineSmall,
                            color = clay.textPrimary
                        )
                        Text(
                            text = "Look: ${state.settings.surfaceStyle.label} • Focus: ${state.userProfile.recommendedFocus.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = clay.textMuted
                        )
                    }
                    ClayTagBadge(
                        text = if (isOwner) "OWNER" else state.subscription.effectivePlan().label,
                        color = if (isOwner) clay.metallicGold else StatusSuccess
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ClayPillButton(
                        text = "About Me & Looks",
                        onClick = { onNavigate("about_me") },
                        modifier = Modifier.weight(1f)
                    )
                    ClayPillButton(
                        text = "Membership",
                        onClick = { onNavigate("membership") },
                        filled = false,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (isOwner) {
                    Spacer(Modifier.height(8.dp))
                    ClayPillButton(
                        text = "Open OWNER CONTROL CENTRE",
                        onClick = { onNavigate("owner_console") },
                        accentOverride = clay.metallicGold,
                        icon = { Icon(Icons.Default.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.fillMaxWidth().testTag("hub_owner_console")
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search any hub module, study tool, or lab...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("hub_search_input")
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    ClayFilterChip(
                        selected = selectedGroup == null,
                        onClick = { selectedGroup = null },
                        label = "All (${allItems.size})"
                    )
                }
                items(groups) { grp ->
                    ClayFilterChip(
                        selected = selectedGroup == grp,
                        onClick = { selectedGroup = if (selectedGroup == grp) null else grp },
                        label = grp.substringBefore(",")
                    )
                }
            }
        }

        groups.forEach { grp ->
            val groupItems = filtered.filter { it.group == grp }
            if (groupItems.isNotEmpty()) {
                item(key = "hdr_$grp") {
                    Text(
                        text = grp.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = clay.accent,
                        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                    )
                }
                val rows = groupItems.chunked(2)
                items(rows, key = { pair -> pair.joinToString("_") { it.route } }) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { dest ->
                            val isOwnerCard = dest.route == "owner_console"
                            ClayCard(
                                onClick = { onNavigate(dest.route) },
                                elevated = isOwnerCard,
                                accentGlow = if (isOwnerCard) clay.metallicGold else null,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("hub_${dest.route}")
                            ) {
                                Icon(
                                    dest.icon,
                                    contentDescription = dest.title,
                                    tint = if (isOwnerCard) clay.metallicGold else clay.accent,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(dest.title, style = MaterialTheme.typography.titleSmall, color = clay.textPrimary, maxLines = 1)
                                Spacer(Modifier.height(2.dp))
                                Text(dest.subtitle, style = MaterialTheme.typography.bodySmall, color = clay.textMuted, maxLines = 2)
                                Spacer(Modifier.height(8.dp))
                                ClayTagBadge(
                                    text = dest.badge,
                                    color = if (isOwnerCard) clay.metallicGold else StatusInfo
                                )
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}
