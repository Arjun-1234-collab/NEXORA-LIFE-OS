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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.NexoraPlannerEngine
import com.example.data.SampleData
import com.example.data.ScheduleProposal
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.LocalNexoraClay
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.viewmodel.NexoraViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun PlannerScreen(
    state: NexoraState,
    proposals: List<ScheduleProposal>,
    viewModel: NexoraViewModel
) {
    val clay = LocalNexoraClay.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Today, 1=Weekly, 2=Monthly, 3=Assistant
    var selectedDayOfWeek by remember { mutableIntStateOf(1) }
    var searchQuery by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingBlock by remember { mutableStateOf<TimelineBlock?>(null) }

    val todayStr = remember { SampleData.todayStr() }
    var monthOffset by remember { mutableIntStateOf(0) }
    var selectedCalendarDate by remember { mutableStateOf(todayStr) }

    val filteredBlocks = remember(state.timelineBlocks, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) state.timelineBlocks
        else state.timelineBlocks.filter {
            q in it.title.lowercase() || q in it.category.label.lowercase() || q in it.notes.lowercase()
        }
    }

    val todayBlocks = remember(filteredBlocks, todayStr) {
        filteredBlocks.filter {
            it.dayOfWeek == 0 || it.eventDate == todayStr || it.recurrence == RecurrenceRule.DAILY
        }.sortedBy { it.startMinutes }
    }
    val todayConflict = remember(todayBlocks) { NexoraPlannerEngine.detectConflicts(todayBlocks) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("planner_screen"),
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
                    Text("Calendar & Smart Planner", style = MaterialTheme.typography.headlineSmall, color = clay.textPrimary)
                    Text("Daily, weekly & monthly views with recurrence & search", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                }
                ClayPillButton(
                    text = "+ Event",
                    onClick = { showAddDialog = true },
                    modifier = Modifier.testTag("add_timeline_block_btn")
                )
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search calendar events, categories, or notes...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            ClaySegmentedControl(
                options = listOf("Today", "Weekly", "Month", "Smart"),
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it }
            )
        }

        when (selectedTab) {
            0 -> {
                item {
                    val badgeColor = when (todayConflict.workloadLevel) {
                        "Conflict" -> StatusDanger
                        "Heavy" -> StatusWarning
                        else -> StatusSuccess
                    }
                    ClayCard(accentGlow = badgeColor) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                ClayTagBadge(text = "WORKLOAD: ${todayConflict.workloadLevel.uppercase()}", color = badgeColor)
                                Spacer(Modifier.height(6.dp))
                                Text(todayConflict.message, style = MaterialTheme.typography.bodySmall, color = clay.textPrimary)
                            }
                            TextButton(onClick = { viewModel.apply90MinTemplateToToday() }) {
                                Text("+90m Template")
                            }
                        }
                    }
                }

                if (todayBlocks.isEmpty()) {
                    item {
                        ClayCard {
                            Text("No events scheduled for today.", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                            Spacer(Modifier.height(6.dp))
                            Text("Tap + Event, load the 90m template, or open Smart Assistant to arrange tasks around your time.", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                        }
                    }
                } else {
                    items(todayBlocks, key = { it.id }) { block ->
                        val isOverlap = block.id in todayConflict.overlappingIds
                        val blockColor = if (block.colorHex != 0L) Color(block.colorHex) else categoryColor(block.category)
                        ClayCard(accentGlow = if (isOverlap) StatusDanger else blockColor) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = block.completed,
                                    onCheckedChange = { viewModel.toggleTimelineComplete(block.id) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "${NexoraPlannerEngine.formatMinutes(block.startMinutes)} – ${NexoraPlannerEngine.formatMinutes(block.startMinutes + block.durationMinutes)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = clay.accent
                                        )
                                        ClayTagBadge(text = block.category.label, color = blockColor)
                                        if (block.recurrence != RecurrenceRule.NONE) {
                                            ClayTagBadge(text = block.recurrence.label, color = clay.coderTeal)
                                        }
                                        if (isOverlap) {
                                            ClayTagBadge(text = "OVERLAP", color = StatusDanger)
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = block.title,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            textDecoration = if (block.completed) TextDecoration.LineThrough else TextDecoration.None
                                        ),
                                        color = clay.textPrimary
                                    )
                                    if (block.notes.isNotBlank()) {
                                        Text(block.notes, style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                                    }
                                }
                                Column {
                                    Row {
                                        IconButton(onClick = { viewModel.shiftTimelineBlock(block.id, -30) }) {
                                            Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Move 30 minutes earlier")
                                        }
                                        IconButton(onClick = { viewModel.shiftTimelineBlock(block.id, 30) }) {
                                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Move 30 minutes later")
                                        }
                                    }
                                    Row {
                                        IconButton(onClick = { editingBlock = block }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit event", tint = clay.accent)
                                        }
                                        IconButton(onClick = { viewModel.deleteTimelineBlock(block.id) }) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete block", tint = StatusDanger)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                val dayNames = listOf(1 to "Mon", 2 to "Tue", 3 to "Wed", 4 to "Thu", 5 to "Fri", 6 to "Sat", 7 to "Sun")
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(dayNames) { (dow, name) ->
                            ClayFilterChip(
                                selected = selectedDayOfWeek == dow,
                                onClick = { selectedDayOfWeek = dow },
                                label = name
                            )
                        }
                    }
                }
                val dayBlocks = filteredBlocks.filter {
                    it.dayOfWeek == selectedDayOfWeek ||
                        it.recurrence == RecurrenceRule.DAILY ||
                        (it.recurrence == RecurrenceRule.WEEKDAYS && selectedDayOfWeek in 1..5)
                }.sortedBy { it.startMinutes }
                val dayConflict = NexoraPlannerEngine.detectConflicts(dayBlocks)
                item {
                    ClayCard {
                        Text(
                            text = "${dayNames.first { it.first == selectedDayOfWeek }.second} Timetable • ${dayConflict.workloadLevel}",
                            style = MaterialTheme.typography.titleMedium,
                            color = clay.textPrimary
                        )
                        Text(dayConflict.message, style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                    }
                }
                if (dayBlocks.isEmpty()) {
                    item {
                        ClayCard {
                            Text("No blocks on this day yet. Tap + Event to schedule.", style = MaterialTheme.typography.bodyMedium, color = clay.textMuted)
                        }
                    }
                } else {
                    items(dayBlocks, key = { "w_${it.id}" }) { block ->
                        ClayCard(accentGlow = categoryColor(block.category)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${NexoraPlannerEngine.formatMinutes(block.startMinutes)} (${block.durationMinutes}m)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = clay.accent
                                    )
                                    Text(block.title, style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        ClayTagBadge(text = block.category.label, color = categoryColor(block.category))
                                        if (block.recurrence != RecurrenceRule.NONE) {
                                            ClayTagBadge(text = block.recurrence.label, color = clay.coderTeal)
                                        }
                                    }
                                }
                                Row {
                                    IconButton(onClick = { editingBlock = block }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit weekly event", tint = clay.accent)
                                    }
                                    IconButton(onClick = { viewModel.deleteTimelineBlock(block.id) }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Remove weekly block", tint = StatusDanger)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                item {
                    val cal = remember(monthOffset) {
                        Calendar.getInstance().apply {
                            set(Calendar.DAY_OF_MONTH, 1)
                            add(Calendar.MONTH, monthOffset)
                        }
                    }
                    val monthLabel = remember(cal.timeInMillis) {
                        SimpleDateFormat("MMMM yyyy", Locale.US).format(cal.time)
                    }
                    val year = cal.get(Calendar.YEAR)
                    val month = cal.get(Calendar.MONTH)
                    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                    val firstDow = cal.get(Calendar.DAY_OF_WEEK) // Sun=1 .. Sat=7
                    val startMondayFirst = state.settings.extended.calendarFirstDayMon
                    val leadingBlanks = if (startMondayFirst) ((firstDow + 5) % 7) else (firstDow - 1)
                    val headers = if (startMondayFirst) listOf("M", "T", "W", "T", "F", "S", "S") else listOf("S", "M", "T", "W", "T", "F", "S")

                    ClayCard(elevated = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { monthOffset-- }) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
                            }
                            Text(monthLabel, style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                            IconButton(onClick = { monthOffset++ }) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            headers.forEach { h ->
                                Text(h, style = MaterialTheme.typography.labelSmall, color = clay.textMuted, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        val totalCells = leadingBlanks + daysInMonth
                        val rows = (totalCells + 6) / 7
                        for (r in 0 until rows) {
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                                for (c in 0..6) {
                                    val idx = r * 7 + c
                                    val dayNum = idx - leadingBlanks + 1
                                    if (dayNum in 1..daysInMonth) {
                                        val dateKey = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayNum)
                                        val hasTaskOrEvent = state.tasks.any { it.dueDate == dateKey } ||
                                            state.exams.any { it.examDate == dateKey } ||
                                            filteredBlocks.any { it.eventDate == dateKey }
                                        val isSelected = selectedCalendarDate == dateKey
                                        val isToday = dateKey == todayStr
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (isSelected) clay.accent.copy(alpha = 0.25f) else Color.Transparent)
                                                .then(
                                                    if (isToday) Modifier.border(1.dp, clay.accent, RoundedCornerShape(10.dp)) else Modifier
                                                )
                                                .clickable { selectedCalendarDate = dateKey }
                                                .padding(vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = "$dayNum",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (isSelected) clay.accent else clay.textPrimary
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(RoundedCornerShape(3.dp))
                                                    .background(if (hasTaskOrEvent) clay.calmMint else Color.Transparent)
                                            )
                                        }
                                    } else {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }

                val dateTasks = state.tasks.filter { it.dueDate == selectedCalendarDate }
                val dateEvents = filteredBlocks.filter { it.eventDate == selectedCalendarDate }
                val dateExams = state.exams.filter { it.examDate == selectedCalendarDate }
                item {
                    ClayCard(accentGlow = clay.accent) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Schedule for $selectedCalendarDate", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                            TextButton(onClick = { showAddDialog = true }) { Text("+ Add on Date") }
                        }
                        if (dateTasks.isEmpty() && dateEvents.isEmpty() && dateExams.isEmpty()) {
                            Text("Nothing scheduled on $selectedCalendarDate yet.", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                        } else {
                            dateEvents.forEach { ev ->
                                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(NexoraPlannerEngine.formatMinutes(ev.startMinutes), style = MaterialTheme.typography.labelMedium, color = clay.accent, modifier = Modifier.width(50.dp))
                                    Text(ev.title, style = MaterialTheme.typography.bodyMedium, color = clay.textPrimary, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { editingBlock = ev }) { Icon(Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(18.dp)) }
                                }
                            }
                            dateTasks.forEach { t ->
                                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                                    ClayTagBadge(text = "Task", color = categoryColor(t.category))
                                    Spacer(Modifier.width(8.dp))
                                    Text(t.title, style = MaterialTheme.typography.bodyMedium, color = clay.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            dateExams.forEach { ex ->
                                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                                    ClayTagBadge(text = "Exam", color = StatusWarning)
                                    Spacer(Modifier.width(8.dp))
                                    Text("${ex.subject}: ${ex.title}", style = MaterialTheme.typography.bodyMedium, color = clay.textPrimary)
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                item {
                    ClayCard(elevated = true, accentGlow = clay.accent) {
                        Text("Smart Daily Planner Engine", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Organizes your due Class 7 revisions, high-priority tasks, and rest buffers around open time slots — review and approve before adding.",
                            style = MaterialTheme.typography.bodySmall,
                            color = clay.textMuted
                        )
                        Spacer(Modifier.height(12.dp))
                        ClayPillButton(
                            text = "Generate Schedule Proposal",
                            onClick = { viewModel.generateDailyProposals() },
                            modifier = Modifier.fillMaxWidth().testTag("generate_proposal_btn")
                        )
                    }
                }

                if (proposals.isNotEmpty()) {
                    items(proposals, key = { it.id }) { prop ->
                        ClayCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = prop.approved,
                                    onCheckedChange = { viewModel.toggleProposalApproval(prop.id) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${NexoraPlannerEngine.formatMinutes(prop.startMinutes)} • ${prop.durationMinutes}m",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = clay.accent
                                    )
                                    Text(prop.title, style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                                    Text(prop.reason, style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                                }
                            }
                        }
                    }
                    item {
                        ClayPillButton(
                            text = "Apply ${proposals.count { it.approved }} Approved Blocks to Today",
                            onClick = {
                                viewModel.applyApprovedProposals()
                                selectedTab = 0
                            },
                            modifier = Modifier.fillMaxWidth().testTag("apply_proposals_btn")
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog || editingBlock != null) {
        val editing = editingBlock
        EventEditorDialog(
            existing = editing,
            defaultDate = if (selectedTab == 2) selectedCalendarDate else todayStr,
            defaultDayOfWeek = if (selectedTab == 1) selectedDayOfWeek else 0,
            onDismiss = {
                showAddDialog = false
                editingBlock = null
            },
            onSave = { title, startMin, durMin, cat, dow, dateStr, rec, notes ->
                if (editing == null) {
                    viewModel.addTimelineBlock(title, startMin, durMin, cat, dow, durMin >= 90, dateStr, rec, 0L, notes)
                } else {
                    viewModel.updateTimelineBlock(editing.id, title, startMin, durMin, cat, dateStr, rec, notes)
                }
                showAddDialog = false
                editingBlock = null
            }
        )
    }
}

@Composable
private fun EventEditorDialog(
    existing: TimelineBlock?,
    defaultDate: String,
    defaultDayOfWeek: Int,
    onDismiss: () -> Unit,
    onSave: (String, Int, Int, LifeCategory, Int, String, RecurrenceRule, String) -> Unit
) {
    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var startHour by remember(existing) { mutableStateOf(((existing?.startMinutes ?: 540) / 60).toString()) }
    var startMin by remember(existing) { mutableStateOf(((existing?.startMinutes ?: 540) % 60).toString()) }
    var duration by remember(existing) { mutableStateOf((existing?.durationMinutes ?: 60).toString()) }
    var category by remember(existing) { mutableStateOf(existing?.category ?: LifeCategory.ACADEMICS) }
    var eventDate by remember(existing) { mutableStateOf(existing?.eventDate?.ifBlank { defaultDate } ?: defaultDate) }
    var recurrence by remember(existing) { mutableStateOf(existing?.recurrence ?: RecurrenceRule.NONE) }
    var notes by remember(existing) { mutableStateOf(existing?.notes ?: "") }

    ClayGlassDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Calendar Event" else "Edit Event") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Event Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = eventDate,
                    onValueChange = { eventDate = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startHour,
                        onValueChange = { startHour = it.filter { c -> c.isDigit() } },
                        label = { Text("Hour") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = startMin,
                        onValueChange = { startMin = it.filter { c -> c.isDigit() } },
                        label = { Text("Min") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = duration,
                        onValueChange = { duration = it.filter { c -> c.isDigit() } },
                        label = { Text("Dur(m)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(LifeCategory.entries) { cat ->
                        ClayFilterChip(selected = category == cat, onClick = { category = cat }, label = cat.label)
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(RecurrenceRule.entries) { r ->
                        ClayFilterChip(selected = recurrence == r, onClick = { recurrence = r }, label = r.label)
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            ClayPillButton(
                text = "Save",
                onClick = {
                    val h = (startHour.toIntOrNull() ?: 9).coerceIn(5, 22)
                    val m = (startMin.toIntOrNull() ?: 0).coerceIn(0, 59)
                    val d = (duration.toIntOrNull() ?: 60).coerceIn(10, 240)
                    if (title.isNotBlank()) onSave(title, h * 60 + m, d, category, existing?.dayOfWeek ?: defaultDayOfWeek, eventDate, recurrence, notes)
                }
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
