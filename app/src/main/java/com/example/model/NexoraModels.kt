package com.example.model

import com.squareup.moshi.JsonClass

enum class AccentPreset(val label: String, val hex: Long) {
    ZEN_TERMINAL("Zen Terminal", 0xFF2DD4BF),
    CYBER_CYAN("Cyber Cyan", 0xFF22D3EE),
    EMERALD_PULSE("Calm Mint", 0xFF34D399),
    PLASMA_VIOLET("Calm Indigo", 0xFFA78BFA),
    IMPERIAL_GOLD("Brushed Gold", 0xFFD9B96A),
    PLATINUM_ROSE("Rose Quartz", 0xFFF472B6),
    SOLAR_AMBER("Solar Amber", 0xFFF59E0B),
    CRIMSON_NEON("Crimson Neon", 0xFFF43F5E)
}

enum class UiSurfaceStyle(val label: String, val tagline: String) {
    LIQUID_GLASS("Liquid Glass", "Translucent crystal sheen & frosted refractions"),
    CLAYMORPHISM("Claymorphism", "3D sculpted pillow cushions & glossy catchlights"),
    SKEUOMORPHISM("Skeuomorphism", "Brushed metal bevels & tactile physical depth"),
    NEUMORPHISM("Neumorphism", "Soft extruded monoliths & quiet dual shadows"),
    LIQUID_MORPHISM("Liquid Morphism", "Live iridescent aurora rims & fluidic sheen")
}

enum class UserRole(val label: String) {
    MEMBER("Member"),
    OWNER("Founder Owner")
}

enum class MembershipPlan(val label: String) {
    FREE("Free Core"),
    TRIAL("Premium Trial"),
    PREMIUM("Nexora Premium"),
    CANCELLED("Cancelled (Ends Soon)"),
    EXPIRED("Expired")
}

enum class DashboardProfileFocus(val label: String) {
    STUDENT("Student Explorer"),
    PROGRAMMER("Programmer & Builder"),
    ENTREPRENEUR("Founder & Strategist"),
    CREATIVE("Creator & Designer"),
    BALANCED("Balanced Polymath")
}

@JsonClass(generateAdapter = true)
data class AiPrivacyControls(
    val aiPersonalizationEnabled: Boolean = true,
    val shareGoalsWithAi: Boolean = true,
    val shareProjectsWithAi: Boolean = true,
    val shareRoutineWithAi: Boolean = true,
    val shareInterestsWithAi: Boolean = true
)

@JsonClass(generateAdapter = true)
data class UserOnboardingProfile(
    val preferredName: String = "",
    val ageRange: String = "",
    val educationStage: String = "",
    val country: String = "",
    val language: String = "English",
    val timezone: String = "",
    val dailyAvailability: String = "1–2 hours",
    val interests: List<String> = emptyList(),
    val ambitions: List<String> = emptyList(),
    val challenges: List<String> = emptyList(),
    val wakeTimeNote: String = "07:00 AM",
    val sleepTimeNote: String = "10:00 PM",
    val schoolOrWorkHours: String = "08:00 AM – 02:30 PM",
    val studyWorkAvailability: String = "Evening 60–90 mins",
    val hobbiesTimeNote: String = "30 mins daily",
    val familyTimeNote: String = "Dinner & weekends",
    val breakFrequency: String = "Every 25–45 mins",
    val weeklyActivities: List<String> = emptyList(),
    val dashboardDetailMode: String = "Detailed", // Minimal | Detailed
    val planningStyle: String = "Balanced",       // Simple | Balanced | Advanced
    val planningCadence: String = "Daily + Weekly",
    val notificationsPreferred: Boolean = true,
    val aiSuggestionsEnabled: Boolean = true,
    val recommendedFocus: DashboardProfileFocus = DashboardProfileFocus.BALANCED
)

@JsonClass(generateAdapter = true)
data class BillingHistoryItem(
    val id: String,
    val title: String,
    val amountDisplay: String,
    val date: String,
    val modeLabel: String = "Sandbox Test Mode",
    val status: String = "Recorded"
)

