package com.example.data

import com.example.model.*
import java.util.Locale
import kotlin.math.pow

data class InterestSimulationResult(
    val principal: Double,
    val annualRatePercent: Double,
    val years: Int,
    val finalAmount: Double,
    val interestEarned: Double,
    val yearlyPoints: List<Pair<Int, Double>>
)

data class ProfitSimulationResult(
    val unitsSold: Int,
    val pricePerUnit: Double,
    val costPerUnit: Double,
    val fixedCost: Double,
    val revenue: Double,
    val totalCost: Double,
    val netProfit: Double,
    val marginPercent: Double
)

data class RealWeeklyReviewMetrics(
    val tasksCompleted: Int,
    val tasksTotal: Int,
    val studySessionsCount: Int,
    val studyMinutesTotal: Int,
    val subjectsCovered: List<String>,
    val focusSessionsCount: Int,
    val focusMinutesTotal: Int,
    val avgGoalProgress: Int,
    val avgDivisionProgress: Int,
    val upcomingDeadlinesCount: Int,
    val completedGoalsCount: Int,
    val suggestion: String
)

data class FinancialVocabCard(
    val term: String,
    val simpleMeaning: String,
    val everydayExample: String
)

data class ScamAwarenessCheck(
    val id: String,
    val redFlagTitle: String,
    val explanation: String,
    val safeHabit: String
)

data class NeedsWantsScenario(
    val item: String,
    val isNeed: Boolean,
    val reason: String
)

object MasterEngines {
    val REVISION_INTERVALS = listOf(0, 1, 3, 7, 30)

    fun nextIntervalDays(currentDays: Int, masteryState: ChapterMasteryState): Int = when (masteryState) {
        ChapterMasteryState.NEEDS_REVISION -> 0
        ChapterMasteryState.NEEDS_PRACTICE -> 1
        ChapterMasteryState.UNDERSTOOD -> when {
            currentDays <= 0 -> 1
            currentDays < 3 -> 3
            currentDays < 7 -> 7
            else -> 30
        }
    }

    fun calculateSimpleInterest(principal: Double, ratePercent: Double, years: Int): InterestSimulationResult {
        val p = principal.coerceAtLeast(0.0)
        val r = ratePercent.coerceIn(0.0, 50.0)
        val t = years.coerceIn(1, 50)
        val pts = (0..t).map { yr -> yr to (p + (p * r * yr) / 100.0) }
        val finalAmt = pts.last().second
        return InterestSimulationResult(p, r, t, finalAmt, finalAmt - p, pts)
    }

    fun calculateCompoundInterest(principal: Double, ratePercent: Double, years: Int): InterestSimulationResult {
        val p = principal.coerceAtLeast(0.0)
        val r = ratePercent.coerceIn(0.0, 50.0)
        val t = years.coerceIn(1, 50)
        val pts = (0..t).map { yr -> yr to (p * (1.0 + r / 100.0).pow(yr.toDouble())) }
        val finalAmt = pts.last().second
        return InterestSimulationResult(p, r, t, finalAmt, finalAmt - p, pts)
    }

    fun simulateProfit(unitsSold: Int, pricePerUnit: Double, costPerUnit: Double, fixedCost: Double): ProfitSimulationResult {
        val u = unitsSold.coerceAtLeast(0)
        val price = pricePerUnit.coerceAtLeast(0.0)
        val cost = costPerUnit.coerceAtLeast(0.0)
        val fixed = fixedCost.coerceAtLeast(0.0)
        val revenue = u * price
        val totalCost = fixed + (u * cost)
        val profit = revenue - totalCost
        val margin = if (revenue > 0.0) (profit / revenue) * 100.0 else 0.0
        return ProfitSimulationResult(u, price, cost, fixed, revenue, totalCost, profit, margin)
    }

    fun computeRealWeeklyMetrics(state: NexoraState): RealWeeklyReviewMetrics {
        val doneTasks = state.tasks.count { it.status == TaskStatus.DONE }
        val totalTasks = state.tasks.size
        val studyCount = state.studySessions.size
        val studyMins = state.studySessions.sumOf { it.durationMinutes }
        val subjects = (state.studySessions.map { it.subject } + state.chapters.map { it.subject })
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        val focusOnly = state.pomodoroSessions.filter { it.mode == PomodoroMode.FOCUS }
        val focusMins = focusOnly.sumOf { it.durationMinutes }
        val avgGoal = if (state.goals.isNotEmpty()) state.goals.map { it.progressPercent }.average().toInt() else 0
        val divProgressList = state.subsystems.map { sub ->
            if (sub.milestones.isEmpty()) 0 else (sub.milestones.count { it.done } * 100) / sub.milestones.size
        }
        val avgDiv = if (divProgressList.isNotEmpty()) divProgressList.average().toInt() else 0
        val today = SampleData.todayStr()
        val openDeadlines = state.tasks.count { it.status != TaskStatus.DONE && it.dueDate.isNotEmpty() && it.dueDate <= NexoraPlannerEngine.addDays(today, 7) } +
            state.exams.count { it.examDate.isNotEmpty() && it.examDate >= today }
        val completedGoals = state.goals.count { it.status == GoalStatus.COMPLETED || it.progressPercent >= 100 }

        val dueRevisions = state.chapters.count { it.nextReviewDate.isNotEmpty() && it.nextReviewDate <= today && it.masteryState != ChapterMasteryState.UNDERSTOOD }
        val unresolvedMistakes = state.mistakes.count { !it.resolved }
        val suggestion = when {
            dueRevisions > 0 -> "Prioritize $dueRevisions due spaced-revision chapter(s) in Study Command before adding new topics."
            unresolvedMistakes > 0 -> "Clear $unresolvedMistakes unresolved Error Archive item(s) to turn past slips into strengths."
            totalTasks == 0 && studyCount == 0 -> "Start small next week: add 2 Class 7 chapters or 1 calm 25-minute focus sprint."
            doneTasks < totalTasks -> "Pick the single highest-priority open task first and keep your daily list gentle."
            else -> "Balanced momentum! Protect sleep, add a 1-hour NEXORA Lab build block, and celebrate your consistency."
        }

        return RealWeeklyReviewMetrics(
            tasksCompleted = doneTasks,
            tasksTotal = totalTasks,
            studySessionsCount = studyCount,
            studyMinutesTotal = studyMins,
            subjectsCovered = subjects,
            focusSessionsCount = focusOnly.size,
            focusMinutesTotal = focusMins,
            avgGoalProgress = avgGoal,
            avgDivisionProgress = avgDiv,
            upcomingDeadlinesCount = openDeadlines,
            completedGoalsCount = completedGoals,
            suggestion = suggestion
        )
    }

