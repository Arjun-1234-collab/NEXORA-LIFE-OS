package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PolymathEngine
import com.example.model.NexoraState
import com.example.ui.components.*
import com.example.ui.theme.LocalNexoraClay
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.viewmodel.NexoraViewModel
import java.util.Locale

@Composable
fun EmpireLedgerScreen(
    state: NexoraState,
    viewModel: NexoraViewModel
) {
    val clay = LocalNexoraClay.current
    var tab by remember { mutableIntStateOf(0) } // 0=Moonshots, 1=Compounding, 2=10-10-10 Decisions
    var horizonFilter by remember { mutableStateOf<String?>(null) }
    var showAddMoonshot by remember { mutableStateOf(false) }

    // Compounding Simulator Sliders
    var initialBase by remember { mutableFloatStateOf(100f) }
    var monthlyContrib by remember { mutableFloatStateOf(30f) }
    var annualRate by remember { mutableFloatStateOf(18f) }

    // 10-10-10 Form State
    var dilemma by remember { mutableStateOf("") }
    var tenDays by remember { mutableStateOf("") }
    var tenMonths by remember { mutableStateOf("") }
    var tenYears by remember { mutableStateOf("") }
    var betNote by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("empire_screen"),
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
                        LuxuryCrownBadge(text = "EMPIRE ROADMAP & LEGACY LEDGER")
                        Spacer(Modifier.height(6.dp))
                        Text("10-Year Vision & Compounding Decisions", style = MaterialTheme.typography.headlineSmall, color = clay.textPrimary)
                        Text("${state.moonshots.size} horizons • ${state.decisionLogs.size} 10-10-10 audits", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                    }
                    if (tab == 0) {
                        ClayPillButton(text = "+ Horizon", onClick = { showAddMoonshot = true })
                    }
                }
            }
        }

        item {
            ClaySegmentedControl(
                options = listOf("Moonshots", "Compounding", "10-10-10"),
                selectedIndex = tab,
                onSelect = { tab = it }
            )
        }

        when (tab) {
            0 -> {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            ClayFilterChip(selected = horizonFilter == null, onClick = { horizonFilter = null }, label = "All Horizons")
                        }
                        items(listOf("1-Year", "3-Year", "10-Year")) { h ->
                            ClayFilterChip(selected = horizonFilter == h, onClick = { horizonFilter = if (horizonFilter == h) null else h }, label = h)
                        }
                    }
                }

                val shown = state.moonshots.filter { horizonFilter == null || it.horizon == horizonFilter }
                items(shown, key = { it.id }) { m ->
                    ClayCard(elevated = true, accentGlow = clay.accent) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ClayTagBadge(text = "${m.horizon} Horizon • ${m.progressPercent}%", color = clay.metallicGold)
                            IconButton(onClick = { viewModel.deleteMoonshot(m.id) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete moonshot", tint = StatusDanger)
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(m.title, style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        Text(m.milestoneNote, style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { m.progressPercent / 100f },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                            color = clay.accent,
                            trackColor = clay.cardElevated
                        )
                        Slider(
                            value = m.progressPercent.toFloat(),
                            onValueChange = { viewModel.updateMoonshotProgress(m.id, it.toInt()) },
                            valueRange = 0f..100f
                        )
                    }
                }
            }

            1 -> {
                item {
                    val curve = PolymathEngine.computeCompoundingCurve(
                        initialBase = initialBase.toDouble(),
                        monthlyContribution = monthlyContrib.toDouble(),
                        annualRatePercent = annualRate.toDouble(),
                        years = 10
                    )
                    val yr1 = curve.getOrNull(1)?.second ?: 0.0
                    val yr5 = curve.getOrNull(5)?.second ?: 0.0
                    val yr10 = curve.lastOrNull()?.second ?: 0.0
                    val doublingYears = 72.0 / annualRate.toDouble().coerceAtLeast(1.0)

                    ClayCard(elevated = true, accentGlow = clay.accent) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("10-Year Compounding Curve", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                                Text("Rule of 72 Doubling Time: ${String.format(Locale.US, "%.1f", doublingYears)} yrs", style = MaterialTheme.typography.labelSmall, color = clay.metallicGold)
                            }
                            ClayTagBadge(text = "Yr10: ${String.format(Locale.US, "%.0f", yr10)}", color = StatusSuccess)
                        }
                        CompoundingGrowthCanvas(points = curve)
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Yr 1: ${String.format(Locale.US, "%.0f", yr1)}", style = MaterialTheme.typography.labelMedium, color = clay.textPrimary)
                            Text("Yr 5: ${String.format(Locale.US, "%.0f", yr5)}", style = MaterialTheme.typography.labelMedium, color = clay.accent)
                            Text("Yr 10: ${String.format(Locale.US, "%.0f", yr10)}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = StatusSuccess)
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("Starting Base (Units / Hours / $): ${initialBase.toInt()}", style = MaterialTheme.typography.labelSmall, color = clay.textPrimary)
                        Slider(value = initialBase, onValueChange = { initialBase = it }, valueRange = 10f..1000f)
                        Text("Monthly Contribution: ${monthlyContrib.toInt()}/mo", style = MaterialTheme.typography.labelSmall, color = clay.textPrimary)
                        Slider(value = monthlyContrib, onValueChange = { monthlyContrib = it }, valueRange = 0f..200f)
                        Text("Annual Compounding Growth Rate: ${annualRate.toInt()}%", style = MaterialTheme.typography.labelSmall, color = clay.textPrimary)
                        Slider(value = annualRate, onValueChange = { annualRate = it }, valueRange = 2f..45f)
                    }
                }
            }

            else -> {
                item {
                    ClayCard(elevated = true, accentGlow = clay.accent) {
                        Text("10-10-10 Asymmetric Decision Matrix", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        Text("Calm short-term noise by projecting 10 days, 10 months, and 10 years out.", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = dilemma, onValueChange = { dilemma = it }, label = { Text("Decision / Dilemma") }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(value = tenDays, onValueChange = { tenDays = it }, label = { Text("How will it feel in 10 Days?") }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(value = tenMonths, onValueChange = { tenMonths = it }, label = { Text("Impact in 10 Months?") }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(value = tenYears, onValueChange = { tenYears = it }, label = { Text("Legacy in 10 Years?") }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(value = betNote, onValueChange = { betNote = it }, label = { Text("Asymmetric Downside vs Upside Note") }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(10.dp))
                        ClayPillButton(
                            text = "Save Decision Audit",
                            onClick = {
                                if (dilemma.isNotBlank()) {
                                    viewModel.addDecisionLog(dilemma, tenDays, tenMonths, tenYears, betNote)
                                    dilemma = ""; tenDays = ""; tenMonths = ""; tenYears = ""; betNote = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                items(state.decisionLogs, key = { it.id }) { dec ->
                    ClayCard(accentGlow = clay.metallicGold) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ClayTagBadge(text = dec.date, color = clay.accent)
                            IconButton(onClick = { viewModel.deleteDecisionLog(dec.id) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete decision", tint = StatusDanger)
                            }
                        }
                        Text(dec.dilemma, style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        Spacer(Modifier.height(6.dp))
                        if (dec.tenDays.isNotBlank()) Text("10 Days: ${dec.tenDays}", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                        if (dec.tenMonths.isNotBlank()) Text("10 Months: ${dec.tenMonths}", style = MaterialTheme.typography.bodySmall, color = clay.textPrimary)
                        if (dec.tenYears.isNotBlank()) Text("10 Years: ${dec.tenYears}", style = MaterialTheme.typography.bodySmall, color = StatusSuccess)
                        if (dec.asymmetricBetNote.isNotBlank()) Text("Bet Profile: ${dec.asymmetricBetNote}", style = MaterialTheme.typography.labelSmall, color = clay.metallicGold)
                    }
                }
            }
        }
    }

    if (showAddMoonshot) {
        var horizon by remember { mutableStateOf("1-Year") }
        var title by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        ClayGlassDialog(
            onDismissRequest = { showAddMoonshot = false },
            title = { Text("Add Moonshot Horizon") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("1-Year", "3-Year", "10-Year").forEach { h ->
                            ClayFilterChip(selected = horizon == h, onClick = { horizon = h }, label = h)
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Bold Objective") }, singleLine = true)
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Key Physics / Build Milestone") })
                }
            },
            confirmButton = {
                ClayPillButton(
                    text = "Add",
                    onClick = {
                        if (title.isNotBlank()) {
                            viewModel.addMoonshot(horizon, title, note)
                            showAddMoonshot = false
                        }
                    }
                )
            },
            dismissButton = { TextButton(onClick = { showAddMoonshot = false }) { Text("Cancel") } }
        )
    }
}