@JsonClass(generateAdapter = true)
data class SubscriptionState(
    val plan: MembershipPlan = MembershipPlan.FREE,
    val billingCycle: String = "Monthly",
    val trialEndsEpochMillis: Long = 0L,
    val renewsEpochMillis: Long = 0L,
    val cancelAtPeriodEnd: Boolean = false,
    val sandboxNoticeAccepted: Boolean = false,
    val parentApprovalConfirmed: Boolean = false,
    val lastUpdatedMillis: Long = 0L
) {
    fun effectivePlan(nowMillis: Long = System.currentTimeMillis()): MembershipPlan {
        if (plan == MembershipPlan.TRIAL && trialEndsEpochMillis > 0L && nowMillis > trialEndsEpochMillis) {
            return MembershipPlan.EXPIRED
        }
        if (plan == MembershipPlan.CANCELLED && renewsEpochMillis > 0L && nowMillis > renewsEpochMillis) {
            return MembershipPlan.EXPIRED
        }
        return plan
    }
}

@JsonClass(generateAdapter = true)
data class PlatformConfig(
    val configId: String = "main",
    val announcementTitle: String = "",
    val announcementMessage: String = "",
    val maintenanceMode: Boolean = false,
    val maintenanceBanner: String = "",
    val premiumMonthlyPriceDisplay: String = "$7 / mo (Sandbox)",
    val premiumYearlyPriceDisplay: String = "$59 / yr (Sandbox)",
    val aiFreeDailyPromptLimit: Int = 15,
    val allowSandboxTrials: Boolean = true,
    val enableCustomSurfaceEffectsForFree: Boolean = true,
    val updatedByEmail: String = ""
)

@JsonClass(generateAdapter = true)
data class UserSummaryRecord(
    val userId: String = "",
    val displayName: String = "",
    val role: String = "MEMBER",
    val subscriptionPlan: String = "FREE",
    val onboardingCompleted: Boolean = false,
    val focusArea: String = "BALANCED",
    val surfaceStyle: String = "LIQUID_GLASS",
    val lastActiveMillis: Long = 0L
)

@JsonClass(generateAdapter = true)
data class AdminAuditLogItem(
    val id: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    val action: String = "",
    val targetId: String = "",
    val details: String = "",
    val createdAtMillis: Long = 0L
)

enum class DashboardWidgetId(val title: String) {
    CODE_ZEN_PULSE("Code & Zen Flow Studio"),
    POMODORO_STATUS("Focus Timer Pulse"),
    WEEKLY_PROGRESS("Weekly Progress Ring"),
    QUICK_ACTIONS("Quick Command Actions"),
    TODAY_TIMELINE("Today's Timeline"),
    PRIORITY_TASKS("Priority Tasks"),
    GOAL_PROGRESS("Goal Milestones"),
    WEEKLY_OVERVIEW("7-Day Workload Strip"),
    ACTIVITY_FEED("Activity & Wins Feed"),
    STUDY_PROGRESS("Class 7 Study Progress"),
    UPCOMING_DEADLINES("Upcoming Deadlines"),
    PROJECT_PULSE("Nexora Divisions Progress")
}

enum class TaskStatus(val label: String) {
    TODO("To Do"),
    IN_PROGRESS("In Progress"),
    DONE("Completed")
}

enum class TaskPriority(val label: String, val weight: Int) {
    HIGH("High", 3),
    MEDIUM("Medium", 2),
    LOW("Low", 1)
}

enum class LifeCategory(val label: String) {
    ACADEMICS("Academics"),
    PROJECTS("Nexora Projects"),
    CREATOR("Floppy Pixels"),
    LEADERSHIP("Leadership"),
    WELLBEING("Wellbeing"),
    PERSONAL("Personal Life")
}

@JsonClass(generateAdapter = true)
data class TaskItem(
    val id: String,
    val title: String,
    val notes: String = "",
    val category: LifeCategory = LifeCategory.ACADEMICS,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val status: TaskStatus = TaskStatus.TODO,
    val dueDate: String = "", // yyyy-MM-dd
    val estimateMinutes: Int = 30,
    val linkedGoalId: String? = null,
    val linkedSubsystemId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val subtasks: List<ChecklistEntry> = emptyList()
)