    fun generateWorkspaceCsv(state: NexoraState): String = buildString {
        appendLine("Domain,Title,CategoryOrSubject,Status,DateOrDue,NotesOrDetail")
        fun esc(s: String): String = "\"${s.replace("\"", "\"\"").replace("\n", " ")}\""
        state.tasks.forEach { t ->
            appendLine("TASK,${esc(t.title)},${esc(t.category.label)},${t.status.label},${t.dueDate},${esc(t.notes)}")
        }
        state.chapters.forEach { c ->
            appendLine("CHAPTER,${esc(c.title)},${esc(c.subject)},${c.masteryState.label},${c.nextReviewDate},${esc(c.notes)}")
        }
        state.studySessions.forEach { ss ->
            appendLine("STUDY_SESSION,${esc(ss.topic)},${esc(ss.subject)},Rating:${ss.understandingRating}/5,${ss.date},${esc("${ss.durationMinutes}m - ${ss.completedSummary}")}")
        }
        state.goals.forEach { g ->
            appendLine("GOAL,${esc(g.title)},Goal,${g.progressPercent}%,${g.targetDate},${esc(g.reason)}")
        }
        state.subsystems.forEach { sub ->
            appendLine("NEXORA_LAB,${esc(sub.name)},Division,${sub.status.label},,${esc(sub.tagline)}")
        }
        state.ideas.forEach { idea ->
            appendLine("IDEA,${esc(idea.title)},${idea.category.label},${idea.status.label},,${esc(idea.problemSolved)}")
        }
        state.knowledgeNotes.forEach { kn ->
            appendLine("KNOWLEDGE,${esc(kn.title)},${kn.category.label},${esc(kn.tags.joinToString(";"))},,${esc(kn.content.take(120))}")
        }
        state.achievements.forEach { ach ->
            appendLine("ACHIEVEMENT,${esc(ach.title)},${ach.category.label},Achieved,${ach.date},${esc(ach.description)}")
        }
    }

    fun starterClass7Chapters(): List<AcademicChapter> {
        val today = SampleData.todayStr()
        return listOf(
            AcademicChapter("c7_m1", "Mathematics", "Integers & Number Properties", 0, 4, ChapterStatus.LEARNING, 1, today, 0, "", "Practice sign rules in multiplication & division.", ChapterMasteryState.NEEDS_PRACTICE, false, "Solve NCERT Ex 1.3 Q1-Q5"),
            AcademicChapter("c7_m2", "Mathematics", "Fractions & Decimals", 1, 4, ChapterStatus.LEARNING, 3, NexoraPlannerEngine.addDays(today, 2), 0, "", "Visualize decimal shifts before multiplying.", ChapterMasteryState.NEEDS_PRACTICE),
            AcademicChapter("c7_m3", "Mathematics", "Simple Linear Equations", 2, 3, ChapterStatus.NOT_STARTED, 1, today, 0, "", "Keep both sides balanced like a scale.", ChapterMasteryState.NEEDS_REVISION),
            AcademicChapter("c7_m4", "Mathematics", "Lines, Angles & Triangles", 3, 3, ChapterStatus.NOT_STARTED, 7, NexoraPlannerEngine.addDays(today, 7), 0, "", "Interior angle sum = 180 degrees."),
            AcademicChapter("c7_s1", "Science", "Nutrition in Plants & Animals", 4, 4, ChapterStatus.LEARNING, 1, today, 0, "", "Compare autotrophic vs heterotrophic pathways.", ChapterMasteryState.UNDERSTOOD),
            AcademicChapter("c7_s2", "Science", "Heat, Temperature & Transfer", 5, 3, ChapterStatus.LEARNING, 3, today, 0, "", "Conduction, convection, and radiation examples.", ChapterMasteryState.NEEDS_PRACTICE),
            AcademicChapter("c7_s3", "Science", "Acids, Bases & Salts", 6, 3, ChapterStatus.NOT_STARTED, 3, NexoraPlannerEngine.addDays(today, 3), 0, "", "Litmus & natural turmeric indicators."),
            AcademicChapter("c7_s4", "Science", "Electric Current & Simple Circuits", 7, 4, ChapterStatus.LEARNING, 1, today, 0, "", "Connects directly to Nexora Robotics!", ChapterMasteryState.NEEDS_PRACTICE),
            AcademicChapter("c7_c1", "Computing", "Python Variables, Loops & Functions", 8, 4, ChapterStatus.LEARNING, 3, today, 0, "", "Write 10-line CLI utilities cleanly."),
            AcademicChapter("c7_e1", "English", "Clear Paragraph Craft & Reading Comprehension", 9, 4, ChapterStatus.LEARNING, 7, NexoraPlannerEngine.addDays(today, 5), 0, "", "Topic sentence -> Evidence -> Clear wrap-up.")
        )
    }

    fun starterIitRoadmap(): List<IitRoadmapStage> = listOf(
        IitRoadmapStage(
            id = "iit_c7",
            gradeLabel = "Class 7",
            title = "Curiosity & Joyful Fundamentals",
            description = "Build rock-solid school habits without pressure: fall in love with why math works, observe science in daily life, write small Python scripts, and read books widely.",
            milestones = listOf(
                ChecklistEntry("i7_1", "Master NCERT Class 7 Math & Science concepts thoroughly", false),
                ChecklistEntry("i7_2", "Solve 15–20 minutes of logical puzzles 3x a week", false),
                ChecklistEntry("i7_3", "Build 3 tiny Python programs (loops, functions, CLI quiz)", false),
                ChecklistEntry("i7_4", "Keep a friendly Error Archive for school tests", false)
            ),
            skillsToLearn = listOf("Number sense & fractions", "Scientific observation", "Logical reasoning", "Basic Python", "Tidy note-taking"),
            readingResources = listOf("NCERT Class 7 Mathematics & Science", "Khan Academy Class 7 Math", "Code Club / LearnPython basics"),
            orderIndex = 0
        ),
        IitRoadmapStage(
            id = "iit_c8",
            gradeLabel = "Class 8",
            title = "Stronger Algebra & Computational Thinking",
            description = "Deepen algebraic expressions, linear equations, force/pressure intuition, and problem-breaking habits.",
            milestones = listOf(
                ChecklistEntry("i8_1", "Complete algebraic identities & geometry proofs cleanly", false),
                ChecklistEntry("i8_2", "Learn basic algorithms & C/Python data structures", false),
                ChecklistEntry("i8_3", "Participate in school science/math olympiad for fun learning", false)
            ),
            skillsToLearn = listOf("Algebraic fluency", "Geometry visualization", "Algorithmic thinking", "Circuit basics"),
            readingResources = listOf("NCERT Class 8", "Art of Problem Solving Prealgebra/Intro", "CS50x intro lectures"),
            orderIndex = 1
        ),
        IitRoadmapStage(
            id = "iit_c9",
            gradeLabel = "Class 9",
            title = "Deep Math, Motion Physics & Consistency",
            description = "Connect motion graphs, Newton's laws, mole concept, and coordinate geometry while protecting sleep and hobbies.",
            milestones = listOf(
                ChecklistEntry("i9_1", "Derive equations of motion from velocity-time graphs", false),
                ChecklistEntry("i9_2", "Master polynomials, triangles & circles proofs", false),
                ChecklistEntry("i9_3", "Build a steady 1-1-3-7-30 spaced revision rhythm", false)
            ),
            skillsToLearn = listOf("Kinematics graphs", "Formal geometry", "Stoichiometry basics", "Steady study routine"),
            readingResources = listOf("NCERT Class 9 + NCERT Exemplar", "Physics visual simulations (PhET)"),
            orderIndex = 2
        ),
        IitRoadmapStage(
            id = "iit_c10",
            gradeLabel = "Class 10",
            title = "Conceptual Mastery & Board Confidence",
            description = "Consolidate trigonometry, quadratics, optics, electricity, and calm timed exam execution ahead of senior school.",
            milestones = listOf(
                ChecklistEntry("i10_1", "Achieve clear mastery in Trigonometry, Quadratics & Optics", false),
                ChecklistEntry("i10_2", "Complete timed Class 10 board sample papers calmly", false),
                ChecklistEntry("i10_3", "Review official JEE syllabus structure for orientation only", false)
            ),
            skillsToLearn = listOf("Trigonometry & Quadratics", "Optics & Circuits", "Calm exam pacing"),
            readingResources = listOf("NCERT Class 10 + Exemplar", "Official NTA / JEE Main orientation guide"),
            orderIndex = 3
        ),
        IitRoadmapStage(
            id = "iit_c11_12",
            gradeLabel = "Classes 11–12",
            title = "Structured JEE Main & Advanced Preparation",
            description = "Step into focused, structured Physics, Chemistry, and Mathematics mastery aligned with official JEE syllabi, mock analysis, and healthy recovery.",
            milestones = listOf(
                ChecklistEntry("i11_1", "Map official JEE Main & JEE Advanced syllabus units", false),
                ChecklistEntry("i11_2", "Complete Calculus, Mechanics, Electromagnetism & Organic Chemistry blocks", false),
                ChecklistEntry("i11_3", "Run weekly mock diagnostics with Mistake Archive review", false)
            ),
            skillsToLearn = listOf("Calculus & Vectors", "Classical Mechanics & EM", "Physical/Organic/Inorganic Chem", "3-hour exam stamina"),
            readingResources = listOf("NCERT Class 11–12 (essential Chemistry & Physics base)", "Official jeemain.nta.nic.in & jeeadv.ac.in", "H.C. Verma Concepts of Physics"),
            orderIndex = 4
        )
    )

    fun starterFiveNexoraDivisions(): List<ProjectSubsystem> = listOf(
        ProjectSubsystem(
            id = "sub_os",
            name = "NEXORA OS",
            tagline = "Linux mastery, terminal fluency, package control & calm OS design.",
            status = SubsystemStatus.BUILDING,
            learningPath = "Linux Filesystem -> Terminal Shell -> Package Managers (apt/pacman) -> Desktop Customization",
            milestones = listOf(
                ChecklistEntry("nos_1", "Master 20 essential terminal commands (ls, grep, chmod, ps, ssh)", false),
                ChecklistEntry("nos_2", "Understand systemd services & Linux permissions", false),
                ChecklistEntry("nos_3", "Document custom minimal dotfiles & desktop layout", false)
            ),
            ideas = listOf("Terminal command cheat-sheet notebook", "Minimal calm keyboard-driven window setup"),
            notes = "TERMINAL COMMAND NOTEBOOK:\n• grep -rn 'pattern' .   (fast text search)\n• chmod +x script.sh     (make executable)\n• htop / ps aux          (inspect processes)"
        ),
        ProjectSubsystem(
            id = "sub_ai",
            name = "NEXORA AI",
            tagline = "Python fluency, algorithms, ML intuition & ethical intelligence.",
            status = SubsystemStatus.BUILDING,
            learningPath = "Python Basics -> Data Structures -> Linear Algebra & Probability -> Intro Machine Learning",
            milestones = listOf(
                ChecklistEntry("nai_1", "Complete 10 Python logic & recursion exercises", false),
                ChecklistEntry("nai_2", "Implement linear regression intuition from scratch", false),
                ChecklistEntry("nai_3", "Run an experiment notebook tracking accuracy cleanly", false)
            ),
            ideas = listOf("Study topic difficulty predictor", "Clean experiment comparison notebook"),
            notes = "EXPERIMENT NOTEBOOK:\n• Always test simple rule-based baselines before complex models."
        ),
        ProjectSubsystem(
            id = "sub_robotics",
            name = "NEXORA ROBOTICS",
            tagline = "Electronics, circuit theory, sensors, microcontrollers & autonomous bots.",
            status = SubsystemStatus.TESTING,
            learningPath = "Ohm's Law & Breadboards -> Sensors & PWM -> Arduino/ESP32 -> Simulation & Rover",
            milestones = listOf(
                ChecklistEntry("nrob_1", "Verify V = I * R across LED & resistor circuits", false),
                ChecklistEntry("nrob_2", "Read ultrasonic HC-SR04 or IR distance sensor reliably", false),
                ChecklistEntry("nrob_3", "Test obstacle-avoidance simulation logic", false)
            ),
            ideas = listOf("5-sample median sensor filter", "Solar micro-rover chassis concept"),
            notes = "CIRCUIT SAFETY NOTE:\n• Always share a common GND rail and double-check polarity before powering."
        ),
        ProjectSubsystem(
            id = "sub_mobility",
            name = "NEXORA MOBILITY",
            tagline = "EVs, batteries, efficient motors, autonomy & sustainable transit.",
            status = SubsystemStatus.EXPLORING,
            learningPath = "Aerodynamics & Rolling Drag -> Battery Chemistry & Motors -> Clean Transit Systems",
            milestones = listOf(
                ChecklistEntry("nmob_1", "Compare LiFePO4 vs Li-Ion energy density & safety", false),
                ChecklistEntry("nmob_2", "Sketch aerodynamic student e-cycle cargo concept", false),
                ChecklistEntry("nmob_3", "Analyze local safe bicycle & EV charging routes", false)
            ),
            ideas = listOf("Regenerative braking energy estimator", "Modular community micro-shuttle concept"),
            notes = "MOBILITY RESEARCH:\n• Efficiency = lightweight frame + low drag + smart route planning."
        ),
        ProjectSubsystem(
            id = "sub_smart",
            name = "NEXORA SMART SYSTEMS",
            tagline = "Smart-city ideas, environmental dashboards, water & accessibility tech.",
            status = SubsystemStatus.BUILDING,
            learningPath = "Environmental Sensing -> Public Transit & Water Analytics -> Inclusive Accessibility UX",
            milestones = listOf(
                ChecklistEntry("nsm_1", "Draft neighborhood rainwater harvesting monitor concept", false),
                ChecklistEntry("nsm_2", "Design high-contrast accessible bus-stop display", false),
                ChecklistEntry("nsm_3", "Map 3 real local community challenges to solvable prototypes", false)
            ),
            ideas = listOf("School air-quality & thermal comfort alert", "Tactile audio crosswalk helper"),
            notes = "COMMUNITY PROBLEM SOLVING:\n• Start by observing real everyday friction for students, elders, and commuters."
        )
    )

    fun starterSkillsTree(): List<SkillNodeItem> = listOf(
        SkillNodeItem("sk_python", "Python Programming", "Software", SkillLevel.BEGINNER, listOf("docs.python.org", "LearnPython.org"), listOf("Build a CLI study timer", "Solve 5 list/dict puzzles"), listOf(ChecklistEntry("skm_1", "Write clean functions & loops", false), ChecklistEntry("skm_2", "Handle files & JSON safely", false))),
        SkillNodeItem("sk_c", "C Programming", "Systems", SkillLevel.BEGINNER, listOf("Harvard CS50x", "GeeksforGeeks C"), listOf("Implement bubble & merge sort", "Trace pointers on paper"), listOf(ChecklistEntry("skm_3", "Understand memory & pointers", false), ChecklistEntry("skm_4", "Build small CLI calculator", false))),
        SkillNodeItem("sk_linux", "Linux", "Systems", SkillLevel.BEGINNER, listOf("Linux Journey", "Ubuntu Tutorials"), listOf("Navigate directories purely via terminal", "Write 3 bash aliases"), listOf(ChecklistEntry("skm_5", "Master shell pipes & grep", false), ChecklistEntry("skm_6", "Manage packages & permissions", false))),
        SkillNodeItem("sk_math", "Mathematics", "Core STEM", SkillLevel.BEGINNER, listOf("NCERT Class 7+", "Khan Academy"), listOf("Do 10 mental arithmetic sets", "Explain 1 theorem visually"), listOf(ChecklistEntry("skm_7", "Zero gaps in fractions & algebra", false), ChecklistEntry("skm_8", "Prove geometry results clearly", false))),
        SkillNodeItem("sk_science", "Science", "Core STEM", SkillLevel.BEGINNER, listOf("NCERT Science", "NASA Science"), listOf("Design 1 kitchen-safe hypothesis test", "Sketch energy flow diagrams"), listOf(ChecklistEntry("skm_9", "Connect physics laws to real motion", false), ChecklistEntry("skm_10", "Log experimental observations", false))),
        SkillNodeItem("sk_ai", "AI Fundamentals", "Future Tech", SkillLevel.BEGINNER, listOf("Google AI", "Google ML Crash Course"), listOf("Compare rule-based vs ML decisions", "Test feature bias on toy data"), listOf(ChecklistEntry("skm_11", "Understand training vs inference", false), ChecklistEntry("skm_12", "Build 1 tiny Python classifier", false))),
        SkillNodeItem("sk_robotics", "Robotics", "Hardware", SkillLevel.BEGINNER, listOf("PhET Circuits", "Arduino Starter Guides"), listOf("Write sensor-smoothing loop", "Design obstacle avoidance flowchart"), listOf(ChecklistEntry("skm_13", "Combine sensor input with actuator", false), ChecklistEntry("skm_14", "Test reliable calibration", false))),
        SkillNodeItem("sk_electronics", "Electronics", "Hardware", SkillLevel.BEGINNER, listOf("Circuit simulation labs"), listOf("Calculate resistor values using V=IR", "Read simple schematic symbols"), listOf(ChecklistEntry("skm_15", "Read breadboard wiring safely", false), ChecklistEntry("skm_16", "Measure voltage & continuity", false))),
        SkillNodeItem("sk_comm", "Communication", "Leadership", SkillLevel.BEGINNER, listOf("TED-style structure guides"), listOf("Record 60-second topic pitch", "Practice summarizing a friend's view"), listOf(ChecklistEntry("skm_17", "Open talks with a clear hook", false), ChecklistEntry("skm_18", "Explain complex tech to family", false))),
        SkillNodeItem("sk_lead", "Leadership", "Leadership", SkillLevel.BEGINNER, listOf("Team project retrospectives"), listOf("Coordinate a 3-person group task", "Write clear shared checklists"), listOf(ChecklistEntry("skm_19", "Delegate kindly with clarity", false), ChecklistEntry("skm_20", "Run calm post-project review", false))),
        SkillNodeItem("sk_writing", "Writing", "Craft", SkillLevel.BEGINNER, listOf("BLUF technical writing rules"), listOf("Draft a 150-word Floppy Pixels script", "Edit passive sentences to active"), listOf(ChecklistEntry("skm_21", "Structure crisp opening + takeaway", false), ChecklistEntry("skm_22", "Document project README cleanly", false))),
        SkillNodeItem("sk_design", "Design", "Craft", SkillLevel.BEGINNER, listOf("Figma", "Canva", "Blender"), listOf("Critique 2 everyday UI layouts", "Create 1 high-contrast thumbnail"), listOf(ChecklistEntry("skm_23", "Apply spacing & contrast hierarchy", false), ChecklistEntry("skm_24", "Prototype 3-screen wireframe", false))),
        SkillNodeItem("sk_problem", "Problem-Solving", "Meta-Skill", SkillLevel.BEGINNER, listOf("First-principles & Fermi tools"), listOf("Break 1 big goal into 15m steps", "Estimate an unknown quantity via Fermi"), listOf(ChecklistEntry("skm_25", "Separate assumptions from truths", false), ChecklistEntry("skm_26", "Diagnose errors calmly", false))),
        SkillNodeItem("sk_research", "Research", "Meta-Skill", SkillLevel.BEGINNER, listOf("Wikipedia citations & primary docs"), listOf("Verify 2 facts across primary sources", "Summarize a topic with 3 takeaways"), listOf(ChecklistEntry("skm_27", "Check primary source reliability", false), ChecklistEntry("skm_28", "Organize tagged research notes", false))),
        SkillNodeItem("sk_ent", "Entrepreneurship", "Impact", SkillLevel.BEGINNER, listOf("Nexora Financial Lab"), listOf("Spot 3 everyday school/home frictions", "Run break-even simulation on an idea"), listOf(ChecklistEntry("skm_29", "Validate a real user problem", false), ChecklistEntry("skm_30", "Pitch value proposition in 2 lines", false)))
    )

    fun starterFloppyEpisode(): FloppyEpisode = FloppyEpisode(
        id = "fp_macbook_2015",
        title = "Can a 2015 MacBook Still Be Useful in 2026?",
        retroTopic = "Retro-Modern Computing, Linux Revival & Sustainability",
        stage = VideoStage.RESEARCH,
        scriptNotes = "Hook: Hold up a 2015 MacBook beside a 2026 flagship—can 11-year-old aluminum still fly? Test coding, browser tabs, battery health, and lightweight Linux!",
        targetDate = SampleData.offsetDateStr(14),
        researchNotes = "• Check 2015 Retina specs (Intel i5/i7, 8–16GB RAM, MagSafe 2, real ports!)\n• Compare macOS legacy limits vs lightweight Linux performance.\n• Highlight repairability & e-waste reduction.",
        storyboardScenes = listOf(
            "00:00 Hook: Desk reveal with floppy disk + 2015 MacBook",
            "00:45 Hardware tour: ports, keyboard feel & glowing Apple logo",
            "02:00 Real-world test: Python coding, Blender viewport & web tabs",
            "03:30 Linux revival boost & battery reality check",
            "04:45 Verdict: Who should buy or revive one in 2026"
        ),
        voiceOverChecklist = listOf(
            ChecklistEntry("vo_1", "Check mic distance & quiet room floor", false),
            ChecklistEntry("vo_2", "Record crisp opening 15-sec hook", false),
            ChecklistEntry("vo_3", "Record clear verdict summary", false)
        ),
        thumbnailIdeas = listOf(
            "2015 MacBook with glowing emerald '2026 TEST' badge + shocked specs tag",
            "Split frame: Floppy disk vs 2015 MacBook 'STILL WORTH IT?'"
        ),
        editingChecklist = listOf(
            ChecklistEntry("ed_1", "Trim long breaths & dead air", false),
            ChecklistEntry("ed_2", "Add clean spec callout cards", false),
            ChecklistEntry("ed_3", "Verify balanced audio loudness (-14 LUFS)", false)
        )
    )

    fun financialVocabulary(): List<FinancialVocabCard> = listOf(
        FinancialVocabCard("Budget", "A calm plan deciding where each rupee/dollar goes before spending it.", "Allocating 50% needs, 20% wants, 20% savings, 10% sharing."),
        FinancialVocabCard("Need vs Want", "A Need keeps life, health, or learning working; a Want is a nice extra.", "School math notebook (Need) vs limited-edition RGB keycaps (Want)."),
        FinancialVocabCard("Simple Interest", "Interest calculated only on the original starting principal.", "1,000 at 8%/year earns 80 every single year."),
        FinancialVocabCard("Compound Interest", "Interest earned on BOTH principal AND previously earned interest.", "Snowball rolling downhill—small steady growth accelerates over years."),
        FinancialVocabCard("Revenue", "Total money brought in from selling a product or service BEFORE subtracting costs.", "Selling 20 handmade bookmarks at 50 each = 1,000 revenue."),
        FinancialVocabCard("Profit & Margin", "Profit = Revenue - Costs. Margin shows what percentage of revenue remains.", "1,000 revenue minus 650 costs = 350 profit (35% margin)."),
        FinancialVocabCard("Emergency Reserve", "Cash kept untouched for unexpected repairs or urgent real needs.", "Setting aside pocket savings before buying hobby gadgets."),
        FinancialVocabCard("Inflation", "Gradual rise in prices over time so each unit of currency buys slightly less.", "A snack costing 10 years ago may cost 15 today.")
    )

    fun scamAwarenessChecklist(): List<ScamAwarenessCheck> = listOf(
        ScamAwarenessCheck("scam_1", "\"Guaranteed 2x Money Overnight!\"", "No legitimate bank, business, or skill doubles money risk-free overnight.", "Verify with trusted adults and close unsolicited get-rich-quick links immediately."),
        ScamAwarenessCheck("scam_2", "Urgent OTP / Password Requests", "Banks and official portals NEVER ask you to read back an OTP or password.", "Never share OTPs, PINs, or private recovery codes with anyone."),
        ScamAwarenessCheck("scam_3", "Fake 'Free Robux / Gift Card' Forms", "Phishing pages mimic game or creator portals to steal accounts.", "Check exact domain spelling (https://) and never enter personal details for prizes."),
        ScamAwarenessCheck("scam_4", "Hidden Subscription Traps", "Tiny checkbox trials turn into recurring monthly charges.", "Read checkout totals carefully and ask parents/guardians before any online payment.")
    )

    fun needsVsWantsScenarios(): List<NeedsWantsScenario> = listOf(
        NeedsWantsScenario("Class 7 Geometry Compass & Notebook", true, "Essential daily school learning tool."),
        NeedsWantsScenario("Cosmetic Game Skin Bundle", false, "Fun entertainment extra—great only inside a planned Wants allowance."),
        NeedsWantsScenario("Healthy Lunch & Hydration Bottle", true, "Supports daily energy, focus, and physical health."),
        NeedsWantsScenario("Replacing Broken Bike Brake Pads", true, "Safety maintenance is always a high-priority Need."),
        NeedsWantsScenario("Impulse Mechanical Keyboard Keycaps", false, "Nice aesthetic upgrade, not urgently needed for typing.")
    )

    fun nonPressuringMotivations(): List<String> = listOf(
        "Progress beats perfection. One calm 20-minute block today moves your future forward.",
        "Curiosity is your superpower—ask why things work, take breaks kindly, and enjoy building.",
        "Every big system starts as one tiny working step. Keep the rhythm gentle and steady.",
        "Rest is part of engineering high focus—protect sleep and outdoor time just like study time."
    )

    fun onboardingInterests(): List<String> = listOf(
        "Technology", "Programming", "Artificial Intelligence", "Mathematics", "Science",
        "Engineering", "Robotics", "Linux / Operating Systems", "Business & Startups",
        "Design & UI/UX", "Writing & Communication", "Video Creation", "Productivity",
        "Health & Fitness", "Reading", "Psychology & Self-Growth", "Music & Art",
        "Finance & Economics", "Gaming & Game Dev", "Community Impact"
    )

    fun onboardingAmbitions(): List<String> = listOf(
        "Excel in school or college studies",
        "Prepare calmly for top universities / competitive goals",
        "Build apps, software & AI tools",
        "Invent robotics or hardware prototypes",
        "Launch a business or creator brand",
        "Master daily focus & deep work habits",
        "Improve communication & leadership",
        "Manage time, routine & life balance",
        "Save wisely & learn finance basics",
        "Contribute to community or climate impact"
    )

    fun onboardingChallenges(): List<String> = listOf(
        "Staying consistent day to day",
        "Too many distractions or phone pulls",
        "Procrastination when starting big tasks",
        "Feeling overwhelmed with too many topics",
        "Unclear next steps or scattered notes",
        "Exam stress or perfectionism pressure",
        "Balancing study, builds, rest & family",
        "Procrastinating revisions after learning once",
        "Protecting sleep and calm downtime"
    )

    fun determineProfileFocus(profile: UserOnboardingProfile): DashboardProfileFocus {
        val text = (profile.interests + profile.ambitions + listOf(profile.educationStage))
            .joinToString(" ")
            .lowercase()
        val devHits = listOf("program", "linux", "artificial intelligence", "software", "apps", "robotics", "game dev")
            .count { it in text }
        val bizHits = listOf("business", "startup", "finance", "launch", "leadership")
            .count { it in text }
        val artHits = listOf("design", "video", "writing", "music", "creator")
            .count { it in text }
        val eduHits = listOf("school", "college", "student", "class ", "university", "math", "science", "study")
            .count { it in text }

        return when {
            devHits >= 2 && devHits >= eduHits -> DashboardProfileFocus.PROGRAMMER
            bizHits >= 2 -> DashboardProfileFocus.ENTREPRENEUR
            artHits >= 2 -> DashboardProfileFocus.CREATIVE
            eduHits >= 2 -> DashboardProfileFocus.STUDENT
            devHits == 1 && eduHits == 0 -> DashboardProfileFocus.PROGRAMMER
            else -> DashboardProfileFocus.BALANCED
        }
    }

    fun generatePersonalizedWorkspace(
        profile: UserOnboardingProfile,
        baseState: NexoraState
    ): NexoraState {
        val focus = determineProfileFocus(profile)
        val cleanName = profile.preferredName.trim().ifEmpty {
            baseState.settings.userName.ifBlank { "Commander" }
        }
        val finalizedProfile = profile.copy(
            preferredName = cleanName,
            recommendedFocus = focus
        )

        val focusMinutes = when {
            "30" in profile.dailyAvailability || "45" in profile.dailyAvailability -> 20
            "3+" in profile.dailyAvailability -> 45
            else -> 25
        }

        val prioritizedOrder = when (focus) {
            DashboardProfileFocus.STUDENT -> listOf(
                DashboardWidgetId.POMODORO_STATUS,
                DashboardWidgetId.STUDY_PROGRESS,
                DashboardWidgetId.TODAY_TIMELINE,
                DashboardWidgetId.PRIORITY_TASKS,
                DashboardWidgetId.UPCOMING_DEADLINES,
                DashboardWidgetId.WEEKLY_PROGRESS,
                DashboardWidgetId.QUICK_ACTIONS,
                DashboardWidgetId.GOAL_PROGRESS,
                DashboardWidgetId.CODE_ZEN_PULSE,
                DashboardWidgetId.PROJECT_PULSE,
                DashboardWidgetId.WEEKLY_OVERVIEW,
                DashboardWidgetId.ACTIVITY_FEED
            )
            DashboardProfileFocus.PROGRAMMER -> listOf(
                DashboardWidgetId.CODE_ZEN_PULSE,
                DashboardWidgetId.PROJECT_PULSE,
                DashboardWidgetId.POMODORO_STATUS,
                DashboardWidgetId.PRIORITY_TASKS,
                DashboardWidgetId.TODAY_TIMELINE,
                DashboardWidgetId.QUICK_ACTIONS,
                DashboardWidgetId.GOAL_PROGRESS,
                DashboardWidgetId.WEEKLY_PROGRESS,
                DashboardWidgetId.STUDY_PROGRESS,
                DashboardWidgetId.UPCOMING_DEADLINES,
                DashboardWidgetId.WEEKLY_OVERVIEW,
                DashboardWidgetId.ACTIVITY_FEED
            )
            DashboardProfileFocus.ENTREPRENEUR -> listOf(
                DashboardWidgetId.GOAL_PROGRESS,
                DashboardWidgetId.PROJECT_PULSE,
                DashboardWidgetId.PRIORITY_TASKS,
                DashboardWidgetId.POMODORO_STATUS,
                DashboardWidgetId.WEEKLY_PROGRESS,
                DashboardWidgetId.QUICK_ACTIONS,
                DashboardWidgetId.TODAY_TIMELINE,
                DashboardWidgetId.CODE_ZEN_PULSE,
                DashboardWidgetId.WEEKLY_OVERVIEW,
                DashboardWidgetId.UPCOMING_DEADLINES,
                DashboardWidgetId.STUDY_PROGRESS,
                DashboardWidgetId.ACTIVITY_FEED
            )
            DashboardProfileFocus.CREATIVE -> listOf(
                DashboardWidgetId.QUICK_ACTIONS,
                DashboardWidgetId.TODAY_TIMELINE,
                DashboardWidgetId.GOAL_PROGRESS,
                DashboardWidgetId.CODE_ZEN_PULSE,
                DashboardWidgetId.POMODORO_STATUS,
                DashboardWidgetId.PRIORITY_TASKS,
                DashboardWidgetId.WEEKLY_PROGRESS,
                DashboardWidgetId.PROJECT_PULSE,
                DashboardWidgetId.WEEKLY_OVERVIEW,
                DashboardWidgetId.STUDY_PROGRESS,
                DashboardWidgetId.UPCOMING_DEADLINES,
                DashboardWidgetId.ACTIVITY_FEED
            )
            DashboardProfileFocus.BALANCED -> DashboardWidgetId.entries
        }

        val hidden = if (profile.dashboardDetailMode == "Minimal") {
            setOf(
                DashboardWidgetId.WEEKLY_OVERVIEW,
                DashboardWidgetId.ACTIVITY_FEED,
                DashboardWidgetId.UPCOMING_DEADLINES,
                DashboardWidgetId.PROJECT_PULSE
            )
        } else {
            emptySet()
        }

        val today = SampleData.todayStr()
        val starterGoals = if (baseState.goals.isEmpty()) {
            val target30 = SampleData.offsetDateStr(30)
            val ambitionTitle = profile.ambitions.firstOrNull() ?: when (focus) {
                DashboardProfileFocus.STUDENT -> "Master core subjects with calm spaced revision"
                DashboardProfileFocus.PROGRAMMER -> "Ship one clean working software or robotics project"
                DashboardProfileFocus.ENTREPRENEUR -> "Validate one real problem & starter prototype"
                DashboardProfileFocus.CREATIVE -> "Complete and publish 2 creative studio pieces"
                DashboardProfileFocus.BALANCED -> "Build a steady daily focus & wellbeing rhythm"
            }
            listOf(
                GoalItem(
                    id = "onb_goal_1",
                    title = ambitionTitle,
                    reason = "Tailored to your NEXORA onboarding focus (${focus.label}). Edit anytime!",
                    targetDate = target30,
                    status = GoalStatus.ACTIVE,
                    progressPercent = 0,
                    milestones = listOf(
                        ChecklistEntry("onb_m1", "Complete first 25m starter session", false),
                        ChecklistEntry("onb_m2", "Review progress at end of week 1", false)
                    )
                )
            )
        } else baseState.goals

        val starterHabits = if (baseState.habits.isEmpty()) {
            val secondHabit = when {
                "Exam stress or perfectionism pressure" in profile.challenges ||
                    "Protecting sleep and calm downtime" in profile.challenges ->
                    HabitItem("onb_hab_2", "Evening Wind-Down & Calm Breathing (4-7-8)", LifeCategory.WELLBEING, 0)
                focus == DashboardProfileFocus.PROGRAMMER ->
                    HabitItem("onb_hab_2", "Write or Read 20m Clean Code", LifeCategory.PROJECTS, 0)
                focus == DashboardProfileFocus.CREATIVE ->
                    HabitItem("onb_hab_2", "15m Creative Sketch / Script Draft", LifeCategory.CREATOR, 0)
                else ->
                    HabitItem("onb_hab_2", "10m Active Recall Revision", LifeCategory.ACADEMICS, 0)
            }
            listOf(
                HabitItem("onb_hab_1", "1 Calm Single-Task Focus Block (${focusMinutes}m)", LifeCategory.ACADEMICS, 0),
                secondHabit
            )
        } else baseState.habits

        val starterTasks = if (baseState.tasks.isEmpty()) {
            listOf(
                TaskItem(
                    id = "onb_t1",
                    title = when (focus) {
                        DashboardProfileFocus.STUDENT -> "Set up 3 starter study chapters for spaced revision"
                        DashboardProfileFocus.PROGRAMMER -> "Outline first mini-milestone in Builder Lab"
                        DashboardProfileFocus.ENTREPRENEUR -> "List 1 real problem to solve in Idea Incubator"
                        DashboardProfileFocus.CREATIVE -> "Draft 1 crisp creative hook or outline"
                        DashboardProfileFocus.BALANCED -> "Pick your single top priority for today"
                    },
                    notes = "Created as an editable starter action from your onboarding focus.",
                    category = when (focus) {
                        DashboardProfileFocus.PROGRAMMER, DashboardProfileFocus.ENTREPRENEUR -> LifeCategory.PROJECTS
                        DashboardProfileFocus.CREATIVE -> LifeCategory.CREATOR
                        else -> LifeCategory.ACADEMICS
                    },
                    priority = TaskPriority.MEDIUM,
                    status = TaskStatus.TODO,
                    dueDate = today,
                    estimateMinutes = focusMinutes
                )
            )
        } else baseState.tasks

        val starterBlocks = if (baseState.timelineBlocks.isEmpty()) {
            listOf(
                TimelineBlock(
                    id = "onb_tb1",
                    title = "${focusMinutes}m Calm Focus Session",
                    startMinutes = 540,
                    durationMinutes = focusMinutes,
                    category = if (focus == DashboardProfileFocus.PROGRAMMER) LifeCategory.PROJECTS else LifeCategory.ACADEMICS,
                    dayOfWeek = 0,
                    isTemplateBlock = true,
                    notes = "Editable block aligned to ${profile.studyWorkAvailability}"
                ),
                TimelineBlock(
                    id = "onb_tb2",
                    title = "Screen-Free Recharge & Movement",
                    startMinutes = 1050,
                    durationMinutes = 20,
                    category = LifeCategory.WELLBEING,
                    dayOfWeek = 0,
                    isTemplateBlock = true,
                    notes = "Break cadence: ${profile.breakFrequency}"
                )
            )
        } else baseState.timelineBlocks

        val starterChapters = if (baseState.chapters.isEmpty() &&
            (focus == DashboardProfileFocus.STUDENT || profile.interests.any { it in listOf("Mathematics", "Science", "Programming") })
        ) {
            starterClass7Chapters().take(4)
        } else baseState.chapters

        val starterSubsystems = if (baseState.subsystems.isEmpty() &&
            (focus == DashboardProfileFocus.PROGRAMMER || focus == DashboardProfileFocus.ENTREPRENEUR)
        ) {
            starterFiveNexoraDivisions().take(3)
        } else baseState.subsystems

        val updatedSettings = baseState.settings.copy(
            userName = cleanName,
            focusMinutes = focusMinutes,
            onboardingCompleted = true,
            widgetOrder = prioritizedOrder,
            hiddenWidgets = hidden,
            extended = baseState.settings.extended.copy(
                notificationsEnabled = profile.notificationsPreferred,
                compactCards = profile.dashboardDetailMode == "Minimal"
            )
        )

        val updatedPrivacy = baseState.aiPrivacy.copy(
            aiPersonalizationEnabled = profile.aiSuggestionsEnabled
        )

        return baseState.copy(
            schemaVersion = 4,
            settings = updatedSettings,
            userProfile = finalizedProfile,
            aiPrivacy = updatedPrivacy,
            goals = starterGoals,
            habits = starterHabits,
            tasks = starterTasks,
            timelineBlocks = starterBlocks,
            chapters = starterChapters,
            subsystems = starterSubsystems
        )
    }
}
