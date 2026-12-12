package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import com.example.data.MasterEngines
import com.example.data.SampleData
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.LocalNexoraClay
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.viewmodel.NexoraViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.TimeUnit

@Composable
fun AcademicScreen(
    state: NexoraState,
    viewModel: NexoraViewModel
) {
    val clay = LocalNexoraClay.current
    var tab by remember { mutableIntStateOf(0) } // 0=Chapters, 1=7-Step Session, 2=Error Archive, 3=Exams
    var subjectFilter by remember { mutableStateOf<String?>(null) }
    var weakOnly by remember { mutableStateOf(false) }
    var showAddChapter by remember { mutableStateOf(false) }
    var showAddMistake by remember { mutableStateOf(false) }
    var showAddExam by remember { mutableStateOf(false) }
    var revisingChapter by remember { mutableStateOf<AcademicChapter?>(null) }
    var mockExamTarget by remember { mutableStateOf<ExamItem?>(null) }
    var doubtChapterTarget by remember { mutableStateOf<AcademicChapter?>(null) }
    var homeworkChapterTarget by remember { mutableStateOf<AcademicChapter?>(null) }

    val today = remember { SampleData.todayStr() }
    val subjects = remember(state.chapters) { state.chapters.map { it.subject }.distinct() }
    val sortedChapters = remember(state.chapters, subjectFilter, weakOnly, today) {
        state.chapters
            .filter { subjectFilter == null || it.subject == subjectFilter }
            .filter { ch ->
                if (!weakOnly) true
                else ch.masteryState != ChapterMasteryState.UNDERSTOOD ||
                    ch.confidence <= 3 ||
                    (ch.nextReviewDate.isNotEmpty() && ch.nextReviewDate <= today)
            }
            .sortedBy { it.orderIndex }
    }

    val syllabusPercent = remember(state.chapters) {
        if (state.chapters.isEmpty()) 0
        else {
            val masteredCount = state.chapters.count {
                it.status == ChapterStatus.MASTERED || it.masteryState == ChapterMasteryState.UNDERSTOOD
            }
            (masteredCount * 100) / state.chapters.size
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("academic_screen"),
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
                    Text("Class 7 Study Command", style = MaterialTheme.typography.headlineSmall, color = clay.textPrimary)
                    Text("1-1-3-7-30 spaced revision, doubts, Error Archive & guided sessions", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                }
                if (tab != 1) {
                    ClayPillButton(
                        text = when (tab) {
                            0 -> "+ Chapter"
                            2 -> "+ Mistake"
                            else -> "+ Exam"
                        },
                        onClick = {
                            when (tab) {
                                0 -> showAddChapter = true
                                2 -> showAddMistake = true
                                else -> showAddExam = true
                            }
                        },
                        modifier = Modifier.testTag("academic_add_btn")
                    )
                }
            }
        }

        item {
            ClaySegmentedControl(
                options = listOf("Syllabus", "7-Step", "Errors", "Exams"),
                selectedIndex = tab,
                onSelect = { tab = it }
            )
        }

        when (tab) {
            0 -> {
                val dueCount = state.chapters.count { it.nextReviewDate.isNotEmpty() && it.nextReviewDate <= today && it.status != ChapterStatus.MASTERED }
                val homeworkPendingCount = state.chapters.count { it.homeworkPending }
                val totalDoubtsCount = state.chapters.sumOf { it.doubts.size }

                item {
                    ClayCard(elevated = true, accentGlow = if (dueCount > 0) StatusWarning else clay.accent) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Subject Syllabus Dashboard", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                                Text(
                                    text = if (state.chapters.isEmpty()) "Load Class 7 starter chapters or add your own subjects."
                                    else "$syllabusPercent% understood • $dueCount due • $homeworkPendingCount homework • $totalDoubtsCount doubts",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = clay.textMuted
                                )
                            }
                            ProgressRingCanvas(
                                progress = syllabusPercent / 100f,
                                label = "$syllabusPercent%",
                                subLabel = "${state.chapters.size} Ch",
                                ringSize = 74.dp,
                                accent = StatusSuccess
                            )
                        }
                        if (subjects.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            subjects.forEach { subj ->
                                val subCh = state.chapters.filter { it.subject == subj }
                                val pct = if (subCh.isEmpty()) 0 else (subCh.count {
                                    it.masteryState == ChapterMasteryState.UNDERSTOOD || it.status == ChapterStatus.MASTERED
                                } * 100) / subCh.size
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(subj, style = MaterialTheme.typography.labelMedium, color = clay.textPrimary, modifier = Modifier.width(100.dp))
                                    LinearProgressIndicator(
                                        progress = { pct / 100f },
                                        modifier = Modifier.weight(1f).height(7.dp).clip(RoundedCornerShape(4.dp)),
                                        color = clay.accent,
                                        trackColor = clay.cardElevated
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("$pct%", style = MaterialTheme.typography.labelSmall, color = clay.accent)
                                }
                            }
                        }
                        if (state.chapters.isEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            ClayPillButton(
                                text = "Load Class 7 Starter Pack",
                                onClick = { viewModel.seedClass7StarterChapters() },
                                modifier = Modifier.fillMaxWidth().testTag("seed_class7_btn")
                            )
                        }
                    }
                }

                // Weekly Academic Report Summary
                item {
                    val studyMins = state.studySessions.sumOf { it.durationMinutes }
                    ClayCard(accentGlow = StatusInfo) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Weekly Academic Report", style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                                Text(
                                    "${state.studySessions.size} guided sessions • ${studyMins}m logged • ${state.mistakes.count { !it.resolved }} open errors",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = clay.textMuted
                                )
                            }
                            if (state.chapters.isNotEmpty()) {
                                TextButton(onClick = { viewModel.seedClass7StarterChapters() }) {
                                    Text("+ Class 7 Pack")
                                }
                            }
                        }
                    }
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            ClayFilterChip(selected = subjectFilter == null && !weakOnly, onClick = { subjectFilter = null; weakOnly = false }, label = "All")
                        }
                        item {
                            ClayFilterChip(selected = weakOnly, onClick = { weakOnly = !weakOnly }, label = "Weak / Due")
                        }
                        items(subjects) { subj ->
                            ClayFilterChip(
                                selected = subjectFilter == subj,
                                onClick = { subjectFilter = if (subjectFilter == subj) null else subj },
                                label = subj
                            )
                        }
                    }
                }

                items(sortedChapters, key = { it.id }) { ch ->
                    val isDue = ch.nextReviewDate.isNotEmpty() && ch.nextReviewDate <= today && ch.status != ChapterStatus.MASTERED
                    ClayCard(accentGlow = if (isDue) StatusWarning else clay.accent) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    item { ClayTagBadge(text = ch.subject, color = clay.accent) }
                                    item {
                                        ClayTagBadge(
                                            text = ch.masteryState.label,
                                            color = when (ch.masteryState) {
                                                ChapterMasteryState.UNDERSTOOD -> StatusSuccess
                                                ChapterMasteryState.NEEDS_PRACTICE -> StatusInfo
                                                ChapterMasteryState.NEEDS_REVISION -> StatusWarning
                                            }
                                        )
                                    }
                                    if (isDue) item { ClayTagBadge(text = "DUE", color = StatusWarning) }
                                    if (ch.homeworkPending) item { ClayTagBadge(text = "HW PENDING", color = StatusDanger) }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(ch.title, style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                                Text(
                                    text = "Confidence ${ch.confidence}/5 • Next: ${ch.nextReviewDate.ifEmpty { today }} (${ch.intervalDays}d) • Reviews: ${ch.revisionCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = clay.textMuted
                                )
                                if (ch.notes.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(ch.notes, style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                                }
                                if (ch.homeworkNote.isNotBlank()) {
                                    Spacer(Modifier.height(3.dp))
                                    Text("HW: ${ch.homeworkNote}", style = MaterialTheme.typography.labelSmall, color = if (ch.homeworkPending) StatusWarning else StatusSuccess)
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Row {
                                    IconButton(onClick = { viewModel.moveChapterOrder(ch.id, -1) }) {
                                        Icon(Icons.Default.ArrowUpward, contentDescription = "Move chapter up")
                                    }
                                    IconButton(onClick = { viewModel.moveChapterOrder(ch.id, 1) }) {
                                        Icon(Icons.Default.ArrowDownward, contentDescription = "Move chapter down")
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        // Mastery State quick selector
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(ChapterMasteryState.entries) { ms ->
                                ClayFilterChip(
                                    selected = ch.masteryState == ms,
                                    onClick = { viewModel.setChapterMastery(ch.id, ms) },
                                    label = ms.label
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        // 1-1-3-7-30 Spaced Revision Engine Quick Schedule
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("1-1-3-7-30:", style = MaterialTheme.typography.labelSmall, color = clay.textMuted)
                            MasterEngines.REVISION_INTERVALS.forEach { days ->
                                ClayFilterChip(
                                    selected = ch.intervalDays == days,
                                    onClick = { viewModel.setChapterMastery(ch.id, ch.masteryState, manualIntervalDays = days) },
                                    label = if (days == 0) "Today" else "${days}d"
                                )
                            }
                        }

                        if (ch.doubts.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            Text("Doubts (${ch.doubts.size}):", style = MaterialTheme.typography.labelSmall, color = StatusWarning)
                            ch.doubts.forEachIndexed { idx, d ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("• $d", style = MaterialTheme.typography.bodySmall, color = clay.textPrimary, modifier = Modifier.weight(1f))
                                    IconButton(
                                        onClick = { viewModel.removeChapterDoubt(ch.id, idx) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = "Mark doubt resolved", tint = StatusSuccess, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                TextButton(onClick = { revisingChapter = ch }) { Text("Confidence Rate") }
                            }
                            item {
                                TextButton(onClick = { homeworkChapterTarget = ch }) {
                                    Text(if (ch.homeworkPending) "Update HW" else "+ Homework")
                                }
                            }
                            item {
                                TextButton(onClick = { doubtChapterTarget = ch }) { Text("+ Doubt") }
                            }
                            item {
                                TextButton(onClick = {
                                    viewModel.addFlashcard(ch.subject, ch.title, ch.notes.ifBlank { "Key concepts for ${ch.title}" })
                                }) { Text("+ Card") }
                            }
                        }
                    }
                }
            }

            1 -> {
                // 7-Step Guided Study Session Engine
                item {
                    GuidedSevenStepStudyPanel(state = state, viewModel = viewModel)
                }
                if (state.studySessions.isNotEmpty()) {
                    item {
                        Text("Completed Study Sessions", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                    }
                    items(state.studySessions, key = { it.id }) { ss ->
                        ClayCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        ClayTagBadge(text = ss.subject, color = clay.accent)
                                        ClayTagBadge(text = "${ss.durationMinutes}m", color = StatusInfo)
                                        ClayTagBadge(text = "Next +${ss.nextRevisionIntervalDays}d", color = StatusSuccess)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(ss.topic, style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                                    if (ss.completedSummary.isNotBlank()) {
                                        Text(ss.completedSummary, style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                                    }
                                }
                                Text("${ss.understandingRating}/5", style = MaterialTheme.typography.titleMedium, color = clay.accent)
                            }
                        }
                    }
                }
            }

            2 -> {
                if (state.mistakes.isEmpty()) {
                    item {
                        ClayCard {
                            Text("Error Archive is clean! Log tricky questions or slip-ups here to make them permanent strengths.", style = MaterialTheme.typography.bodyMedium, color = clay.textMuted)
                        }
                    }
                } else {
                    items(state.mistakes, key = { it.id }) { m ->
                        ClayCard(accentGlow = if (m.resolved) StatusSuccess else StatusDanger) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ClayTagBadge(text = m.subject, color = clay.accent)
                                    ClayTagBadge(text = m.errorType, color = StatusWarning)
                                }
                                ClayFilterChip(
                                    selected = m.resolved,
                                    onClick = { viewModel.toggleMistakeResolved(m.id) },
                                    label = if (m.resolved) "Mastered" else "Review"
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text("${m.topic}: ${m.mistakeDetail}", style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                            Spacer(Modifier.height(4.dp))
                            Text("Fix: ${m.correction}", style = MaterialTheme.typography.bodySmall, color = StatusSuccess)
                        }
                    }
                }
            }

            else -> {
                if (state.exams.isEmpty()) {
                    item {
                        ClayCard {
                            Text("No upcoming exams scheduled. Tap '+ Exam' to track countdowns, checklists, and practice scores.", style = MaterialTheme.typography.bodySmall, color = clay.textMuted)
                        }
                    }
                }
                items(state.exams, key = { it.id }) { exam ->
                    val daysUntil = remember(exam.examDate, today) { daysBetweenDates(today, exam.examDate) }
                    ClayCard(elevated = true, accentGlow = clay.accent) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ClayTagBadge(text = "${exam.subject} • ${exam.examDate}", color = clay.accent)
                                    if (daysUntil != null) {
                                        val badgeLabel = when {
                                            daysUntil < 0 -> "Completed"
                                            daysUntil == 0L -> "TODAY"
                                            else -> "${daysUntil}d left"
                                        }
                                        ClayTagBadge(
                                            text = badgeLabel,
                                            color = if (daysUntil in 0..5) StatusWarning else StatusInfo
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(exam.title, style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                                Text("Target: ${exam.targetPercent}%", style = MaterialTheme.typography.labelSmall, color = clay.textMuted)
                            }
                            TextButton(onClick = { mockExamTarget = exam }) {
                                Text("+ Mock Score")
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        exam.checklist.forEach { item ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = item.done,
                                    onCheckedChange = { viewModel.toggleExamChecklist(exam.id, item.id) }
                                )
                                Text(item.text, style = MaterialTheme.typography.bodySmall, color = clay.textPrimary)
                            }
                        }
                        if (exam.mockScores.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            Text("Practice / Mock Scores:", style = MaterialTheme.typography.labelMedium, color = clay.accent)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                                items(exam.mockScores) { ms ->
                                    ClayTagBadge(
                                        text = "${ms.label}: ${ms.scorePercent}%",
                                        color = if (ms.scorePercent >= exam.targetPercent) StatusSuccess else StatusWarning
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    revisingChapter?.let { ch ->
        var conf by remember { mutableIntStateOf(ch.confidence) }
        ClayGlassDialog(
            onDismissRequest = { revisingChapter = null },
            title = { Text("Log Spaced Revision") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${ch.subject}: ${ch.title}")
                    Text("Rate your recall confidence (1 = shaky, 5 = effortless):")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..5).forEach { c ->
                            ClayFilterChip(selected = conf == c, onClick = { conf = c }, label = "$c")
                        }
                    }
                }
            },
            confirmButton = {
                ClayPillButton(text = "Save & Schedule", onClick = {
                    viewModel.logChapterRevision(ch.id, conf)
                    revisingChapter = null
                })
            },
            dismissButton = { TextButton(onClick = { revisingChapter = null }) { Text("Cancel") } }
        )
    }

    homeworkChapterTarget?.let { ch ->
        var hwNote by remember(ch) { mutableStateOf(ch.homeworkNote) }
        ClayGlassDialog(
            onDismissRequest = { homeworkChapterTarget = null },
            title = { Text("Homework Manager") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${ch.subject}: ${ch.title}", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = hwNote,
                        onValueChange = { hwNote = it },
                        label = { Text("Homework Task / Exercise") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (ch.homeworkPending) {
                        TextButton(onClick = {
                            viewModel.toggleChapterHomework(ch.id, null)
                            homeworkChapterTarget = null
                        }) {
                            Text("Mark Current Homework Completed", color = StatusSuccess)
                        }
                    }
                }
            },
            confirmButton = {
                ClayPillButton(text = "Save Homework", onClick = {
                    viewModel.toggleChapterHomework(ch.id, hwNote.ifBlank { "Complete chapter exercises" })
                    homeworkChapterTarget = null
                })
            },
            dismissButton = { TextButton(onClick = { homeworkChapterTarget = null }) { Text("Cancel") } }
        )
    }

    doubtChapterTarget?.let { ch ->
        var doubt by remember { mutableStateOf("") }
        ClayGlassDialog(
            onDismissRequest = { doubtChapterTarget = null },
            title = { Text("Log Question / Doubt") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${ch.subject}: ${ch.title}", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = doubt,
                        onValueChange = { doubt = it },
                        label = { Text("What felt unclear or tricky?") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                ClayPillButton(text = "Add Doubt", onClick = {
                    if (doubt.isNotBlank()) {
                        viewModel.addChapterDoubt(ch.id, doubt)
                        doubtChapterTarget = null
                    }
                })
            },
            dismissButton = { TextButton(onClick = { doubtChapterTarget = null }) { Text("Cancel") } }
        )
    }

    if (showAddChapter) {
        var subject by remember { mutableStateOf("Mathematics") }
        var title by remember { mutableStateOf("") }
        var interval by remember { mutableStateOf("1") }
        var notes by remember { mutableStateOf("") }
        ClayGlassDialog(
            onDismissRequest = { showAddChapter = false },
            title = { Text("Add Class 7 Chapter") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true)
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Chapter Title") }, singleLine = true)
                    OutlinedTextField(value = interval, onValueChange = { interval = it.filter { c -> c.isDigit() } }, label = { Text("Initial Interval (0/1/3/7/30 days)") }, singleLine = true)
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Key Focus Notes") })
                }
            },
            confirmButton = {
                ClayPillButton(text = "Add", onClick = {
                    if (title.isNotBlank()) {
                        viewModel.addChapter(subject, title, interval.toIntOrNull() ?: 1, notes)
                        showAddChapter = false
                    }
                })
            },
            dismissButton = { TextButton(onClick = { showAddChapter = false }) { Text("Cancel") } }
        )
    }

    if (showAddMistake) {
        var subject by remember { mutableStateOf("Mathematics") }
        var topic by remember { mutableStateOf("") }
        var detail by remember { mutableStateOf("") }
        var correction by remember { mutableStateOf("") }
        var errorType by remember { mutableStateOf("Concept Gap") }
        ClayGlassDialog(
            onDismissRequest = { showAddMistake = false },
            title = { Text("Log Error Archive Entry") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true)
                    OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Topic") }, singleLine = true)
                    OutlinedTextField(value = detail, onValueChange = { detail = it }, label = { Text("What went wrong?") })
                    OutlinedTextField(value = correction, onValueChange = { correction = it }, label = { Text("Correct Rule / Fix") })
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("Concept Gap", "Careless", "Formula", "Time Pressure")) { t ->
                            ClayFilterChip(selected = errorType == t, onClick = { errorType = t }, label = t)
                        }
                    }
                }
            },
            confirmButton = {
                ClayPillButton(text = "Save", onClick = {
                    if (topic.isNotBlank() && detail.isNotBlank()) {
                        viewModel.addMistake(subject, topic, detail, correction, errorType)
                        showAddMistake = false
                    }
                })
            },
            dismissButton = { TextButton(onClick = { showAddMistake = false }) { Text("Cancel") } }
        )
    }

    if (showAddExam) {
        var subject by remember { mutableStateOf("Science") }
        var title by remember { mutableStateOf("") }
        var date by remember { mutableStateOf(SampleData.offsetDateStr(14)) }
        var target by remember { mutableStateOf("90") }
        ClayGlassDialog(
            onDismissRequest = { showAddExam = false },
            title = { Text("Add Exam Plan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true)
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Exam Name") }, singleLine = true)
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true)
                    OutlinedTextField(value = target, onValueChange = { target = it.filter { c -> c.isDigit() } }, label = { Text("Target %") }, singleLine = true)
                }
            },
            confirmButton = {
                ClayPillButton(text = "Add", onClick = {
                    if (title.isNotBlank()) {
                        viewModel.addExam(subject, title, date, target.toIntOrNull() ?: 90)
                        showAddExam = false
                    }
                })
            },
            dismissButton = { TextButton(onClick = { showAddExam = false }) { Text("Cancel") } }
        )
    }

    mockExamTarget?.let { exam ->
        var label by remember { mutableStateOf("Practice Set") }
        var score by remember { mutableStateOf("85") }
        ClayGlassDialog(
            onDismissRequest = { mockExamTarget = null },
            title = { Text("Log Practice Score") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Paper Label") }, singleLine = true)
                    OutlinedTextField(value = score, onValueChange = { score = it.filter { c -> c.isDigit() } }, label = { Text("Score %") }, singleLine = true)
                }
            },
            confirmButton = {
                ClayPillButton(text = "Save", onClick = {
                    viewModel.addMockScore(exam.id, label, score.toIntOrNull() ?: 85)
                    mockExamTarget = null
                })
            },
            dismissButton = { TextButton(onClick = { mockExamTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun GuidedSevenStepStudyPanel(
    state: NexoraState,
    viewModel: NexoraViewModel
) {
    val clay = LocalNexoraClay.current
    val subjectOptions = remember(state.chapters) {
        (listOf("Mathematics", "Science", "Computing", "English", "Social Science") + state.chapters.map { it.subject }).distinct()
    }
    var selectedSubject by remember { mutableStateOf(subjectOptions.first()) }
    var selectedChapterId by remember { mutableStateOf<String?>(null) }
    var topicTitle by remember { mutableStateOf("") }
    var durationMinutes by remember { mutableIntStateOf(25) }
    var remainingSecs by remember { mutableIntStateOf(25 * 60) }
    var timerRunning by remember { mutableStateOf(false) }
    var completedSummary by remember { mutableStateOf("") }
    var understanding by remember { mutableIntStateOf(4) }
    var nextInterval by remember { mutableIntStateOf(1) }

    LaunchedEffect(timerRunning) {
        while (timerRunning && remainingSecs > 0) {
            delay(1000L)
            remainingSecs--
            if (remainingSecs <= 0) {
                timerRunning = false
            }
        }
    }

    val matchingChapters = remember(state.chapters, selectedSubject) {
        state.chapters.filter { it.subject.equals(selectedSubject, ignoreCase = true) }
    }

    ClayCard(elevated = true, accentGlow = clay.accent) {
        Text("7-Step Guided Study Session", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
        Spacer(Modifier.height(6.dp))

        Text("1. Choose Subject", style = MaterialTheme.typography.labelMedium, color = clay.accent)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 4.dp)) {
            items(subjectOptions) { subj ->
                ClayFilterChip(
                    selected = selectedSubject == subj,
                    onClick = {
                        selectedSubject = subj
                        selectedChapterId = null
                    },
                    label = subj
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        Text("2. Select Chapter or Topic", style = MaterialTheme.typography.labelMedium, color = clay.accent)
        if (matchingChapters.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                items(matchingChapters) { ch ->
                    ClayFilterChip(
                        selected = selectedChapterId == ch.id,
                        onClick = {
                            selectedChapterId = ch.id
                            topicTitle = ch.title
                        },
                        label = ch.title
                    )
                }
            }
        }
        OutlinedTextField(
            value = topicTitle,
            onValueChange = { topicTitle = it },
            label = { Text("Topic being studied") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))
        Text("3. Set Study Duration", style = MaterialTheme.typography.labelMedium, color = clay.accent)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 4.dp)) {
            listOf(15, 25, 45, 60).forEach { mins ->
                ClayFilterChip(
                    selected = durationMinutes == mins,
                    onClick = {
                        durationMinutes = mins
                        if (!timerRunning) remainingSecs = mins * 60
                    },
                    label = "${mins}m"
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Text("4. Study Timer", style = MaterialTheme.typography.labelMedium, color = clay.accent)
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val mm = remainingSecs / 60
            val ss = remainingSecs % 60
            Text(
                text = String.format(Locale.US, "%02d:%02d", mm, ss),
                style = MaterialTheme.typography.headlineMedium,
                color = if (timerRunning) StatusSuccess else clay.textPrimary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ClayPillButton(
                    text = if (timerRunning) "Pause" else "Start Timer",
                    onClick = { timerRunning = !timerRunning },
                    modifier = Modifier.testTag("guided_study_timer_btn")
                )
                ClayPillButton(
                    text = "Reset",
                    onClick = {
                        timerRunning = false
                        remainingSecs = durationMinutes * 60
                    },
                    filled = false
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Text("5. Record What Was Completed", style = MaterialTheme.typography.labelMedium, color = clay.accent)
        OutlinedTextField(
            value = completedSummary,
            onValueChange = { completedSummary = it },
            label = { Text("Summary of problems solved or concepts learned") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))
        Text("6. Rate Understanding (1–5)", style = MaterialTheme.typography.labelMedium, color = clay.accent)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 4.dp)) {
            (1..5).forEach { r ->
                ClayFilterChip(selected = understanding == r, onClick = { understanding = r }, label = "$r")
            }
        }

        Spacer(Modifier.height(8.dp))
        Text("7. Schedule Next Revision (1-1-3-7-30)", style = MaterialTheme.typography.labelMedium, color = clay.accent)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 4.dp)) {
            MasterEngines.REVISION_INTERVALS.forEach { d ->
                ClayFilterChip(
                    selected = nextInterval == d,
                    onClick = { nextInterval = d },
                    label = if (d == 0) "Today" else "${d}d"
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        ClayPillButton(
            text = "Save Study Session & Schedule Revision",
            onClick = {
                viewModel.logGuidedStudySession(
                    subject = selectedSubject,
                    topic = topicTitle.ifBlank { "$selectedSubject Study" },
                    chapterId = selectedChapterId,
                    durationMinutes = durationMinutes,
                    completedSummary = completedSummary,
                    understandingRating = understanding,
                    nextRevisionIntervalDays = nextInterval
                )
                timerRunning = false
                remainingSecs = durationMinutes * 60
                completedSummary = ""
            },
            modifier = Modifier.fillMaxWidth().testTag("save_guided_study_btn")
        )
    }
}

private fun daysBetweenDates(fromIso: String, toIso: String): Long? = runCatching {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val d1 = sdf.parse(fromIso) ?: return null
    val d2 = sdf.parse(toIso) ?: return null
    TimeUnit.MILLISECONDS.toDays(d2.time - d1.time)
}.getOrNull()
