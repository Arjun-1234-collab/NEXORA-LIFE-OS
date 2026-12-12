package com.example

import com.example.data.MasterEngines
import com.example.data.NexoraPlannerEngine
import com.example.data.PlaceholderNexoraAiRepository
import com.example.data.SampleData
import com.example.data.StarterGuidesCatalog
import com.example.model.ChapterMasteryState
import com.example.model.LifeCategory
import com.example.model.TaskPriority
import com.example.model.TaskStatus
import com.example.model.TaskItem
import com.example.model.TimelineBlock
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun sampleData_containsExpandedResourcesAnd5Subsystems() {
        val state = SampleData.createSampleState()
        assertEquals(88, state.resources.size)
        assertEquals(5, state.subsystems.size)
        assertTrue(state.resources.all { it.url.startsWith("nexora://") || it.url.startsWith("https://") })
        assertTrue(state.resources.all { it.keyTakeaways.isNotEmpty() })
        assertTrue(state.moonshots.isNotEmpty())
        assertTrue(state.decisionLogs.isNotEmpty())
    }

    @Test
    fun plannerEngine_detectsOverlappingTimelineBlocks() {
        val blocks = listOf(
            TimelineBlock("a", "Block A", 540, 60, LifeCategory.ACADEMICS, 0),
            TimelineBlock("b", "Block B", 570, 60, LifeCategory.PROJECTS, 0)
        )
        val report = NexoraPlannerEngine.detectConflicts(blocks)
        assertEquals(setOf("a", "b"), report.overlappingIds)
        assertEquals("Conflict", report.workloadLevel)
    }

    @Test
    fun plannerEngine_proposesScheduleAndGeneratesIcsAndHealthCheck() {
        val state = SampleData.createSampleState()
        val proposals = NexoraPlannerEngine.proposeDailySchedule(state)
        assertTrue(proposals.isNotEmpty())

        val ics = NexoraPlannerEngine.generateIcsCalendar(state)
        assertTrue(ics.contains("BEGIN:VCALENDAR"))
        assertTrue(ics.contains("END:VCALENDAR"))

        val health = NexoraPlannerEngine.runHealthCheck(state)
        assertTrue(health.checks.all { it.second })

        val debug = NexoraPlannerEngine.generateSanitizedDebugReport(state)
        assertTrue(debug.contains("NEXORA LIFE OS DIAGNOSTIC REPORT"))
        assertFalse(debug.contains("Quadratic Equations"))
    }

    @Test
    fun sampleData_containsLuxuryHabitsFlashcardsAndStressSanctuary() {
        val state = SampleData.createSampleState()
        assertTrue(state.habits.isNotEmpty())
        assertTrue(state.flashcards.isNotEmpty())
        assertTrue(state.stressCheckIns.isNotEmpty())
        assertTrue(state.vaultNotes.isNotBlank())
        assertEquals(com.example.model.AccentPreset.ZEN_TERMINAL, state.settings.accentPreset)
    }

    @Test
    fun placeholderAi_returnsLabeledSamplePreviewWithoutFirebase() = runTest {
        val ai = PlaceholderNexoraAiRepository()
        assertFalse(ai.isLiveFirebaseAi)
        val state = SampleData.createSampleState()
        val reply = ai.sendPrompt("Plan my study and coding day", state)
        assertTrue(reply.isSamplePreview)
        assertTrue(reply.text.contains("Sample AI Preview"))
        assertFalse(reply.suggestedTaskTitle.isNullOrBlank())

        val einsteinReply = ai.runQuickAction(com.example.data.AiQuickAction.THOUGHT_EXPERIMENT, state)
        assertTrue(einsteinReply.isSamplePreview)
        assertTrue(einsteinReply.text.contains("Sample AI Preview"))
    }

    @Test
    fun geniusEngine_analyzesFeynmanFermiAndUltradianWindows() {
        val audit = com.example.data.GeniusEngine.analyzeFeynmanExplanation(
            "Gravity",
            "Imagine a heavy bowling ball resting on a stretched trampoline sheet, making marbles roll inward like planets."
        )
        assertTrue(audit.score >= 80)

        val fermi = com.example.data.GeniusEngine.computeFermiEstimate(10.0, 1000.0)
        assertEquals(100.0, fermi.geometricMean, 0.01)
        assertEquals(2, fermi.orderOfMagnitude)

        val windows = com.example.data.GeniusEngine.computeUltradianWindows(7)
        assertEquals(4, windows.size)
        assertTrue(com.example.data.GeniusEngine.mentalModelsLibrary().size >= 6)
    }

    @Test
    fun polymathEngine_computesRelativityRocketCompoundingAndArena() {
        val rel = com.example.data.PolymathEngine.computeRelativityTelemetry(0.8660254)
        assertEquals(2.0, rel.lorentzGamma, 0.02)
        assertEquals(30.0, rel.travelerMinutesPerEarthHour, 0.5)

        val rocket = com.example.data.PolymathEngine.computeRocketDeltaV(360.0, 12000.0, 1800.0)
        assertTrue(rocket.deltaVKmPerSec > 6.5)

        val curve = com.example.data.PolymathEngine.computeCompoundingCurve(100.0, 0.0, 12.0, 10)
        assertEquals(11, curve.size)
        assertTrue(curve.last().second > 300.0)

        val mathQ = com.example.data.PolymathEngine.generateMathChallenge(com.example.data.MathBlitzMode.ARITHMETIC)
        assertTrue(mathQ.correctAnswer in mathQ.options)
        assertTrue(com.example.data.PolymathEngine.logicChallengesLibrary().size >= 6)
        assertTrue(com.example.data.PolymathEngine.universalConstantsLibrary().size >= 8)
    }

    @Test
    fun freshZeroState_resetsAllMetricsToZeroAndKeepsStarterGuides() {
        val zero = SampleData.createFreshZeroState(userName = "Alex")
        assertEquals("Alex", zero.settings.userName)
        assertEquals(0, zero.arenaStats.xp)
        assertEquals(0, zero.arenaStats.bestStreak)
        assertEquals(0, zero.arenaStats.mathSolved)
        assertEquals(0, zero.arenaStats.logicSolved)
        assertEquals(0, zero.arenaStats.memoryHighLevel)
        assertEquals(0.0, zero.monthlyBudgetLimit, 0.001)
        assertTrue(zero.tasks.isEmpty())
        assertTrue(zero.goals.isEmpty())
        assertTrue(zero.habits.isEmpty())
        assertTrue(zero.pomodoroSessions.isEmpty())
        assertTrue(zero.subsystems.isEmpty())
        assertEquals(88, zero.resources.size)
        assertTrue(zero.resources.none { it.isFavorite })
        assertTrue(zero.codeSnippets.isEmpty())
        assertTrue(zero.shipLogs.isEmpty())
    }

    @Test
    fun codeLabEngine_sortsArraysSimulatesBigOAndProvidesTemplates() {
        val unsorted = listOf(42, 17, 93, 8, 55, 29)
        com.example.data.SortAlgorithm.entries.forEach { algo ->
            val steps = com.example.data.CodeLabEngine.buildSortSteps(unsorted, algo)
            assertTrue(steps.size > 1)
            assertEquals(unsorted.sorted(), steps.last().bars)
        }

        val bigO = com.example.data.CodeLabEngine.computeBigORows(512)
        assertEquals(5, bigO.size)
        assertTrue(com.example.data.CodeLabEngine.codingPatternLibrary().size >= 6)
        assertTrue(com.example.data.CodeLabEngine.starterCodeTemplates().size >= 4)
    }

    @Test
    fun masterEngines_revision113730_financialSims_andStartersWork() {
        // 1-1-3-7-30 spaced revision cadence
        assertEquals(listOf(0, 1, 3, 7, 30), MasterEngines.REVISION_INTERVALS)
        assertEquals(0, MasterEngines.nextIntervalDays(7, ChapterMasteryState.NEEDS_REVISION))
        assertEquals(1, MasterEngines.nextIntervalDays(7, ChapterMasteryState.NEEDS_PRACTICE))
        assertEquals(1, MasterEngines.nextIntervalDays(0, ChapterMasteryState.UNDERSTOOD))
        assertEquals(3, MasterEngines.nextIntervalDays(1, ChapterMasteryState.UNDERSTOOD))
        assertEquals(7, MasterEngines.nextIntervalDays(3, ChapterMasteryState.UNDERSTOOD))
        assertEquals(30, MasterEngines.nextIntervalDays(7, ChapterMasteryState.UNDERSTOOD))

        // Simple & compound interest math
        val simple = MasterEngines.calculateSimpleInterest(1000.0, 10.0, 2)
        assertEquals(1200.0, simple.finalAmount, 0.01)
        val compound = MasterEngines.calculateCompoundInterest(1000.0, 10.0, 2)
        assertEquals(1210.0, compound.finalAmount, 0.01)
        assertTrue(compound.finalAmount > simple.finalAmount)

        // Business profit simulation
        val profit = MasterEngines.simulateProfit(unitsSold = 50, pricePerUnit = 200.0, costPerUnit = 100.0, fixedCost = 1000.0)
        assertEquals(10000.0, profit.revenue, 0.01)
        assertEquals(6000.0, profit.totalCost, 0.01)
        assertEquals(4000.0, profit.netProfit, 0.01)
        assertEquals(40.0, profit.marginPercent, 0.01)

        // Real weekly metrics on zero state vs active state
        val zeroMetrics = MasterEngines.computeRealWeeklyMetrics(SampleData.createFreshZeroState())
        assertEquals(0, zeroMetrics.tasksTotal)
        assertEquals(0, zeroMetrics.studyMinutesTotal)

        val active = SampleData.createFreshZeroState().copy(
            tasks = listOf(TaskItem("t1", "Algebra", status = TaskStatus.DONE, priority = TaskPriority.HIGH))
        )
        val activeMetrics = MasterEngines.computeRealWeeklyMetrics(active)
        assertEquals(1, activeMetrics.tasksCompleted)
        assertEquals(1, activeMetrics.tasksTotal)
        assertTrue(MasterEngines.generateWorkspaceCsv(active).contains("TASK"))

        // Starter packs & 20 official web portals
        assertTrue(MasterEngines.starterClass7Chapters().size >= 10)
        assertEquals(5, MasterEngines.starterIitRoadmap().size)
        val divisions = MasterEngines.starterFiveNexoraDivisions()
        assertEquals(5, divisions.size)
        assertTrue(divisions.any { it.name == "NEXORA OS" })
        assertEquals(15, MasterEngines.starterSkillsTree().size)
        assertEquals("Can a 2015 MacBook Still Be Useful in 2026?", MasterEngines.starterFloppyEpisode().title)

        val webLinks = StarterGuidesCatalog.officialWebLinks()
        assertEquals(20, webLinks.size)
        assertTrue(webLinks.all { it.url.startsWith("https://") })
    }

    @Test
    fun founderAccess_enforcesVerifiedEmailsOnly() {
        assertTrue(com.example.data.FounderAccess.isVerifiedFounderEmail("upadhyayarjun2014@gmail.com", true))
        assertTrue(com.example.data.FounderAccess.isVerifiedFounderEmail("  NEXORAARJUN@GMAIL.COM ", true))
        assertFalse(com.example.data.FounderAccess.isVerifiedFounderEmail("upadhyayarjun2014@gmail.com", false))
        assertFalse(com.example.data.FounderAccess.isVerifiedFounderEmail("random.user@gmail.com", true))
        assertEquals(
            com.example.model.UserRole.OWNER,
            com.example.data.FounderAccess.resolveRole("nexoraarjun@gmail.com", true)
        )
        assertEquals(
            com.example.model.UserRole.MEMBER,
            com.example.data.FounderAccess.resolveRole("nexoraarjun@gmail.com", false)
        )
        assertTrue(
            com.example.data.FounderAccess.hasPremiumAccess(
                SampleData.createFreshZeroState(),
                isOwner = true
            )
        )
    }

    @Test
    fun cloudCompression_roundTripsLosslesslyAndSavesBytes() {
        val sample = SampleData.createSampleState()
        val moshi = com.squareup.moshi.Moshi.Builder()
            .addLast(com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory())
            .build()
        val json = moshi.adapter(com.example.model.NexoraState::class.java).toJson(sample)
        val stats = com.example.data.CloudCompression.compressUtf8ToGzipBase64(json)
        assertTrue(stats.rawBytes > 1000)
        assertTrue(stats.compressedBytes < stats.rawBytes)
        assertTrue(stats.savedPercent > 0)
        val restored = com.example.data.CloudCompression.decompressGzipBase64(stats.gzipBase64)
        assertEquals(json, restored)
    }

    @Test
    fun subscriptionLifecycle_handlesFreeTrialPremiumCancelledExpired() {
        val now = 1_700_000_000_000L
        assertEquals(
            com.example.model.MembershipPlan.FREE,
            com.example.model.SubscriptionState(plan = com.example.model.MembershipPlan.FREE).effectivePlan(now)
        )
        assertEquals(
            com.example.model.MembershipPlan.TRIAL,
            com.example.model.SubscriptionState(
                plan = com.example.model.MembershipPlan.TRIAL,
                trialEndsEpochMillis = now + 86_400_000L
            ).effectivePlan(now)
        )
        assertEquals(
            com.example.model.MembershipPlan.EXPIRED,
            com.example.model.SubscriptionState(
                plan = com.example.model.MembershipPlan.TRIAL,
                trialEndsEpochMillis = now - 1000L
            ).effectivePlan(now)
        )
        assertEquals(
            com.example.model.MembershipPlan.CANCELLED,
            com.example.model.SubscriptionState(
                plan = com.example.model.MembershipPlan.CANCELLED,
                renewsEpochMillis = now + 86_400_000L
            ).effectivePlan(now)
        )
        assertEquals(
            com.example.model.MembershipPlan.EXPIRED,
            com.example.model.SubscriptionState(
                plan = com.example.model.MembershipPlan.CANCELLED,
                renewsEpochMillis = now - 500L
            ).effectivePlan(now)
        )
    }

    @Test
    fun onboarding2Engine_tailorsWorkspaceNonDestructivelyAndDeterminesFocus() {
        val devProfile = com.example.model.UserOnboardingProfile(
            preferredName = "Arjun",
            educationStage = "Developer / Engineer",
            dailyAvailability = "3+ hours",
            interests = listOf("Programming", "Artificial Intelligence", "Linux / Operating Systems"),
            ambitions = listOf("Build apps, software & AI tools"),
            dashboardDetailMode = "Minimal"
        )
        assertEquals(
            com.example.model.DashboardProfileFocus.PROGRAMMER,
            MasterEngines.determineProfileFocus(devProfile)
        )

        val customTask = TaskItem("custom_keep", "Existing custom task")
        val baseWithData = SampleData.createFreshZeroState().copy(tasks = listOf(customTask))
        val personalized = MasterEngines.generatePersonalizedWorkspace(devProfile, baseWithData)
        assertTrue(personalized.settings.onboardingCompleted)
        assertEquals(45, personalized.settings.focusMinutes)
        assertTrue(personalized.tasks.any { it.id == "custom_keep" })
        assertTrue(personalized.settings.hiddenWidgets.isNotEmpty())
        assertEquals(com.example.model.DashboardWidgetId.CODE_ZEN_PULSE, personalized.settings.widgetOrder.first())
    }

    @Test
    fun aiPrivacyControls_gatePromptContextFields() {
        val repo = com.example.data.FirebaseNexoraAiRepository()
        val profile = com.example.model.UserOnboardingProfile(
            preferredName = "Arjun",
            interests = listOf("Robotics", "Linux"),
            dailyAvailability = "2–3 hours",
            studyWorkAvailability = "Evening 60m"
        )
        val openState = SampleData.createSampleState().copy(
            userProfile = profile,
            aiPrivacy = com.example.model.AiPrivacyControls(
                aiPersonalizationEnabled = true,
                shareGoalsWithAi = true,
                shareProjectsWithAi = true,
                shareRoutineWithAi = true,
                shareInterestsWithAi = true
            )
        )
        val openPrompt = repo.buildContextPrompt("Plan my evening", openState)
        assertTrue(openPrompt.contains("Robotics"))
        assertTrue(openPrompt.contains("Goals:"))
        assertTrue(openPrompt.contains("Availability: 2–3 hours"))

        val partialState = openState.copy(
            aiPrivacy = openState.aiPrivacy.copy(shareGoalsWithAi = false, shareRoutineWithAi = false)
        )
        val partialPrompt = repo.buildContextPrompt("Plan my evening", partialState)
        assertTrue(partialPrompt.contains("Robotics"))
        assertFalse(partialPrompt.contains("Goals:"))
        assertFalse(partialPrompt.contains("Availability:"))

        val lockedState = openState.copy(
            aiPrivacy = com.example.model.AiPrivacyControls(aiPersonalizationEnabled = false)
        )
        val lockedPrompt = repo.buildContextPrompt("Plan my evening", lockedState)
        assertFalse(lockedPrompt.contains("Robotics"))
        assertFalse(lockedPrompt.contains("Goals:"))
        assertFalse(lockedPrompt.contains("Availability:"))
        assertTrue(lockedPrompt.contains("Disabled by user"))
    }

    @Test
    fun fullSourceExporter_decompressesMarkdownAndFormatsSizes() {
        val sampleMd = "# NEXORA LIFE OS 2.0\n```kotlin\nfun hello() = \"world\"\n```\n"
        val baos = java.io.ByteArrayOutputStream()
        java.util.zip.GZIPOutputStream(baos).use { it.write(sampleMd.toByteArray(Charsets.UTF_8)) }
        val roundTripped = String(com.example.data.FullSourceExporter.decompressGzipBytes(baos.toByteArray()), Charsets.UTF_8)
        assertEquals(sampleMd, roundTripped)
        assertEquals("512 B", com.example.data.FullSourceExporter.formatReadableBytes(512))
        assertEquals("2.0 KB", com.example.data.FullSourceExporter.formatReadableBytes(2048))
    }
}
