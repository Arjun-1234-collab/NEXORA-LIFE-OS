package com.example.data

import com.example.model.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object SampleData {
    private val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun todayStr(): String = dateFmt.format(Date())

    fun offsetDateStr(days: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, days)
        return dateFmt.format(cal.time)
    }

    fun starterResources(): List<ExternalResource> = StarterGuidesCatalog.allGuides()

    /**
     * Clean 0-baseline state for newly signed-in users or "Reset Everything to 0 & Save".
     * Keeps all 88 offline study/coding/science/finance guides unbookmarked (0 favorites)
     * while initializing every personal metric, XP, streak, score, task, goal, and log to 0.
     */
    fun createFreshZeroState(
        userName: String = "Commander",
        existingSettings: AppSettings? = null
    ): NexoraState {
        val baseSettings = (existingSettings ?: AppSettings()).copy(
            userName = userName.trim().ifBlank { "Commander" }
        )
        return NexoraState(
            schemaVersion = 4,
            settings = baseSettings,
            monthlyBudgetLimit = 0.0,
            resources = starterResources().map { it.copy(isFavorite = false) },
            arenaStats = ArenaStats(
                xp = 0,
                bestStreak = 0,
                mathSolved = 0,
                logicSolved = 0,
                memoryHighLevel = 0
            )
        )
    }

    fun starterSubsystems(): List<ProjectSubsystem> = MasterEngines.starterFiveNexoraDivisions()

    fun createSampleState(): NexoraState {
        val today = todayStr()
        val tomorrow = offsetDateStr(1)
        val in3Days = offsetDateStr(3)
        val yesterday = offsetDateStr(-1)
        val twoDaysAgo = offsetDateStr(-2)
        val now = System.currentTimeMillis()

        val goals = listOf(
            GoalItem(
                id = "goal_1",
                title = "Master Core Math & Physics Foundations",
                reason = "Build rock-solid analytical confidence for robotics and engineering.",
                targetDate = offsetDateStr(45),
                status = GoalStatus.ACTIVE,
                progressPercent = 65,
                milestones = listOf(
                    ChecklistEntry("gm_1", "Finish Quadratic & Linear Systems", true),
                    ChecklistEntry("gm_2", "Complete Newton's Laws Lab Notes", true),
                    ChecklistEntry("gm_3", "Score 90%+ on 2 Timed Mock Papers", false)
                ),
                checkIns = listOf(
                    GoalCheckIn("gc_1", twoDaysAgo, "Finished kinematics revision set.", "Great momentum! Two steady steps already built strong foundation.")
                )
            ),
            GoalItem(
                id = "goal_2",
                title = "Ship Floppy Pixels Season 1 Pilot",
                reason = "Share retro-tech history in fun, clear 5-minute visual stories.",
                targetDate = offsetDateStr(21),
                status = GoalStatus.ACTIVE,
                progressPercent = 50,
                milestones = listOf(
                    ChecklistEntry("gm_4", "Script Episode 1: Why 1.44MB Changed Computing", true),
                    ChecklistEntry("gm_5", "Record A-roll + CRT overlay captures", false),
                    ChecklistEntry("gm_6", "Final edit & sound balance", false)
                ),
                checkIns = listOf(
                    GoalCheckIn("gc_2", yesterday, "Drafted crisp 90-second opening hook.", "Your clarity is shining through — keep episodes bite-sized and joyful!")
                )
            ),
            GoalItem(
                id = "goal_3",
                title = "Build ImpactOS Climate & Literacy Prototype",
                reason = "Turn real open datasets into an understandable community dashboard.",
                targetDate = offsetDateStr(60),
                status = GoalStatus.ACTIVE,
                progressPercent = 40,
                milestones = listOf(
                    ChecklistEntry("gm_7", "Verify 3 Open Data Sources", true),
                    ChecklistEntry("gm_8", "Complete TypeScript Data Model", false),
                    ChecklistEntry("gm_9", "Build Interactive Regional Comparison View", false)
                )
            )
        )

        val subsystems = starterSubsystems()

        val tasks = listOf(
            TaskItem("t_1", "Review Trigonometry Identities (Ch. 4)", "Focus on double-angle proofs and 5 practice problems.", LifeCategory.ACADEMICS, TaskPriority.HIGH, TaskStatus.TODO, today, 45, "goal_1"),
            TaskItem("t_2", "Record Floppy Pixels Ep. 1 Audio Intro", "Use warm mic distance and 3-second pauses between takes.", LifeCategory.CREATOR, TaskPriority.HIGH, TaskStatus.IN_PROGRESS, today, 30, "goal_2"),
            TaskItem("t_3", "Calibrate Robotics Ultrasonic Sensor Loop", "Smooth jitter with a 5-sample median filter.", LifeCategory.PROJECTS, TaskPriority.MEDIUM, TaskStatus.TODO, tomorrow, 40, linkedSubsystemId = "sub_robotics"),
            TaskItem("t_4", "Outline 3-Minute Leadership Story Hook", "Test opening question with family at dinner.", LifeCategory.LEADERSHIP, TaskPriority.MEDIUM, TaskStatus.TODO, tomorrow, 20),
            TaskItem("t_5", "Evening Walk + Stretch Reset", "Screen-free 25 minute walk outdoors.", LifeCategory.WELLBEING, TaskPriority.LOW, TaskStatus.DONE, today, 25),
            TaskItem("t_6", "Plan Saturday Family Board Game Night", "Pick 2 co-op games and prep snacks.", LifeCategory.PERSONAL, TaskPriority.LOW, TaskStatus.TODO, in3Days, 20)
        )

        val timelineBlocks = listOf(
            // Today's 90-min template & daily blocks (dayOfWeek = 0 for today's active timeline + 1..7 for weekly timetable)
            TimelineBlock("tb_1", "Morning Deep Focus (90m Block)", 510, 90, LifeCategory.ACADEMICS, 0, false, true, "Math & Physics active recall"),
            TimelineBlock("tb_2", "Hydration & Movement Reset", 600, 20, LifeCategory.WELLBEING, 0, true, false, "Stretch and sunlight"),
            TimelineBlock("tb_3", "Nexora Builder Sprint (90m Block)", 630, 90, LifeCategory.PROJECTS, 0, false, true, "Robotics sensor filter + ImpactOS model"),
            TimelineBlock("tb_4", "Floppy Pixels Creative Studio", 840, 60, LifeCategory.CREATOR, 0, false, false, "Script polish & capture"),
            TimelineBlock("tb_5", "Leadership & Reading Pad", 960, 45, LifeCategory.LEADERSHIP, 0, false, false, "Practice crisp 2-min explanation"),
            TimelineBlock("tb_6", "Family Dinner & Unwind", 1110, 60, LifeCategory.PERSONAL, 0, false, false, "No screens"),
            // Weekly template blocks (Mon=1 .. Sun=7)
            TimelineBlock("wt_1", "Math Deep Focus", 510, 90, LifeCategory.ACADEMICS, 1, false, true),
            TimelineBlock("wt_2", "Robotics Lab", 900, 60, LifeCategory.PROJECTS, 1, false, false),
            TimelineBlock("wt_3", "Science Spaced Revision", 510, 90, LifeCategory.ACADEMICS, 2, false, true),
            TimelineBlock("wt_4", "Floppy Pixels Production", 930, 75, LifeCategory.CREATOR, 2, false, false),
            TimelineBlock("wt_5", "ImpactOS Coding Sprint", 510, 90, LifeCategory.PROJECTS, 3, false, true),
            TimelineBlock("wt_6", "Communication Practice", 960, 45, LifeCategory.LEADERSHIP, 3, false, false),
            TimelineBlock("wt_7", "English Essay & Reading", 510, 90, LifeCategory.ACADEMICS, 4, false, true),
            TimelineBlock("wt_8", "Wellbeing Sport & Walk", 1020, 60, LifeCategory.WELLBEING, 4, false, false),
            TimelineBlock("wt_9", "Mock Exam + Mistake Audit", 540, 90, LifeCategory.ACADEMICS, 5, false, true),
            TimelineBlock("wt_10", "Weekly Review & Reset", 600, 45, LifeCategory.PERSONAL, 7, false, false)
        )

        val chapters = listOf(
            AcademicChapter("ch_1", "Mathematics", "Quadratic Equations & Discriminants", 0, 4, ChapterStatus.REVISING, 7, today, 3, offsetDateStr(-7), "Watch sign flips in completing the square."),
            AcademicChapter("ch_2", "Mathematics", "Trigonometric Identities & Graphs", 1, 3, ChapterStatus.LEARNING, 3, today, 1, offsetDateStr(-3), "Review sin^2 + cos^2 derivations."),
            AcademicChapter("ch_3", "Science", "Newton's Laws & Free Body Diagrams", 0, 5, ChapterStatus.MASTERED, 14, offsetDateStr(5), 4, offsetDateStr(-9), "Always draw normal force perpendicular to slope."),
            AcademicChapter("ch_4", "Science", "Circuits, Ohm's Law & Power", 1, 3, ChapterStatus.REVISING, 4, tomorrow, 2, offsetDateStr(-2), "Parallel vs series resistance formula."),
            AcademicChapter("ch_5", "English", "Persuasive Rhetoric & Evidence", 0, 4, ChapterStatus.REVISING, 5, in3Days, 2, offsetDateStr(-2), "Use Ethos, Pathos, Logos sparingly and naturally."),
            AcademicChapter("ch_6", "Computing", "Algorithms, Big-O & Recursion", 0, 4, ChapterStatus.LEARNING, 3, today, 1, offsetDateStr(-3), "Base case first in every recursive function.")
        )

        val mistakes = listOf(
            MistakeEntry("m_1", "Mathematics", "Quadratics", "Forgot +/- root when taking square root of both sides.", "Always write +/- immediately on the next line before simplifying.", "Careless", false, yesterday),
            MistakeEntry("m_2", "Science", "Circuits", "Added parallel resistors directly instead of reciprocals.", "Use 1/R_total = 1/R1 + 1/R2 and invert at the final step.", "Formula", true, twoDaysAgo)
        )

        val exams = listOf(
            ExamItem(
                id = "ex_1",
                subject = "Mathematics",
                title = "Mid-Term Algebra & Trig Assessment",
                examDate = offsetDateStr(14),
                targetPercent = 92,
                checklist = listOf(
                    ChecklistEntry("ec_1", "Complete Ch. 1-4 Spaced Revisions", true),
                    ChecklistEntry("ec_2", "Clear all unresolved Mistake Archive items", false),
                    ChecklistEntry("ec_3", "Sit 1 full timed 60-min practice test", false)
                ),
                mockScores = listOf(
                    MockScoreEntry("ms_1", "Diagnostic Set A", 81, offsetDateStr(-10)),
                    MockScoreEntry("ms_2", "Practice Paper B", 88, twoDaysAgo)
                )
            )
        )

        val sessions = listOf(
            PomodoroSession("ps_1", "Algebra Recall Sprint", 25, PomodoroMode.FOCUS, now - 86400000L * 2, 5, "Solved all 10 proof problems calmly."),
            PomodoroSession("ps_2", "Robotics Sensor Wiring", 25, PomodoroMode.FOCUS, now - 86400000L, 4, "Measured clean stable distances."),
            PomodoroSession("ps_3", "Floppy Pixels Script Hook", 25, PomodoroMode.FOCUS, now - 3600000L * 4, 5, "Tightened intro from 200 words to 95.")
        )

        val episodes = listOf(
            MasterEngines.starterFloppyEpisode(),
            FloppyEpisode("fp_1", "Why 1.44MB Floppies Still Rule Our Icons", "Magnetic storage & the Save icon legacy", VideoStage.RECORDING, "Hook: Show real 3.5-inch shutter snap sound. Explain tracks & sectors simply.", offsetDateStr(7)),
            FloppyEpisode("fp_2", "Inside the 64KB Commodore Memory Map", "How 8-bit legends fit entire worlds in kilobytes", VideoStage.SCRIPT, "Compare 64KB to a single modern smartphone photo.", offsetDateStr(18)),
            FloppyEpisode("fp_3", "CRT Phosphor Glow Explained", "Why retro pixel art looked softer on glass tubes", VideoStage.IDEA, "Macro shots of RGB shadow masks.", offsetDateStr(30))
        )

        val impactBacklog = listOf(
            ImpactBacklogItem("ib_1", "Clean school literacy CSV dataset", "Education", true),
            ImpactBacklogItem("ib_2", "Add regional renewable energy chart", "Climate", false),
            ImpactBacklogItem("ib_3", "Write plain-language metric tooltips", "Accessibility", false)
        )

        val impactRoadmap = listOf(
            ChecklistEntry("ir_1", "React Props, State & Derived Values", true),
            ChecklistEntry("ir_2", "TypeScript Interfaces & Strict Null Checks", true),
            ChecklistEntry("ir_3", "Accessible Data Tables & Aria Labels", false),
            ChecklistEntry("ir_4", "Responsive Chart Layout & CSV Export", false)
        )

        val impactSources = listOf(
            DataSourceRecord("ds_1", "Our World in Data — CO2 & Energy", "https://ourworldindata.org/energy", true, "CC-BY verified dataset"),
            DataSourceRecord("ds_2", "UNESCO Global Literacy Metrics", "https://data.worldbank.org", true, "Annual country indicators")
        )

        val commSkills = listOf(
            CommSkill("cs_1", "Public Speaking & Pacing", 4, 5, "Paused 2 full seconds after opening question."),
            CommSkill("cs_2", "Active Listening", 4, 6, "Summarized teammate's idea before replying."),
            CommSkill("cs_3", "Crisp Technical Writing", 3, 3, "Cut passive voice in robotics README."),
            CommSkill("cs_4", "Facilitating Group Decisions", 3, 2, "Used time-boxed 3-option voting.")
        )

        val presentations = listOf(
            PresentationDraft(
                id = "pr_1",
                title = "Why Local-First Tools Empower Young Builders",
                audience = "Student Maker Showcase",
                hook = "What happens to your best ideas when the Wi-Fi drops?",
                coreMessage = "Fast, private, local-first software keeps focus in your hands.",
                storyOrDemo = "Live 45-second walkthrough of Nexora's 90-min sprint planner.",
                callToAction = "Start one 25-minute distraction-free build block tonight.",
                reflection = "Keep slides under 5 words each so listeners stay with the story."
            )
        )

        val readingLog = listOf(
            ReadingLogEntry("rl_1", "Make It Stick", "Peter C. Brown", "Active recall + spacing beats passive re-reading every time.", twoDaysAgo),
            ReadingLogEntry("rl_2", "The Design of Everyday Things", "Don Norman", "Clear affordances and immediate feedback eliminate user frustration.", offsetDateStr(-6))
        )

        val budgetEntries = listOf(
            BudgetEntry("be_1", "Notebooks & Engineering Grid Pad", 14.50, BudgetBucket.NEEDS, twoDaysAgo),
            BudgetEntry("be_2", "Ultrasonic Sensor 2-Pack", 12.00, BudgetBucket.WANTS, yesterday),
            BudgetEntry("be_3", "Emergency Tech Reserve", 40.00, BudgetBucket.SAVINGS, yesterday),
            BudgetEntry("be_4", "Community Open-Source Donation", 10.00, BudgetBucket.SHARING, today)
        )

        val wellbeingEntries = listOf(
            WellbeingEntry("wb_1", offsetDateStr(-3), 4, 4, 8.0f, "Finished robotics wiring cleanly", "Evening walk helped reset focus."),
            WellbeingEntry("wb_2", twoDaysAgo, 3, 4, 7.0f, "Great math study session", "Need earlier wind-down before bed."),
            WellbeingEntry("wb_3", yesterday, 4, 5, 8.2f, "Family dinner laughs", "Slept deeply after reading 20 pages."),
            WellbeingEntry("wb_4", today, 4, 5, 8.0f, "Calm morning sunlight", "Ready for a steady 90-min focus block.")
        )

        val personalLife = listOf(
            PersonalLifeItem("pl_1", PersonalLifeTab.FAMILY, "Sunday Co-op Board Game Night", "Try Ticket to Ride or Forbidden Island together.", offsetDateStr(4), false),
            PersonalLifeItem("pl_2", PersonalLifeTab.FRIENDS, "Maker Meetup Show & Tell", "Bring ultrasonic rover prototype for Maya & Leo.", offsetDateStr(6), false),
            PersonalLifeItem("pl_3", PersonalLifeTab.HOBBIES, "Retro Pixel Art Shader Study", "Practice 16x16 dithering palette.", offsetDateStr(2), true),
            PersonalLifeItem("pl_4", PersonalLifeTab.TRAVEL, "Science Museum Robotics Exhibit", "Check weekend pass hours and transit route.", offsetDateStr(12), false)
        )

        val reviews = listOf(
            ReviewEntry(
                id = "rev_1",
                periodType = "WEEKLY",
                periodLabel = "Week of ${offsetDateStr(-7)}",
                wins = "Completed 3 deep focus sessions and wired robotics sensor cleanly.",
                lessons = "Keeping daily task limit at 5 prevented afternoon overwhelm.",
                nextFocus = "Clear Trigonometry spaced revisions and record Floppy Pixels Ep. 1.",
                autoSummary = "Strong steady week: 80% sleep consistency, 3 focus sprints, and 2 goal milestones checked off."
            )
        )

        val activity = listOf(
            ActivityLogItem("act_1", "Completed Evening Walk + Stretch Reset", "Wellbeing", now - 3600000L * 2),
            ActivityLogItem("act_2", "Logged 25m Deep Focus: Floppy Pixels Script Hook", "Focus", now - 3600000L * 4),
            ActivityLogItem("act_3", "Verified 2 ImpactOS Open Datasets", "ImpactOS", now - 86400000L)
        )

        val habits = listOf(
            HabitItem("hab_1", "Morning Sunlight & 500ml Hydration", LifeCategory.WELLBEING, 6, listOf(offsetDateStr(-5), offsetDateStr(-4), offsetDateStr(-3), twoDaysAgo, yesterday, today)),
            HabitItem("hab_2", "90-Min Deep Focus (Phone in Other Room)", LifeCategory.ACADEMICS, 4, listOf(offsetDateStr(-3), twoDaysAgo, yesterday, today)),
            HabitItem("hab_3", "Active Recall Flashcard Sprint (10m)", LifeCategory.ACADEMICS, 3, listOf(offsetDateStr(-2), yesterday)),
            HabitItem("hab_4", "Build / Ship One Nexora Micro-Commit", LifeCategory.PROJECTS, 5, listOf(offsetDateStr(-4), offsetDateStr(-3), twoDaysAgo, yesterday, today)),
            HabitItem("hab_5", "4-7-8 Evening Nervous System Reset", LifeCategory.WELLBEING, 2, listOf(yesterday, today))
        )

        val flashcards = listOf(
            FlashcardItem("fc_1", "Math & Physics", "What does the discriminant b^2 - 4ac tell you?", "If > 0: two distinct real roots.\nIf = 0: one repeated real root.\nIf < 0: two complex conjugate roots.", 3),
            FlashcardItem("fc_2", "Math & Physics", "State Newton's Second Law in impulse-momentum form.", "F_net * dt = dp (Force equals rate of change of momentum).", 2),
            FlashcardItem("fc_3", "Coding & Robotics", "Why prefer StateFlow + collectAsStateWithLifecycle in Compose?", "It stops upstream flow collection cleanly when the UI moves below STARTED, saving battery and preventing leaks.", 4),
            FlashcardItem("fc_4", "Coding & Robotics", "How do you prevent noisy jitter on an HC-SR04 ultrasonic sensor?", "Take an odd-numbered burst (e.g., 5 samples) and compute the median filter instead of a raw mean.", 2),
            FlashcardItem("fc_5", "Stress & Mindset", "What is the physiological sigh breathing pattern?", "Two quick nasal inhales (deep inhale + short top-off sip) followed by one long, slow exhale through the mouth.", 5)
        )

        val stressCheckIns = listOf(
            StressCheckIn("sc_1", now - 86400000L, 4, "Pre-quiz time pressure on trigonometry proofs", true, "Completed 2 minutes of 4-7-8 breathing; broke proof into 3 tiny steps."),
            StressCheckIn("sc_2", now - 3600000L * 5, 2, "Quiet afternoon build rhythm", true, "Steady pulse, hydrated, zero multitasking.")
        )

        val vaultNotes = "LUXURY SANCTUARY SCRATCHPAD\n• Clarity beats urgency: one calm 25-minute block outperforms 3 anxious hours.\n• Nexora Rule: Protect 8 hours of sleep before adding another ambition."

        val feynmanNotes = listOf(
            FeynmanNote(
                id = "fn_1",
                topic = "Einstein Time Dilation (Special Relativity)",
                simpleExplanation = "Imagine a clock made of two mirrors bouncing a light beam up and down. When the clock moves fast sideways on a train, light must travel a longer diagonal path between bounces. Since light speed never changes, each tick takes longer for an outside watcher!",
                simplicityScore = 92,
                jargonFlags = emptyList(),
                gapPrompt = "Add one everyday example comparing GPS satellite clocks to ground clocks.",
                date = yesterday
            ),
            FeynmanNote(
                id = "fn_2",
                topic = "Ohm's Law & Circuit Current",
                simpleExplanation = "Think of voltage as water pressure pushing through a garden hose, current as how much water flows each second, and resistance as pinching the hose tighter.",
                simplicityScore = 95,
                jargonFlags = emptyList(),
                gapPrompt = "Try explaining what happens when two hoses run in parallel.",
                date = today
            )
        )

        val inventions = listOf(
            InventionBlueprint(
                id = "inv_1",
                title = "Solar Autonomous Campus Micro-Rover",
                problemStatement = "Build an ultra-low-cost obstacle-avoiding rover under $45 without expensive LIDAR.",
                assumptions = listOf(
                    "Autonomous rovers need $300 LIDAR scanners",
                    "Must use heavy custom aluminum frames"
                ),
                fundamentalTruths = listOf(
                    "Physics only requires time-of-flight distance measurement ($2 HC-SR04 or IR array)",
                    "Lightweight recycled polycarbonate handles <2kg payloads at 10x lower energy cost"
                ),
                step1QuestionDone = true,
                step2DeleteDone = true,
                step3SimplifyDone = false,
                step4AccelerateDone = false,
                step5AutomateDone = false,
                feasibilityNote = "5-sample median ultrasonic filter cuts jitter by ~80% at $0 extra hardware cost."
            ),
            InventionBlueprint(
                id = "inv_2",
                title = "Zero-Distraction E-Ink Study Desk Beacon",
                problemStatement = "Eliminate phone checks during 90-minute focus waves.",
                assumptions = listOf("Need a dedicated companion phone app running"),
                fundamentalTruths = listOf("Visual ambient cue + physical distance triggers focus habit cleanly"),
                step1QuestionDone = true,
                step2DeleteDone = false,
                step3SimplifyDone = false,
                step4AccelerateDone = false,
                step5AutomateDone = false,
                feasibilityNote = "Single RGB indicator + ESP32 deep sleep draws microamps."
            )
        )

        val fermiEstimates = listOf(
            FermiEstimate(
                id = "fe_1",
                question = "Deep focus hours gained in 1 year by reclaiming 45 mins/day",
                lowerBound = 220.0,
                upperBound = 320.0,
                unitLabel = "hours/year",
                geometricMean = 265.3,
                reasoning = "0.75h x 300–365 active days equals ~6.5 full 40-hour workweeks of mastery."
            )
        )

        val arenaStats = ArenaStats(
            xp = 240,
            bestStreak = 6,
            mathSolved = 14,
            logicSolved = 4,
            memoryHighLevel = 5
        )

        val moonshots = listOf(
            MoonshotHorizonItem("ms_h1", "1-Year", "Master Calculus, Physics & Robotics Sensor Loop", "Score 95%+ in STEM assessments & ship autonomous solar rover v2.", 58),
            MoonshotHorizonItem("ms_h2", "3-Year", "Open-Source Nexora Robotics + ImpactOS Ecosystem", "Publish full creator + engineering toolkit used by student makers worldwide.", 35),
            MoonshotHorizonItem("ms_h3", "10-Year", "Clean Autonomous Mobility & Space-Tech Lab", "Combine first-principles physics, AI, and human-centered design at planetary scale.", 18)
        )

        val decisionLogs = listOf(
            DecisionLogEntry(
                id = "dec_1",
                dilemma = "Spend weekends building custom robotics prototypes vs passive scrolling",
                tenDays = "Feels energizing and proud to show a working ultrasonic demo.",
                tenMonths = "Strong portfolio of 6 finished hardware & Compose software systems.",
                tenYears = "Compounding engineering intuition and fearless builder identity.",
                asymmetricBetNote = "Low cost (4 focused hours/weekend), massive compounding upside.",
                date = yesterday
            )
        )

        val codexNotes = "POLYMATH CODEX\n• Everything complex can be stripped to raw physical invariants (conservation, causality, compounding).\n• At 0.87c, time halves—treat each focused hour like precious proper time."

        return NexoraState(
            schemaVersion = 4,
            settings = AppSettings(onboardingCompleted = false),
            tasks = tasks,
            timelineBlocks = timelineBlocks,
            chapters = chapters,
            mistakes = mistakes,
            exams = exams,
            pomodoroSessions = sessions,
            goals = goals,
            subsystems = subsystems,
            floppyEpisodes = episodes,
            impactBacklog = impactBacklog,
            impactRoadmap = impactRoadmap,
            impactDataSources = impactSources,
            commSkills = commSkills,
            presentations = presentations,
            explanationPad = "How does Spaced Repetition work?\nInstead of cramming once, you review right before your brain forgets (1d -> 3d -> 7d -> 14d). Each recall strengthens the memory pathway!",
            readingLog = readingLog,
            monthlyBudgetLimit = 200.0,
            budgetEntries = budgetEntries,
            wellbeingEntries = wellbeingEntries,
            personalLifeItems = personalLife,
            resources = starterResources(),
            reviews = reviews,
            activityFeed = activity,
            habits = habits,
            flashcards = flashcards,
            stressCheckIns = stressCheckIns,
            vaultNotes = vaultNotes,
            feynmanNotes = feynmanNotes,
            inventions = inventions,
            fermiEstimates = fermiEstimates,
            arenaStats = arenaStats,
            moonshots = moonshots,
            decisionLogs = decisionLogs,
            codexNotes = codexNotes
        )
    }
}