enum class RecurrenceRule(val label: String) {
    NONE("One-time"),
    DAILY("Daily"),
    WEEKDAYS("Weekdays"),
    WEEKLY("Weekly")
}

@JsonClass(generateAdapter = true)
data class TimelineBlock(
    val id: String,
    val title: String,
    val startMinutes: Int, // minutes from 00:00, e.g. 540 = 09:00
    val durationMinutes: Int,
    val category: LifeCategory = LifeCategory.ACADEMICS,
    val dayOfWeek: Int = 1, // 1=Mon..7=Sun for weekly timetable, 0=Daily custom
    val completed: Boolean = false,
    val isTemplateBlock: Boolean = false,
    val notes: String = "",
    val eventDate: String = "", // yyyy-MM-dd when anchored to calendar date
    val recurrence: RecurrenceRule = RecurrenceRule.NONE,
    val colorHex: Long = 0L
)

enum class ChapterStatus(val label: String) {
    NOT_STARTED("Not Started"),
    LEARNING("Learning"),
    REVISING("Revising"),
    MASTERED("Mastered")
}

enum class ChapterMasteryState(val label: String) {
    UNDERSTOOD("Understood"),
    NEEDS_PRACTICE("Needs Practice"),
    NEEDS_REVISION("Needs Revision")
}

