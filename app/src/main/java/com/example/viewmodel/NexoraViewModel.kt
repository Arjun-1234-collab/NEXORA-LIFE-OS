package com.example.viewmodel

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.model.*
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

data class PomodoroRuntimeState(
    val mode: PomodoroMode = PomodoroMode.FOCUS,
    val sessionLabel: String = "Deep Focus Sprint",
    val totalSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    val isRunning: Boolean = false,
    val targetEndEpochMillis: Long = 0L,
    val pendingReflectionMode: PomodoroMode? = null,
    val pendingReflectionDuration: Int = 0
)

data class DigestNotification(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: String
)

class NexoraViewModel(
    dao: NexoraSnapshotDao,
    cloudDb: FirebaseFirestore,
    val currentUserId: String,
    val userDisplayName: String,
    val userEmail: String?,
    private val aiRepository: AiRepository = FirebaseNexoraAiRepository(),
    val isEmailVerified: Boolean = false
) : ViewModel() {
    private val repository = NexoraRepository(dao, currentUserId, userDisplayName)
    private val cloudRepo = NexoraCloudRepository(cloudDb)
    private val syncMutex = Mutex()
    private var lastSyncedState: NexoraState? = null
    private var cloudObserverJob: Job? = null

    val isOwner: Boolean = FounderAccess.isVerifiedFounderEmail(userEmail, isEmailVerified)

    val aiNoticeBanner: String get() = aiRepository.noticeBanner
    val isLiveFirebaseAi: Boolean get() = aiRepository.isLiveFirebaseAi

    val state: StateFlow<NexoraState> = repository.stateFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SampleData.createFreshZeroState(userName = userDisplayName)
    )

    private val _platformConfig = MutableStateFlow(PlatformConfig())
    val platformConfig: StateFlow<PlatformConfig> = _platformConfig.asStateFlow()

    val hasPremiumAccess: StateFlow<Boolean> = combine(state, _platformConfig) { st, cfg ->
        FounderAccess.hasPremiumAccess(st, isOwner, cfg)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = isOwner
    )

    private val _userDirectory = MutableStateFlow<List<UserSummaryRecord>>(emptyList())
    val userDirectory: StateFlow<List<UserSummaryRecord>> = _userDirectory.asStateFlow()

    private val _auditLogs = MutableStateFlow<List<AdminAuditLogItem>>(emptyList())
    val auditLogs: StateFlow<List<AdminAuditLogItem>> = _auditLogs.asStateFlow()

    private val _directoryLoading = MutableStateFlow(false)
    val directoryLoading: StateFlow<Boolean> = _directoryLoading.asStateFlow()

    private val _aiPromptsUsedToday = MutableStateFlow(0)
    val aiPromptsUsedToday: StateFlow<Int> = _aiPromptsUsedToday.asStateFlow()

    private val _cloudSyncStatus = MutableStateFlow("Connecting to Google Cloud...")
    val cloudSyncStatus: StateFlow<String> = _cloudSyncStatus.asStateFlow()

    private val _isCloudSyncError = MutableStateFlow(false)
    val isCloudSyncError: StateFlow<Boolean> = _isCloudSyncError.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _pomodoro = MutableStateFlow(PomodoroRuntimeState())
    val pomodoro: StateFlow<PomodoroRuntimeState> = _pomodoro.asStateFlow()

    private val _proposals = MutableStateFlow<List<ScheduleProposal>>(emptyList())
    val proposals: StateFlow<List<ScheduleProposal>> = _proposals.asStateFlow()

    private fun initialWelcomeMessage(): AiChatMessage =
        if (aiRepository.isLiveFirebaseAi) {
            AiChatMessage(
                isUser = false,
                text = "Live Gemini AI Ready — Ask me to calm mental stress, design a 90-minute deep focus plan, quiz your chapters, or break down an invention from first principles.",
                isSamplePreview = false
            )
        } else {
            AiChatMessage(
                isUser = false,
                text = "[Sample AI Preview — Firebase Not Enabled]\n\nWelcome to Nexora AI Studio! Ask me to design your 90-minute day plan, quiz you on due academic chapters, break down a coding/robotics sprint, or suggest your next win.",
                isSamplePreview = true
            )
        }

    private val _aiMessages = MutableStateFlow(listOf(initialWelcomeMessage()))
    val aiMessages: StateFlow<List<AiChatMessage>> = _aiMessages.asStateFlow()

    private val _aiLoading = MutableStateFlow(false)
    val aiLoading: StateFlow<Boolean> = _aiLoading.asStateFlow()

    private val _deepReasoningEnabled = MutableStateFlow(false)
    val deepReasoningEnabled: StateFlow<Boolean> = _deepReasoningEnabled.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    fun toggleDeepReasoning() {
        _deepReasoningEnabled.value = !_deepReasoningEnabled.value
    }

    fun sendAiPrompt(prompt: String) {
        val clean = prompt.trim()
        if (clean.isEmpty() || _aiLoading.value) return
        val freeLimit = _platformConfig.value.aiFreeDailyPromptLimit
        if (!isOwner && !hasPremiumAccess.value && freeLimit > 0 && _aiPromptsUsedToday.value >= freeLimit) {
            _aiMessages.value = _aiMessages.value +
                AiChatMessage(isUser = true, text = clean) +
                AiChatMessage(
                    isUser = false,
                    text = "You reached today's Free tier limit of $freeLimit AI prompts. Switch to Sandbox Trial/Premium in Membership or wait until tomorrow.",
                    isSamplePreview = !aiRepository.isLiveFirebaseAi
                )
            showToast("Free daily AI prompt limit ($freeLimit) reached")
            return
        }
        _aiPromptsUsedToday.value = _aiPromptsUsedToday.value + 1
        val historySnapshot = _aiMessages.value.drop(1) // exclude static welcome banner
        val useDeep = _deepReasoningEnabled.value
        val streamId = "ai_stream_${UUID.randomUUID()}"
        _aiMessages.value = _aiMessages.value +
            AiChatMessage(isUser = true, text = clean) +
            AiChatMessage(id = streamId, isUser = false, text = "", isSamplePreview = !aiRepository.isLiveFirebaseAi)
        _aiLoading.value = true
        viewModelScope.launch {
            try {
                val reply = aiRepository.sendPromptStreaming(clean, state.value, historySnapshot, useDeep) { partial ->
                    _aiMessages.value = _aiMessages.value.map { msg ->
                        if (msg.id == streamId) msg.copy(text = partial) else msg
                    }
                }
                _aiMessages.value = _aiMessages.value.map { msg ->
                    if (msg.id == streamId) reply.copy(id = streamId) else msg
                }
            } finally {
                _aiLoading.value = false
            }
        }
    }

    fun runAiQuickAction(action: AiQuickAction) {
        if (_aiLoading.value) return
        val historySnapshot = _aiMessages.value.drop(1)
        val useDeep = _deepReasoningEnabled.value
        val streamId = "ai_stream_${UUID.randomUUID()}"
        _aiMessages.value = _aiMessages.value +
            AiChatMessage(isUser = true, text = "${action.label}: ${action.promptHint}") +
            AiChatMessage(id = streamId, isUser = false, text = "", isSamplePreview = !aiRepository.isLiveFirebaseAi)
        _aiLoading.value = true
        viewModelScope.launch {
            try {
                val reply = aiRepository.runQuickAction(action, state.value, historySnapshot, useDeep) { partial ->
                    _aiMessages.value = _aiMessages.value.map { msg ->
                        if (msg.id == streamId) msg.copy(text = partial) else msg
                    }
                }
                _aiMessages.value = _aiMessages.value.map { msg ->
                    if (msg.id == streamId) reply.copy(id = streamId) else msg
                }
            } finally {
                _aiLoading.value = false
            }
        }
    }

    fun clearAiChat() {
        _aiMessages.value = listOf(initialWelcomeMessage())
    }

    val notifications: StateFlow<List<DigestNotification>> = state.map { st ->
        val list = mutableListOf<DigestNotification>()
        val today = SampleData.todayStr()
        val dueChapters = st.chapters.filter {
            it.nextReviewDate.isNotEmpty() && it.nextReviewDate <= today && it.status != ChapterStatus.MASTERED
        }
        if (dueChapters.isNotEmpty()) {
            list.add(
                DigestNotification(
                    "notif_rev",
                    "${dueChapters.size} Spaced Revisions Due",
                    dueChapters.take(2).joinToString(", ") { it.title },
                    "Academics"
                )
            )
        }
        val conflicts = NexoraPlannerEngine.detectConflicts(st.timelineBlocks.filter { it.dayOfWeek == 0 })
        if (conflicts.overlappingIds.isNotEmpty()) {
            list.add(
                DigestNotification("notif_conf", "Timeline Overlap Detected", conflicts.message, "Planner")
            )
        }
        val openToday = st.tasks.count { it.status != TaskStatus.DONE }
        if (openToday > st.settings.dailyTaskLimit) {
            list.add(
                DigestNotification(
                    "notif_limit",
                    "Daily Focus Limit Advisory",
                    "$openToday active tasks exceed your gentle limit of ${st.settings.dailyTaskLimit}.",
                    "Tasks"
                )
            )
        }
        val nextExam = st.exams.minByOrNull { it.examDate }
        if (nextExam != null) {
            list.add(
                DigestNotification("notif_exam", "Upcoming Exam: ${nextExam.subject}", "${nextExam.title} on ${nextExam.examDate}", "Exams")
            )
        }
        list
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
            if (currentUserId.isNotBlank()) {
                startCloudSync()
            }
        }
        if (currentUserId.isNotBlank()) {
            viewModelScope.launch {
                cloudRepo.observePlatformConfig().collect { cfg ->
                    _platformConfig.value = cfg
                }
            }
            if (isOwner) {
                viewModelScope.launch {
                    cloudRepo.observeAdminAuditLogs().collect { logs ->
                        _auditLogs.value = logs
                    }
                }
                refreshOwnerConsole()
            }
        }
        viewModelScope.launch {
            while (true) {
                delay(500)
                val p = _pomodoro.value
                if (p.isRunning) {
                    val left = ((p.targetEndEpochMillis - System.currentTimeMillis()) / 1000L).toInt()
                    if (left <= 0) {
                        onPomodoroFinished()
                    } else if (left != p.remainingSeconds) {
                        _pomodoro.value = p.copy(remainingSeconds = left)
                    }
                }
            }
        }
    }

    private suspend fun startCloudSync() {
        val zeroState = SampleData.createFreshZeroState(userName = userDisplayName)
        _isSyncing.value = true
        val initResult = cloudRepo.ensureCloudProfileInitialized(currentUserId, userDisplayName, userEmail, zeroState)
        initResult.onSuccess { createdFresh ->
            _isCloudSyncError.value = false
            if (createdFresh) {
                syncMutex.withLock {
                    lastSyncedState = zeroState
                    repository.saveState(zeroState)
                }
                _cloudSyncStatus.value = "Saved at 0 Baseline (Google Cloud)"
            } else {
                _cloudSyncStatus.value = "Synced to Google Cloud"
            }
        }.onFailure { err ->
            _isCloudSyncError.value = true
            _cloudSyncStatus.value = "Cloud Sync Issue: ${err.localizedMessage ?: "Permission or network error"}"
        }
        _isSyncing.value = false

        cloudObserverJob?.cancel()
        cloudObserverJob = viewModelScope.launch {
            try {
                cloudRepo.observeCloudWorkspace(currentUserId).collect { snapshot ->
                    if (snapshot.profileExists) {
                        val materialized = cloudRepo.materializeState(snapshot, userDisplayName)
                        syncMutex.withLock {
                            lastSyncedState = materialized
                            repository.saveState(materialized)
                        }
                        _isCloudSyncError.value = false
                        _cloudSyncStatus.value = "Synced to Google Cloud"
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _isCloudSyncError.value = true
                _cloudSyncStatus.value = "Cloud Listener Error: ${e.localizedMessage ?: "Check connection"}"
            }
        }
    }

    fun prepareForSignOut() {
        cloudObserverJob?.cancel()
        cloudObserverJob = null
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    private fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun notifyMessage(msg: String) {
        showToast(msg)
    }

    private suspend fun withCompressionStats(st: NexoraState): NexoraState {
        val canonical = st.copy(
            schemaVersion = 4,
            lastCompressedRawBytes = 0,
            lastCompressedBytes = 0,
            lastCompressedSavedPercent = 0
        )
        val stats = repository.compressSnapshot(canonical)
        return st.copy(
            schemaVersion = 4,
            lastCompressedRawBytes = stats.rawBytes,
            lastCompressedBytes = stats.compressedBytes,
            lastCompressedSavedPercent = stats.savedPercent
        )
    }

    private fun updateState(
        activityMessage: String? = null,
        activityCategory: String = "System",
        transform: (NexoraState) -> NexoraState
    ) {
        viewModelScope.launch {
            syncMutex.withLock {
                val current = repository.getCachedState() ?: state.value
                var updated = transform(current)
                if (activityMessage != null) {
                    val entry = ActivityLogItem(
                        id = "act_${UUID.randomUUID()}",
                        message = activityMessage,
                        category = activityCategory,
                        timestampMillis = System.currentTimeMillis()
                    )
                    updated = updated.copy(activityFeed = (listOf(entry) + updated.activityFeed).take(30))
                }
                updated = withCompressionStats(updated)
                repository.saveState(updated)
                if (currentUserId.isNotBlank()) {
                    _isSyncing.value = true
                    _cloudSyncStatus.value = "Saving compressed snapshot..."
                    val previous = lastSyncedState ?: current
                    val res = cloudRepo.syncStateChanges(currentUserId, userEmail, previous, updated)
                    res.onSuccess {
                        lastSyncedState = updated
                        _isCloudSyncError.value = false
                        _cloudSyncStatus.value = "Compressed & Synced (${updated.lastCompressedSavedPercent}% saved)"
                    }.onFailure { err ->
                        _isCloudSyncError.value = true
                        _cloudSyncStatus.value = "Cloud Save Pending: ${err.localizedMessage ?: "Retry in Settings"}"
                    }
                    _isSyncing.value = false
                }
            }
        }
    }

    // --- SETTINGS, MORPHISM LOOKS, ONBOARDING 2.0, AI PRIVACY, MEMBERSHIP & OWNER CONSOLE ---
    fun completeOnboarding(userName: String, accentPreset: AccentPreset) {
        updateState("Initialized Nexora Life OS for $userName", "System") {
            it.copy(
                settings = it.settings.copy(
                    userName = userName.trim().ifEmpty { "Commander" },
                    accentPreset = accentPreset,
                    onboardingCompleted = true
                )
            )
        }
    }

    fun completeOnboarding2(
        profile: UserOnboardingProfile,
        accentPreset: AccentPreset,
        surfaceStyle: UiSurfaceStyle,
        darkTheme: Boolean
    ) {
        updateState("Personalized NEXORA 2.0 ready", "System") { st ->
            val generated = MasterEngines.generatePersonalizedWorkspace(profile, st)
            val chosenStyle = if (FounderAccess.canUseSurfaceStyle(surfaceStyle, generated, isOwner, _platformConfig.value)) {
                surfaceStyle
            } else {
                UiSurfaceStyle.LIQUID_GLASS
            }
            generated.copy(
                settings = generated.settings.copy(
                    accentPreset = accentPreset,
                    surfaceStyle = chosenStyle,
                    darkTheme = darkTheme
                )
            )
        }
        showToast("Welcome to your personalized NEXORA!")
    }

    fun updateSurfaceStyle(style: UiSurfaceStyle) {
        val current = state.value
        if (!FounderAccess.canUseSurfaceStyle(style, current, isOwner, _platformConfig.value)) {
            showToast("Unlock ${style.label} in Nexora Membership")
            return
        }
        updateState("Switched look to ${style.label}", "System") { st ->
            st.copy(settings = st.settings.copy(surfaceStyle = style))
        }
        showToast("Switched look to ${style.label}")
    }

    fun updateProfileDetails(profile: UserOnboardingProfile) {
        val focus = MasterEngines.determineProfileFocus(profile)
        updateState("Updated personal profile & focus", "Profile") { st ->
            val cleanName = profile.preferredName.trim().ifEmpty { st.settings.userName }
            st.copy(
                settings = st.settings.copy(userName = cleanName),
                userProfile = profile.copy(preferredName = cleanName, recommendedFocus = focus)
            )
        }
        showToast("Personal profile saved!")
    }

    fun updateAiPrivacy(transform: (AiPrivacyControls) -> AiPrivacyControls) {
        updateState { st -> st.copy(aiPrivacy = transform(st.aiPrivacy)) }
    }

    fun deleteAiPersonalizationData() {
        updateState("Cleared AI personalization context", "Privacy") { st ->
            st.copy(
                userProfile = st.userProfile.copy(
                    interests = emptyList(),
                    ambitions = emptyList(),
                    challenges = emptyList(),
                    weeklyActivities = emptyList(),
                    studyWorkAvailability = "",
                    hobbiesTimeNote = "",
                    familyTimeNote = ""
                ),
                aiPrivacy = AiPrivacyControls(
                    aiPersonalizationEnabled = false,
                    shareGoalsWithAi = false,
                    shareProjectsWithAi = false,
                    shareRoutineWithAi = false,
                    shareInterestsWithAi = false
                )
            )
        }
        showToast("AI personalization data cleared & privacy paused")
    }

    fun startSandboxTrial() {
        if (!isOwner && !_platformConfig.value.allowSandboxTrials) {
            showToast("Sandbox trials are currently paused by the founder.")
            return
        }
        val now = System.currentTimeMillis()
        val trialEnd = now + 14L * 86_400_000L
        val record = BillingHistoryItem(
            id = "bill_${UUID.randomUUID().toString().take(8)}",
            title = "14-Day Nexora Premium Trial",
            amountDisplay = "$0.00 (Sandbox)",
            date = SampleData.todayStr(),
            modeLabel = "Sandbox Test Mode (No Real Charge)",
            status = "Active Trial"
        )
        updateState("Started 14-day Sandbox Premium Trial", "Membership") { st ->
            st.copy(
                subscription = st.subscription.copy(
                    plan = MembershipPlan.TRIAL,
                    trialEndsEpochMillis = trialEnd,
                    cancelAtPeriodEnd = false,
                    sandboxNoticeAccepted = true,
                    lastUpdatedMillis = now
                ),
                billingHistory = listOf(record) + st.billingHistory.take(19)
            )
        }
        showToast("14-Day Sandbox Premium Trial activated!")
    }

    fun upgradeSandboxPremium(billingCycle: String, parentApprovalConfirmed: Boolean) {
        val now = System.currentTimeMillis()
        val durationDays = if (billingCycle == "Yearly") 365L else 30L
        val renewAt = now + durationDays * 86_400_000L
        val price = if (billingCycle == "Yearly") {
            _platformConfig.value.premiumYearlyPriceDisplay
        } else {
            _platformConfig.value.premiumMonthlyPriceDisplay
        }
        val record = BillingHistoryItem(
            id = "bill_${UUID.randomUUID().toString().take(8)}",
            title = "Nexora Premium ($billingCycle)",
            amountDisplay = price,
            date = SampleData.todayStr(),
            modeLabel = "Sandbox Test Mode (No Real Charge)",
            status = "Activated"
        )
        updateState("Activated Sandbox Premium ($billingCycle)", "Membership") { st ->
            st.copy(
                subscription = st.subscription.copy(
                    plan = MembershipPlan.PREMIUM,
                    billingCycle = billingCycle,
                    renewsEpochMillis = renewAt,
                    cancelAtPeriodEnd = false,
                    sandboxNoticeAccepted = true,
                    parentApprovalConfirmed = parentApprovalConfirmed,
                    lastUpdatedMillis = now
                ),
                billingHistory = listOf(record) + st.billingHistory.take(19)
            )
        }
        showToast("Sandbox Premium ($billingCycle) enabled — no real charge!")
    }

    fun cancelSandboxSubscription() {
        val now = System.currentTimeMillis()
        val record = BillingHistoryItem(
            id = "bill_${UUID.randomUUID().toString().take(8)}",
            title = "Membership Cancelled",
            amountDisplay = "$0.00 (Sandbox)",
            date = SampleData.todayStr(),
            modeLabel = "Sandbox Test Mode",
            status = "Cancelled"
        )
        updateState("Cancelled Sandbox Membership", "Membership") { st ->
            st.copy(
                subscription = st.subscription.copy(
                    plan = MembershipPlan.CANCELLED,
                    cancelAtPeriodEnd = true,
                    lastUpdatedMillis = now
                ),
                billingHistory = listOf(record) + st.billingHistory.take(19)
            )
        }
        showToast("Sandbox membership cancelled (ends at period end)")
    }

    fun reopenOnboarding() {
        updateState { it.copy(settings = it.settings.copy(onboardingCompleted = false)) }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        updateState { it.copy(settings = transform(it.settings)) }
    }

    fun toggleWidgetVisibility(widgetId: DashboardWidgetId) {
        updateState {
            val hidden = it.settings.hiddenWidgets.toMutableSet()
            if (!hidden.add(widgetId)) hidden.remove(widgetId)
            it.copy(settings = it.settings.copy(hiddenWidgets = hidden))
        }
    }

    fun moveWidget(widgetId: DashboardWidgetId, delta: Int) {
        updateState {
            val order = it.settings.widgetOrder.toMutableList()
            val idx = order.indexOf(widgetId)
            val newIdx = (idx + delta).coerceIn(0, order.lastIndex)
            if (idx >= 0 && newIdx != idx) {
                order.removeAt(idx)
                order.add(newIdx, widgetId)
            }
            it.copy(settings = it.settings.copy(widgetOrder = order))
        }
    }

    // --- POMODORO ENGINE (WALL-CLOCK ACCURATE) ---
    fun selectPomodoroMode(mode: PomodoroMode) {
        val st = state.value.settings
        val mins = when (mode) {
            PomodoroMode.FOCUS -> st.focusMinutes
            PomodoroMode.SHORT_BREAK -> st.shortBreakMinutes
            PomodoroMode.LONG_BREAK -> st.longBreakMinutes
        }
        _pomodoro.value = PomodoroRuntimeState(
            mode = mode,
            sessionLabel = _pomodoro.value.sessionLabel,
            totalSeconds = mins * 60,
            remainingSeconds = mins * 60,
            isRunning = false
        )
    }

    fun updatePomodoroLabel(label: String) {
        _pomodoro.value = _pomodoro.value.copy(sessionLabel = label)
    }

    fun setCustomFocusMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(5, 90)
        updateSettings { it.copy(focusMinutes = clamped) }
        if (!_pomodoro.value.isRunning && _pomodoro.value.mode == PomodoroMode.FOCUS) {
            _pomodoro.value = _pomodoro.value.copy(
                totalSeconds = clamped * 60,
                remainingSeconds = clamped * 60
            )
        }
    }

    fun togglePomodoroRun() {
        val p = _pomodoro.value
        if (p.isRunning) {
            val left = ((p.targetEndEpochMillis - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(1)
            _pomodoro.value = p.copy(isRunning = false, remainingSeconds = left)
        } else {
            val end = System.currentTimeMillis() + p.remainingSeconds * 1000L
            _pomodoro.value = p.copy(isRunning = true, targetEndEpochMillis = end)
        }
    }

    fun resetPomodoro() {
        selectPomodoroMode(_pomodoro.value.mode)
    }

    private fun onPomodoroFinished() {
        val p = _pomodoro.value
        if (state.value.settings.soundChimeEnabled) {
            runCatching {
                ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80).startTone(ToneGenerator.TONE_PROP_ACK, 350)
            }
        }
        val completedMins = (p.totalSeconds / 60).coerceAtLeast(1)
        _pomodoro.value = p.copy(
            isRunning = false,
            remainingSeconds = p.totalSeconds,
            pendingReflectionMode = p.mode,
            pendingReflectionDuration = completedMins
        )
    }

    fun savePomodoroReflection(rating: Int, note: String) {
        val p = _pomodoro.value
        val mode = p.pendingReflectionMode ?: p.mode
        val mins = p.pendingReflectionDuration.takeIf { it > 0 } ?: (p.totalSeconds / 60)
        val session = PomodoroSession(
            id = "ps_${UUID.randomUUID()}",
            label = p.sessionLabel.ifBlank { mode.label },
            durationMinutes = mins,
            mode = mode,
            completedAtMillis = System.currentTimeMillis(),
            focusRating = rating,
            reflectionNote = note.trim()
        )
        _pomodoro.value = p.copy(pendingReflectionMode = null, pendingReflectionDuration = 0)
        updateState("Logged ${mins}m ${mode.label}: ${session.label}", "Focus") {
            it.copy(pomodoroSessions = listOf(session) + it.pomodoroSessions)
        }
        showToast("Focus session saved!")
    }

    fun dismissPomodoroReflection() {
        _pomodoro.value = _pomodoro.value.copy(pendingReflectionMode = null, pendingReflectionDuration = 0)
    }

    // --- PLANNER & TIMELINE ---
    fun addTimelineBlock(
        title: String,
        startMinutes: Int,
        durationMinutes: Int,
        category: LifeCategory,
        dayOfWeek: Int,
        isTemplate: Boolean,
        eventDate: String = "",
        recurrence: RecurrenceRule = RecurrenceRule.NONE,
        colorHex: Long = 0L,
        notes: String = ""
    ) {
        val block = TimelineBlock(
            id = "tb_${UUID.randomUUID()}",
            title = title.trim(),
            startMinutes = startMinutes.coerceIn(300, 1380),
            durationMinutes = durationMinutes.coerceIn(10, 240),
            category = category,
            dayOfWeek = dayOfWeek,
            isTemplateBlock = isTemplate,
            notes = notes.trim(),
            eventDate = eventDate.trim(),
            recurrence = recurrence,
            colorHex = colorHex
        )
        updateState("Added schedule event: ${block.title}", "Planner") {
            it.copy(timelineBlocks = it.timelineBlocks + block)
        }
    }

    fun updateTimelineBlock(
        blockId: String,
        title: String,
        startMinutes: Int,
        durationMinutes: Int,
        category: LifeCategory,
        eventDate: String,
        recurrence: RecurrenceRule,
        notes: String
    ) {
        updateState("Updated event: ${title.trim()}", "Planner") { st ->
            st.copy(timelineBlocks = st.timelineBlocks.map { b ->
                if (b.id == blockId) {
                    b.copy(
                        title = title.trim().ifEmpty { b.title },
                        startMinutes = startMinutes.coerceIn(300, 1380),
                        durationMinutes = durationMinutes.coerceIn(10, 240),
                        category = category,
                        eventDate = eventDate.trim(),
                        recurrence = recurrence,
                        notes = notes.trim()
                    )
                } else b
            })
        }
        showToast("Event updated!")
    }

    fun toggleTimelineComplete(blockId: String) {
        updateState {
            it.copy(timelineBlocks = it.timelineBlocks.map { b ->
                if (b.id == blockId) b.copy(completed = !b.completed) else b
            })
        }
    }

    fun shiftTimelineBlock(blockId: String, deltaMinutes: Int) {
        updateState {
            it.copy(timelineBlocks = it.timelineBlocks.map { b ->
                if (b.id == blockId) b.copy(startMinutes = (b.startMinutes + deltaMinutes).coerceIn(300, 1380)) else b
            })
        }
    }

    fun deleteTimelineBlock(blockId: String) {
        updateState { it.copy(timelineBlocks = it.timelineBlocks.filterNot { b -> b.id == blockId }) }
    }

    fun generateDailyProposals() {
        _proposals.value = NexoraPlannerEngine.proposeDailySchedule(state.value)
    }

    fun toggleProposalApproval(id: String) {
        _proposals.value = _proposals.value.map {
            if (it.id == id) it.copy(approved = !it.approved) else it
        }
    }

    fun applyApprovedProposals() {
        val approved = _proposals.value.filter { it.approved }
        if (approved.isEmpty()) {
            _proposals.value = emptyList()
            return
        }
        val newBlocks = approved.map { p ->
            TimelineBlock(
                id = "tb_${UUID.randomUUID()}",
                title = p.title,
                startMinutes = p.startMinutes,
                durationMinutes = p.durationMinutes,
                category = p.category,
                dayOfWeek = 0,
                notes = p.reason
            )
        }
        _proposals.value = emptyList()
        updateState("Applied ${newBlocks.size} planned blocks to Today", "Planner") {
            it.copy(timelineBlocks = it.timelineBlocks + newBlocks)
        }
        showToast("Added ${newBlocks.size} blocks to Today's Timeline")
    }

    fun apply90MinTemplateToToday() {
        val templates = listOf(
            TimelineBlock("tb_${UUID.randomUUID()}", "90m Deep Focus Block I", 510, 90, LifeCategory.ACADEMICS, 0, false, true, "Single-task mastery"),
            TimelineBlock("tb_${UUID.randomUUID()}", "Recovery & Sunlight Walk", 600, 20, LifeCategory.WELLBEING, 0, false, false, "Step away from screens"),
            TimelineBlock("tb_${UUID.randomUUID()}", "90m Builder / Project Sprint II", 630, 90, LifeCategory.PROJECTS, 0, false, true, "Nexora / ImpactOS build")
        )
        updateState("Loaded 90-Minute Focus Template", "Planner") {
            it.copy(timelineBlocks = it.timelineBlocks + templates)
        }
        showToast("90-minute focus blocks added to Today")
    }

    // --- TASKS ---
    fun addTask(title: String, notes: String, category: LifeCategory, priority: TaskPriority, dueDate: String, estimateMinutes: Int, linkedGoalId: String? = null) {
        val task = TaskItem(
            id = "t_${UUID.randomUUID()}",
            title = title.trim(),
            notes = notes.trim(),
            category = category,
            priority = priority,
            dueDate = dueDate.ifEmpty { SampleData.todayStr() },
            estimateMinutes = estimateMinutes.coerceIn(5, 240),
            linkedGoalId = linkedGoalId
        )
        updateState("Created task: ${task.title}", "Tasks") {
            it.copy(tasks = listOf(task) + it.tasks)
        }
    }

    fun updateTask(taskId: String, title: String, notes: String, category: LifeCategory, priority: TaskPriority, dueDate: String, estimateMinutes: Int) {
        updateState("Updated task: ${title.trim()}", "Tasks") { st ->
            st.copy(tasks = st.tasks.map { t ->
                if (t.id == taskId) {
                    t.copy(
                        title = title.trim().ifEmpty { t.title },
                        notes = notes.trim(),
                        category = category,
                        priority = priority,
                        dueDate = dueDate.ifEmpty { t.dueDate },
                        estimateMinutes = estimateMinutes.coerceIn(5, 240)
                    )
                } else t
            })
        }
        showToast("Task updated!")
    }

    fun addTaskSubtask(taskId: String, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        updateState { st ->
            st.copy(tasks = st.tasks.map { t ->
                if (t.id == taskId) t.copy(subtasks = t.subtasks + ChecklistEntry("sub_${UUID.randomUUID()}", clean, false)) else t
            })
        }
    }

    fun toggleTaskSubtask(taskId: String, subtaskId: String) {
        updateState { st ->
            st.copy(tasks = st.tasks.map { t ->
                if (t.id == taskId) {
                    t.copy(subtasks = t.subtasks.map { s -> if (s.id == subtaskId) s.copy(done = !s.done) else s })
                } else t
            })
        }
    }

    fun cycleTaskStatus(taskId: String) {
        updateState { st ->
            var completedTitle: String? = null
            val next = st.tasks.map { t ->
                if (t.id == taskId) {
                    val newStatus = when (t.status) {
                        TaskStatus.TODO -> TaskStatus.IN_PROGRESS
                        TaskStatus.IN_PROGRESS -> TaskStatus.DONE
                        TaskStatus.DONE -> TaskStatus.TODO
                    }
                    if (newStatus == TaskStatus.DONE) completedTitle = t.title
                    t.copy(status = newStatus)
                } else t
            }
            if (completedTitle != null) {
                val log = ActivityLogItem("act_${UUID.randomUUID()}", "Completed: $completedTitle", "Tasks")
                st.copy(tasks = next, activityFeed = (listOf(log) + st.activityFeed).take(30))
            } else {
                st.copy(tasks = next)
            }
        }
    }

    fun setTaskStatus(taskId: String, status: TaskStatus) {
        updateState {
            it.copy(tasks = it.tasks.map { t -> if (t.id == taskId) t.copy(status = status) else t })
        }
    }

    fun deleteTask(taskId: String) {
        updateState { it.copy(tasks = it.tasks.filterNot { t -> t.id == taskId }) }
    }

    fun breakdownTask(task: TaskItem) {
        val steps = NexoraPlannerEngine.suggestSubtaskBreakdown(task.title, task.category)
        val newTasks = steps.map { s ->
            TaskItem(
                id = "t_${UUID.randomUUID()}",
                title = s,
                category = task.category,
                priority = task.priority,
                dueDate = task.dueDate,
                estimateMinutes = 20,
                linkedGoalId = task.linkedGoalId
            )
        }
        updateState("Broke down '${task.title}' into ${newTasks.size} steps", "Tasks") {
            it.copy(tasks = newTasks + it.tasks)
        }
        showToast("Created ${newTasks.size} micro-steps!")
    }

    // --- ACADEMICS (CLASS 7 STUDY COMMAND & 1-1-3-7-30) ---
    fun seedClass7StarterChapters() {
        updateState("Loaded Class 7 Study Command Pack", "Academics") { st ->
            val existingIds = st.chapters.map { it.id }.toSet()
            val toAdd = MasterEngines.starterClass7Chapters().filterNot { it.id in existingIds }
            st.copy(chapters = st.chapters + toAdd)
        }
        showToast("Class 7 chapters loaded & synced!")
    }

    fun addChapter(subject: String, title: String, intervalDays: Int, notes: String) {
        val today = SampleData.todayStr()
        val ch = AcademicChapter(
            id = "ch_${UUID.randomUUID()}",
            subject = subject.trim(),
            title = title.trim(),
            orderIndex = state.value.chapters.size,
            intervalDays = intervalDays.coerceIn(0, 60),
            nextReviewDate = NexoraPlannerEngine.addDays(today, intervalDays.coerceIn(0, 60)),
            notes = notes.trim()
        )
        updateState("Added chapter: ${ch.subject} — ${ch.title}", "Academics") {
            it.copy(chapters = it.chapters + ch)
        }
    }

    fun setChapterMastery(chapterId: String, masteryState: ChapterMasteryState, manualIntervalDays: Int? = null) {
        val today = SampleData.todayStr()
        updateState("Updated topic mastery: ${masteryState.label}", "Academics") { st ->
            st.copy(chapters = st.chapters.map { ch ->
                if (ch.id == chapterId) {
                    val interval = manualIntervalDays ?: MasterEngines.nextIntervalDays(ch.intervalDays, masteryState)
                    val nextStatus = when (masteryState) {
                        ChapterMasteryState.UNDERSTOOD -> if (ch.revisionCount >= 2) ChapterStatus.MASTERED else ChapterStatus.REVISING
                        ChapterMasteryState.NEEDS_PRACTICE -> ChapterStatus.LEARNING
                        ChapterMasteryState.NEEDS_REVISION -> ChapterStatus.REVISING
                    }
                    ch.copy(
                        masteryState = masteryState,
                        status = nextStatus,
                        intervalDays = interval,
                        nextReviewDate = NexoraPlannerEngine.addDays(today, interval),
                        revisionCount = ch.revisionCount + 1,
                        lastRevisedDate = today
                    )
                } else ch
            })
        }
        showToast("Mastery updated (${masteryState.label})!")
    }

    fun toggleChapterHomework(chapterId: String, homeworkNote: String? = null) {
        updateState { st ->
            st.copy(chapters = st.chapters.map { ch ->
                if (ch.id == chapterId) {
                    ch.copy(
                        homeworkPending = if (homeworkNote != null) true else !ch.homeworkPending,
                        homeworkNote = homeworkNote?.trim() ?: ch.homeworkNote
                    )
                } else ch
            })
        }
    }

    fun addChapterDoubt(chapterId: String, doubt: String) {
        val clean = doubt.trim()
        if (clean.isEmpty()) return
        updateState("Logged doubt for review", "Academics") { st ->
            st.copy(chapters = st.chapters.map { ch ->
                if (ch.id == chapterId) ch.copy(doubts = ch.doubts + clean) else ch
            })
        }
    }

    fun removeChapterDoubt(chapterId: String, doubtIndex: Int) {
        updateState { st ->
            st.copy(chapters = st.chapters.map { ch ->
                if (ch.id == chapterId && doubtIndex in ch.doubts.indices) {
                    val copy = ch.doubts.toMutableList().also { it.removeAt(doubtIndex) }
                    ch.copy(doubts = copy)
                } else ch
            })
        }
    }

    fun logGuidedStudySession(
        subject: String,
        topic: String,
        chapterId: String?,
        durationMinutes: Int,
        completedSummary: String,
        understandingRating: Int,
        nextRevisionIntervalDays: Int
    ) {
        val today = SampleData.todayStr()
        val session = StudySessionRecord(
            id = "ss_${UUID.randomUUID()}",
            subject = subject.trim().ifEmpty { "General" },
            topic = topic.trim().ifEmpty { "Study Sprint" },
            durationMinutes = durationMinutes.coerceIn(1, 180),
            completedSummary = completedSummary.trim(),
            understandingRating = understandingRating.coerceIn(1, 5),
            nextRevisionIntervalDays = nextRevisionIntervalDays.coerceIn(0, 30),
            date = today
        )
        updateState("Study Session: ${session.subject} (${session.durationMinutes}m)", "Academics") { st ->
            val updatedChapters = if (chapterId != null) {
                val mastery = when {
                    understandingRating >= 4 -> ChapterMasteryState.UNDERSTOOD
                    understandingRating == 3 -> ChapterMasteryState.NEEDS_PRACTICE
                    else -> ChapterMasteryState.NEEDS_REVISION
                }
                st.chapters.map { ch ->
                    if (ch.id == chapterId) {
                        ch.copy(
                            confidence = understandingRating,
                            masteryState = mastery,
                            status = if (understandingRating >= 5 && ch.revisionCount >= 1) ChapterStatus.MASTERED else ChapterStatus.REVISING,
                            intervalDays = nextRevisionIntervalDays,
                            nextReviewDate = NexoraPlannerEngine.addDays(today, nextRevisionIntervalDays),
                            revisionCount = ch.revisionCount + 1,
                            lastRevisedDate = today
                        )
                    } else ch
                }
            } else st.chapters
            st.copy(
                studySessions = listOf(session) + st.studySessions,
                chapters = updatedChapters
            )
        }
        showToast("Study session saved & next revision set in ${nextRevisionIntervalDays}d!")
    }

    fun logChapterRevision(chapterId: String, newConfidence: Int) {
        val today = SampleData.todayStr()
        updateState("Logged spaced revision", "Academics") { st ->
            st.copy(chapters = st.chapters.map { ch ->
                if (ch.id == chapterId) {
                    val nextInterval = when {
                        newConfidence >= 5 -> if (ch.intervalDays < 7) 7 else 30
                        newConfidence >= 3 -> if (ch.intervalDays < 3) 3 else 7
                        else -> 1
                    }
                    val nextStatus = when {
                        newConfidence == 5 && ch.revisionCount >= 2 -> ChapterStatus.MASTERED
                        else -> ChapterStatus.REVISING
                    }
                    ch.copy(
                        confidence = newConfidence,
                        status = nextStatus,
                        masteryState = if (newConfidence >= 4) ChapterMasteryState.UNDERSTOOD else ChapterMasteryState.NEEDS_REVISION,
                        intervalDays = nextInterval,
                        nextReviewDate = NexoraPlannerEngine.addDays(today, nextInterval),
                        revisionCount = ch.revisionCount + 1,
                        lastRevisedDate = today
                    )
                } else ch
            })
        }
        showToast("Revision logged & next date scheduled!")
    }

    fun moveChapterOrder(chapterId: String, delta: Int) {
        updateState { st ->
            val list = st.chapters.sortedBy { it.orderIndex }.toMutableList()
            val idx = list.indexOfFirst { it.id == chapterId }
            val target = (idx + delta).coerceIn(0, list.lastIndex)
            if (idx >= 0 && target != idx) {
                val item = list.removeAt(idx)
                list.add(target, item)
            }
            st.copy(chapters = list.mapIndexed { i, c -> c.copy(orderIndex = i) })
        }
    }

    fun addMistake(subject: String, topic: String, detail: String, correction: String, errorType: String) {
        val entry = MistakeEntry(
            id = "m_${UUID.randomUUID()}",
            subject = subject.trim(),
            topic = topic.trim(),
            mistakeDetail = detail.trim(),
            correction = correction.trim(),
            errorType = errorType,
            date = SampleData.todayStr()
        )
        updateState("Archived mistake in ${entry.subject}", "Academics") {
            it.copy(mistakes = listOf(entry) + it.mistakes)
        }
    }

    fun toggleMistakeResolved(mistakeId: String) {
        updateState { st ->
            st.copy(mistakes = st.mistakes.map { if (it.id == mistakeId) it.copy(resolved = !it.resolved) else it })
        }
    }

    fun addExam(subject: String, title: String, examDate: String, targetPercent: Int) {
        val exam = ExamItem(
            id = "ex_${UUID.randomUUID()}",
            subject = subject.trim(),
            title = title.trim(),
            examDate = examDate.ifEmpty { SampleData.offsetDateStr(14) },
            targetPercent = targetPercent.coerceIn(50, 100),
            checklist = listOf(
                ChecklistEntry("ec_${UUID.randomUUID()}", "Review core summary sheets", false),
                ChecklistEntry("ec_${UUID.randomUUID()}", "Complete 1 timed mock paper", false)
            )
        )
        updateState("Added exam plan: ${exam.title}", "Exams") {
            it.copy(exams = it.exams + exam)
        }
    }

    fun toggleExamChecklist(examId: String, itemId: String) {
        updateState { st ->
            st.copy(exams = st.exams.map { ex ->
                if (ex.id == examId) {
                    ex.copy(checklist = ex.checklist.map { c -> if (c.id == itemId) c.copy(done = !c.done) else c })
                } else ex
            })
        }
    }

    fun addMockScore(examId: String, label: String, scorePercent: Int) {
        val score = MockScoreEntry("ms_${UUID.randomUUID()}", label.trim(), scorePercent.coerceIn(0, 100), SampleData.todayStr())
        updateState("Logged mock score: ${score.scorePercent}%", "Exams") { st ->
            st.copy(exams = st.exams.map { ex ->
                if (ex.id == examId) ex.copy(mockScores = ex.mockScores + score) else ex
            })
        }
    }

    // --- GOALS & SUBSYSTEMS ---
    fun addGoal(title: String, reason: String, targetDate: String) {
        val goal = GoalItem(
            id = "goal_${UUID.randomUUID()}",
            title = title.trim(),
            reason = reason.trim(),
            targetDate = targetDate.ifEmpty { SampleData.offsetDateStr(30) },
            milestones = listOf(ChecklistEntry("gm_${UUID.randomUUID()}", "Complete first milestone", false))
        )
        updateState("Created goal: ${goal.title}", "Goals") {
            it.copy(goals = listOf(goal) + it.goals)
        }
    }

    fun toggleGoalMilestone(goalId: String, milestoneId: String) {
        updateState { st ->
            st.copy(goals = st.goals.map { g ->
                if (g.id == goalId) {
                    val updated = g.milestones.map { m -> if (m.id == milestoneId) m.copy(done = !m.done) else m }
                    val pct = if (updated.isNotEmpty()) (updated.count { it.done } * 100) / updated.size else g.progressPercent
                    g.copy(milestones = updated, progressPercent = pct)
                } else g
            })
        }
    }

    fun addGoalMilestone(goalId: String, text: String) {
        updateState { st ->
            st.copy(goals = st.goals.map { g ->
                if (g.id == goalId) {
                    val updated = g.milestones + ChecklistEntry("gm_${UUID.randomUUID()}", text.trim(), false)
                    val pct = (updated.count { it.done } * 100) / updated.size
                    g.copy(milestones = updated, progressPercent = pct)
                } else g
            })
        }
    }

    fun addGoalCheckIn(goalId: String, note: String) {
        updateState("Logged gentle goal check-in", "Goals") { st ->
            st.copy(goals = st.goals.map { g ->
                if (g.id == goalId) {
                    val feedback = NexoraPlannerEngine.generatePositiveCheckInFeedback(g.progressPercent)
                    val ci = GoalCheckIn("gc_${UUID.randomUUID()}", SampleData.todayStr(), note.trim(), feedback)
                    g.copy(checkIns = listOf(ci) + g.checkIns)
                } else g
            })
        }
    }

    fun seedFiveNexoraSubsystems() {
        updateState("Initialized 5 Nexora Systems", "Systems") { st ->
            val existingIds = st.subsystems.map { it.id }.toSet()
            val toAdd = SampleData.starterSubsystems().filterNot { it.id in existingIds }
            st.copy(subsystems = st.subsystems + toAdd)
        }
        showToast("5 Nexora Systems initialized & saved!")
    }

    fun addCustomSubsystem(name: String, tagline: String, learningPath: String) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val sub = ProjectSubsystem(
            id = "sub_${UUID.randomUUID()}",
            name = cleanName,
            tagline = tagline.trim().ifEmpty { "Custom engineering system" },
            status = SubsystemStatus.EXPLORING,
            learningPath = learningPath.trim().ifEmpty { "First principles -> Prototype -> Field test" },
            milestones = listOf(ChecklistEntry("sm_${UUID.randomUUID()}", "Define architecture spec", false))
        )
        updateState("Created system: ${sub.name}", "Systems") {
            it.copy(subsystems = it.subsystems + sub)
        }
        showToast("Added ${sub.name}!")
    }

    fun toggleSubsystemMilestone(subId: String, milestoneId: String) {
        updateState { st ->
            st.copy(subsystems = st.subsystems.map { sub ->
                if (sub.id == subId) {
                    sub.copy(milestones = sub.milestones.map { m -> if (m.id == milestoneId) m.copy(done = !m.done) else m })
                } else sub
            })
        }
    }

    fun addSubsystemIdeaOrNote(subId: String, idea: String?, notes: String?, status: SubsystemStatus?) {
        updateState { st ->
            st.copy(subsystems = st.subsystems.map { sub ->
                if (sub.id == subId) {
                    sub.copy(
                        ideas = if (!idea.isNullOrBlank()) sub.ideas + idea.trim() else sub.ideas,
                        notes = notes ?: sub.notes,
                        status = status ?: sub.status
                    )
                } else sub
            })
        }
    }

    fun addSubsystemMilestone(subId: String, text: String) {
        updateState { st ->
            st.copy(subsystems = st.subsystems.map { sub ->
                if (sub.id == subId) sub.copy(milestones = sub.milestones + ChecklistEntry("sm_${UUID.randomUUID()}", text.trim(), false)) else sub
            })
        }
    }

    // --- FLOPPY PIXELS, IMPACT OS, COMMUNICATION ---
    fun seedStarterFloppyEpisode() {
        val starter = MasterEngines.starterFloppyEpisode()
        updateState("Loaded starter episode: ${starter.title}", "Floppy Pixels") { st ->
            if (st.floppyEpisodes.any { it.id == starter.id }) st
            else st.copy(floppyEpisodes = listOf(starter) + st.floppyEpisodes)
        }
        showToast("Added '2015 MacBook in 2026' episode template!")
    }

    fun addFloppyEpisode(title: String, retroTopic: String, notes: String, targetDate: String = SampleData.offsetDateStr(14)) {
        val ep = FloppyEpisode(
            id = "fp_${UUID.randomUUID()}",
            title = title.trim(),
            retroTopic = retroTopic.trim(),
            stage = VideoStage.IDEA,
            scriptNotes = notes.trim(),
            targetDate = targetDate.ifBlank { SampleData.offsetDateStr(14) },
            voiceOverChecklist = listOf(
                ChecklistEntry("vo_${UUID.randomUUID()}", "Check mic gain & quiet room", false),
                ChecklistEntry("vo_${UUID.randomUUID()}", "Record 2 clean opening hook takes", false)
            ),
            editingChecklist = listOf(
                ChecklistEntry("ed_${UUID.randomUUID()}", "Trim pauses & verify audio balance", false),
                ChecklistEntry("ed_${UUID.randomUUID()}", "Inspect thumbnail readability", false)
            )
        )
        updateState("Added Floppy Pixels episode: ${ep.title}", "Floppy Pixels") {
            it.copy(floppyEpisodes = listOf(ep) + it.floppyEpisodes)
        }
    }

    fun updateFloppyEpisodeDetails(
        epId: String,
        researchNotes: String,
        scriptNotes: String,
        storyboardLine: String?,
        thumbnailIdea: String?,
        reflectionNote: String,
        targetDate: String
    ) {
        updateState { st ->
            st.copy(floppyEpisodes = st.floppyEpisodes.map { ep ->
                if (ep.id == epId) {
                    ep.copy(
                        researchNotes = researchNotes,
                        scriptNotes = scriptNotes,
                        storyboardScenes = if (!storyboardLine.isNullOrBlank()) ep.storyboardScenes + storyboardLine.trim() else ep.storyboardScenes,
                        thumbnailIdeas = if (!thumbnailIdea.isNullOrBlank()) ep.thumbnailIdeas + thumbnailIdea.trim() else ep.thumbnailIdeas,
                        reflectionNote = reflectionNote,
                        targetDate = targetDate.ifBlank { ep.targetDate }
                    )
                } else ep
            })
        }
        showToast("Episode production notes saved!")
    }

    fun toggleFloppyChecklist(epId: String, isVoiceOver: Boolean, itemId: String) {
        updateState { st ->
            st.copy(floppyEpisodes = st.floppyEpisodes.map { ep ->
                if (ep.id == epId) {
                    if (isVoiceOver) {
                        ep.copy(voiceOverChecklist = ep.voiceOverChecklist.map { if (it.id == itemId) it.copy(done = !it.done) else it })
                    } else {
                        ep.copy(editingChecklist = ep.editingChecklist.map { if (it.id == itemId) it.copy(done = !it.done) else it })
                    }
                } else ep
            })
        }
    }

    fun advanceEpisodeStage(epId: String) {
        updateState { st ->
            st.copy(floppyEpisodes = st.floppyEpisodes.map { ep ->
                if (ep.id == epId) {
                    val stages = VideoStage.entries
                    val next = stages[(ep.stage.ordinal + 1) % stages.size]
                    ep.copy(stage = next)
                } else ep
            })
        }
    }

    fun setEpisodeStage(epId: String, stage: VideoStage) {
        updateState { st ->
            st.copy(floppyEpisodes = st.floppyEpisodes.map { ep ->
                if (ep.id == epId) ep.copy(stage = stage) else ep
            })
        }
    }

    fun toggleImpactBacklog(id: String) {
        updateState { st ->
            st.copy(impactBacklog = st.impactBacklog.map { if (it.id == id) it.copy(done = !it.done) else it })
        }
    }

    fun addImpactBacklog(title: String, area: String) {
        updateState { st ->
            st.copy(impactBacklog = listOf(ImpactBacklogItem("ib_${UUID.randomUUID()}", title.trim(), area.trim(), false)) + st.impactBacklog)
        }
    }

    fun toggleImpactRoadmap(id: String) {
        updateState { st ->
            st.copy(impactRoadmap = st.impactRoadmap.map { if (it.id == id) it.copy(done = !it.done) else it })
        }
    }

    fun addImpactDataSource(name: String, url: String, notes: String) {
        val cleanUrl = if (url.startsWith("http")) url.trim() else "https://${url.trim()}"
        updateState("Verified ImpactOS source: $name", "ImpactOS") { st ->
            st.copy(impactDataSources = st.impactDataSources + DataSourceRecord("ds_${UUID.randomUUID()}", name.trim(), cleanUrl, true, notes.trim()))
        }
    }

    fun updateImpactMeta(meta: ImpactStudioMeta) {
        updateExtendedSettings { it.copy(impactMeta = meta) }
        showToast("ImpactOS workspace saved!")
    }

    fun logCommPractice(skillId: String, confidence: Int, note: String) {
        updateState("Logged communication practice", "Leadership") { st ->
            st.copy(commSkills = st.commSkills.map { cs ->
                if (cs.id == skillId) cs.copy(confidence = confidence.coerceIn(1, 5), practiceCount = cs.practiceCount + 1, lastPracticeNote = note.trim()) else cs
            })
        }
    }

    fun saveExplanationPad(text: String) {
        updateState { it.copy(explanationPad = text) }
    }

    fun addPresentation(title: String, audience: String, hook: String, core: String, demo: String, cta: String) {
        val draft = PresentationDraft("pr_${UUID.randomUUID()}", title.trim(), audience.trim(), hook.trim(), core.trim(), demo.trim(), cta.trim())
        updateState("Drafted presentation: ${draft.title}", "Leadership") {
            it.copy(presentations = listOf(draft) + it.presentations)
        }
    }

    fun addReadingEntry(title: String, author: String, takeaway: String) {
        val entry = ReadingLogEntry("rl_${UUID.randomUUID()}", title.trim(), author.trim(), takeaway.trim(), SampleData.todayStr())
        updateState("Logged reading: ${entry.title}", "Leadership") {
            it.copy(readingLog = listOf(entry) + it.readingLog)
        }
    }

    // --- BUDGET, WELLBEING, PERSONAL LIFE, RESOURCES, REVIEWS ---
    fun addBudgetEntry(title: String, amount: Double, bucket: BudgetBucket) {
        val entry = BudgetEntry("be_${UUID.randomUUID()}", title.trim(), amount.coerceAtLeast(0.0), bucket, SampleData.todayStr())
        updateState("Logged budget entry: ${entry.title}", "Budget") {
            it.copy(budgetEntries = listOf(entry) + it.budgetEntries)
        }
    }

    fun deleteBudgetEntry(id: String) {
        updateState { it.copy(budgetEntries = it.budgetEntries.filterNot { e -> e.id == id }) }
    }

    fun setMonthlyBudgetLimit(limit: Double) {
        updateState { it.copy(monthlyBudgetLimit = limit.coerceAtLeast(0.0)) }
    }

    fun addWellbeingEntry(energy: Int, mood: Int, sleepHours: Float, gratitude: String, reflection: String) {
        val entry = WellbeingEntry(
            id = "wb_${UUID.randomUUID()}",
            date = SampleData.todayStr(),
            energy = energy.coerceIn(1, 5),
            mood = mood.coerceIn(1, 5),
            sleepHours = sleepHours.coerceIn(0f, 16f),
            gratitude = gratitude.trim(),
            reflection = reflection.trim()
        )
        updateState("Checked in on Wellbeing (Mood $mood/5)", "Wellbeing") {
            it.copy(wellbeingEntries = it.wellbeingEntries + entry)
        }
        showToast("Wellbeing check-in saved!")
    }

    fun addPersonalLifeItem(tab: PersonalLifeTab, title: String, detail: String, targetDate: String) {
        val item = PersonalLifeItem("pl_${UUID.randomUUID()}", tab, title.trim(), detail.trim(), targetDate.trim(), false)
        updateState("Added ${tab.label} item: ${item.title}", "Personal") {
            it.copy(personalLifeItems = listOf(item) + it.personalLifeItems)
        }
    }

    fun togglePersonalLifeDone(id: String) {
        updateState { st ->
            st.copy(personalLifeItems = st.personalLifeItems.map { if (it.id == id) it.copy(done = !it.done) else it })
        }
    }

    fun addOrUpdateResource(existingId: String?, title: String, url: String, category: String, description: String) {
        val cleanUrl = if (url.startsWith("http") || url.startsWith("nexora://")) url.trim() else "nexora://custom/${title.trim().lowercase().replace(' ', '_')}"
        updateState("Saved resource guide: $title", "Resources") { st ->
            if (existingId != null) {
                st.copy(resources = st.resources.map {
                    if (it.id == existingId) it.copy(title = title.trim(), url = cleanUrl, category = category.trim(), description = description.trim()) else it
                })
            } else {
                val res = ExternalResource("res_${UUID.randomUUID()}", title.trim(), cleanUrl, category.trim().ifEmpty { "General" }, description.trim(), false)
                st.copy(resources = listOf(res) + st.resources)
            }
        }
    }

    fun deleteResource(id: String) {
        updateState { it.copy(resources = it.resources.filterNot { r -> r.id == id }) }
    }

    fun saveReview(periodType: String, periodLabel: String, wins: String, lessons: String, nextFocus: String) {
        val autoSummary = NexoraPlannerEngine.generateWeeklySummary(state.value)
        val review = ReviewEntry(
            id = "rev_${UUID.randomUUID()}",
            periodType = periodType,
            periodLabel = periodLabel.ifBlank { SampleData.todayStr() },
            wins = wins.trim(),
            lessons = lessons.trim(),
            nextFocus = nextFocus.trim(),
            autoSummary = autoSummary
        )
        updateState("Saved $periodType Review", "Reviews") {
            it.copy(reviews = listOf(review) + it.reviews)
        }
        showToast("$periodType Review saved!")
    }

    // --- HABITS, FLASHCARDS, STRESS SANCTUARY & KNOWLEDGE VAULT ---
    fun toggleHabitToday(habitId: String) {
        val today = SampleData.todayStr()
        updateState { st ->
            var toastMsg: String? = null
            val next = st.habits.map { h ->
                if (h.id == habitId) {
                    val dates = h.completedDates.toMutableList()
                    val nowDone = if (today in dates) {
                        dates.removeAll { it == today }
                        false
                    } else {
                        dates.add(today)
                        true
                    }
                    val newStreak = if (nowDone) (h.streak + 1).coerceAtLeast(1) else (h.streak - 1).coerceAtLeast(0)
                    if (nowDone) toastMsg = "${h.title} checked off! (${newStreak}d streak)"
                    h.copy(completedDates = dates.distinct().sorted(), streak = newStreak)
                } else h
            }
            toastMsg?.let { showToast(it) }
            st.copy(habits = next)
        }
    }

    fun addHabit(title: String, category: LifeCategory) {
        val habit = HabitItem(
            id = "hab_${UUID.randomUUID()}",
            title = title.trim(),
            category = category,
            streak = 0,
            completedDates = emptyList()
        )
        updateState("Added keystone habit: ${habit.title}", "Habits") {
            it.copy(habits = listOf(habit) + it.habits)
        }
    }

    fun deleteHabit(habitId: String) {
        updateState { st -> st.copy(habits = st.habits.filterNot { it.id == habitId }) }
    }

    fun addFlashcard(deck: String, front: String, back: String) {
        val card = FlashcardItem(
            id = "fc_${UUID.randomUUID()}",
            deck = deck.trim().ifEmpty { "General" },
            front = front.trim(),
            back = back.trim(),
            masteryCount = 0
        )
        updateState("Added flashcard to ${card.deck}", "Knowledge Vault") {
            it.copy(flashcards = listOf(card) + it.flashcards)
        }
    }

    fun recordFlashcardReview(cardId: String, mastered: Boolean) {
        updateState { st ->
            st.copy(flashcards = st.flashcards.map { c ->
                if (c.id == cardId) {
                    val nextCount = if (mastered) c.masteryCount + 1 else (c.masteryCount - 1).coerceAtLeast(0)
                    c.copy(masteryCount = nextCount)
                } else c
            })
        }
        showToast(if (mastered) "Mastery +1 recorded!" else "Queued for another flip!")
    }

    fun deleteFlashcard(cardId: String) {
        updateState { st -> st.copy(flashcards = st.flashcards.filterNot { it.id == cardId }) }
    }

    fun saveVaultNotes(notes: String) {
        updateState { it.copy(vaultNotes = notes) }
        showToast("Knowledge Vault note saved!")
    }

    fun addStressCheckIn(stressLevel: Int, trigger: String, groundingDone: Boolean, calmNote: String) {
        val checkIn = StressCheckIn(
            id = "sc_${UUID.randomUUID()}",
            timestampMillis = System.currentTimeMillis(),
            stressLevel = stressLevel.coerceIn(1, 5),
            trigger = trigger.trim(),
            groundingDone = groundingDone,
            calmNote = calmNote.trim()
        )
        updateState("Logged Stress Sanctuary reset (${checkIn.stressLevel}/5)", "Sanctuary") {
            it.copy(stressCheckIns = listOf(checkIn) + it.stressCheckIns)
        }
        showToast("Calm check-in saved. Breathe easy.")
    }

    // --- DEEP FOCUS ANALYTICS, FEYNMAN TEACH-BACK & INVENTOR VAULT ---
    fun applyUltradianScheduleToToday(wakeHour: Int) {
        val windows = GeniusEngine.computeUltradianWindows(wakeHour)
        val newBlocks = windows.mapIndexed { idx, w ->
            val cat = when (idx) {
                0 -> LifeCategory.ACADEMICS
                1 -> LifeCategory.WELLBEING
                2 -> LifeCategory.PROJECTS
                else -> LifeCategory.ACADEMICS
            }
            TimelineBlock(
                id = "tb_${UUID.randomUUID()}",
                title = w.label,
                startMinutes = w.startMinutes,
                durationMinutes = w.durationMinutes,
                category = cat,
                dayOfWeek = 0,
                isTemplateBlock = true,
                notes = w.focusType
            )
        }
        updateState("Applied Ultradian 90m Wave schedule (wake ${wakeHour}:00)", "Focus Analytics") { st ->
            st.copy(
                settings = st.settings.copy(wakeHour = wakeHour.coerceIn(4, 12)),
                timelineBlocks = st.timelineBlocks + newBlocks
            )
        }
        showToast("4 Ultradian focus & recovery waves added to Today!")
    }

    fun saveFeynmanNote(topic: String, simpleExplanation: String): FeynmanAuditResult {
        val audit = GeniusEngine.analyzeFeynmanExplanation(topic, simpleExplanation)
        if (topic.isNotBlank() && simpleExplanation.isNotBlank()) {
            val note = FeynmanNote(
                id = "fn_${UUID.randomUUID()}",
                topic = topic.trim(),
                simpleExplanation = simpleExplanation.trim(),
                simplicityScore = audit.score,
                jargonFlags = audit.flaggedTerms,
                gapPrompt = audit.gapPrompt,
                date = SampleData.todayStr()
            )
            updateState("Feynman Audit (${audit.score}/100): ${note.topic}", "Feynman") { st ->
                st.copy(feynmanNotes = listOf(note) + st.feynmanNotes)
            }
            showToast("Feynman clarity score: ${audit.score}/100 saved!")
        }
        return audit
    }

    fun convertFeynmanToFlashcard(note: FeynmanNote) {
        addFlashcard("Feynman Clarity", "Explain simply: ${note.topic}", note.simpleExplanation)
        showToast("Added '${note.topic}' to 3D Flashcards!")
    }

    fun deleteFeynmanNote(id: String) {
        updateState { st -> st.copy(feynmanNotes = st.feynmanNotes.filterNot { it.id == id }) }
    }

    fun addInventionBlueprint(
        title: String,
        problemStatement: String,
        firstAssumption: String,
        firstTruth: String,
        feasibilityNote: String
    ) {
        val inv = InventionBlueprint(
            id = "inv_${UUID.randomUUID()}",
            title = title.trim(),
            problemStatement = problemStatement.trim(),
            assumptions = if (firstAssumption.isNotBlank()) listOf(firstAssumption.trim()) else emptyList(),
            fundamentalTruths = if (firstTruth.isNotBlank()) listOf(firstTruth.trim()) else emptyList(),
            feasibilityNote = feasibilityNote.trim()
        )
        updateState("Architected Inventor Blueprint: ${inv.title}", "Inventor Vault") {
            it.copy(inventions = listOf(inv) + it.inventions)
        }
        showToast("Invention blueprint saved!")
    }

    fun addInventionAssumptionOrTruth(invId: String, assumption: String?, truth: String?) {
        updateState { st ->
            st.copy(inventions = st.inventions.map { inv ->
                if (inv.id == invId) {
                    inv.copy(
                        assumptions = if (!assumption.isNullOrBlank()) inv.assumptions + assumption.trim() else inv.assumptions,
                        fundamentalTruths = if (!truth.isNullOrBlank()) inv.fundamentalTruths + truth.trim() else inv.fundamentalTruths
                    )
                } else inv
            })
        }
    }

    fun toggleInventionStep(invId: String, step: Int) {
        updateState { st ->
            st.copy(inventions = st.inventions.map { inv ->
                if (inv.id == invId) {
                    when (step) {
                        1 -> inv.copy(step1QuestionDone = !inv.step1QuestionDone)
                        2 -> inv.copy(step2DeleteDone = !inv.step2DeleteDone)
                        3 -> inv.copy(step3SimplifyDone = !inv.step3SimplifyDone)
                        4 -> inv.copy(step4AccelerateDone = !inv.step4AccelerateDone)
                        else -> inv.copy(step5AutomateDone = !inv.step5AutomateDone)
                    }
                } else inv
            })
        }
    }

    fun promoteInventionToTask(inv: InventionBlueprint) {
        addTask(
            title = "Prototype Sprint: ${inv.title}",
            notes = inv.problemStatement,
            category = LifeCategory.PROJECTS,
            priority = TaskPriority.HIGH,
            dueDate = SampleData.todayStr(),
            estimateMinutes = 45
        )
        showToast("Promoted '${inv.title}' to High-Priority Tasks!")
    }

    fun deleteInvention(id: String) {
        updateState { st -> st.copy(inventions = st.inventions.filterNot { it.id == id }) }
    }

    fun addFermiEstimate(question: String, lowerBound: Double, upperBound: Double, unitLabel: String, reasoning: String): FermiResult {
        val calc = GeniusEngine.computeFermiEstimate(lowerBound, upperBound)
        val entry = FermiEstimate(
            id = "fe_${UUID.randomUUID()}",
            question = question.trim(),
            lowerBound = lowerBound.coerceAtLeast(0.0001),
            upperBound = upperBound.coerceAtLeast(lowerBound.coerceAtLeast(0.0001)),
            unitLabel = unitLabel.trim().ifEmpty { "units" },
            geometricMean = calc.geometricMean,
            reasoning = reasoning.trim()
        )
        updateState("Computed Fermi Estimate: ${calc.formatted} ${entry.unitLabel}", "Inventor Vault") {
            it.copy(fermiEstimates = listOf(entry) + it.fermiEstimates)
        }
        showToast("Fermi estimate saved (${calc.formatted} ${entry.unitLabel})")
        return calc
    }

    fun deleteFermiEstimate(id: String) {
        updateState { st -> st.copy(fermiEstimates = st.fermiEstimates.filterNot { it.id == id }) }
    }

    fun toggleResourceFavorite(id: String) {
        updateState { st ->
            st.copy(resources = st.resources.map { r ->
                if (r.id == id) r.copy(isFavorite = !r.isFavorite) else r
            })
        }
    }

    fun recordArenaProgress(xpEarned: Int, newStreak: Int, isMath: Boolean = false, isLogic: Boolean = false, memoryLevel: Int = 0) {
        updateState(
            activityMessage = if (xpEarned >= 25) "Quantum Arena Mastery: +$xpEarned XP" else null,
            activityCategory = "Arena"
        ) { st ->
            val cur = st.arenaStats
            st.copy(
                arenaStats = cur.copy(
                    xp = cur.xp + xpEarned,
                    bestStreak = maxOf(cur.bestStreak, newStreak),
                    mathSolved = cur.mathSolved + if (isMath) 1 else 0,
                    logicSolved = cur.logicSolved + if (isLogic) 1 else 0,
                    memoryHighLevel = maxOf(cur.memoryHighLevel, memoryLevel)
                )
            )
        }
    }

    fun saveCodexNotes(notes: String) {
        updateState { it.copy(codexNotes = notes) }
        showToast("Polymath Codex insights saved!")
    }

    fun addMoonshot(horizon: String, title: String, milestoneNote: String) {
        val item = MoonshotHorizonItem(
            id = "ms_${UUID.randomUUID()}",
            horizon = horizon,
            title = title.trim(),
            milestoneNote = milestoneNote.trim(),
            progressPercent = 15
        )
        updateState("Charted $horizon Moonshot: ${item.title}", "Empire") {
            it.copy(moonshots = listOf(item) + it.moonshots)
        }
        showToast("$horizon Moonshot added!")
    }

    fun updateMoonshotProgress(id: String, percent: Int) {
        updateState { st ->
            st.copy(moonshots = st.moonshots.map { m ->
                if (m.id == id) m.copy(progressPercent = percent.coerceIn(0, 100)) else m
            })
        }
    }

    fun deleteMoonshot(id: String) {
        updateState { st -> st.copy(moonshots = st.moonshots.filterNot { it.id == id }) }
    }

    fun addDecisionLog(dilemma: String, tenDays: String, tenMonths: String, tenYears: String, betNote: String) {
        val entry = DecisionLogEntry(
            id = "dec_${UUID.randomUUID()}",
            dilemma = dilemma.trim(),
            tenDays = tenDays.trim(),
            tenMonths = tenMonths.trim(),
            tenYears = tenYears.trim(),
            asymmetricBetNote = betNote.trim(),
            date = SampleData.todayStr()
        )
        updateState("Logged 10-10-10 Decision: ${entry.dilemma}", "Empire") {
            it.copy(decisionLogs = listOf(entry) + it.decisionLogs)
        }
        showToast("10-10-10 decision saved!")
    }

    fun deleteDecisionLog(id: String) {
        updateState { st -> st.copy(decisionLogs = st.decisionLogs.filterNot { it.id == id }) }
    }

    // --- CODE & ZEN LAB ---
    fun addCodeSnippet(title: String, language: String, code: String, notes: String, complexity: String) {
        val snippet = CodeSnippet(
            id = "cs_${UUID.randomUUID()}",
            title = title.trim(),
            language = language.trim().ifEmpty { "Kotlin" },
            code = code.trimEnd(),
            notes = notes.trim(),
            complexity = complexity.trim().ifEmpty { "O(n)" },
            createdAt = System.currentTimeMillis()
        )
        updateState("Saved snippet: ${snippet.title}", "Code & Zen Lab") {
            it.copy(codeSnippets = listOf(snippet) + it.codeSnippets)
        }
        showToast("Code snippet saved to Cloud!")
    }

    fun deleteCodeSnippet(id: String) {
        updateState { st -> st.copy(codeSnippets = st.codeSnippets.filterNot { it.id == id }) }
    }

    fun addShipLog(title: String, stack: String, calmRating: Int, breakthrough: String) {
        val log = DevShipLog(
            id = "sl_${UUID.randomUUID()}",
            title = title.trim(),
            stack = stack.trim().ifEmpty { "Kotlin / Compose" },
            calmRating = calmRating.coerceIn(1, 5),
            breakthrough = breakthrough.trim(),
            date = SampleData.todayStr()
        )
        updateState("Shipped: ${log.title}", "Code & Zen Lab") {
            it.copy(shipLogs = listOf(log) + it.shipLogs)
        }
        showToast("Ship log committed to Cloud!")
    }

    fun deleteShipLog(id: String) {
        updateState { st -> st.copy(shipLogs = st.shipLogs.filterNot { it.id == id }) }
    }

    fun updateGoalProgressManual(goalId: String, percent: Int) {
        updateState { st ->
            st.copy(goals = st.goals.map { g ->
                if (g.id == goalId) g.copy(progressPercent = percent.coerceIn(0, 100)) else g
            })
        }
    }

    fun cycleTaskPriority(taskId: String) {
        updateState { st ->
            st.copy(tasks = st.tasks.map { t ->
                if (t.id == taskId) {
                    val next = when (t.priority) {
                        TaskPriority.HIGH -> TaskPriority.MEDIUM
                        TaskPriority.MEDIUM -> TaskPriority.LOW
                        TaskPriority.LOW -> TaskPriority.HIGH
                    }
                    t.copy(priority = next)
                } else t
            })
        }
    }

    // --- DISTRACTION NOTEBOOK, IIT ROADMAP, KNOWLEDGE VAULT, IDEAS, SKILLS, ACHIEVEMENTS, LIFE BALANCE ---
    fun addDistractionNote(text: String, subjectTag: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val note = DistractionNote("dn_${UUID.randomUUID()}", clean, subjectTag.trim().ifEmpty { "Focus" })
        updateState { st -> st.copy(distractionNotes = listOf(note) + st.distractionNotes) }
        showToast("Parked in Distraction Notebook — stay in flow!")
    }

    fun toggleDistractionResolved(id: String) {
        updateState { st ->
            st.copy(distractionNotes = st.distractionNotes.map { if (it.id == id) it.copy(resolved = !it.resolved) else it })
        }
    }

    fun deleteDistractionNote(id: String) {
        updateState { st -> st.copy(distractionNotes = st.distractionNotes.filterNot { it.id == id }) }
    }

    fun seedIitRoadmap() {
        updateState("Initialized IIT Bombay Long-Term Roadmap", "IIT Roadmap") { st ->
            val existing = st.iitRoadmap.map { it.id }.toSet()
            val toAdd = MasterEngines.starterIitRoadmap().filterNot { it.id in existing }
            st.copy(iitRoadmap = (st.iitRoadmap + toAdd).sortedBy { it.orderIndex })
        }
        showToast("Balanced Class 7–12 IIT Bombay Roadmap loaded!")
    }

    fun toggleIitMilestone(stageId: String, milestoneId: String) {
        updateState { st ->
            st.copy(iitRoadmap = st.iitRoadmap.map { stage ->
                if (stage.id == stageId) {
                    stage.copy(milestones = stage.milestones.map { m -> if (m.id == milestoneId) m.copy(done = !m.done) else m })
                } else stage
            })
        }
    }

    fun addIitMilestone(stageId: String, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        updateState { st ->
            st.copy(iitRoadmap = st.iitRoadmap.map { stage ->
                if (stage.id == stageId) {
                    stage.copy(milestones = stage.milestones + ChecklistEntry("im_${UUID.randomUUID()}", clean, false))
                } else stage
            })
        }
    }

    fun saveIitReflection(stageId: String, reflection: String) {
        updateState { st ->
            st.copy(iitRoadmap = st.iitRoadmap.map { stage ->
                if (stage.id == stageId) stage.copy(reflectionNote = reflection) else stage
            })
        }
        showToast("Roadmap reflection saved!")
    }

    fun addKnowledgeNote(title: String, category: KnowledgeCategory, content: String, tagsRaw: String, url: String = "") {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val tags = tagsRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        val note = KnowledgeNote(
            id = "kn_${UUID.randomUUID()}",
            title = cleanTitle,
            category = category,
            content = content.trim(),
            tags = tags,
            url = url.trim(),
            createdAtMillis = System.currentTimeMillis(),
            lastAccessedMillis = System.currentTimeMillis()
        )
        updateState("Saved Knowledge Note: ${note.title}", "Knowledge Vault") { st ->
            st.copy(knowledgeNotes = listOf(note) + st.knowledgeNotes)
        }
        showToast("Knowledge note saved!")
    }

    fun updateKnowledgeNote(noteId: String, title: String, category: KnowledgeCategory, content: String, tagsRaw: String, url: String) {
        val tags = tagsRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        updateState("Updated Knowledge Note: ${title.trim()}", "Knowledge Vault") { st ->
            st.copy(knowledgeNotes = st.knowledgeNotes.map { n ->
                if (n.id == noteId) {
                    n.copy(
                        title = title.trim().ifEmpty { n.title },
                        category = category,
                        content = content.trim(),
                        tags = tags,
                        url = url.trim(),
                        lastAccessedMillis = System.currentTimeMillis()
                    )
                } else n
            })
        }
    }

    fun touchKnowledgeNote(noteId: String) {
        updateState { st ->
            st.copy(knowledgeNotes = st.knowledgeNotes.map { n ->
                if (n.id == noteId) n.copy(lastAccessedMillis = System.currentTimeMillis()) else n
            })
        }
    }

    fun toggleKnowledgeFavorite(noteId: String) {
        updateState { st ->
            st.copy(knowledgeNotes = st.knowledgeNotes.map { n ->
                if (n.id == noteId) n.copy(isFavorite = !n.isFavorite) else n
            })
        }
    }

    fun deleteKnowledgeNote(noteId: String) {
        updateState { st -> st.copy(knowledgeNotes = st.knowledgeNotes.filterNot { it.id == noteId }) }
    }

    fun addIdea(
        title: String,
        category: IdeaCategory,
        problemSolved: String,
        possibleSolution: String,
        difficulty: String,
        requiredSkillsRaw: String,
        firstStep: String
    ) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        val skillsList = requiredSkillsRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val item = IdeaItem(
            id = "id_${UUID.randomUUID()}",
            title = clean,
            category = category,
            problemSolved = problemSolved.trim(),
            possibleSolution = possibleSolution.trim(),
            difficulty = difficulty,
            requiredSkills = skillsList,
            firstStep = firstStep.trim()
        )
        updateState("Captured Idea: ${item.title}", "Idea Incubator") { st ->
            st.copy(ideas = listOf(item) + st.ideas)
        }
        showToast("Idea captured in Incubator!")
    }

    fun updateIdeaStatus(ideaId: String, status: IdeaStatus) {
        updateState { st ->
            st.copy(ideas = st.ideas.map { if (it.id == ideaId) it.copy(status = status) else it })
        }
    }

    fun convertIdeaToProject(idea: IdeaItem) {
        val projectId = "sub_${UUID.randomUUID()}"
        val sub = ProjectSubsystem(
            id = projectId,
            name = idea.title,
            tagline = idea.problemSolved.ifBlank { "${idea.category.label} prototype" },
            status = SubsystemStatus.EXPLORING,
            learningPath = idea.requiredSkills.joinToString(" -> ").ifBlank { "Research -> Prototype -> Test" },
            milestones = listOfNotNull(
                idea.firstStep.takeIf { it.isNotBlank() }?.let { ChecklistEntry("sm_${UUID.randomUUID()}", it, false) },
                ChecklistEntry("sm_${UUID.randomUUID()}", "Build smallest working test", false)
            ),
            ideas = listOfNotNull(idea.possibleSolution.takeIf { it.isNotBlank() })
        )
        updateState("Converted Idea '${idea.title}' into NEXORA Project", "Idea Incubator") { st ->
            st.copy(
                subsystems = st.subsystems + sub,
                ideas = st.ideas.map { if (it.id == idea.id) it.copy(status = IdeaStatus.PROMOTED, convertedProjectId = projectId) else it }
            )
        }
        showToast("Promoted '${idea.title}' to NEXORA Technology Lab!")
    }

    fun convertIdeaToGoal(idea: IdeaItem) {
        val goalId = "goal_${UUID.randomUUID()}"
        val goal = GoalItem(
            id = goalId,
            title = idea.title,
            reason = idea.problemSolved.ifBlank { idea.possibleSolution },
            targetDate = SampleData.offsetDateStr(30),
            milestones = listOfNotNull(
                idea.firstStep.takeIf { it.isNotBlank() }?.let { ChecklistEntry("gm_${UUID.randomUUID()}", it, false) },
                ChecklistEntry("gm_${UUID.randomUUID()}", "Validate core prototype", false)
            )
        )
        updateState("Converted Idea '${idea.title}' into Goal", "Idea Incubator") { st ->
            st.copy(
                goals = listOf(goal) + st.goals,
                ideas = st.ideas.map { if (it.id == idea.id) it.copy(status = IdeaStatus.PROMOTED, convertedProjectId = goalId) else it }
            )
        }
        showToast("Promoted '${idea.title}' to Goals!")
    }

    fun deleteIdea(ideaId: String) {
        updateState { st -> st.copy(ideas = st.ideas.filterNot { it.id == ideaId }) }
    }

    fun seedStarterSkills() {
        updateState("Initialized 15-Core Skill Tree", "Skill Tree") { st ->
            val existing = st.skills.map { it.id }.toSet()
            val toAdd = MasterEngines.starterSkillsTree().filterNot { it.id in existing }
            st.copy(skills = st.skills + toAdd)
        }
        showToast("15 Core Skills Tree loaded!")
    }

    fun addCustomSkill(name: String, domain: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val skill = SkillNodeItem(
            id = "sk_${UUID.randomUUID()}",
            name = clean,
            domain = domain.trim().ifEmpty { "Custom" },
            milestones = listOf(ChecklistEntry("skm_${UUID.randomUUID()}", "Practice 30m foundation", false))
        )
        updateState("Added Skill: ${skill.name}", "Skill Tree") { st ->
            st.copy(skills = st.skills + skill)
        }
    }

    fun toggleSkillMilestone(skillId: String, milestoneId: String) {
        updateState { st ->
            st.copy(skills = st.skills.map { sk ->
                if (sk.id == skillId) {
                    val updated = sk.milestones.map { m -> if (m.id == milestoneId) m.copy(done = !m.done) else m }
                    val doneCount = updated.count { it.done }
                    val nextLevel = when {
                        updated.isNotEmpty() && doneCount == updated.size -> SkillLevel.ADVANCED
                        doneCount > 0 -> SkillLevel.INTERMEDIATE
                        else -> SkillLevel.BEGINNER
                    }
                    sk.copy(milestones = updated, level = nextLevel)
                } else sk
            })
        }
    }

    fun updateSkillLevelAndNotes(skillId: String, level: SkillLevel, notes: String) {
        updateState { st ->
            st.copy(skills = st.skills.map { sk ->
                if (sk.id == skillId) sk.copy(level = level, notes = notes) else sk
            })
        }
        showToast("Skill progress saved!")
    }

    fun addAchievement(title: String, category: AchievementCategory, date: String, description: String, reflection: String, photoUri: String = "") {
        val clean = title.trim()
        if (clean.isEmpty()) return
        val item = AchievementItem(
            id = "ach_${UUID.randomUUID()}",
            title = clean,
            category = category,
            date = date.ifBlank { SampleData.todayStr() },
            description = description.trim(),
            reflection = reflection.trim(),
            photoUri = photoUri
        )
        updateState("Recorded Achievement: ${item.title}", "Museum") { st ->
            st.copy(achievements = listOf(item) + st.achievements)
        }
        showToast("Added to Achievement Museum!")
    }

    fun deleteAchievement(id: String) {
        updateState { st -> st.copy(achievements = st.achievements.filterNot { it.id == id }) }
    }

    fun saveTodayLifeBalance(
        sleepOk: Boolean,
        hydrationOk: Boolean,
        breaksOk: Boolean,
        outdoorMinutes: Int,
        hobbyNote: String,
        readingMinutes: Int,
        familyFriendsNote: String,
        relaxationNote: String
    ) {
        val today = SampleData.todayStr()
        updateState("Saved Life Balance check-in", "Balance") { st ->
            val existing = st.lifeBalanceLogs.firstOrNull { it.date == today }
            val nextLog = LifeBalanceLog(
                id = existing?.id ?: "lb_${UUID.randomUUID()}",
                date = today,
                sleepRoutineOk = sleepOk,
                hydrationOk = hydrationOk,
                breakReminderOk = breaksOk,
                outdoorMinutes = outdoorMinutes.coerceIn(0, 600),
                hobbyNote = hobbyNote.trim(),
                readingMinutes = readingMinutes.coerceIn(0, 600),
                familyFriendsNote = familyFriendsNote.trim(),
                relaxationNote = relaxationNote.trim()
            )
            val others = st.lifeBalanceLogs.filterNot { it.date == today }
            st.copy(lifeBalanceLogs = listOf(nextLog) + others)
        }
        showToast("Life balance routine updated!")
    }

    fun updateExtendedSettings(transform: (ExtendedSettings) -> ExtendedSettings) {
        updateState { st ->
            st.copy(settings = st.settings.copy(extended = transform(st.settings.extended)))
        }
    }

    // --- BACKUP, CLOUD SYNC & DATA MAINTENANCE ---
    suspend fun exportJsonString(): String = repository.exportJson(state.value)

    fun exportCsvString(): String = MasterEngines.generateWorkspaceCsv(state.value)

    fun importJsonString(json: String) {
        viewModelScope.launch {
            syncMutex.withLock {
                val result = repository.importJson(json)
                result.onSuccess { restored ->
                    if (currentUserId.isNotBlank()) {
                        _isSyncing.value = true
                        cloudRepo.syncStateChanges(currentUserId, userEmail, null, restored)
                            .onSuccess {
                                lastSyncedState = restored
                                _isCloudSyncError.value = false
                                _cloudSyncStatus.value = "Synced to Google Cloud"
                            }
                            .onFailure {
                                _isCloudSyncError.value = true
                                _cloudSyncStatus.value = "Cloud Sync Issue: ${it.localizedMessage}"
                            }
                        _isSyncing.value = false
                    }
                    showToast("Backup restored & synced!")
                }.onFailure {
                    showToast("Restore failed: ${it.message}")
                }
            }
        }
    }

    fun exportIcsString(): String = NexoraPlannerEngine.generateIcsCalendar(state.value)

    fun saveSnapshotToCloudNow() {
        if (currentUserId.isBlank()) return
        viewModelScope.launch {
            syncMutex.withLock {
                _isSyncing.value = true
                _cloudSyncStatus.value = "Compressing & saving snapshot..."
                val raw = repository.getCachedState() ?: state.value
                val current = withCompressionStats(raw)
                repository.saveState(current)
                cloudRepo.syncStateChanges(currentUserId, userEmail, null, current)
                    .onSuccess {
                        lastSyncedState = current
                        _isCloudSyncError.value = false
                        _cloudSyncStatus.value = "Compressed & Synced (${current.lastCompressedSavedPercent}% saved)"
                        showToast("Saved & compressed (${current.lastCompressedSavedPercent}% space saved)!")
                    }
                    .onFailure { err ->
                        _isCloudSyncError.value = true
                        _cloudSyncStatus.value = "Cloud Save Failed: ${err.localizedMessage}"
                        showToast("Could not save to cloud: ${err.localizedMessage}")
                    }
                _isSyncing.value = false
            }
        }
    }

    fun restoreCompressedCloudBackup() {
        if (currentUserId.isBlank()) return
        viewModelScope.launch {
            syncMutex.withLock {
                _isSyncing.value = true
                _cloudSyncStatus.value = "Restoring compressed cloud backup..."
                cloudRepo.restoreFromCompressedCloudBackup(currentUserId)
                    .onSuccess { restoredRaw ->
                        val restored = withCompressionStats(restoredRaw)
                        repository.saveState(restored)
                        lastSyncedState = restored
                        _isCloudSyncError.value = false
                        _cloudSyncStatus.value = "Restored Compressed Backup (${restored.lastCompressedSavedPercent}% compact)"
                        showToast("Restored GZIP cloud backup (${restored.tasks.size} tasks, ${restored.goals.size} goals)!")
                    }
                    .onFailure { err ->
                        showToast("Compressed backup restore: ${err.localizedMessage ?: "Not available yet"}")
                    }
                _isSyncing.value = false
            }
        }
    }

    fun deleteOwnAccount(onDeleted: () -> Unit, onError: (String) -> Unit) {
        if (currentUserId.isBlank()) return
        viewModelScope.launch {
            prepareForSignOut()
            _isSyncing.value = true
            cloudRepo.deleteMyAccountAndCloudData(currentUserId)
                .onSuccess {
                    _isSyncing.value = false
                    onDeleted()
                }
                .onFailure { err ->
                    _isSyncing.value = false
                    onError(err.localizedMessage ?: "Recent Google sign-in may be required before deleting account.")
                }
        }
    }

    // --- OWNER CONTROL CENTRE ACTIONS (SERVER-ENFORCED IN FIRESTORE RULES) ---
    fun refreshOwnerConsole() {
        if (!isOwner) return
        viewModelScope.launch {
            _directoryLoading.value = true
            cloudRepo.fetchUserDirectory()
                .onSuccess { _userDirectory.value = it }
                .onFailure { showToast("Directory fetch: ${it.localizedMessage ?: "Check permissions"}") }
            _directoryLoading.value = false
        }
    }

    fun savePlatformConfig(config: PlatformConfig) {
        if (!isOwner) return
        viewModelScope.launch {
            cloudRepo.updatePlatformConfig(config, currentUserId, userEmail.orEmpty())
                .onSuccess {
                    _platformConfig.value = config.copy(updatedByEmail = userEmail.orEmpty())
                    showToast("Global platform config saved & logged!")
                }
                .onFailure { err ->
                    showToast("Config save failed: ${err.localizedMessage}")
                }
        }
    }

    fun ownerSetUserPlan(targetUid: String, plan: MembershipPlan, grantOverride: Boolean) {
        if (!isOwner) return
        viewModelScope.launch {
            cloudRepo.ownerSetUserPlan(targetUid, plan, grantOverride, currentUserId, userEmail.orEmpty())
                .onSuccess {
                    showToast("Updated user plan to ${plan.label}")
                    refreshOwnerConsole()
                }
                .onFailure { err ->
                    showToast("Plan update failed: ${err.localizedMessage}")
                }
        }
    }

    fun resetAllToZeroAndSave() {
        viewModelScope.launch {
            syncMutex.withLock {
                _isSyncing.value = true
                _cloudSyncStatus.value = "Resetting all metrics to 0 & saving..."
                val currentSettings = (repository.getCachedState() ?: state.value).settings
                val zero = SampleData.createFreshZeroState(
                    userName = currentSettings.userName.ifBlank { userDisplayName },
                    existingSettings = currentSettings.copy(onboardingCompleted = true)
                )
                repository.saveState(zero)
                if (currentUserId.isNotBlank()) {
                    cloudRepo.resetEverythingToZeroAndSave(currentUserId, userDisplayName, userEmail, zero)
                        .onSuccess {
                            lastSyncedState = zero
                            _isCloudSyncError.value = false
                            _cloudSyncStatus.value = "Reset to 0 & Saved to Google Cloud"
                            showToast("Everything reset to 0 & saved to Google Cloud!")
                        }
                        .onFailure { err ->
                            _isCloudSyncError.value = true
                            _cloudSyncStatus.value = "Cloud Reset Failed: ${err.localizedMessage}"
                            showToast("Local data reset to 0; cloud save retry needed.")
                        }
                } else {
                    showToast("Everything reset to 0 & saved locally.")
                }
                _isSyncing.value = false
            }
        }
    }

    fun resetToSampleData() {
        viewModelScope.launch {
            syncMutex.withLock {
                val sample = repository.resetToSampleData()
                if (currentUserId.isNotBlank()) {
                    _isSyncing.value = true
                    cloudRepo.syncStateChanges(currentUserId, userEmail, null, sample)
                        .onSuccess {
                            lastSyncedState = sample
                            _isCloudSyncError.value = false
                            _cloudSyncStatus.value = "Synced to Google Cloud"
                        }
                    _isSyncing.value = false
                }
                showToast("Demo showcase loaded & saved!")
            }
        }
    }

    fun clearAllData() {
        resetAllToZeroAndSave()
    }
}
