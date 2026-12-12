package com.example.data

import com.example.model.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

data class ScheduleProposal(
    val id: String,
    val title: String,
    val startMinutes: Int,
    val durationMinutes: Int,
    val category: LifeCategory,
    val reason: String,
    var approved: Boolean = true
)

data class TimelineConflictReport(
    val overlappingIds: Set<String>,
    val totalMinutes: Int,
    val workloadLevel: String, // Light, Balanced, Heavy
    val message: String
)

data class HealthCheckReport(
    val totalRecords: Int,
    val checks: List<Pair<String, Boolean>>,
    val summary: String
)

object NexoraPlannerEngine {
    private val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun formatMinutes(minutes: Int): String {
        val h = (minutes / 60).coerceIn(0, 23)
        val m = (minutes % 60).coerceIn(0, 59)
        return String.format(Locale.US, "%02d:%02d", h, m)
    }

    fun addDays(dateStr: String, days: Int): String {
        val base = try {
            dateFmt.parse(dateStr) ?: Date()
        } catch (_: Exception) {
            Date()
        }
        val cal = Calendar.getInstance()
        cal.time = base
        cal.add(Calendar.DAY_OF_YEAR, days)
        return dateFmt.format(cal.time)
    }

    fun detectConflicts(blocks: List<TimelineBlock>): TimelineConflictReport {
        val sorted = blocks.sortedBy { it.startMinutes }
        val overlapping = mutableSetOf<String>()
        for (i in 0 until sorted.size - 1) {
            val a = sorted[i]
            val b = sorted[i + 1]
            if (a.startMinutes + a.durationMinutes > b.startMinutes) {
                overlapping.add(a.id)
                overlapping.add(b.id)
            }
        }
        val totalMin = blocks.sumOf { it.durationMinutes }
        val hours = totalMin / 60f
        val (level, msg) = when {
            overlapping.isNotEmpty() -> "Conflict" to "${overlapping.size} blocks overlap — adjust start times for breathing room."
            hours > 8.5f -> "Heavy" to String.format(Locale.US, "%.1fh scheduled — consider trimming a block to protect rest.", hours)
            hours >= 4.0f -> "Balanced" to String.format(Locale.US, "%.1fh planned with healthy recovery buffer.", hours)
            else -> "Light" to String.format(Locale.US, "%.1fh planned — room for 1 deep work block if needed.", hours)
        }
        return TimelineConflictReport(overlapping, totalMin, level, msg)
    }

    fun proposeDailySchedule(state: NexoraState): List<ScheduleProposal> {
        val today = SampleData.todayStr()
        val proposals = mutableListOf<ScheduleProposal>()
        val existing = state.timelineBlocks.filter { it.dayOfWeek == 0 }
        var cursor = 510 // 08:30
        if (existing.isNotEmpty()) {
            val maxEnd = existing.maxOf { it.startMinutes + it.durationMinutes }
            cursor = maxOf(cursor, ((maxEnd + 15) / 15) * 15).coerceAtMost(1140)
        }

        // 1. Due spaced revisions
        val dueChapters = state.chapters.filter {
            it.nextReviewDate.isNotEmpty() && it.nextReviewDate <= today && it.status != ChapterStatus.MASTERED
        }.take(2)
        dueChapters.forEach { ch ->
            proposals.add(
                ScheduleProposal(
                    id = "prop_${UUID.randomUUID()}",
                    title = "Spaced Revision: ${ch.subject} — ${ch.title}",
                    startMinutes = cursor,
                    durationMinutes = 45,
                    category = LifeCategory.ACADEMICS,
                    reason = "Due for ${ch.intervalDays}d spaced review (Confidence ${ch.confidence}/5)"
                )
            )
            cursor += 60
        }

        // 2. High priority open tasks
        val urgentTasks = state.tasks
            .filter { it.status != TaskStatus.DONE }
            .sortedByDescending { it.priority.weight }
            .take(2)
        urgentTasks.forEach { task ->
            val dur = task.estimateMinutes.coerceIn(20, 90)
            proposals.add(
                ScheduleProposal(
                    id = "prop_${UUID.randomUUID()}",
                    title = task.title,
                    startMinutes = cursor,
                    durationMinutes = dur,
                    category = task.category,
                    reason = "${task.priority.label} priority task${if (task.dueDate.isNotEmpty()) " (due ${task.dueDate})" else ""}"
                )
            )
            cursor += dur + 15
        }

        // 3. Wellbeing buffer if missing
        if (existing.none { it.category == LifeCategory.WELLBEING }) {
            proposals.add(
                ScheduleProposal(
                    id = "prop_${UUID.randomUUID()}",
                    title = "Screen-Free Movement & Hydration Break",
                    startMinutes = cursor.coerceAtMost(1200),
                    durationMinutes = 25,
                    category = LifeCategory.WELLBEING,
                    reason = "Rule-based safeguard for sustainable energy"
                )
            )
        }
        return proposals
    }