@JsonClass(generateAdapter = true)
data class AcademicChapter(
    val id: String,
    val subject: String,
    val title: String,
    val orderIndex: Int,
    val confidence: Int = 3, // 1..5
    val status: ChapterStatus = ChapterStatus.LEARNING,
    val intervalDays: Int = 3,
    val nextReviewDate: String = "",
    val revisionCount: Int = 0,
    val lastRevisedDate: String = "",
    val notes: String = "",
    val masteryState: ChapterMasteryState = ChapterMasteryState.NEEDS_PRACTICE,
    val homeworkPending: Boolean = false,
    val homeworkNote: String = "",
    val doubts: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class MistakeEntry(
    val id: String,
    val subject: String,
    val topic: String,
    val mistakeDetail: String,
    val correction: String,
    val errorType: String = "Concept Gap", // Concept Gap, Careless, Formula, Time Pressure
    val resolved: Boolean = false,
    val date: String = ""
)

@JsonClass(generateAdapter = true)
data class ExamItem(
    val id: String,
    val subject: String,
    val title: String,
    val examDate: String,
    val targetPercent: Int = 90,
    val checklist: List<ChecklistEntry> = emptyList(),
    val mockScores: List<MockScoreEntry> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ChecklistEntry(
    val id: String,
    val text: String,
    val done: Boolean = false
)

@JsonClass(generateAdapter = true)
data class MockScoreEntry(
    val id: String,
    val label: String,
    val scorePercent: Int,
    val date: String
)

enum class PomodoroMode(val label: String, val defaultMinutes: Int) {
    FOCUS("Deep Focus", 25),
    SHORT_BREAK("Short Break", 5),
    LONG_BREAK("Long Break", 15)
}

@JsonClass(generateAdapter = true)
data class PomodoroSession(
    val id: String,
    val label: String,
    val durationMinutes: Int,
    val mode: PomodoroMode,
    val completedAtMillis: Long,
    val focusRating: Int = 4,
    val reflectionNote: String = ""
)

enum class GoalStatus(val label: String) {
    ACTIVE("Active"),
    PAUSED("Paused"),
    COMPLETED("Completed")
}

@JsonClass(generateAdapter = true)
data class GoalCheckIn(
    val id: String,
    val date: String,
    val note: String,
    val encouragingFeedback: String
)

@JsonClass(generateAdapter = true)
data class GoalItem(
    val id: String,
    val title: String,
    val reason: String,
    val targetDate: String,
    val status: GoalStatus = GoalStatus.ACTIVE,
    val progressPercent: Int = 0,
    val milestones: List<ChecklistEntry> = emptyList(),
    val checkIns: List<GoalCheckIn> = emptyList()
)

enum class SubsystemStatus(val label: String) {
    EXPLORING("Exploring"),
    BUILDING("Building"),
    TESTING("Testing"),
    SHIPPED("Active Core")
}

@JsonClass(generateAdapter = true)
data class ProjectSubsystem(
    val id: String,
    val name: String,
    val tagline: String,
    val status: SubsystemStatus = SubsystemStatus.BUILDING,
    val learningPath: String = "",
    val milestones: List<ChecklistEntry> = emptyList(),
    val ideas: List<String> = emptyList(),
    val notes: String = ""
)

enum class VideoStage(val label: String) {
    IDEA("Idea"),
    RESEARCH("Research"),
    SCRIPT("Script"),
    STORYBOARD("Storyboard"),
    RECORDING("Recording"),
    EDITING("Editing"),
    THUMBNAIL("Thumbnail"),
    REVIEW("Review"),
    PUBLISH("Publish")
}

@JsonClass(generateAdapter = true)
data class FloppyEpisode(
    val id: String,
    val title: String,
    val retroTopic: String,
    val stage: VideoStage = VideoStage.IDEA,
    val scriptNotes: String = "",
    val targetDate: String = "",
    val researchNotes: String = "",
    val storyboardScenes: List<String> = emptyList(),
    val voiceOverChecklist: List<ChecklistEntry> = emptyList(),
    val thumbnailIdeas: List<String> = emptyList(),
    val editingChecklist: List<ChecklistEntry> = emptyList(),
    val reflectionNote: String = ""
)

@JsonClass(generateAdapter = true)
data class ImpactBacklogItem(
    val id: String,
    val title: String,
    val impactArea: String,
    val done: Boolean = false
)

@JsonClass(generateAdapter = true)
data class DataSourceRecord(
    val id: String,
    val name: String,
    val url: String,
    val verified: Boolean = true,
    val notes: String = ""
)

@JsonClass(generateAdapter = true)
data class CommSkill(
    val id: String,
    val name: String,
    val confidence: Int = 3, // 1..5
    val practiceCount: Int = 0,
    val lastPracticeNote: String = ""
)

@JsonClass(generateAdapter = true)
data class PresentationDraft(
    val id: String,
    val title: String,
    val audience: String,
    val hook: String,
    val coreMessage: String,
    val storyOrDemo: String,
    val callToAction: String,
    val reflection: String = ""
)

@JsonClass(generateAdapter = true)
data class ReadingLogEntry(
    val id: String,
    val title: String,
    val author: String,
    val takeaway: String,
    val date: String
)

enum class BudgetBucket(val label: String, val defaultPercent: Int) {
    NEEDS("Needs", 50),
    WANTS("Wants", 20),
    SAVINGS("Savings", 20),
    SHARING("Sharing", 10)
}

@JsonClass(generateAdapter = true)
data class BudgetEntry(
    val id: String,
    val title: String,
    val amount: Double,
    val bucket: BudgetBucket,
    val date: String
)

@JsonClass(generateAdapter = true)
data class WellbeingEntry(
    val id: String,
    val date: String,
    val energy: Int, // 1..5
    val mood: Int,   // 1..5
    val sleepHours: Float,
    val gratitude: String,
    val reflection: String
)

enum class PersonalLifeTab(val label: String) {
    FAMILY("Family"),
    FRIENDS("Friends"),
    HOBBIES("Hobbies"),
    TRAVEL("Travel")
}

@JsonClass(generateAdapter = true)
data class PersonalLifeItem(
    val id: String,
    val tab: PersonalLifeTab,
    val title: String,
    val detail: String,
    val targetDate: String = "",
    val done: Boolean = false
)

@JsonClass(generateAdapter = true)
data class ExternalResource(
    val id: String,
    val title: String,
    val url: String,
    val category: String,
    val description: String,
    val isStarter: Boolean = false,
    val isFavorite: Boolean = false,
    val keyTakeaways: List<String> = emptyList(),
    val practicePrompt: String = ""
)

@JsonClass(generateAdapter = true)
data class ArenaStats(
    val xp: Int = 0,
    val bestStreak: Int = 0,
    val mathSolved: Int = 0,
    val logicSolved: Int = 0,
    val memoryHighLevel: Int = 0
)

@JsonClass(generateAdapter = true)
data class MoonshotHorizonItem(
    val id: String,
    val horizon: String, // "1-Year", "3-Year", "10-Year"
    val title: String,
    val milestoneNote: String,
    val progressPercent: Int = 25
)

@JsonClass(generateAdapter = true)
data class DecisionLogEntry(
    val id: String,
    val dilemma: String,
    val tenDays: String,
    val tenMonths: String,
    val tenYears: String,
    val asymmetricBetNote: String,
    val date: String
)

@JsonClass(generateAdapter = true)
data class ReviewEntry(
    val id: String,
    val periodType: String, // WEEKLY or MONTHLY
    val periodLabel: String,
    val wins: String,
    val lessons: String,
    val nextFocus: String,
    val autoSummary: String,
    val createdAt: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class ActivityLogItem(
    val id: String,
    val message: String,
    val category: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class HabitItem(
    val id: String,
    val title: String,
    val category: LifeCategory = LifeCategory.WELLBEING,
    val streak: Int = 0,
    val completedDates: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class FlashcardItem(
    val id: String,
    val deck: String,
    val front: String,
    val back: String,
    val masteryCount: Int = 0
)

@JsonClass(generateAdapter = true)
data class StressCheckIn(
    val id: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val stressLevel: Int = 3, // 1=Calm .. 5=Overwhelmed
    val trigger: String = "",
    val groundingDone: Boolean = false,
    val calmNote: String = ""
)

@JsonClass(generateAdapter = true)
data class FeynmanNote(
    val id: String,
    val topic: String,
    val simpleExplanation: String,
    val simplicityScore: Int = 80,
    val jargonFlags: List<String> = emptyList(),
    val gapPrompt: String = "",
    val date: String = ""
)

@JsonClass(generateAdapter = true)
data class InventionBlueprint(
    val id: String,
    val title: String,
    val problemStatement: String,
    val assumptions: List<String> = emptyList(),
    val fundamentalTruths: List<String> = emptyList(),
    val step1QuestionDone: Boolean = false,
    val step2DeleteDone: Boolean = false,
    val step3SimplifyDone: Boolean = false,
    val step4AccelerateDone: Boolean = false,
    val step5AutomateDone: Boolean = false,
    val feasibilityNote: String = ""
)

@JsonClass(generateAdapter = true)
data class FermiEstimate(
    val id: String,
    val question: String,
    val lowerBound: Double,
    val upperBound: Double,
    val unitLabel: String,
    val geometricMean: Double,
    val reasoning: String = ""
)

@JsonClass(generateAdapter = true)
data class CodeSnippet(
    val id: String,
    val title: String,
    val language: String,
    val code: String,
    val notes: String = "",
    val complexity: String = "O(n)",
    val createdAt: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class DevShipLog(
    val id: String,
    val title: String,
    val stack: String,
    val calmRating: Int = 4,
    val breakthrough: String = "",
    val date: String = ""
)

@JsonClass(generateAdapter = true)
data class StudySessionRecord(
    val id: String,
    val subject: String,
    val topic: String,
    val durationMinutes: Int,
    val completedSummary: String = "",
    val understandingRating: Int = 4, // 1..5
    val nextRevisionIntervalDays: Int = 1, // 0, 1, 3, 7, 30
    val date: String = "",
    val timestampMillis: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class DistractionNote(
    val id: String,
    val text: String,
    val subjectTag: String = "Focus",
    val resolved: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class IitRoadmapStage(
    val id: String,
    val gradeLabel: String, // e.g., "Class 7", "Class 8", "Class 9", "Class 10", "Classes 11-12"
    val title: String,
    val description: String,
    val milestones: List<ChecklistEntry> = emptyList(),
    val skillsToLearn: List<String> = emptyList(),
    val readingResources: List<String> = emptyList(),
    val reflectionNote: String = "",
    val orderIndex: Int = 0
)

enum class KnowledgeCategory(val label: String) {
    STUDY_NOTES("Study Notes"),
    CODING_NOTES("Coding Notes"),
    LINUX_COMMANDS("Linux Commands"),
    RESEARCH("Research"),
    IDEAS("Ideas"),
    WEBSITES("Websites"),
    BOOKS("Books"),
    DOCUMENTATION("Documentation"),
    REFLECTIONS("Reflections")
}

@JsonClass(generateAdapter = true)
data class KnowledgeNote(
    val id: String,
    val title: String,
    val category: KnowledgeCategory = KnowledgeCategory.STUDY_NOTES,
    val content: String = "",
    val tags: List<String> = emptyList(),
    val url: String = "",
    val isFavorite: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val lastAccessedMillis: Long = System.currentTimeMillis()
)

enum class IdeaCategory(val label: String) {
    TECHNOLOGY("Technology"),
    AI("AI"),
    ROBOTICS("Robotics"),
    BUSINESS("Business"),
    APPS("Apps"),
    SCIENCE("Science"),
    DESIGN("Design"),
    SUSTAINABILITY("Sustainability"),
    CREATIVITY("Creativity")
}

enum class IdeaStatus(val label: String) {
    SPARK("Spark"),
    EXPLORING("Exploring"),
    PROTOTYPING("Prototyping"),
    PROMOTED("Promoted"),
    PARKED("Parked")
}

@JsonClass(generateAdapter = true)
data class IdeaItem(
    val id: String,
    val title: String,
    val category: IdeaCategory = IdeaCategory.TECHNOLOGY,
    val problemSolved: String = "",
    val possibleSolution: String = "",
    val difficulty: String = "Medium", // Easy, Medium, Stretch
    val requiredSkills: List<String> = emptyList(),
    val firstStep: String = "",
    val status: IdeaStatus = IdeaStatus.SPARK,
    val convertedProjectId: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)

enum class SkillLevel(val label: String, val weight: Int) {
    BEGINNER("Beginner", 1),
    INTERMEDIATE("Intermediate", 2),
    ADVANCED("Advanced", 3)
}

@JsonClass(generateAdapter = true)
data class SkillNodeItem(
    val id: String,
    val name: String,
    val domain: String,
    val level: SkillLevel = SkillLevel.BEGINNER,
    val learningResources: List<String> = emptyList(),
    val practiceActivities: List<String> = emptyList(),
    val milestones: List<ChecklistEntry> = emptyList(),
    val notes: String = ""
)

enum class AchievementCategory(val label: String) {
    PROJECT("Completed Project"),
    SCHOOL_WIN("School Achievement"),
    CERTIFICATE("Certificate"),
    COURSE("Completed Course"),
    VIDEO("Published Video"),
    MILESTONE("Personal Milestone"),
    PERSONAL_WIN("Personal Win")
}

@JsonClass(generateAdapter = true)
data class AchievementItem(
    val id: String,
    val title: String,
    val category: AchievementCategory = AchievementCategory.MILESTONE,
    val date: String = "",
    val description: String = "",
    val reflection: String = "",
    val photoUri: String = ""
)

@JsonClass(generateAdapter = true)
data class ImpactStudioMeta(
    val teamMembers: String = "",
    val uiIdeas: String = "",
    val testingFeedback: String = "",
    val presentationPlan: String = "",
    val innovationJournal: String = "",
    val prototypeChecklist: List<ChecklistEntry> = emptyList()
)

@JsonClass(generateAdapter = true)
data class LifeBalanceLog(
    val id: String,
    val date: String,
    val sleepRoutineOk: Boolean = false,
    val hydrationOk: Boolean = false,
    val breakReminderOk: Boolean = false,
    val outdoorMinutes: Int = 0,
    val hobbyNote: String = "",
    val readingMinutes: Int = 0,
    val familyFriendsNote: String = "",
    val relaxationNote: String = ""
)

@JsonClass(generateAdapter = true)
data class ExtendedSettings(
    val calendarFirstDayMon: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val largeTextMode: Boolean = false,
    val compactCards: Boolean = false,
    val monthlyVideoGoal: Int = 2,
    val floppyJournal: String = "",
    val impactMeta: ImpactStudioMeta = ImpactStudioMeta()
)

@JsonClass(generateAdapter = true)
data class AppSettings(
    val userName: String = "Commander",
    val accentPreset: AccentPreset = AccentPreset.ZEN_TERMINAL,
    val surfaceStyle: UiSurfaceStyle = UiSurfaceStyle.LIQUID_GLASS,
    val darkTheme: Boolean = true,
    val soundChimeEnabled: Boolean = true,
    val dailyTaskLimit: Int = 5,
    val focusMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val wakeHour: Int = 7,
    val byokProviderName: String = "Local Rule Engine (Default)",
    val byokEndpointNote: String = "",
    val onboardingCompleted: Boolean = false,
    val widgetOrder: List<DashboardWidgetId> = DashboardWidgetId.entries,
    val hiddenWidgets: Set<DashboardWidgetId> = emptySet(),
    val extended: ExtendedSettings = ExtendedSettings()
)

@JsonClass(generateAdapter = true)
data class NexoraState(
    val schemaVersion: Int = 4,
    val settings: AppSettings = AppSettings(),
    val userProfile: UserOnboardingProfile = UserOnboardingProfile(),
    val aiPrivacy: AiPrivacyControls = AiPrivacyControls(),
    val subscription: SubscriptionState = SubscriptionState(),
    val billingHistory: List<BillingHistoryItem> = emptyList(),
    val lastCompressedRawBytes: Int = 0,
    val lastCompressedBytes: Int = 0,
    val lastCompressedSavedPercent: Int = 0,
    val tasks: List<TaskItem> = emptyList(),
    val timelineBlocks: List<TimelineBlock> = emptyList(),
    val chapters: List<AcademicChapter> = emptyList(),
    val mistakes: List<MistakeEntry> = emptyList(),
    val exams: List<ExamItem> = emptyList(),
    val pomodoroSessions: List<PomodoroSession> = emptyList(),
    val goals: List<GoalItem> = emptyList(),
    val subsystems: List<ProjectSubsystem> = emptyList(),
    val floppyEpisodes: List<FloppyEpisode> = emptyList(),
    val impactBacklog: List<ImpactBacklogItem> = emptyList(),
    val impactRoadmap: List<ChecklistEntry> = emptyList(),
    val impactDataSources: List<DataSourceRecord> = emptyList(),
    val commSkills: List<CommSkill> = emptyList(),
    val presentations: List<PresentationDraft> = emptyList(),
    val explanationPad: String = "",
    val readingLog: List<ReadingLogEntry> = emptyList(),
    val monthlyBudgetLimit: Double = 0.0,
    val budgetEntries: List<BudgetEntry> = emptyList(),
    val wellbeingEntries: List<WellbeingEntry> = emptyList(),
    val personalLifeItems: List<PersonalLifeItem> = emptyList(),
    val resources: List<ExternalResource> = emptyList(),
    val reviews: List<ReviewEntry> = emptyList(),
    val activityFeed: List<ActivityLogItem> = emptyList(),
    val habits: List<HabitItem> = emptyList(),
    val flashcards: List<FlashcardItem> = emptyList(),
    val stressCheckIns: List<StressCheckIn> = emptyList(),
    val vaultNotes: String = "",
    val feynmanNotes: List<FeynmanNote> = emptyList(),
    val inventions: List<InventionBlueprint> = emptyList(),
    val fermiEstimates: List<FermiEstimate> = emptyList(),
    val arenaStats: ArenaStats = ArenaStats(),
    val moonshots: List<MoonshotHorizonItem> = emptyList(),
    val decisionLogs: List<DecisionLogEntry> = emptyList(),
    val codexNotes: String = "",
    val codeSnippets: List<CodeSnippet> = emptyList(),
    val shipLogs: List<DevShipLog> = emptyList(),
    val studySessions: List<StudySessionRecord> = emptyList(),
    val distractionNotes: List<DistractionNote> = emptyList(),
    val iitRoadmap: List<IitRoadmapStage> = emptyList(),
    val knowledgeNotes: List<KnowledgeNote> = emptyList(),
    val ideas: List<IdeaItem> = emptyList(),
    val skills: List<SkillNodeItem> = emptyList(),
    val achievements: List<AchievementItem> = emptyList(),
    val lifeBalanceLogs: List<LifeBalanceLog> = emptyList()
)
