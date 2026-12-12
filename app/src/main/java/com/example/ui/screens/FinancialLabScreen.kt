package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.MasterEngines
import com.example.model.NexoraState
import com.example.ui.components.*
import com.example.ui.theme.LocalNexoraClay
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.viewmodel.NexoraViewModel
import java.util.Locale

@Composable
fun FinancialLabScreen(
    state: NexoraState,
    viewModel: NexoraViewModel
) {
    val clay = LocalNexoraClay.current
    var tab by remember { mutableIntStateOf(0) } // 0=Needs vs Wants, 1=Interest Lab, 2=Business Sim, 3=Vocab & Scams

    // Needs vs Wants interactive state
    val scenarios = remember { MasterEngines.needsVsWantsScenarios() }
    var quizIndex by remember { mutableIntStateOf(0) }
    var quizScore by remember { mutableIntStateOf(0) }
    var lastQuizFeedback by remember { mutableStateOf<String?>(null) }

    // Interest calculators
    var principalText by remember { mutableStateOf("1000") }
    var rateText by remember { mutableStateOf("8") }
    var years by remember { mutableIntStateOf(10) }

    // Profit simulator
    var unitsText by remember { mutableStateOf("40") }
    var priceText by remember { mutableStateOf("250") }
    var unitCostText by remember { mutableStateOf("140") }
    var fixedCostText by remember { mutableStateOf("1500") }

    // Scam awareness checked state
    val scamChecks = remember { MasterEngines.scamAwarenessChecklist() }
    var acknowledgedScams by remember { mutableStateOf(setOf<String>()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("financial_lab_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ClayCard(elevated = true, accentGlow = clay.accent) {
                ClayTagBadge(text = "EDUCATIONAL SIMULATION ONLY", color = StatusInfo)
                Spacer(Modifier.height(6.dp))
                Text("Financial Literacy Lab", style = MaterialTheme.typography.headlineSmall, color = clay.textPrimary)
                Text(
                    "Age-appropriate simulations for smart saving, compounding, small business math, vocabulary, and scam safety. Not financial or investing advice.",
                    style = MaterialTheme.typography.bodySmall,
                    color = clay.textMuted
                )
            }
        }

        item {
            ClaySegmentedControl(
                options = listOf("Needs/Wants", "Interest", "Profit Sim", "Vocab & Safety"),
                selectedIndex = tab,
                onSelect = { tab = it }
            )
        }

        when (tab) {
            0 -> {
                val item = scenarios[quizIndex % scenarios.size]
                item {
                    ClayCard(elevated = true, accentGlow = clay.accent) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            ClayTagBadge(text = "SCENARIO ${(quizIndex % scenarios.size) + 1}/${scenarios.size}", color = clay.accent)
                            Text("Score: $quizScore", style = MaterialTheme.typography.labelMedium, color = StatusSuccess)
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(item.item, style = MaterialTheme.typography.titleLarge, color = clay.textPrimary)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ClayPillButton(
                                text = "Essential Need",
                                onClick = {
                                    val correct = item.isNeed
                                    if (correct) quizScore++
                                    lastQuizFeedback = (if (correct) "Spot on! " else "Not quite — ") + item.reason
                                    quizIndex++
                                },
                                modifier = Modifier.weight(1f)
                            )
                            ClayPillButton(
                                text = "Optional Want",
                                onClick = {
                                    val correct = !item.isNeed
                                    if (correct) quizScore++
                                    lastQuizFeedback = (if (correct) "Spot on! " else "Not quite — ") + item.reason
                                    quizIndex++
                                },
                                filled = false,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        lastQuizFeedback?.let { fb ->
                            Spacer(Modifier.height(10.dp))
                            Text(fb, style = MaterialTheme.typography.bodySmall, color = StatusSuccess)
                        }
                    }
                }
            }

            1 -> {
                val p = principalText.toDoubleOrNull() ?: 1000.0
                val r = rateText.toDoubleOrNull() ?: 8.0
                val simple = MasterEngines.calculateSimpleInterest(p, r, years)
                val compound = MasterEngines.calculateCompoundInterest(p, r, years)
                item {
                    ClayCard(elevated = true, accentGlow = clay.accent) {
                        Text("Savings & Compound Interest Simulator", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = principalText,
                                onValueChange = { principalText = it.filter { c -> c.isDigit() || c == '.' } },
                                label = { Text("Starting Savings") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = rateText,
                                onValueChange = { rateText = it.filter { c -> c.isDigit() || c == '.' } },
                                label = { Text("Annual Rate %") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Years: $years", style = MaterialTheme.typography.labelMedium, color = clay.textPrimary)
                        Slider(value = years.toFloat(), onValueChange = { years = it.toInt().coerceIn(1, 30) }, valueRange = 1f..30f)

                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            ClayCard(modifier = Modifier.weight(1f), accentGlow = StatusInfo) {
                                Text("Simple Interest", style = MaterialTheme.typography.labelSmall, color = clay.textMuted)
                                Text(String.format(Locale.US, "%.0f", simple.finalAmount), style = MaterialTheme.typography.titleLarge, color = StatusInfo)
                                Text("+${String.format(Locale.US, "%.0f", simple.interestEarned)} earned", style = MaterialTheme.typography.labelSmall, color = clay.textMuted)
                            }
                            ClayCard(modifier = Modifier.weight(1f), accentGlow = StatusSuccess) {
                                Text("Compound Interest", style = MaterialTheme.typography.labelSmall, color = clay.textMuted)
                                Text(String.format(Locale.US, "%.0f", compound.finalAmount), style = MaterialTheme.typography.titleLarge, color = StatusSuccess)
                                Text("+${String.format(Locale.US, "%.0f", compound.interestEarned)} earned", style = MaterialTheme.typography.labelSmall, color = StatusSuccess)
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Text("Growth Curve: Compound (Green) vs Simple (Blue)", style = MaterialTheme.typography.labelSmall, color = clay.textMuted)
                        Spacer(Modifier.height(6.dp))
                        InterestComparisonChart(
                            simplePoints = simple.yearlyPoints,
                            compoundPoints = compound.yearlyPoints
                        )
                    }
                }
            }

            2 -> {
                val sim = MasterEngines.simulateProfit(
                    unitsSold = unitsText.toIntOrNull() ?: 0,
                    pricePerUnit = priceText.toDoubleOrNull() ?: 0.0,
                    costPerUnit = unitCostText.toDoubleOrNull() ?: 0.0,
                    fixedCost = fixedCostText.toDoubleOrNull() ?: 0.0
                )
                item {
                    ClayCard(elevated = true, accentGlow = if (sim.netProfit >= 0) StatusSuccess else StatusDanger) {
                        Text("Mini Business Revenue & Profit Simulator", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        Text("Explore how pricing, material cost, fixed setup cost, and sales volume shape profit.", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = unitsText, onValueChange = { unitsText = it.filter { c -> c.isDigit() } }, label = { Text("Units Sold") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = priceText, onValueChange = { priceText = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Price / Unit") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = unitCostText, onValueChange = { unitCostText = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Cost / Unit") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = fixedCostText, onValueChange = { fixedCostText = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Fixed Cost") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("Total Revenue: ${String.format(Locale.US, "%.2f", sim.revenue)}", style = MaterialTheme.typography.bodyMedium, color = clay.textPrimary)
                        Text("Total Cost: ${String.format(Locale.US, "%.2f", sim.totalCost)}", style = MaterialTheme.typography.bodyMedium, color = clay.textMuted)
                        Text(
                            text = "Net Profit: ${String.format(Locale.US, "%.2f", sim.netProfit)} (${String.format(Locale.US, "%.1f", sim.marginPercent)}% margin)",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (sim.netProfit >= 0) StatusSuccess else StatusDanger
                        )
                    }
                }
            }

            else -> {
                item {
                    Text("Financial Vocabulary Cards", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                }
                items(MasterEngines.financialVocabulary()) { card ->
                    ClayCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(card.term, style = MaterialTheme.typography.titleMedium, color = clay.accent)
                            TextButton(onClick = {
                                viewModel.addFlashcard("Financial Literacy", card.term, "${card.simpleMeaning} Example: ${card.everydayExample}")
                            }) { Text("+ Flashcard") }
                        }
                        Text(card.simpleMeaning, style = MaterialTheme.typography.bodySmall, color = clay.textPrimary)
                        Spacer(Modifier.height(2.dp))
                        Text("Example: ${card.everydayExample}", style = MaterialTheme.typography.labelSmall, color = clay.textMuted)
                    }
                }

                item {
                    Text("Digital & Scam Awareness Checklist", style = MaterialTheme.typography.titleMedium, color = StatusWarning)
                }
                items(scamChecks, key = { it.id }) { sc ->
                    val checked = sc.id in acknowledgedScams
                    ClayCard(accentGlow = if (checked) StatusSuccess else StatusWarning) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    acknowledgedScams = if (checked) acknowledgedScams - sc.id else acknowledgedScams + sc.id
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sc.redFlagTitle, style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                                Text(sc.explanation, style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                                Text("Safe Rule: ${sc.safeHabit}", style = MaterialTheme.typography.labelSmall, color = StatusSuccess)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InterestComparisonChart(
    simplePoints: List<Pair<Int, Double>>,
    compoundPoints: List<Pair<Int, Double>>
) {
    val maxY = (compoundPoints.maxOfOrNull { it.second } ?: 1.0).coerceAtLeast(1.0)
    val minY = (simplePoints.minOfOrNull { it.second } ?: 0.0)
    val span = (maxY - minY).coerceAtLeast(1.0)

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
            .padding(vertical = 8.dp)
    ) {
        val w = size.width
        val h = size.height
        fun buildPath(pts: List<Pair<Int, Double>>): Path {
            val p = Path()
            pts.forEachIndexed { idx, (_, valY) ->
                val x = if (pts.size <= 1) 0f else (idx.toFloat() / (pts.size - 1)) * w
                val normY = ((valY - minY) / span).toFloat().coerceIn(0f, 1f)
                val y = h - normY * (h - 12f) - 6f
                if (idx == 0) p.moveTo(x, y) else p.lineTo(x, y)
            }
            return p
        }
        drawLine(
            color = StatusInfo.copy(alpha = 0.2f),
            start = Offset(0f, h - 6f),
            end = Offset(w, h - 6f),
            strokeWidth = 2f
        )
        drawPath(buildPath(simplePoints), color = StatusInfo, style = Stroke(width = 4f, cap = StrokeCap.Round))
        drawPath(buildPath(compoundPoints), color = StatusSuccess, style = Stroke(width = 5f, cap = StrokeCap.Round))
    }
}