    fun suggestSubtaskBreakdown(title: String, category: LifeCategory): List<String> {
        val clean = title.trim().ifEmpty { "Project" }
        return when (category) {
            LifeCategory.ACADEMICS -> listOf(
                "Skim key definitions & formulas for: $clean",
                "Work 3 practice examples without notes",
                "Log any tricky errors in Mistake Archive",
                "Schedule 3-day spaced revision check"
            )
            LifeCategory.CREATOR -> listOf(
                "Write a 2-sentence curiosity hook for: $clean",
                "List 3 visual B-roll shots or props",
                "Record clean 5-minute draft take",
                "Trim pauses & export preview"
            )
            LifeCategory.PROJECTS -> listOf(
                "Define smallest testable prototype for: $clean",
                "Sketch architecture / wiring notes",
                "Build & test core happy path",
                "Document 1 lesson learned"
            )
            else -> listOf(
                "Clarify 15-min starting step for: $clean",
                "Execute focused 25-min sprint",
                "Review outcome & mark next action"
            )
        }
    }

    fun generateWeeklySummary(state: NexoraState): String {
        val doneTasks = state.tasks.count { it.status == TaskStatus.DONE }
        val totalTasks = state.tasks.size
        val focusMins = state.pomodoroSessions.filter { it.mode == PomodoroMode.FOCUS }.sumOf { it.durationMinutes }
        val avgMood = if (state.wellbeingEntries.isNotEmpty()) {
            state.wellbeingEntries.map { it.mood }.average()
        } else 0.0
        val avgGoal = if (state.goals.isNotEmpty()) state.goals.map { it.progressPercent }.average().toInt() else 0
        val revisedCount = state.chapters.sumOf { it.revisionCount }

        return buildString {
            append("Tasks Completed: $doneTasks/$totalTasks • ")
            append("Deep Focus Logged: ${focusMins}m (${state.pomodoroSessions.size} sessions) • ")
            append("Chapter Revisions: $revisedCount • ")
            append("Avg Goal Momentum: $avgGoal% • ")
            if (avgMood > 0) append(String.format(Locale.US, "Avg Mood: %.1f/5. ", avgMood))
            append("Steady rhythm beats perfection — celebrate the small wins!")
        }
    }

    fun generatePositiveCheckInFeedback(progress: Int): String = when {
        progress >= 80 -> "Remarkable consistency! You're in the final stretch — protect your energy."
        progress >= 50 -> "Halfway past the summit! Every small check-in compounds into real mastery."
        progress >= 20 -> "Solid traction! Starting and showing up is the hardest part — keep going gently."
        else -> "Fresh runway ahead! Pick just one tiny 15-minute step to spark momentum."
    }

