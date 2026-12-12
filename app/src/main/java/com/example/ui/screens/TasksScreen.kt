package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SampleData
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.LocalNexoraClay
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusWarning
import com.example.viewmodel.NexoraViewModel

@Composable
fun TasksScreen(
    state: NexoraState,
    viewModel: NexoraViewModel
) {
    val clay = LocalNexoraClay.current
    var viewMode by remember { mutableIntStateOf(0) } // 0=List, 1=Kanban, 2=Calendar
    var filterCategory by remember { mutableStateOf<LifeCategory?>(null) }
    var filterPriority by remember { mutableStateOf<TaskPriority?>(null) }
    var sortByPriority by remember { mutableStateOf(true) }
    var showAddTask by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskItem?>(null) }

    val openCount = state.tasks.count { it.status != TaskStatus.DONE }
    val filtered = remember(state.tasks, filterCategory, filterPriority, sortByPriority) {
        state.tasks
            .filter { filterCategory == null || it.category == filterCategory }
            .filter { filterPriority == null || it.priority == filterPriority }
            .sortedWith(
                if (sortByPriority) compareByDescending<TaskItem> { it.priority.weight }.thenBy { it.dueDate }
                else compareBy<TaskItem> { it.dueDate }.thenByDescending { it.priority.weight }
            )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("tasks_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Task Command", style = MaterialTheme.typography.headlineSmall, color = clay.textPrimary)
                    Text("$openCount open • Gentle daily limit: ${state.settings.dailyTaskLimit}", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                }
                ClayPillButton(
                    text = "+ Task",
                    onClick = { showAddTask = true },
                    modifier = Modifier.testTag("add_task_btn")
                )
            }
        }

        if (openCount > state.settings.dailyTaskLimit) {
            item {
                ClayCard(accentGlow = StatusWarning) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Lightbulb, contentDescription = null, tint = StatusWarning)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Gentle Focus Tip: You have $openCount active tasks. Pick ${state.settings.dailyTaskLimit} essentials for today to avoid overload.",
                            style = MaterialTheme.typography.bodySmall,
                            color = clay.textPrimary
                        )
                    }
                }
            }
        }

        item {
            ClaySegmentedControl(
                options = listOf("List", "Kanban", "By Date"),
                selectedIndex = viewMode,
                onSelect = { viewMode = it }
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    ClayFilterChip(
                        selected = sortByPriority,
                        onClick = { sortByPriority = !sortByPriority },
                        label = if (sortByPriority) "Sort: Priority" else "Sort: Due Date",
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
                item {
                    ClayFilterChip(
                        selected = filterPriority == TaskPriority.HIGH,
                        onClick = { filterPriority = if (filterPriority == TaskPriority.HIGH) null else TaskPriority.HIGH },
                        label = "High Only"
                    )
                }
                items(LifeCategory.entries) { cat ->
                    ClayFilterChip(
                        selected = filterCategory == cat,
                        onClick = { filterCategory = if (filterCategory == cat) null else cat },
                        label = cat.label
                    )
                }
            }
        }

        when (viewMode) {
            0 -> {
                if (filtered.isEmpty()) {
                    item {
                        ClayCard {
                            Text("No tasks match these filters.", style = MaterialTheme.typography.bodyMedium, color = clay.textMuted)
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { task ->
                        TaskCardRow(task = task, viewModel = viewModel, onEdit = { editingTask = task })
                    }
                }
            }

            1 -> {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(TaskStatus.entries) { status ->
                            val colTasks = filtered.filter { it.status == status }
                            ClayCard(
                                elevated = true,
                                modifier = Modifier.width(280.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(status.label, style = MaterialTheme.typography.titleMedium, color = clay.accent)
                                    ClayTagBadge(text = "${colTasks.size}", color = clay.textMuted)
                                }
                                Spacer(Modifier.height(10.dp))
                                if (colTasks.isEmpty()) {
                                    Text("No items", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                                } else {
                                    colTasks.forEach { t ->
                                        ClayCard(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp),
                                            contentPadding = PaddingValues(12.dp)
                                        ) {
                                            Text(t.title, style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                                            Spacer(Modifier.height(4.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                ClayTagBadge(text = t.priority.label, color = categoryColor(t.category))
                                                TextButton(onClick = { viewModel.cycleTaskStatus(t.id) }) {
                                                    Text("Advance")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                val grouped = filtered.groupBy { it.dueDate.ifBlank { "Unscheduled" } }.toSortedMap()
                grouped.forEach { (date, list) ->
                    item(key = "hdr_$date") {
                        Text(
                            text = if (date == SampleData.todayStr()) "Today ($date)" else date,
                            style = MaterialTheme.typography.titleMedium,
                            color = clay.accent
                        )
                    }
                    items(list, key = { "cal_${it.id}" }) { task ->
                        TaskCardRow(task = task, viewModel = viewModel, onEdit = { editingTask = task })
                    }
                }
            }
        }
    }

    if (showAddTask || editingTask != null) {
        val editing = editingTask
        AddTaskDialog(
            goals = state.goals,
            existing = editing,
            onDismiss = {
                showAddTask = false
                editingTask = null
            },
            onSave = { title, notes, cat, prio, due, est, goalId ->
                if (editing == null) {
                    viewModel.addTask(title, notes, cat, prio, due, est, goalId)
                } else {
                    viewModel.updateTask(editing.id, title, notes, cat, prio, due, est)
                }
                showAddTask = false
                editingTask = null
            }
        )
    }
}

@Composable
private fun TaskCardRow(task: TaskItem, viewModel: NexoraViewModel, onEdit: () -> Unit) {
    val clay = LocalNexoraClay.current
    val today = remember { SampleData.todayStr() }
    val isOverdue = task.status != TaskStatus.DONE && task.dueDate.isNotBlank() && task.dueDate < today
    var newSubtask by remember { mutableStateOf("") }
    var expandSubtasks by remember { mutableStateOf(false) }

    ClayCard(accentGlow = if (isOverdue) StatusDanger else categoryColor(task.category)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = task.status == TaskStatus.DONE,
                onCheckedChange = { viewModel.cycleTaskStatus(task.id) }
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        textDecoration = if (task.status == TaskStatus.DONE) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (task.status == TaskStatus.DONE) clay.textMuted else clay.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (task.notes.isNotBlank()) {
                    Text(task.notes, style = MaterialTheme.typography.bodySmall, color = clay.textMuted, maxLines = 2)
                }
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    item { ClayTagBadge(text = task.category.label, color = categoryColor(task.category)) }
                    item {
                        ClayFilterChip(
                            selected = task.priority == TaskPriority.HIGH,
                            onClick = { viewModel.cycleTaskPriority(task.id) },
                            label = "${task.priority.label} ↻"
                        )
                    }
                    item { ClayTagBadge(text = "${task.estimateMinutes}m", color = clay.textMuted) }
                    if (task.dueDate.isNotBlank()) {
                        item {
                            ClayTagBadge(
                                text = if (isOverdue) "Overdue ${task.dueDate}" else task.dueDate,
                                color = if (isOverdue) StatusDanger else clay.textMuted
                            )
                        }
                    }
                }
            }
            Column {
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit task", tint = clay.accent)
                    }
                    IconButton(onClick = { expandSubtasks = !expandSubtasks }) {
                        Icon(Icons.Default.Checklist, contentDescription = "Toggle subtasks", tint = clay.coderTeal)
                    }
                }
                Row {
                    IconButton(onClick = { viewModel.breakdownTask(task) }) {
                        Icon(Icons.Default.AccountTree, contentDescription = "Break down into subtasks", tint = clay.accent)
                    }
                    IconButton(onClick = { viewModel.deleteTask(task.id) }) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete task", tint = StatusDanger)
                    }
                }
            }
        }

        if (expandSubtasks || task.subtasks.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            task.subtasks.forEach { sub ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Checkbox(
                        checked = sub.done,
                        onCheckedChange = { viewModel.toggleTaskSubtask(task.id, sub.id) }
                    )
                    Text(
                        text = sub.text,
                        style = MaterialTheme.typography.bodySmall.copy(
                            textDecoration = if (sub.done) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = if (sub.done) clay.textMuted else clay.textPrimary
                    )
                }
            }
            if (expandSubtasks) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newSubtask,
                        onValueChange = { newSubtask = it },
                        placeholder = { Text("Add subtask...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        viewModel.addTaskSubtask(task.id, newSubtask)
                        newSubtask = ""
                    }) {
                        Text("+ Add")
                    }
                }
            }
        }
    }
}

@Composable
fun AddTaskDialog(
    goals: List<GoalItem>,
    existing: TaskItem? = null,
    onDismiss: () -> Unit,
    onSave: (String, String, LifeCategory, TaskPriority, String, Int, String?) -> Unit
) {
    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var notes by remember(existing) { mutableStateOf(existing?.notes ?: "") }
    var category by remember(existing) { mutableStateOf(existing?.category ?: LifeCategory.ACADEMICS) }
    var priority by remember(existing) { mutableStateOf(existing?.priority ?: TaskPriority.MEDIUM) }
    var dueDate by remember(existing) { mutableStateOf(existing?.dueDate?.ifBlank { SampleData.todayStr() } ?: SampleData.todayStr()) }
    var estimate by remember(existing) { mutableStateOf((existing?.estimateMinutes ?: 30).toString()) }
    var linkedGoalId by remember(existing) { mutableStateOf(existing?.linkedGoalId) }

    ClayGlassDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Create Task" else "Edit Task") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes / Context") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dueDate,
                        onValueChange = { dueDate = it },
                        label = { Text("Due (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = estimate,
                        onValueChange = { estimate = it.filter { c -> c.isDigit() } },
                        label = { Text("Mins") },
                        singleLine = true,
                        modifier = Modifier.width(80.dp)
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(TaskPriority.entries) { p ->
                        ClayFilterChip(selected = priority == p, onClick = { priority = p }, label = p.label)
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(LifeCategory.entries) { c ->
                        ClayFilterChip(selected = category == c, onClick = { category = c }, label = c.label)
                    }
                }
                if (goals.isNotEmpty() && existing == null) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(goals) { g ->
                            ClayFilterChip(
                                selected = linkedGoalId == g.id,
                                onClick = { linkedGoalId = if (linkedGoalId == g.id) null else g.id },
                                label = "Goal: ${g.title.take(16)}"
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            ClayPillButton(
                text = if (existing == null) "Add Task" else "Save Changes",
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(title, notes, category, priority, dueDate, estimate.toIntOrNull() ?: 30, linkedGoalId)
                    }
                }
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
