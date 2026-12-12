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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PolymathEngine
import com.example.model.NexoraState
import com.example.ui.components.*
import com.example.ui.theme.LocalNexoraClay
import com.example.ui.theme.StatusSuccess
import com.example.viewmodel.NexoraViewModel
import java.util.Locale

@Composable
fun PolymathCodexScreen(
    state: NexoraState,
    viewModel: NexoraViewModel
) {
    val clay = LocalNexoraClay.current
    var tab by remember { mutableIntStateOf(0) } // 0=Relativity & Rocket, 1=Constants, 2=Mixer & Codex

    // Relativity & Rocket Sliders
    var betaSlider by remember { mutableFloatStateOf(0.50f) }
    var ispSlider by remember { mutableFloatStateOf(360f) }
    var wetMassSlider by remember { mutableFloatStateOf(12000f) }
    var dryMassSlider by remember { mutableFloatStateOf(1800f) }

    // Constants search
    val constants = remember { PolymathEngine.universalConstantsLibrary() }
    var constQuery by remember { mutableStateOf("") }

    // Cross-Domain Mixer & Codex
    var synthesis by remember { mutableStateOf(PolymathEngine.spinCrossDomainSynthesis()) }
    var codexDraft by remember(state.codexNotes) { mutableStateOf(state.codexNotes) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("codex_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ClayCard(elevated = true, accentGlow = clay.accent) {
                LuxuryCrownBadge(text = "SPACE-TIME & POLYMATH CODEX")
                Spacer(Modifier.height(6.dp))
                Text("Einstein Relativity, Rocketry & Universal Constants", style = MaterialTheme.typography.headlineSmall, color = clay.textPrimary)
                Text("Interactive physics simulations & cross-domain synthesis", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
            }
        }

        item {
            ClaySegmentedControl(
                options = listOf("Physics Lab", "Constants", "Synthesis"),
                selectedIndex = tab,
                onSelect = { tab = it }
            )
        }

        when (tab) {
            0 -> {
                item {
                    val rel = PolymathEngine.computeRelativityTelemetry(betaSlider.toDouble())
                    ClayCard(elevated = true, accentGlow = clay.metallicGold) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Einstein Special Relativity Lab", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                                ClayTagBadge(text = rel.regimeLabel, color = clay.metallicGold)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Ship Speed: ${String.format(Locale.US, "%.2fc", rel.beta)} • γ = ${String.format(Locale.US, "%.2f", rel.lorentzGamma)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = clay.accent
                                )
                                Text(
                                    text = "1 Earth hour = ${String.format(Locale.US, "%.1f", rel.travelerMinutesPerEarthHour)} ship mins • Contraction: ${String.format(Locale.US, "%.1f%%", rel.lengthContractionPercent)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = clay.textMuted
                                )
                            }
                            ProgressRingCanvas(
                                progress = (rel.travelerMinutesPerEarthHour / 60.0).toFloat(),
                                label = "${rel.travelerMinutesPerEarthHour.toInt()}m",
                                subLabel = "per Earth hr",
                                ringSize = 90.dp,
                                accent = clay.metallicGold
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Adjust velocity fraction (0.00c – 0.99c):", style = MaterialTheme.typography.labelSmall, color = clay.textMuted)
                        Slider(
                            value = betaSlider,
                            onValueChange = { betaSlider = it },
                            valueRange = 0f..0.99f
                        )
                    }
                }

                item {
                    val safeDry = dryMassSlider.toDouble().coerceAtMost(wetMassSlider - 100.0).coerceAtLeast(100.0)
                    val rocket = PolymathEngine.computeRocketDeltaV(ispSlider.toDouble(), wetMassSlider.toDouble(), safeDry)
                    ClayCard(elevated = true, accentGlow = clay.accent) {
                        Text("Tsiolkovsky Rocket Δv Lab", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${String.format(Locale.US, "%.2f", rocket.deltaVKmPerSec)} km/s Δv",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = clay.accent
                                )
                                Text("Mass Ratio: ${String.format(Locale.US, "%.2fx", rocket.massRatio)}", style = MaterialTheme.typography.labelSmall, color = clay.textMuted)
                            }
                            ClayTagBadge(text = rocket.missionClass, color = StatusSuccess)
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("Specific Impulse (Isp): ${ispSlider.toInt()} s", style = MaterialTheme.typography.labelSmall, color = clay.textPrimary)
                        Slider(value = ispSlider, onValueChange = { ispSlider = it }, valueRange = 200f..550f)
                        Text("Wet Mass (Fuel + Ship): ${wetMassSlider.toInt()} kg", style = MaterialTheme.typography.labelSmall, color = clay.textPrimary)
                        Slider(value = wetMassSlider, onValueChange = { wetMassSlider = it }, valueRange = 2000f..40000f)
                        Text("Dry Structural Mass: ${safeDry.toInt()} kg", style = MaterialTheme.typography.labelSmall, color = clay.textPrimary)
                        Slider(value = dryMassSlider, onValueChange = { dryMassSlider = it }, valueRange = 500f..10000f)
                    }
                }
            }

            1 -> {
                val q = constQuery.trim().lowercase()
                val shown = constants.filter {
                    q.isEmpty() || it.name.lowercase().contains(q) || it.domain.lowercase().contains(q) || it.symbol.lowercase().contains(q)
                }
                item {
                    OutlinedTextField(
                        value = constQuery,
                        onValueChange = { constQuery = it },
                        placeholder = { Text("Search constants (Planck, light, gravity, golden)...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                items(shown, key = { it.id }) { c ->
                    ClayCard(accentGlow = clay.accent) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                ClayTagBadge(text = c.symbol, color = clay.metallicGold)
                                Column {
                                    Text(c.name, style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                                    Text(c.valueText, style = MaterialTheme.typography.labelMedium, color = clay.accent)
                                }
                            }
                            TextButton(onClick = {
                                viewModel.addFlashcard("Universal Constants", "What is ${c.name} (${c.symbol})?", "${c.valueText}\n${c.intuition}")
                            }) {
                                Text("+ Card")
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("${c.domain}: ${c.intuition}", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                    }
                }
            }

            else -> {
                item {
                    ClayCard(elevated = true, accentGlow = clay.metallicGold) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Cross-Domain Polymath Mixer", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                            ClayPillButton(
                                text = "Spin Synthesis",
                                onClick = { synthesis = PolymathEngine.spinCrossDomainSynthesis() }
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ClayTagBadge(text = synthesis.domainA, color = clay.accent)
                            Text("×", style = MaterialTheme.typography.titleSmall, color = clay.metallicGold)
                            ClayTagBadge(text = synthesis.domainB, color = StatusSuccess)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(synthesis.challengePrompt, style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text("Bridge Hint: ${synthesis.bridgeHint}", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                    }
                }

                item {
                    ClayCard(accentGlow = clay.accent) {
                        Text("Polymath Codex Scratchpad", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        Text("Capture timeless principles, proofs, and cross-field insights.", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = codexDraft,
                            onValueChange = { codexDraft = it },
                            minLines = 5,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        ClayPillButton(
                            text = "Save Codex Insights",
                            onClick = { viewModel.saveCodexNotes(codexDraft) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