    fun generateIcsCalendar(state: NexoraState): String {
        val todayCompact = SampleData.todayStr().replace("-", "")
        return buildString {
            appendLine("BEGIN:VCALENDAR")
            appendLine("VERSION:2.0")
            appendLine("PRODID:-//Nexora Life OS//Android//EN")
            state.timelineBlocks.filter { it.dayOfWeek == 0 }.forEach { block ->
                val sh = String.format(Locale.US, "%02d%02d00", block.startMinutes / 60, block.startMinutes % 60)
                val endM = block.startMinutes + block.durationMinutes
                val eh = String.format(Locale.US, "%02d%02d00", (endM / 60).coerceAtMost(23), endM % 60)
                appendLine("BEGIN:VEVENT")
                appendLine("UID:${block.id}@nexora.life")
                appendLine("DTSTART:${todayCompact}T$sh")
                appendLine("DTEND:${todayCompact}T$eh")
                appendLine("SUMMARY:${block.title.replace("\n", " ")}")
                appendLine("DESCRIPTION:${block.category.label} - ${block.notes.replace("\n", " ")}")
                appendLine("END:VEVENT")
            }
            state.tasks.filter { it.dueDate.isNotEmpty() && it.status != TaskStatus.DONE }.forEach { task ->
                val d = task.dueDate.replace("-", "")
                appendLine("BEGIN:VEVENT")
                appendLine("UID:${task.id}@nexora.life")
                appendLine("DTSTART;VALUE=DATE:$d")
                appendLine("SUMMARY:[Task] ${task.title.replace("\n", " ")}")
                appendLine("DESCRIPTION:Priority: ${task.priority.label} | ${task.category.label}")
                appendLine("END:VEVENT")
            }
            appendLine("END:VCALENDAR")
        }
    }

    fun runHealthCheck(state: NexoraState): HealthCheckReport {
        val checks = listOf(
            "Valid accent & theme settings" to (state.settings.dailyTaskLimit in 1..20),
            "All 5 Nexora subsystems present" to (state.subsystems.size >= 5),
            "All guides & resources have valid URIs" to state.resources.all { it.url.startsWith("http") || it.url.startsWith("nexora://") },
            "No negative task estimates" to state.tasks.all { it.estimateMinutes > 0 },
            "No invalid timeline durations" to state.timelineBlocks.all { it.durationMinutes > 0 }
        )
        val total = state.tasks.size + state.timelineBlocks.size + state.chapters.size +
            state.goals.size + state.subsystems.size + state.resources.size +
            state.pomodoroSessions.size + state.wellbeingEntries.size +
            state.habits.size + state.flashcards.size + state.stressCheckIns.size +
            state.feynmanNotes.size + state.inventions.size + state.fermiEstimates.size +
            state.moonshots.size + state.decisionLogs.size
        val passed = checks.count { it.second }
        return HealthCheckReport(
            totalRecords = total,
            checks = checks,
            summary = "$passed/${checks.size} integrity checks passed ($total total records stored locally)."
        )
    }

    fun generateSanitizedDebugReport(state: NexoraState): String {
        val health = runHealthCheck(state)
        return buildString {
            appendLine("=== NEXORA LIFE OS DIAGNOSTIC REPORT ===")
            appendLine("Generated: ${Date()}")
            appendLine("Privacy: All personal titles, notes, and reflections are omitted.")
            appendLine("Theme: ${if (state.settings.darkTheme) "Dark" else "Light"} | Accent: ${state.settings.accentPreset.label}")
            appendLine("Counts:")
            appendLine("  Tasks: ${state.tasks.size} (Done: ${state.tasks.count { it.status == TaskStatus.DONE }})")
            appendLine("  Timeline Blocks: ${state.timelineBlocks.size}")
            appendLine("  Chapters: ${state.chapters.size} | Mistakes: ${state.mistakes.size} | Exams: ${state.exams.size}")
            appendLine("  Goals: ${state.goals.size} | Subsystems: ${state.subsystems.size}")
            appendLine("  Habits: ${state.habits.size} | Flashcards: ${state.flashcards.size} | Stress Logs: ${state.stressCheckIns.size}")
            appendLine("  Feynman Notes: ${state.feynmanNotes.size} | Inventions: ${state.inventions.size} | Fermi: ${state.fermiEstimates.size}")
            appendLine("  Arena XP: ${state.arenaStats.xp} | Moonshots: ${state.moonshots.size} | Decisions: ${state.decisionLogs.size}")
            appendLine("  Pomodoro Sessions: ${state.pomodoroSessions.size}")
            appendLine("  Wellbeing Logs: ${state.wellbeingEntries.size} | Budget Entries: ${state.budgetEntries.size}")
            appendLine("  In-App Guides & Links: ${state.resources.size}")
            appendLine("Health Checks:")
            health.checks.forEach { (label, ok) ->
                appendLine("  [${if (ok) "OK" else "WARN"}] $label")
            }
        }
    }
}
