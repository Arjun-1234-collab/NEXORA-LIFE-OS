package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.GeniusEngine
import com.example.model.InventionBlueprint
import com.example.model.NexoraState
import com.example.ui.components.*
import com.example.ui.theme.LocalNexoraClay
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.viewmodel.NexoraViewModel

@Composable
fun InventorVaultScreen(
    state: NexoraState,
    viewModel: NexoraViewModel
) {
    val clay = LocalNexoraClay.current
    var subTab by remember { mutableIntStateOf(0) } // 0=First Principles, 1=5-Step Algorithm, 2=Fermi Calc
    var showNewInvDialog by remember { mutableStateOf(false) }
    var editingBlueprint by remember { mutableStateOf<InventionBlueprint?>(null) }

    // Fermi calculator state
    var fermiQuestion by remember { mutableStateOf("Solar panels needed to power a classroom") }
    var fermiLowText by remember { mutableStateOf("8") }
    var fermiHighText by remember { mutableStateOf("20") }
    var fermiUnit by remember { mutableStateOf("panels") }
    var fermiReasoning by remember { mutableStateOf("Classroom AC + lights ~3–6kW; each 350W panel outputs ~200W avg daylight.") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("inventor_vault_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                LuxuryCrownBadge(text = "FIRST PRINCIPLES & ENGINEERING")
                Spacer(Modifier.height(6.dp))
                Text("Inventor Vault", style = MaterialTheme.typography.headlineSmall, color = clay.textPrimary)
                Text("Deconstruct assumptions to physics truths, delete bloat & run Fermi estimates", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
            }
        }

        item {
            ClaySegmentedControl(
                options = listOf("First Principles", "5-Step Lab", "Fermi Calc"),
                selectedIndex = subTab,
                onSelect = { subTab = it }
            )
        }

        when (subTab) {
            0 -> {
                item {
                    ClayCard(elevated = true, accentGlow = clay.metallicGold) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("First-Principles Deconstructor", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                                Text("Strip away 'how it's always done' until only physics & cost truths remain.", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                            }
                            ClayPillButton(
                                text = "+ Blueprint",
                                onClick = { showNewInvDialog = true },
                                modifier = Modifier.testTag("new_invention_btn")
                            )
                        }
                    }
                }

                items(state.inventions, key = { it.id }) { inv ->
                    ClayCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(inv.title, style = MaterialTheme.typography.titleMedium, color = clay.textPrimary, modifier = Modifier.weight(1f))
                            IconButton(onClick = { viewModel.deleteInvention(inv.id) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete blueprint", tint = clay.textMuted)
                            }
                        }
                        if (inv.problemStatement.isNotBlank()) {
                            Text(inv.problemStatement, style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Assumptions to Challenge", style = MaterialTheme.typography.labelMedium, color = StatusWarning)
                        inv.assumptions.forEach { a ->
                            Text("• $a", style = MaterialTheme.typography.bodySmall, color = clay.textPrimary)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Immutable First-Principles Truths", style = MaterialTheme.typography.labelMedium, color = StatusSuccess)
                        inv.fundamentalTruths.forEach { t ->
                            Text("✓ $t", style = MaterialTheme.typography.bodySmall, color = clay.textPrimary)
                        }
                        if (inv.feasibilityNote.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            ClayTagBadge(text = inv.feasibilityNote, color = clay.accent)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ClayPillButton(
                                text = "+ Add Truth/Assump.",
                                onClick = { editingBlueprint = inv },
                                filled = false,
                                modifier = Modifier.weight(1f)
                            )
                            ClayPillButton(
                                text = "Promote to Task",
                                onClick = { viewModel.promoteInventionToTask(inv) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            1 -> {
                item {
                    ClayCard(elevated = true, accentGlow = clay.accent) {
                        Text("Elon's 5-Step Engineering Algorithm", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        Text("Never optimize a requirement that shouldn't exist. Always run steps 1 -> 5 in strict order!", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                    }
                }

                items(state.inventions, key = { "algo_${it.id}" }) { inv ->
                    val steps = listOf(
                        Triple(1, "1. Question Every Requirement (assign an owner)", inv.step1QuestionDone),
                        Triple(2, "2. Delete Any Part or Process You Can", inv.step2DeleteDone),
                        Triple(3, "3. Simplify & Optimize (only AFTER deleting)", inv.step3SimplifyDone),
                        Triple(4, "4. Accelerate Cycle Time", inv.step4AccelerateDone),
                        Triple(5, "5. Automate (last step only)", inv.step5AutomateDone)
                    )
                    val doneCount = steps.count { it.third }
                    ClayCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(inv.title, style = MaterialTheme.typography.titleMedium, color = clay.textPrimary, modifier = Modifier.weight(1f))
                            ClayTagBadge(
                                text = "$doneCount / 5",
                                color = if (doneCount == 5) StatusSuccess else clay.metallicGold
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { doneCount / 5f },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                            color = clay.metallicGold,
                            trackColor = clay.cardElevated
                        )
                        Spacer(Modifier.height(8.dp))
                        steps.forEach { (num, label, checked) ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.toggleInventionStep(inv.id, num) }
                                    .padding(vertical = 3.dp)
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { viewModel.toggleInventionStep(inv.id, num) }
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (checked) StatusSuccess else clay.textPrimary
                                )
                            }
                        }
                    }
                }
            }

            else -> {
                val low = fermiLowText.toDoubleOrNull() ?: 1.0
                val high = fermiHighText.toDoubleOrNull() ?: 10.0
                val preview = GeniusEngine.computeFermiEstimate(low, high)
                item {
                    ClayCard(elevated = true, accentGlow = clay.metallicGold) {
                        Text("Fermi Back-of-the-Envelope Estimator", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        Text("Think like Enrico Fermi & physicists: bracket lower and upper bounds to estimate within 10x.", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = fermiQuestion,
                            onValueChange = { fermiQuestion = it },
                            label = { Text("Estimation Question") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = fermiLowText,
                                onValueChange = { fermiLowText = it },
                                label = { Text("Lower Bound") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = fermiHighText,
                                onValueChange = { fermiHighText = it },
                                label = { Text("Upper Bound") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = fermiUnit,
                            onValueChange = { fermiUnit = it },
                            label = { Text("Unit (e.g., hours/year, watts, panels)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = fermiReasoning,
                            onValueChange = { fermiReasoning = it },
                            label = { Text("First-Principles Reasoning") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ClayTagBadge(text = "Est: ${preview.formatted} $fermiUnit", color = clay.metallicGold)
                            ClayTagBadge(text = "Scale: ~10^${preview.orderOfMagnitude}", color = StatusSuccess)
                        }
                        Spacer(Modifier.height(10.dp))
                        ClayPillButton(
                            text = "Save Fermi Estimate",
                            onClick = {
                                if (fermiQuestion.isNotBlank()) {
                                    viewModel.addFermiEstimate(fermiQuestion, low, high, fermiUnit, fermiReasoning)
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("save_fermi_btn")
                        )
                    }
                }

                items(state.fermiEstimates, key = { it.id }) { fe ->
                    val res = GeniusEngine.computeFermiEstimate(fe.lowerBound, fe.upperBound)
                    ClayCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ClayTagBadge(text = "${res.formatted} ${fe.unitLabel}", color = clay.metallicGold)
                            IconButton(onClick = { viewModel.deleteFermiEstimate(fe.id) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Fermi estimate", tint = clay.textMuted)
                            }
                        }
                        Text(fe.question, style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                        if (fe.reasoning.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(fe.reasoning, style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                        }
                    }
                }
            }
        }
    }

    if (showNewInvDialog) {
        var title by remember { mutableStateOf("") }
        var problem by remember { mutableStateOf("") }
        var assumption by remember { mutableStateOf("") }
        var truth by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        ClayGlassDialog(
            onDismissRequest = { showNewInvDialog = false },
            title = { Text("New First-Principles Blueprint") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Invention / System Title") }, singleLine = true)
                    OutlinedTextField(value = problem, onValueChange = { problem = it }, label = { Text("Core Problem") })
                    OutlinedTextField(value = assumption, onValueChange = { assumption = it }, label = { Text("Assumption to Challenge") })
                    OutlinedTextField(value = truth, onValueChange = { truth = it }, label = { Text("Immutable Physics/Logic Truth") })
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Feasibility Note (optional)") })
                }
            },
            confirmButton = {
                ClayPillButton(text = "Save Blueprint", onClick = {
                    if (title.isNotBlank()) {
                        viewModel.addInventionBlueprint(title, problem, assumption, truth, note)
                        showNewInvDialog = false
                    }
                })
            },
            dismissButton = { TextButton(onClick = { showNewInvDialog = false }) { Text("Cancel") } }
        )
    }

    editingBlueprint?.let { target ->
        var newAssump by remember { mutableStateOf("") }
        var newTruth by remember { mutableStateOf("") }
        ClayGlassDialog(
            onDismissRequest = { editingBlueprint = null },
            title = { Text("Refine ${target.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = newAssump, onValueChange = { newAssump = it }, label = { Text("Add Assumption to Question") })
                    OutlinedTextField(value = newTruth, onValueChange = { newTruth = it }, label = { Text("Add Physics / Core Truth") })
                }
            },
            confirmButton = {
                ClayPillButton(text = "Append", onClick = {
                    viewModel.addInventionAssumptionOrTruth(target.id, newAssump, newTruth)
                    editingBlueprint = null
                })
            },
            dismissButton = { TextButton(onClick = { editingBlueprint = null }) { Text("Cancel") } }
        )
    }
}
