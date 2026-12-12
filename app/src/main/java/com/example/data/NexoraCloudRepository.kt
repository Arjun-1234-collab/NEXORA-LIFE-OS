package com.example.data

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.model.*
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.tasks.await
import java.util.UUID

@Keep
@IgnoreExtraProperties
data class CloudUserProfile(
    @com.google.firebase.firestore.DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Commander",
    val email: String? = null,
    val role: String = UserRole.MEMBER.name,
    val subscriptionPlan: String = MembershipPlan.FREE.name,
    val ownerGrantedPlan: String = "",
    val accentPreset: String = AccentPreset.ZEN_TERMINAL.name,
    val surfaceStyle: String = UiSurfaceStyle.LIQUID_GLASS.name,
    val darkTheme: Boolean = true,
    val soundChimeEnabled: Boolean = true,
    val dailyTaskLimit: Long = 5L,
    val focusMinutes: Long = 25L,
    val shortBreakMinutes: Long = 5L,
    val longBreakMinutes: Long = 15L,
    val wakeHour: Long = 7L,
    val onboardingCompleted: Boolean = false,
    val monthlyBudgetLimit: Double = 0.0,
    val xp: Long = 0L,
    val bestStreak: Long = 0L,
    val mathSolved: Long = 0L,
    val logicSolved: Long = 0L,
    val memoryHighLevel: Long = 0L,
    val vaultNotes: String = "",
    val explanationPad: String = "",
    val codexNotes: String = "",
    val favoriteGuideIds: List<String> = emptyList(),
    val widgetOrder: List<String> = DashboardWidgetId.entries.map { it.name },
    val hiddenWidgets: List<String> = emptyList(),
    val profileData: Map<String, Any?> = emptyMap(),
    val lastCompressedRawBytes: Long = 0L,
    val lastCompressedBytes: Long = 0L,
    val lastCompressedSavedPercent: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudUserDirectoryDoc(
    @com.google.firebase.firestore.DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val role: String = "MEMBER",
    val subscriptionPlan: String = "FREE",
    val ownerGrantedPlan: String = "",
    val onboardingCompleted: Boolean = false,
    val focusArea: String = "BALANCED",
    val surfaceStyle: String = "LIQUID_GLASS",
    val lastActiveMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudPlatformConfigDoc(
    @com.google.firebase.firestore.DocumentId val id: String = "",
    val configId: String = "main",
    val announcementTitle: String = "",
    val announcementMessage: String = "",
    val maintenanceMode: Boolean = false,
    val maintenanceBanner: String = "",
    val premiumMonthlyPriceDisplay: String = "$7 / mo (Sandbox)",
    val premiumYearlyPriceDisplay: String = "$59 / yr (Sandbox)",
    val aiFreeDailyPromptLimit: Long = 15L,
    val allowSandboxTrials: Boolean = true,
    val enableCustomSurfaceEffectsForFree: Boolean = true,
    val updatedByEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudAdminAuditLogDoc(
    @com.google.firebase.firestore.DocumentId val id: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    val action: String = "",
    val targetId: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudWorkspaceEntry(
    @com.google.firebase.firestore.DocumentId val id: String = "",
    val userId: String = "",
    val domain: String = "",
    val title: String = "",
    val payload: Map<String, Any?> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CloudWorkspaceSnapshot(
    val profileExists: Boolean,
    val profile: CloudUserProfile?,
    val entries: List<CloudWorkspaceEntry>
)

private data class SerializedCloudEntry(
    val docId: String,
    val domain: String,
    val title: String,
    val payload: Map<String, Any>
)

class NexoraCloudRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val stateCompactAdapter = moshi.adapter(NexoraState::class.java)
    private val onboardingAdapter = moshi.adapter(UserOnboardingProfile::class.java)
    private val privacyAdapter = moshi.adapter(AiPrivacyControls::class.java)
    private val subscriptionAdapter = moshi.adapter(SubscriptionState::class.java)
    private val billingListAdapter = moshi.adapter<List<BillingHistoryItem>>(
        Types.newParameterizedType(List::class.java, BillingHistoryItem::class.java)
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun userDocRef(uid: String) = db.collection("users").document(uid)
    private fun entriesColRef(uid: String) = userDocRef(uid).collection("entries")
    private fun userDirRef(uid: String) = db.collection("user_directory").document(uid)
    private fun platformConfigRef() = db.collection("platform_config").document("main")
    private fun auditLogsColRef() = db.collection("admin_audit_logs")

    fun observeCloudWorkspace(userId: String): Flow<CloudWorkspaceSnapshot> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch; refusing cross-user stream." }

        val profileFlow: Flow<Pair<Boolean, CloudUserProfile?>> = userDocRef(userId)
            .snapshots()
            .catch { error ->
                unwrapAndLog(error, OperationType.GET, "users/$userId", userId)
                throw error
            }
            .combine(flow { emit(Unit) }) { snap, _ ->
                snap.exists() to snap.toObject(CloudUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

        val entriesFlow: Flow<List<CloudWorkspaceEntry>> = entriesColRef(userId)
            .snapshots()
            .catch { error ->
                unwrapAndLog(error, OperationType.LIST, "users/$userId/entries", userId)
                throw error
            }
            .combine(flow { emit(Unit) }) { snap, _ ->
                snap.toObjects(CloudWorkspaceEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

        emitAll(
            combine(profileFlow, entriesFlow) { (exists, profile), entries ->
                CloudWorkspaceSnapshot(
                    profileExists = exists,
                    profile = profile,
                    entries = entries
                )
            }
        )
    }

    private fun unwrapAndLog(error: Throwable, op: OperationType, path: String, expectedUid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    suspend fun ensureCloudProfileInitialized(
        userId: String,
        displayName: String,
        email: String?,
        zeroState: NexoraState
    ): Result<Boolean> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val ref = userDocRef(uid)
            val snap = ref.get().await()
            val dirSnap = runCatching { userDirRef(uid).get().await() }.getOrNull()
            if (!snap.exists()) {
                val createMap = buildProfileMap(
                    uid = uid,
                    email = email,
                    state = zeroState,
                    includeCreatedAt = true,
                    fallbackName = displayName,
                    existingOwnerGrantedPlan = ""
                )
                ref.set(createMap).await()
                if (dirSnap == null || !dirSnap.exists()) {
                    userDirRef(uid).set(
                        buildDirectoryMap(uid, email, zeroState, includeCreatedAt = true, fallbackName = displayName, existingOwnerGrantedPlan = "")
                    ).await()
                }
                Result.success(true)
            } else {
                if (dirSnap == null || !dirSnap.exists()) {
                    val granted = snap.getString("ownerGrantedPlan").orEmpty()
                    userDirRef(uid).set(
                        buildDirectoryMap(uid, email, zeroState, includeCreatedAt = true, fallbackName = displayName, existingOwnerGrantedPlan = granted)
                    ).await()
                }
                Result.success(false)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncStateChanges(
        userId: String,
        email: String?,
        previous: NexoraState?,
        next: NexoraState
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }

            val profileSnap = userDocRef(uid).get().await()
            val dirSnap = runCatching { userDirRef(uid).get().await() }.getOrNull()
            val existingProfileGranted = profileSnap.getString("ownerGrantedPlan").orEmpty()
            val existingDirGranted = dirSnap?.getString("ownerGrantedPlan").orEmpty()

            val prevEntries = if (previous != null) serializeEntries(previous).associateBy { it.docId } else emptyMap()
            val nextEntries = serializeEntries(next).associateBy { it.docId }

            val toCreateOrUpdate = mutableListOf<Pair<SerializedCloudEntry, Boolean>>() // entry, isUpdate
            val existingRemoteIds = if (previous == null) {
                entriesColRef(uid).get().await().documents.map { it.id }.toSet()
            } else {
                prevEntries.keys
            }

            for ((docId, entry) in nextEntries) {
                val prevEntry = prevEntries[docId]
                if (prevEntry == null || prevEntry != entry) {
                    val existsInRemote = docId in existingRemoteIds
                    toCreateOrUpdate.add(entry to existsInRemote)
                }
            }

            val toDelete = existingRemoteIds.filter { it !in nextEntries }

            val profileNeedsWrite = previous == null || !profileSnap.exists() || hasProfileDiff(previous, next)

            val ops = mutableListOf<suspend () -> Unit>()
            if (profileNeedsWrite) {
                if (profileSnap.exists()) {
                    val updateMap = buildProfileMap(
                        uid = uid,
                        email = email,
                        state = next,
                        includeCreatedAt = false,
                        existingOwnerGrantedPlan = existingProfileGranted
                    )
                    ops.add {
                        userDocRef(uid).update(updateMap).await()
                    }
                } else {
                    val createMap = buildProfileMap(
                        uid = uid,
                        email = email,
                        state = next,
                        includeCreatedAt = true,
                        existingOwnerGrantedPlan = existingProfileGranted
                    )
                    ops.add {
                        userDocRef(uid).set(createMap).await()
                    }
                }
                if (dirSnap != null && dirSnap.exists()) {
                    val dirUpdate = buildDirectoryMap(uid, email, next, includeCreatedAt = false, existingOwnerGrantedPlan = existingDirGranted)
                    ops.add { runCatching { userDirRef(uid).update(dirUpdate).await() } }
                } else {
                    val dirCreate = buildDirectoryMap(uid, email, next, includeCreatedAt = true, existingOwnerGrantedPlan = existingDirGranted)
                    ops.add { runCatching { userDirRef(uid).set(dirCreate).await() } }
                }
            }

            val batchOps = mutableListOf<Pair<String, suspend (com.google.firebase.firestore.WriteBatch) -> Unit>>()

            for ((entry, isUpdate) in toCreateOrUpdate) {
                val docRef = entriesColRef(uid).document(entry.docId)
                if (isUpdate) {
                    val updateMap = mapOf(
                        "domain" to entry.domain,
                        "title" to entry.title.take(500),
                        "payload" to entry.payload,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    batchOps.add(docRef.path to { batch -> batch.update(docRef, updateMap) })
                } else {
                    val createMap = mapOf(
                        "userId" to uid,
                        "domain" to entry.domain,
                        "title" to entry.title.take(500),
                        "payload" to entry.payload,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    batchOps.add(docRef.path to { batch -> batch.set(docRef, createMap) })
                }
            }

            for (delId in toDelete) {
                val docRef = entriesColRef(uid).document(delId)
                batchOps.add(docRef.path to { batch -> batch.delete(docRef) })
            }

            for (op in ops) {
                op()
            }

            for (chunk in batchOps.chunked(380)) {
                val batch = db.batch()
                for ((_, applyOp) in chunk) {
                    applyOp(batch)
                }
                batch.commit().await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun resetEverythingToZeroAndSave(
        userId: String,
        displayName: String,
        email: String?,
        zeroState: NexoraState
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }

            val existingDocs = entriesColRef(uid).get().await().documents
            for (chunk in existingDocs.chunked(380)) {
                val batch = db.batch()
                for (doc in chunk) {
                    batch.delete(doc.reference)
                }
                batch.commit().await()
            }

            val profileRef = userDocRef(uid)
            val snap = profileRef.get().await()
            val existingGranted = snap.getString("ownerGrantedPlan").orEmpty()
            if (snap.exists()) {
                val updateMap = buildProfileMap(uid, email, zeroState, includeCreatedAt = false, fallbackName = displayName, existingOwnerGrantedPlan = existingGranted)
                profileRef.update(updateMap).await()
            } else {
                val createMap = buildProfileMap(uid, email, zeroState, includeCreatedAt = true, fallbackName = displayName, existingOwnerGrantedPlan = existingGranted)
                profileRef.set(createMap).await()
            }
            val dirSnap = runCatching { userDirRef(uid).get().await() }.getOrNull()
            if (dirSnap != null && dirSnap.exists()) {
                val dirGranted = dirSnap.getString("ownerGrantedPlan").orEmpty()
                runCatching { userDirRef(uid).update(buildDirectoryMap(uid, email, zeroState, includeCreatedAt = false, fallbackName = displayName, existingOwnerGrantedPlan = dirGranted)).await() }
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun materializeState(
        snapshot: CloudWorkspaceSnapshot,
        fallbackUserName: String
    ): NexoraState {
        val profile = snapshot.profile
        val baseSettings = AppSettings(
            userName = profile?.displayName?.ifBlank { fallbackUserName } ?: fallbackUserName,
            accentPreset = enumValues<AccentPreset>().firstOrNull { it.name == profile?.accentPreset } ?: AccentPreset.ZEN_TERMINAL,
            surfaceStyle = enumValues<UiSurfaceStyle>().firstOrNull { it.name == profile?.surfaceStyle } ?: UiSurfaceStyle.LIQUID_GLASS,
            darkTheme = profile?.darkTheme ?: true,
            soundChimeEnabled = profile?.soundChimeEnabled ?: true,
            dailyTaskLimit = (profile?.dailyTaskLimit ?: 5L).toInt().coerceIn(1, 25),
            focusMinutes = (profile?.focusMinutes ?: 25L).toInt().coerceIn(1, 180),
            shortBreakMinutes = (profile?.shortBreakMinutes ?: 5L).toInt().coerceIn(1, 60),
            longBreakMinutes = (profile?.longBreakMinutes ?: 15L).toInt().coerceIn(1, 90),
            wakeHour = (profile?.wakeHour ?: 7L).toInt().coerceIn(0, 23),
            onboardingCompleted = profile?.onboardingCompleted ?: false,
            widgetOrder = profile?.widgetOrder
                ?.mapNotNull { name -> enumValues<DashboardWidgetId>().firstOrNull { it.name == name } }
                ?.takeIf { it.isNotEmpty() }
                ?.let { order ->
                    val missing = DashboardWidgetId.entries.filterNot { it in order }
                    order + missing
                }
                ?: DashboardWidgetId.entries,
            hiddenWidgets = profile?.hiddenWidgets
                ?.mapNotNull { name -> enumValues<DashboardWidgetId>().firstOrNull { it.name == name } }
                ?.toSet()
                ?: emptySet()
        )

        val pData = profile?.profileData.orEmpty()
        val parsedOnboarding = (pData["onboardingJson"] as? String)
            ?.let { runCatching { onboardingAdapter.fromJson(it) }.getOrNull() }
            ?: UserOnboardingProfile(preferredName = baseSettings.userName)
        val parsedPrivacy = (pData["aiPrivacyJson"] as? String)
            ?.let { runCatching { privacyAdapter.fromJson(it) }.getOrNull() }
            ?: AiPrivacyControls()
        val rawSub = (pData["subscriptionJson"] as? String)
            ?.let { runCatching { subscriptionAdapter.fromJson(it) }.getOrNull() }
            ?: SubscriptionState(
                plan = enumOrDefault(profile?.subscriptionPlan.orEmpty(), MembershipPlan.FREE)
            )
        val grantedPlan = profile?.ownerGrantedPlan.orEmpty()
        val parsedSubscription = if (grantedPlan.isNotBlank()) {
            rawSub.copy(plan = enumOrDefault(grantedPlan, rawSub.plan))
        } else {
            rawSub
        }
        val parsedBilling = (pData["billingHistoryJson"] as? String)
            ?.let { runCatching { billingListAdapter.fromJson(it) }.getOrNull() }
            ?: emptyList()

        val favSet = profile?.favoriteGuideIds?.toSet() ?: emptySet()
        val baseGuides = SampleData.starterResources().map { it.copy(isFavorite = it.id in favSet) }

        val tasks = mutableListOf<TaskItem>()
        val timelineBlocks = mutableListOf<TimelineBlock>()
        val chapters = mutableListOf<AcademicChapter>()
        val mistakes = mutableListOf<MistakeEntry>()
        val exams = mutableListOf<ExamItem>()
        val pomodoroSessions = mutableListOf<PomodoroSession>()
        val goals = mutableListOf<GoalItem>()
        val subsystems = mutableListOf<ProjectSubsystem>()
        val floppyEpisodes = mutableListOf<FloppyEpisode>()
        val impactBacklog = mutableListOf<ImpactBacklogItem>()
        val impactRoadmap = mutableListOf<ChecklistEntry>()
        val impactDataSources = mutableListOf<DataSourceRecord>()
        val commSkills = mutableListOf<CommSkill>()
        val presentations = mutableListOf<PresentationDraft>()
        val readingLog = mutableListOf<ReadingLogEntry>()
        val budgetEntries = mutableListOf<BudgetEntry>()
        val wellbeingEntries = mutableListOf<WellbeingEntry>()
        val personalLifeItems = mutableListOf<PersonalLifeItem>()
        val customResources = mutableListOf<ExternalResource>()
        val reviews = mutableListOf<ReviewEntry>()
        val activityFeed = mutableListOf<ActivityLogItem>()
        val habits = mutableListOf<HabitItem>()
        val flashcards = mutableListOf<FlashcardItem>()
        val stressCheckIns = mutableListOf<StressCheckIn>()
        val feynmanNotes = mutableListOf<FeynmanNote>()
        val inventions = mutableListOf<InventionBlueprint>()
        val fermiEstimates = mutableListOf<FermiEstimate>()
        val moonshots = mutableListOf<MoonshotHorizonItem>()
        val decisionLogs = mutableListOf<DecisionLogEntry>()
        val codeSnippets = mutableListOf<CodeSnippet>()
        val shipLogs = mutableListOf<DevShipLog>()

        val studySessions = mutableListOf<StudySessionRecord>()
        val distractionNotes = mutableListOf<DistractionNote>()
        val iitRoadmap = mutableListOf<IitRoadmapStage>()
        val knowledgeNotes = mutableListOf<KnowledgeNote>()
        val ideas = mutableListOf<IdeaItem>()
        val skills = mutableListOf<SkillNodeItem>()
        val achievements = mutableListOf<AchievementItem>()
        val lifeBalanceLogs = mutableListOf<LifeBalanceLog>()
        var extSettings = ExtendedSettings()

        for (entry in snapshot.entries) {
            val p = entry.payload
            val itemId = (p["itemId"] as? String)?.ifBlank { null } ?: entry.id
            when (entry.domain) {
                "TASK" -> tasks += TaskItem(
                    id = itemId,
                    title = entry.title,
                    notes = p.str("notes"),
                    category = enumOrDefault(p.str("category"), LifeCategory.ACADEMICS),
                    priority = enumOrDefault(p.str("priority"), TaskPriority.MEDIUM),
                    status = enumOrDefault(p.str("status"), TaskStatus.TODO),
                    dueDate = p.str("dueDate"),
                    estimateMinutes = p.intVal("estimateMinutes", 30),
                    linkedGoalId = p["linkedGoalId"] as? String,
                    linkedSubsystemId = p["linkedSubsystemId"] as? String,
                    createdAt = p.longVal("createdAtMillis", 0L),
                    subtasks = p.mapList("subtasks").map { m ->
                        ChecklistEntry(m.str("id"), m.str("text"), m.boolVal("done", false))
                    }
                )
                "TIMELINE" -> timelineBlocks += TimelineBlock(
                    id = itemId,
                    title = entry.title,
                    startMinutes = p.intVal("startMinutes", 540),
                    durationMinutes = p.intVal("durationMinutes", 30),
                    category = enumOrDefault(p.str("category"), LifeCategory.ACADEMICS),
                    dayOfWeek = p.intVal("dayOfWeek", 0),
                    completed = p.boolVal("completed", false),
                    isTemplateBlock = p.boolVal("isTemplateBlock", false),
                    notes = p.str("notes"),
                    eventDate = p.str("eventDate"),
                    recurrence = enumOrDefault(p.str("recurrence"), RecurrenceRule.NONE),
                    colorHex = p.longVal("colorHex", 0L)
                )
                "CHAPTER" -> chapters += AcademicChapter(
                    id = itemId,
                    subject = p.str("subject", "General"),
                    title = entry.title,
                    orderIndex = p.intVal("orderIndex", 0),
                    confidence = p.intVal("confidence", 3),
                    status = enumOrDefault(p.str("status"), ChapterStatus.LEARNING),
                    intervalDays = p.intVal("intervalDays", 3),
                    nextReviewDate = p.str("nextReviewDate"),
                    revisionCount = p.intVal("revisionCount", 0),
                    lastRevisedDate = p.str("lastRevisedDate"),
                    notes = p.str("notes"),
                    masteryState = enumOrDefault(p.str("masteryState"), ChapterMasteryState.NEEDS_PRACTICE),
                    homeworkPending = p.boolVal("homeworkPending", false),
                    homeworkNote = p.str("homeworkNote"),
                    doubts = p.strList("doubts")
                )
                "MISTAKE" -> mistakes += MistakeEntry(
                    id = itemId,
                    subject = p.str("subject"),
                    topic = entry.title,
                    mistakeDetail = p.str("mistakeDetail"),
                    correction = p.str("correction"),
                    errorType = p.str("errorType", "Concept Gap"),
                    resolved = p.boolVal("resolved", false),
                    date = p.str("date")
                )
                "EXAM" -> exams += ExamItem(
                    id = itemId,
                    subject = p.str("subject"),
                    title = entry.title,
                    examDate = p.str("examDate"),
                    targetPercent = p.intVal("targetPercent", 90),
                    checklist = p.mapList("checklist").map { m ->
                        ChecklistEntry(
                            id = m.str("id"),
                            text = m.str("text"),
                            done = m.boolVal("done", false)
                        )
                    },
                    mockScores = p.mapList("mockScores").map { m ->
                        MockScoreEntry(
                            id = m.str("id"),
                            label = m.str("label"),
                            scorePercent = m.intVal("scorePercent", 0),
                            date = m.str("date")
                        )
                    }
                )
                "POMODORO" -> pomodoroSessions += PomodoroSession(
                    id = itemId,
                    label = entry.title,
                    durationMinutes = p.intVal("durationMinutes", 25),
                    mode = enumOrDefault(p.str("mode"), PomodoroMode.FOCUS),
                    completedAtMillis = p.longVal("completedAtMillis", 0L),
                    focusRating = p.intVal("focusRating", 4),
                    reflectionNote = p.str("reflectionNote")
                )
                "GOAL" -> goals += GoalItem(
                    id = itemId,
                    title = entry.title,
                    reason = p.str("reason"),
                    targetDate = p.str("targetDate"),
                    status = enumOrDefault(p.str("status"), GoalStatus.ACTIVE),
                    progressPercent = p.intVal("progressPercent", 0),
                    milestones = p.mapList("milestones").map { m ->
                        ChecklistEntry(m.str("id"), m.str("text"), m.boolVal("done", false))
                    },
                    checkIns = p.mapList("checkIns").map { m ->
                        GoalCheckIn(m.str("id"), m.str("date"), m.str("note"), m.str("encouragingFeedback"))
                    }
                )
                "SUBSYSTEM" -> subsystems += ProjectSubsystem(
                    id = itemId,
                    name = entry.title,
                    tagline = p.str("tagline"),
                    status = enumOrDefault(p.str("status"), SubsystemStatus.BUILDING),
                    learningPath = p.str("learningPath"),
                    milestones = p.mapList("milestones").map { m ->
                        ChecklistEntry(m.str("id"), m.str("text"), m.boolVal("done", false))
                    },
                    ideas = p.strList("ideas"),
                    notes = p.str("notes")
                )
                "EPISODE" -> floppyEpisodes += FloppyEpisode(
                    id = itemId,
                    title = entry.title,
                    retroTopic = p.str("retroTopic"),
                    stage = mapVideoStage(p.str("stage")),
                    scriptNotes = p.str("scriptNotes"),
                    targetDate = p.str("targetDate"),
                    researchNotes = p.str("researchNotes"),
                    storyboardScenes = p.strList("storyboardScenes"),
                    voiceOverChecklist = p.mapList("voiceOverChecklist").map { m ->
                        ChecklistEntry(m.str("id"), m.str("text"), m.boolVal("done", false))
                    },
                    thumbnailIdeas = p.strList("thumbnailIdeas"),
                    editingChecklist = p.mapList("editingChecklist").map { m ->
                        ChecklistEntry(m.str("id"), m.str("text"), m.boolVal("done", false))
                    },
                    reflectionNote = p.str("reflectionNote")
                )
                "BACKLOG" -> impactBacklog += ImpactBacklogItem(
                    id = itemId,
                    title = entry.title,
                    impactArea = p.str("impactArea"),
                    done = p.boolVal("done", false)
                )
                "ROADMAP" -> impactRoadmap += ChecklistEntry(
                    id = itemId,
                    text = entry.title,
                    done = p.boolVal("done", false)
                )
                "SOURCE" -> impactDataSources += DataSourceRecord(
                    id = itemId,
                    name = entry.title,
                    url = p.str("url"),
                    verified = p.boolVal("verified", true),
                    notes = p.str("notes")
                )
                "COMM" -> commSkills += CommSkill(
                    id = itemId,
                    name = entry.title,
                    confidence = p.intVal("confidence", 3),
                    practiceCount = p.intVal("practiceCount", 0),
                    lastPracticeNote = p.str("lastPracticeNote")
                )
                "PRESENTATION" -> presentations += PresentationDraft(
                    id = itemId,
                    title = entry.title,
                    audience = p.str("audience"),
                    hook = p.str("hook"),
                    coreMessage = p.str("coreMessage"),
                    storyOrDemo = p.str("storyOrDemo"),
                    callToAction = p.str("callToAction"),
                    reflection = p.str("reflection")
                )
                "READING" -> readingLog += ReadingLogEntry(
                    id = itemId,
                    title = entry.title,
                    author = p.str("author"),
                    takeaway = p.str("takeaway"),
                    date = p.str("date")
                )
                "BUDGET" -> budgetEntries += BudgetEntry(
                    id = itemId,
                    title = entry.title,
                    amount = p.doubleVal("amount", 0.0),
                    bucket = enumOrDefault(p.str("bucket"), BudgetBucket.NEEDS),
                    date = p.str("date")
                )
                "WELLBEING" -> wellbeingEntries += WellbeingEntry(
                    id = itemId,
                    date = entry.title,
                    energy = p.intVal("energy", 3),
                    mood = p.intVal("mood", 3),
                    sleepHours = p.doubleVal("sleepHours", 8.0).toFloat(),
                    gratitude = p.str("gratitude"),
                    reflection = p.str("reflection")
                )
                "PERSONAL" -> personalLifeItems += PersonalLifeItem(
                    id = itemId,
                    tab = enumOrDefault(p.str("tab"), PersonalLifeTab.FAMILY),
                    title = entry.title,
                    detail = p.str("detail"),
                    targetDate = p.str("targetDate"),
                    done = p.boolVal("done", false)
                )
                "CUSTOM_RESOURCE" -> customResources += ExternalResource(
                    id = itemId,
                    title = entry.title,
                    url = p.str("url"),
                    category = p.str("category", "Custom"),
                    description = p.str("description"),
                    isStarter = false,
                    isFavorite = p.boolVal("favorite", false),
                    keyTakeaways = p.strList("keyTakeaways"),
                    practicePrompt = p.str("practicePrompt")
                )
                "REVIEW" -> reviews += ReviewEntry(
                    id = itemId,
                    periodType = p.str("periodType", "WEEKLY"),
                    periodLabel = entry.title,
                    wins = p.str("wins"),
                    lessons = p.str("lessons"),
                    nextFocus = p.str("nextFocus"),
                    autoSummary = p.str("autoSummary"),
                    createdAt = p.longVal("createdAtMillis", 0L)
                )
                "ACTIVITY" -> activityFeed += ActivityLogItem(
                    id = itemId,
                    message = entry.title,
                    category = p.str("category", "System"),
                    timestampMillis = p.longVal("timestampMillis", 0L)
                )
                "HABIT" -> habits += HabitItem(
                    id = itemId,
                    title = entry.title,
                    category = enumOrDefault(p.str("category"), LifeCategory.WELLBEING),
                    streak = p.intVal("streak", 0),
                    completedDates = p.strList("completedDates")
                )
                "FLASHCARD" -> flashcards += FlashcardItem(
                    id = itemId,
                    deck = p.str("deck", "General"),
                    front = entry.title,
                    back = p.str("back"),
                    masteryCount = p.intVal("masteryCount", 0)
                )
                "STRESS" -> stressCheckIns += StressCheckIn(
                    id = itemId,
                    timestampMillis = p.longVal("timestampMillis", 0L),
                    stressLevel = p.intVal("stressLevel", 3),
                    trigger = entry.title,
                    groundingDone = p.boolVal("groundingDone", false),
                    calmNote = p.str("calmNote")
                )
                "FEYNMAN" -> feynmanNotes += FeynmanNote(
                    id = itemId,
                    topic = entry.title,
                    simpleExplanation = p.str("simpleExplanation"),
                    simplicityScore = p.intVal("simplicityScore", 0),
                    jargonFlags = p.strList("jargonFlags"),
                    gapPrompt = p.str("gapPrompt"),
                    date = p.str("date")
                )
                "INVENTION" -> inventions += InventionBlueprint(
                    id = itemId,
                    title = entry.title,
                    problemStatement = p.str("problemStatement"),
                    assumptions = p.strList("assumptions"),
                    fundamentalTruths = p.strList("fundamentalTruths"),
                    step1QuestionDone = p.boolVal("step1QuestionDone", false),
                    step2DeleteDone = p.boolVal("step2DeleteDone", false),
                    step3SimplifyDone = p.boolVal("step3SimplifyDone", false),
                    step4AccelerateDone = p.boolVal("step4AccelerateDone", false),
                    step5AutomateDone = p.boolVal("step5AutomateDone", false),
                    feasibilityNote = p.str("feasibilityNote")
                )
                "FERMI" -> fermiEstimates += FermiEstimate(
                    id = itemId,
                    question = entry.title,
                    lowerBound = p.doubleVal("lowerBound", 0.0),
                    upperBound = p.doubleVal("upperBound", 0.0),
                    unitLabel = p.str("unitLabel"),
                    geometricMean = p.doubleVal("geometricMean", 0.0),
                    reasoning = p.str("reasoning")
                )
                "MOONSHOT" -> moonshots += MoonshotHorizonItem(
                    id = itemId,
                    horizon = p.str("horizon", "1-Year"),
                    title = entry.title,
                    milestoneNote = p.str("milestoneNote"),
                    progressPercent = p.intVal("progressPercent", 0)
                )
                "DECISION" -> decisionLogs += DecisionLogEntry(
                    id = itemId,
                    dilemma = entry.title,
                    tenDays = p.str("tenDays"),
                    tenMonths = p.str("tenMonths"),
                    tenYears = p.str("tenYears"),
                    asymmetricBetNote = p.str("asymmetricBetNote"),
                    date = p.str("date")
                )
                "CODE_SNIPPET" -> codeSnippets += CodeSnippet(
                    id = itemId,
                    title = entry.title,
                    language = p.str("language", "Kotlin"),
                    code = p.str("code"),
                    notes = p.str("notes"),
                    complexity = p.str("complexity", "O(n)"),
                    createdAt = p.longVal("createdAtMillis", 0L)
                )
                "SHIP_LOG" -> shipLogs += DevShipLog(
                    id = itemId,
                    title = entry.title,
                    stack = p.str("stack", "Kotlin / Compose"),
                    calmRating = p.intVal("calmRating", 4),
                    breakthrough = p.str("breakthrough"),
                    date = p.str("date")
                )
                "STUDY_SESSION" -> studySessions += StudySessionRecord(
                    id = itemId,
                    subject = p.str("subject"),
                    topic = entry.title,
                    durationMinutes = p.intVal("durationMinutes", 25),
                    completedSummary = p.str("completedSummary"),
                    understandingRating = p.intVal("understandingRating", 4),
                    nextRevisionIntervalDays = p.intVal("nextRevisionIntervalDays", 1),
                    date = p.str("date"),
                    timestampMillis = p.longVal("timestampMillis", 0L)
                )
                "DISTRACTION" -> distractionNotes += DistractionNote(
                    id = itemId,
                    text = entry.title,
                    subjectTag = p.str("subjectTag", "Focus"),
                    resolved = p.boolVal("resolved", false),
                    createdAtMillis = p.longVal("createdAtMillis", 0L)
                )
                "IIT_STAGE" -> iitRoadmap += IitRoadmapStage(
                    id = itemId,
                    gradeLabel = p.str("gradeLabel", "Class 7"),
                    title = entry.title,
                    description = p.str("description"),
                    milestones = p.mapList("milestones").map { m ->
                        ChecklistEntry(m.str("id"), m.str("text"), m.boolVal("done", false))
                    },
                    skillsToLearn = p.strList("skillsToLearn"),
                    readingResources = p.strList("readingResources"),
                    reflectionNote = p.str("reflectionNote"),
                    orderIndex = p.intVal("orderIndex", 0)
                )
                "KNOWLEDGE_NOTE" -> knowledgeNotes += KnowledgeNote(
                    id = itemId,
                    title = entry.title,
                    category = enumOrDefault(p.str("category"), KnowledgeCategory.STUDY_NOTES),
                    content = p.str("content"),
                    tags = p.strList("tags"),
                    url = p.str("url"),
                    isFavorite = p.boolVal("isFavorite", false),
                    createdAtMillis = p.longVal("createdAtMillis", 0L),
                    lastAccessedMillis = p.longVal("lastAccessedMillis", 0L)
                )
                "IDEA_ENTRY" -> ideas += IdeaItem(
                    id = itemId,
                    title = entry.title,
                    category = enumOrDefault(p.str("category"), IdeaCategory.TECHNOLOGY),
                    problemSolved = p.str("problemSolved"),
                    possibleSolution = p.str("possibleSolution"),
                    difficulty = p.str("difficulty", "Medium"),
                    requiredSkills = p.strList("requiredSkills"),
                    firstStep = p.str("firstStep"),
                    status = enumOrDefault(p.str("status"), IdeaStatus.SPARK),
                    convertedProjectId = p["convertedProjectId"] as? String,
                    createdAtMillis = p.longVal("createdAtMillis", 0L)
                )
                "SKILL_NODE" -> skills += SkillNodeItem(
                    id = itemId,
                    name = entry.title,
                    domain = p.str("domain"),
                    level = enumOrDefault(p.str("level"), SkillLevel.BEGINNER),
                    learningResources = p.strList("learningResources"),
                    practiceActivities = p.strList("practiceActivities"),
                    milestones = p.mapList("milestones").map { m ->
                        ChecklistEntry(m.str("id"), m.str("text"), m.boolVal("done", false))
                    },
                    notes = p.str("notes")
                )
                "ACHIEVEMENT" -> achievements += AchievementItem(
                    id = itemId,
                    title = entry.title,
                    category = enumOrDefault(p.str("category"), AchievementCategory.MILESTONE),
                    date = p.str("date"),
                    description = p.str("description"),
                    reflection = p.str("reflection"),
                    photoUri = p.str("photoUri")
                )
                "LIFE_BALANCE" -> lifeBalanceLogs += LifeBalanceLog(
                    id = itemId,
                    date = entry.title,
                    sleepRoutineOk = p.boolVal("sleepRoutineOk", false),
                    hydrationOk = p.boolVal("hydrationOk", false),
                    breakReminderOk = p.boolVal("breakReminderOk", false),
                    outdoorMinutes = p.intVal("outdoorMinutes", 0),
                    hobbyNote = p.str("hobbyNote"),
                    readingMinutes = p.intVal("readingMinutes", 0),
                    familyFriendsNote = p.str("familyFriendsNote"),
                    relaxationNote = p.str("relaxationNote")
                )
                "EXT_PREFS" -> extSettings = ExtendedSettings(
                    calendarFirstDayMon = p.boolVal("calendarFirstDayMon", true),
                    notificationsEnabled = p.boolVal("notificationsEnabled", true),
                    largeTextMode = p.boolVal("largeTextMode", false),
                    compactCards = p.boolVal("compactCards", false),
                    monthlyVideoGoal = p.intVal("monthlyVideoGoal", 2),
                    floppyJournal = p.str("floppyJournal"),
                    impactMeta = ImpactStudioMeta(
                        teamMembers = p.str("impactTeam"),
                        uiIdeas = p.str("impactUiIdeas"),
                        testingFeedback = p.str("impactFeedback"),
                        presentationPlan = p.str("impactPresPlan"),
                        innovationJournal = p.str("impactJournal"),
                        prototypeChecklist = p.mapList("impactProtoChecklist").map { m ->
                            ChecklistEntry(m.str("id"), m.str("text"), m.boolVal("done", false))
                        }
                    )
                )
            }
        }

        return NexoraState(
            schemaVersion = 4,
            settings = baseSettings.copy(extended = extSettings),
            userProfile = parsedOnboarding,
            aiPrivacy = parsedPrivacy,
            subscription = parsedSubscription,
            billingHistory = parsedBilling,
            lastCompressedRawBytes = (profile?.lastCompressedRawBytes ?: 0L).toInt(),
            lastCompressedBytes = (profile?.lastCompressedBytes ?: 0L).toInt(),
            lastCompressedSavedPercent = (profile?.lastCompressedSavedPercent ?: 0L).toInt(),
            tasks = tasks.sortedByDescending { it.createdAt },
            timelineBlocks = timelineBlocks.sortedBy { it.startMinutes },
            chapters = chapters.sortedBy { it.orderIndex },
            mistakes = mistakes,
            exams = exams,
            pomodoroSessions = pomodoroSessions.sortedByDescending { it.completedAtMillis },
            goals = goals,
            subsystems = subsystems,
            floppyEpisodes = floppyEpisodes,
            impactBacklog = impactBacklog,
            impactRoadmap = impactRoadmap,
            impactDataSources = impactDataSources,
            commSkills = commSkills,
            presentations = presentations,
            explanationPad = profile?.explanationPad ?: "",
            readingLog = readingLog,
            monthlyBudgetLimit = profile?.monthlyBudgetLimit ?: 0.0,
            budgetEntries = budgetEntries,
            wellbeingEntries = wellbeingEntries,
            personalLifeItems = personalLifeItems,
            resources = baseGuides + customResources,
            reviews = reviews.sortedByDescending { it.createdAt },
            activityFeed = activityFeed.sortedByDescending { it.timestampMillis }.take(30),
            habits = habits,
            flashcards = flashcards,
            stressCheckIns = stressCheckIns.sortedByDescending { it.timestampMillis },
            vaultNotes = profile?.vaultNotes ?: "",
            feynmanNotes = feynmanNotes,
            inventions = inventions,
            fermiEstimates = fermiEstimates,
            arenaStats = ArenaStats(
                xp = (profile?.xp ?: 0L).toInt(),
                bestStreak = (profile?.bestStreak ?: 0L).toInt(),
                mathSolved = (profile?.mathSolved ?: 0L).toInt(),
                logicSolved = (profile?.logicSolved ?: 0L).toInt(),
                memoryHighLevel = (profile?.memoryHighLevel ?: 0L).toInt()
            ),
            moonshots = moonshots,
            decisionLogs = decisionLogs,
            codexNotes = profile?.codexNotes ?: "",
            codeSnippets = codeSnippets.sortedByDescending { it.createdAt },
            shipLogs = shipLogs,
            studySessions = studySessions.sortedByDescending { it.timestampMillis },
            distractionNotes = distractionNotes.sortedByDescending { it.createdAtMillis },
            iitRoadmap = iitRoadmap.sortedBy { it.orderIndex },
            knowledgeNotes = knowledgeNotes.sortedByDescending { it.lastAccessedMillis },
            ideas = ideas.sortedByDescending { it.createdAtMillis },
            skills = skills,
            achievements = achievements,
            lifeBalanceLogs = lifeBalanceLogs
        )
    }

    private fun hasProfileDiff(a: NexoraState, b: NexoraState): Boolean {
        val aCore = a.settings.copy(extended = ExtendedSettings())
        val bCore = b.settings.copy(extended = ExtendedSettings())
        return aCore != bCore ||
            a.userProfile != b.userProfile ||
            a.aiPrivacy != b.aiPrivacy ||
            a.subscription != b.subscription ||
            a.billingHistory != b.billingHistory ||
            a.lastCompressedBytes != b.lastCompressedBytes ||
            a.monthlyBudgetLimit != b.monthlyBudgetLimit ||
            a.arenaStats != b.arenaStats ||
            a.vaultNotes != b.vaultNotes ||
            a.explanationPad != b.explanationPad ||
            a.codexNotes != b.codexNotes ||
            a.resources.filter { it.isStarter && it.isFavorite }.map { it.id } !=
            b.resources.filter { it.isStarter && it.isFavorite }.map { it.id }
    }

    private fun buildProfileMap(
        uid: String,
        email: String?,
        state: NexoraState,
        includeCreatedAt: Boolean,
        fallbackName: String = "Commander",
        existingOwnerGrantedPlan: String = ""
    ): Map<String, Any> {
        val isVerified = auth.currentUser?.isEmailVerified == true
        val resolvedRole = FounderAccess.resolveRole(email, isVerified).name
        val planToStore = if (resolvedRole == UserRole.OWNER.name) {
            MembershipPlan.PREMIUM.name
        } else {
            state.subscription.effectivePlan().name
        }
        val profileDataMap = mapOf(
            "onboardingJson" to onboardingAdapter.toJson(state.userProfile),
            "aiPrivacyJson" to privacyAdapter.toJson(state.aiPrivacy),
            "subscriptionJson" to subscriptionAdapter.toJson(state.subscription),
            "billingHistoryJson" to billingListAdapter.toJson(state.billingHistory.take(20)),
            "focus" to state.userProfile.recommendedFocus.name
        )

        val raw = mutableMapOf<String, Any?>(
            "displayName" to state.settings.userName.ifBlank { fallbackName }.take(80),
            "email" to email?.take(160),
            "role" to resolvedRole,
            "subscriptionPlan" to planToStore,
            "ownerGrantedPlan" to existingOwnerGrantedPlan.take(20),
            "accentPreset" to state.settings.accentPreset.name,
            "surfaceStyle" to state.settings.surfaceStyle.name,
            "darkTheme" to state.settings.darkTheme,
            "soundChimeEnabled" to state.settings.soundChimeEnabled,
            "dailyTaskLimit" to state.settings.dailyTaskLimit.coerceIn(1, 25),
            "focusMinutes" to state.settings.focusMinutes.coerceIn(1, 180),
            "shortBreakMinutes" to state.settings.shortBreakMinutes.coerceIn(1, 60),
            "longBreakMinutes" to state.settings.longBreakMinutes.coerceIn(1, 90),
            "wakeHour" to state.settings.wakeHour.coerceIn(0, 23),
            "onboardingCompleted" to state.settings.onboardingCompleted,
            "monthlyBudgetLimit" to state.monthlyBudgetLimit.coerceIn(0.0, 10_000_000.0),
            "xp" to state.arenaStats.xp.coerceAtLeast(0),
            "bestStreak" to state.arenaStats.bestStreak.coerceAtLeast(0),
            "mathSolved" to state.arenaStats.mathSolved.coerceAtLeast(0),
            "logicSolved" to state.arenaStats.logicSolved.coerceAtLeast(0),
            "memoryHighLevel" to state.arenaStats.memoryHighLevel.coerceIn(0, 100),
            "vaultNotes" to state.vaultNotes.take(20000),
            "explanationPad" to state.explanationPad.take(20000),
            "codexNotes" to state.codexNotes.take(20000),
            "favoriteGuideIds" to state.resources.filter { it.isStarter && it.isFavorite }.map { it.id }.take(100),
            "widgetOrder" to state.settings.widgetOrder.map { it.name }.take(16),
            "hiddenWidgets" to state.settings.hiddenWidgets.map { it.name }.take(16),
            "profileData" to profileDataMap,
            "lastCompressedRawBytes" to state.lastCompressedRawBytes.coerceAtLeast(0),
            "lastCompressedBytes" to state.lastCompressedBytes.coerceAtLeast(0),
            "lastCompressedSavedPercent" to state.lastCompressedSavedPercent.coerceIn(0, 99),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (includeCreatedAt) {
            raw["userId"] = uid
            raw["createdAt"] = FieldValue.serverTimestamp()
        }
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    private fun buildDirectoryMap(
        uid: String,
        email: String?,
        state: NexoraState,
        includeCreatedAt: Boolean,
        fallbackName: String = "Commander",
        existingOwnerGrantedPlan: String = ""
    ): Map<String, Any> {
        val isVerified = auth.currentUser?.isEmailVerified == true
        val resolvedRole = FounderAccess.resolveRole(email, isVerified).name
        val planToStore = if (resolvedRole == UserRole.OWNER.name) {
            MembershipPlan.PREMIUM.name
        } else {
            state.subscription.effectivePlan().name
        }
        val raw = mutableMapOf<String, Any?>(
            "displayName" to state.settings.userName.ifBlank { fallbackName }.take(80),
            "role" to resolvedRole,
            "subscriptionPlan" to planToStore,
            "ownerGrantedPlan" to existingOwnerGrantedPlan.take(20),
            "onboardingCompleted" to state.settings.onboardingCompleted,
            "focusArea" to state.userProfile.recommendedFocus.name,
            "surfaceStyle" to state.settings.surfaceStyle.name,
            "lastActiveMillis" to System.currentTimeMillis(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (includeCreatedAt) {
            raw["userId"] = uid
            raw["createdAt"] = FieldValue.serverTimestamp()
        }
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    private fun safeDocId(domain: String, rawId: String): String {
        val clean = rawId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return "${domain}_$clean".take(120)
    }

    private fun serializeEntries(state: NexoraState): List<SerializedCloudEntry> {
        val list = mutableListOf<SerializedCloudEntry>()

        state.tasks.forEach { t ->
            list += SerializedCloudEntry(
                docId = safeDocId("TASK", t.id),
                domain = "TASK",
                title = t.title,
                payload = cleanMap(
                    "itemId" to t.id,
                    "notes" to t.notes,
                    "category" to t.category.name,
                    "priority" to t.priority.name,
                    "status" to t.status.name,
                    "dueDate" to t.dueDate,
                    "estimateMinutes" to t.estimateMinutes,
                    "linkedGoalId" to t.linkedGoalId,
                    "linkedSubsystemId" to t.linkedSubsystemId,
                    "createdAtMillis" to t.createdAt,
                    "subtasks" to t.subtasks.map { mapOf("id" to it.id, "text" to it.text, "done" to it.done) }
                )
            )
        }
        state.timelineBlocks.forEach { b ->
            list += SerializedCloudEntry(
                docId = safeDocId("TIMELINE", b.id),
                domain = "TIMELINE",
                title = b.title,
                payload = cleanMap(
                    "itemId" to b.id,
                    "startMinutes" to b.startMinutes,
                    "durationMinutes" to b.durationMinutes,
                    "category" to b.category.name,
                    "dayOfWeek" to b.dayOfWeek,
                    "completed" to b.completed,
                    "isTemplateBlock" to b.isTemplateBlock,
                    "notes" to b.notes,
                    "eventDate" to b.eventDate,
                    "recurrence" to b.recurrence.name,
                    "colorHex" to b.colorHex
                )
            )
        }
        state.chapters.forEach { c ->
            list += SerializedCloudEntry(
                docId = safeDocId("CHAPTER", c.id),
                domain = "CHAPTER",
                title = c.title,
                payload = cleanMap(
                    "itemId" to c.id,
                    "subject" to c.subject,
                    "orderIndex" to c.orderIndex,
                    "confidence" to c.confidence,
                    "status" to c.status.name,
                    "intervalDays" to c.intervalDays,
                    "nextReviewDate" to c.nextReviewDate,
                    "revisionCount" to c.revisionCount,
                    "lastRevisedDate" to c.lastRevisedDate,
                    "notes" to c.notes,
                    "masteryState" to c.masteryState.name,
                    "homeworkPending" to c.homeworkPending,
                    "homeworkNote" to c.homeworkNote,
                    "doubts" to c.doubts
                )
            )
        }
        state.mistakes.forEach { m ->
            list += SerializedCloudEntry(
                docId = safeDocId("MISTAKE", m.id),
                domain = "MISTAKE",
                title = m.topic,
                payload = cleanMap(
                    "itemId" to m.id,
                    "subject" to m.subject,
                    "mistakeDetail" to m.mistakeDetail,
                    "correction" to m.correction,
                    "errorType" to m.errorType,
                    "resolved" to m.resolved,
                    "date" to m.date
                )
            )
        }
        state.exams.forEach { e ->
            list += SerializedCloudEntry(
                docId = safeDocId("EXAM", e.id),
                domain = "EXAM",
                title = e.title,
                payload = cleanMap(
                    "itemId" to e.id,
                    "subject" to e.subject,
                    "examDate" to e.examDate,
                    "targetPercent" to e.targetPercent,
                    "checklist" to e.checklist.map { mapOf("id" to it.id, "text" to it.text, "done" to it.done) },
                    "mockScores" to e.mockScores.map { mapOf("id" to it.id, "label" to it.label, "scorePercent" to it.scorePercent, "date" to it.date) }
                )
            )
        }
        state.pomodoroSessions.forEach { p ->
            list += SerializedCloudEntry(
                docId = safeDocId("POMODORO", p.id),
                domain = "POMODORO",
                title = p.label,
                payload = cleanMap(
                    "itemId" to p.id,
                    "durationMinutes" to p.durationMinutes,
                    "mode" to p.mode.name,
                    "completedAtMillis" to p.completedAtMillis,
                    "focusRating" to p.focusRating,
                    "reflectionNote" to p.reflectionNote
                )
            )
        }
        state.goals.forEach { g ->
            list += SerializedCloudEntry(
                docId = safeDocId("GOAL", g.id),
                domain = "GOAL",
                title = g.title,
                payload = cleanMap(
                    "itemId" to g.id,
                    "reason" to g.reason,
                    "targetDate" to g.targetDate,
                    "status" to g.status.name,
                    "progressPercent" to g.progressPercent,
                    "milestones" to g.milestones.map { mapOf("id" to it.id, "text" to it.text, "done" to it.done) },
                    "checkIns" to g.checkIns.map { mapOf("id" to it.id, "date" to it.date, "note" to it.note, "encouragingFeedback" to it.encouragingFeedback) }
                )
            )
        }
        state.subsystems.forEach { s ->
            list += SerializedCloudEntry(
                docId = safeDocId("SUBSYSTEM", s.id),
                domain = "SUBSYSTEM",
                title = s.name,
                payload = cleanMap(
                    "itemId" to s.id,
                    "tagline" to s.tagline,
                    "status" to s.status.name,
                    "learningPath" to s.learningPath,
                    "milestones" to s.milestones.map { mapOf("id" to it.id, "text" to it.text, "done" to it.done) },
                    "ideas" to s.ideas,
                    "notes" to s.notes
                )
            )
        }
        state.floppyEpisodes.forEach { ep ->
            list += SerializedCloudEntry(
                docId = safeDocId("EPISODE", ep.id),
                domain = "EPISODE",
                title = ep.title,
                payload = cleanMap(
                    "itemId" to ep.id,
                    "retroTopic" to ep.retroTopic,
                    "stage" to ep.stage.name,
                    "scriptNotes" to ep.scriptNotes,
                    "targetDate" to ep.targetDate,
                    "researchNotes" to ep.researchNotes,
                    "storyboardScenes" to ep.storyboardScenes,
                    "voiceOverChecklist" to ep.voiceOverChecklist.map { mapOf("id" to it.id, "text" to it.text, "done" to it.done) },
                    "thumbnailIdeas" to ep.thumbnailIdeas,
                    "editingChecklist" to ep.editingChecklist.map { mapOf("id" to it.id, "text" to it.text, "done" to it.done) },
                    "reflectionNote" to ep.reflectionNote
                )
            )
        }
        state.impactBacklog.forEach { ib ->
            list += SerializedCloudEntry(
                docId = safeDocId("BACKLOG", ib.id),
                domain = "BACKLOG",
                title = ib.title,
                payload = cleanMap("itemId" to ib.id, "impactArea" to ib.impactArea, "done" to ib.done)
            )
        }
        state.impactRoadmap.forEach { ir ->
            list += SerializedCloudEntry(
                docId = safeDocId("ROADMAP", ir.id),
                domain = "ROADMAP",
                title = ir.text,
                payload = cleanMap("itemId" to ir.id, "done" to ir.done)
            )
        }
        state.impactDataSources.forEach { ds ->
            list += SerializedCloudEntry(
                docId = safeDocId("SOURCE", ds.id),
                domain = "SOURCE",
                title = ds.name,
                payload = cleanMap("itemId" to ds.id, "url" to ds.url, "verified" to ds.verified, "notes" to ds.notes)
            )
        }
        state.commSkills.forEach { cs ->
            list += SerializedCloudEntry(
                docId = safeDocId("COMM", cs.id),
                domain = "COMM",
                title = cs.name,
                payload = cleanMap("itemId" to cs.id, "confidence" to cs.confidence, "practiceCount" to cs.practiceCount, "lastPracticeNote" to cs.lastPracticeNote)
            )
        }
        state.presentations.forEach { pr ->
            list += SerializedCloudEntry(
                docId = safeDocId("PRESENTATION", pr.id),
                domain = "PRESENTATION",
                title = pr.title,
                payload = cleanMap("itemId" to pr.id, "audience" to pr.audience, "hook" to pr.hook, "coreMessage" to pr.coreMessage, "storyOrDemo" to pr.storyOrDemo, "callToAction" to pr.callToAction, "reflection" to pr.reflection)
            )
        }
        state.readingLog.forEach { r ->
            list += SerializedCloudEntry(
                docId = safeDocId("READING", r.id),
                domain = "READING",
                title = r.title,
                payload = cleanMap("itemId" to r.id, "author" to r.author, "takeaway" to r.takeaway, "date" to r.date)
            )
        }
        state.budgetEntries.forEach { be ->
            list += SerializedCloudEntry(
                docId = safeDocId("BUDGET", be.id),
                domain = "BUDGET",
                title = be.title,
                payload = cleanMap("itemId" to be.id, "amount" to be.amount, "bucket" to be.bucket.name, "date" to be.date)
            )
        }
        state.wellbeingEntries.forEach { wb ->
            list += SerializedCloudEntry(
                docId = safeDocId("WELLBEING", wb.id),
                domain = "WELLBEING",
                title = wb.date,
                payload = cleanMap("itemId" to wb.id, "energy" to wb.energy, "mood" to wb.mood, "sleepHours" to wb.sleepHours.toDouble(), "gratitude" to wb.gratitude, "reflection" to wb.reflection)
            )
        }
        state.personalLifeItems.forEach { pl ->
            list += SerializedCloudEntry(
                docId = safeDocId("PERSONAL", pl.id),
                domain = "PERSONAL",
                title = pl.title,
                payload = cleanMap("itemId" to pl.id, "tab" to pl.tab.name, "detail" to pl.detail, "targetDate" to pl.targetDate, "done" to pl.done)
            )
        }
        state.resources.filterNot { it.isStarter }.forEach { res ->
            list += SerializedCloudEntry(
                docId = safeDocId("CUSTOM_RESOURCE", res.id),
                domain = "CUSTOM_RESOURCE",
                title = res.title,
                payload = cleanMap("itemId" to res.id, "url" to res.url, "category" to res.category, "description" to res.description, "favorite" to res.isFavorite, "keyTakeaways" to res.keyTakeaways, "practicePrompt" to res.practicePrompt)
            )
        }
        state.reviews.forEach { rv ->
            list += SerializedCloudEntry(
                docId = safeDocId("REVIEW", rv.id),
                domain = "REVIEW",
                title = rv.periodLabel,
                payload = cleanMap("itemId" to rv.id, "periodType" to rv.periodType, "wins" to rv.wins, "lessons" to rv.lessons, "nextFocus" to rv.nextFocus, "autoSummary" to rv.autoSummary, "createdAtMillis" to rv.createdAt)
            )
        }
        state.activityFeed.forEach { act ->
            list += SerializedCloudEntry(
                docId = safeDocId("ACTIVITY", act.id),
                domain = "ACTIVITY",
                title = act.message,
                payload = cleanMap("itemId" to act.id, "category" to act.category, "timestampMillis" to act.timestampMillis)
            )
        }
        state.habits.forEach { h ->
            list += SerializedCloudEntry(
                docId = safeDocId("HABIT", h.id),
                domain = "HABIT",
                title = h.title,
                payload = cleanMap("itemId" to h.id, "category" to h.category.name, "streak" to h.streak, "completedDates" to h.completedDates)
            )
        }
        state.flashcards.forEach { fc ->
            list += SerializedCloudEntry(
                docId = safeDocId("FLASHCARD", fc.id),
                domain = "FLASHCARD",
                title = fc.front,
                payload = cleanMap("itemId" to fc.id, "deck" to fc.deck, "back" to fc.back, "masteryCount" to fc.masteryCount)
            )
        }
        state.stressCheckIns.forEach { sc ->
            list += SerializedCloudEntry(
                docId = safeDocId("STRESS", sc.id),
                domain = "STRESS",
                title = sc.trigger,
                payload = cleanMap("itemId" to sc.id, "timestampMillis" to sc.timestampMillis, "stressLevel" to sc.stressLevel, "groundingDone" to sc.groundingDone, "calmNote" to sc.calmNote)
            )
        }
        state.feynmanNotes.forEach { fn ->
            list += SerializedCloudEntry(
                docId = safeDocId("FEYNMAN", fn.id),
                domain = "FEYNMAN",
                title = fn.topic,
                payload = cleanMap("itemId" to fn.id, "simpleExplanation" to fn.simpleExplanation, "simplicityScore" to fn.simplicityScore, "jargonFlags" to fn.jargonFlags, "gapPrompt" to fn.gapPrompt, "date" to fn.date)
            )
        }
        state.inventions.forEach { inv ->
            list += SerializedCloudEntry(
                docId = safeDocId("INVENTION", inv.id),
                domain = "INVENTION",
                title = inv.title,
                payload = cleanMap(
                    "itemId" to inv.id,
                    "problemStatement" to inv.problemStatement,
                    "assumptions" to inv.assumptions,
                    "fundamentalTruths" to inv.fundamentalTruths,
                    "step1QuestionDone" to inv.step1QuestionDone,
                    "step2DeleteDone" to inv.step2DeleteDone,
                    "step3SimplifyDone" to inv.step3SimplifyDone,
                    "step4AccelerateDone" to inv.step4AccelerateDone,
                    "step5AutomateDone" to inv.step5AutomateDone,
                    "feasibilityNote" to inv.feasibilityNote
                )
            )
        }
        state.fermiEstimates.forEach { fe ->
            list += SerializedCloudEntry(
                docId = safeDocId("FERMI", fe.id),
                domain = "FERMI",
                title = fe.question,
                payload = cleanMap("itemId" to fe.id, "lowerBound" to fe.lowerBound, "upperBound" to fe.upperBound, "unitLabel" to fe.unitLabel, "geometricMean" to fe.geometricMean, "reasoning" to fe.reasoning)
            )
        }
        state.moonshots.forEach { ms ->
            list += SerializedCloudEntry(
                docId = safeDocId("MOONSHOT", ms.id),
                domain = "MOONSHOT",
                title = ms.title,
                payload = cleanMap("itemId" to ms.id, "horizon" to ms.horizon, "milestoneNote" to ms.milestoneNote, "progressPercent" to ms.progressPercent)
            )
        }
        state.decisionLogs.forEach { d ->
            list += SerializedCloudEntry(
                docId = safeDocId("DECISION", d.id),
                domain = "DECISION",
                title = d.dilemma,
                payload = cleanMap("itemId" to d.id, "tenDays" to d.tenDays, "tenMonths" to d.tenMonths, "tenYears" to d.tenYears, "asymmetricBetNote" to d.asymmetricBetNote, "date" to d.date)
            )
        }
        state.codeSnippets.forEach { cs ->
            list += SerializedCloudEntry(
                docId = safeDocId("CODE_SNIPPET", cs.id),
                domain = "CODE_SNIPPET",
                title = cs.title,
                payload = cleanMap("itemId" to cs.id, "language" to cs.language, "code" to cs.code, "notes" to cs.notes, "complexity" to cs.complexity, "createdAtMillis" to cs.createdAt)
            )
        }
        state.shipLogs.forEach { sl ->
            list += SerializedCloudEntry(
                docId = safeDocId("SHIP_LOG", sl.id),
                domain = "SHIP_LOG",
                title = sl.title,
                payload = cleanMap("itemId" to sl.id, "stack" to sl.stack, "calmRating" to sl.calmRating, "breakthrough" to sl.breakthrough, "date" to sl.date)
            )
        }
        state.studySessions.forEach { ss ->
            list += SerializedCloudEntry(
                docId = safeDocId("STUDY_SESSION", ss.id),
                domain = "STUDY_SESSION",
                title = ss.topic,
                payload = cleanMap(
                    "itemId" to ss.id,
                    "subject" to ss.subject,
                    "durationMinutes" to ss.durationMinutes,
                    "completedSummary" to ss.completedSummary,
                    "understandingRating" to ss.understandingRating,
                    "nextRevisionIntervalDays" to ss.nextRevisionIntervalDays,
                    "date" to ss.date,
                    "timestampMillis" to ss.timestampMillis
                )
            )
        }
        state.distractionNotes.forEach { dn ->
            list += SerializedCloudEntry(
                docId = safeDocId("DISTRACTION", dn.id),
                domain = "DISTRACTION",
                title = dn.text,
                payload = cleanMap("itemId" to dn.id, "subjectTag" to dn.subjectTag, "resolved" to dn.resolved, "createdAtMillis" to dn.createdAtMillis)
            )
        }
        state.iitRoadmap.forEach { stg ->
            list += SerializedCloudEntry(
                docId = safeDocId("IIT_STAGE", stg.id),
                domain = "IIT_STAGE",
                title = stg.title,
                payload = cleanMap(
                    "itemId" to stg.id,
                    "gradeLabel" to stg.gradeLabel,
                    "description" to stg.description,
                    "milestones" to stg.milestones.map { mapOf("id" to it.id, "text" to it.text, "done" to it.done) },
                    "skillsToLearn" to stg.skillsToLearn,
                    "readingResources" to stg.readingResources,
                    "reflectionNote" to stg.reflectionNote,
                    "orderIndex" to stg.orderIndex
                )
            )
        }
        state.knowledgeNotes.forEach { kn ->
            list += SerializedCloudEntry(
                docId = safeDocId("KNOWLEDGE_NOTE", kn.id),
                domain = "KNOWLEDGE_NOTE",
                title = kn.title,
                payload = cleanMap(
                    "itemId" to kn.id,
                    "category" to kn.category.name,
                    "content" to kn.content,
                    "tags" to kn.tags,
                    "url" to kn.url,
                    "isFavorite" to kn.isFavorite,
                    "createdAtMillis" to kn.createdAtMillis,
                    "lastAccessedMillis" to kn.lastAccessedMillis
                )
            )
        }
        state.ideas.forEach { idea ->
            list += SerializedCloudEntry(
                docId = safeDocId("IDEA_ENTRY", idea.id),
                domain = "IDEA_ENTRY",
                title = idea.title,
                payload = cleanMap(
                    "itemId" to idea.id,
                    "category" to idea.category.name,
                    "problemSolved" to idea.problemSolved,
                    "possibleSolution" to idea.possibleSolution,
                    "difficulty" to idea.difficulty,
                    "requiredSkills" to idea.requiredSkills,
                    "firstStep" to idea.firstStep,
                    "status" to idea.status.name,
                    "convertedProjectId" to idea.convertedProjectId,
                    "createdAtMillis" to idea.createdAtMillis
                )
            )
        }
        state.skills.forEach { sk ->
            list += SerializedCloudEntry(
                docId = safeDocId("SKILL_NODE", sk.id),
                domain = "SKILL_NODE",
                title = sk.name,
                payload = cleanMap(
                    "itemId" to sk.id,
                    "domain" to sk.domain,
                    "level" to sk.level.name,
                    "learningResources" to sk.learningResources,
                    "practiceActivities" to sk.practiceActivities,
                    "milestones" to sk.milestones.map { mapOf("id" to it.id, "text" to it.text, "done" to it.done) },
                    "notes" to sk.notes
                )
            )
        }
        state.achievements.forEach { ach ->
            list += SerializedCloudEntry(
                docId = safeDocId("ACHIEVEMENT", ach.id),
                domain = "ACHIEVEMENT",
                title = ach.title,
                payload = cleanMap(
                    "itemId" to ach.id,
                    "category" to ach.category.name,
                    "date" to ach.date,
                    "description" to ach.description,
                    "reflection" to ach.reflection,
                    "photoUri" to ach.photoUri
                )
            )
        }
        state.lifeBalanceLogs.forEach { lb ->
            list += SerializedCloudEntry(
                docId = safeDocId("LIFE_BALANCE", lb.id),
                domain = "LIFE_BALANCE",
                title = lb.date,
                payload = cleanMap(
                    "itemId" to lb.id,
                    "sleepRoutineOk" to lb.sleepRoutineOk,
                    "hydrationOk" to lb.hydrationOk,
                    "breakReminderOk" to lb.breakReminderOk,
                    "outdoorMinutes" to lb.outdoorMinutes,
                    "hobbyNote" to lb.hobbyNote,
                    "readingMinutes" to lb.readingMinutes,
                    "familyFriendsNote" to lb.familyFriendsNote,
                    "relaxationNote" to lb.relaxationNote
                )
            )
        }
        val ext = state.settings.extended
        if (ext != ExtendedSettings()) {
            list += SerializedCloudEntry(
                docId = "EXT_PREFS_main",
                domain = "EXT_PREFS",
                title = "Extended Settings",
                payload = cleanMap(
                    "itemId" to "main",
                    "calendarFirstDayMon" to ext.calendarFirstDayMon,
                    "notificationsEnabled" to ext.notificationsEnabled,
                    "largeTextMode" to ext.largeTextMode,
                    "compactCards" to ext.compactCards,
                    "monthlyVideoGoal" to ext.monthlyVideoGoal,
                    "floppyJournal" to ext.floppyJournal,
                    "impactTeam" to ext.impactMeta.teamMembers,
                    "impactUiIdeas" to ext.impactMeta.uiIdeas,
                    "impactFeedback" to ext.impactMeta.testingFeedback,
                    "impactPresPlan" to ext.impactMeta.presentationPlan,
                    "impactJournal" to ext.impactMeta.innovationJournal,
                    "impactProtoChecklist" to ext.impactMeta.prototypeChecklist.map { mapOf("id" to it.id, "text" to it.text, "done" to it.done) }
                )
            )
        }
        // Ultra-compact GZIP + Base64 backup snapshot stored cleanly inside private user entries
        val canonicalForCompression = state.copy(
            schemaVersion = 4,
            lastCompressedRawBytes = 0,
            lastCompressedBytes = 0,
            lastCompressedSavedPercent = 0
        )
        val compressed = CloudCompression.compressUtf8ToGzipBase64(stateCompactAdapter.toJson(canonicalForCompression))
        if (compressed.gzipBase64.length <= 590_000) {
            list += SerializedCloudEntry(
                docId = "COMPRESSED_BACKUP_main",
                domain = "COMPRESSED_BACKUP",
                title = "GZIP Compressed Workspace Backup",
                payload = cleanMap(
                    "itemId" to "main",
                    "gzipBase64" to compressed.gzipBase64,
                    "rawBytes" to compressed.rawBytes,
                    "compressedBytes" to compressed.compressedBytes,
                    "savedPercent" to compressed.savedPercent
                )
            )
        }
        return list
    }

    // --- GLOBAL PLATFORM CONFIG, OWNER CONSOLE & SELF-SERVICE DELETION ---

    fun observePlatformConfig(): Flow<PlatformConfig> = flow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            emit(PlatformConfig())
            return@flow
        }
        emitAll(
            platformConfigRef()
                .snapshots()
                .catch { _ -> emit(PlatformConfig()) }
                .combine(flow { emit(Unit) }) { snap, _ ->
                    if (!snap.exists()) {
                        PlatformConfig()
                    } else {
                        val doc = snap.toObject(CloudPlatformConfigDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        if (doc == null) PlatformConfig() else PlatformConfig(
                            configId = doc.configId,
                            announcementTitle = doc.announcementTitle,
                            announcementMessage = doc.announcementMessage,
                            maintenanceMode = doc.maintenanceMode,
                            maintenanceBanner = doc.maintenanceBanner,
                            premiumMonthlyPriceDisplay = doc.premiumMonthlyPriceDisplay,
                            premiumYearlyPriceDisplay = doc.premiumYearlyPriceDisplay,
                            aiFreeDailyPromptLimit = doc.aiFreeDailyPromptLimit.toInt().coerceIn(0, 1000),
                            allowSandboxTrials = doc.allowSandboxTrials,
                            enableCustomSurfaceEffectsForFree = doc.enableCustomSurfaceEffectsForFree,
                            updatedByEmail = doc.updatedByEmail
                        )
                    }
                }
        )
    }

    suspend fun updatePlatformConfig(
        config: PlatformConfig,
        actorUid: String,
        actorEmail: String
    ): Result<Unit> {
        val path = "platform_config/main"
        return try {
            val uid = requireUserId()
            check(uid == actorUid)
            val snap = platformConfigRef().get().await()
            val common = mapOf(
                "announcementTitle" to config.announcementTitle.take(160),
                "announcementMessage" to config.announcementMessage.take(1000),
                "maintenanceMode" to config.maintenanceMode,
                "maintenanceBanner" to config.maintenanceBanner.take(500),
                "premiumMonthlyPriceDisplay" to config.premiumMonthlyPriceDisplay.take(40),
                "premiumYearlyPriceDisplay" to config.premiumYearlyPriceDisplay.take(40),
                "aiFreeDailyPromptLimit" to config.aiFreeDailyPromptLimit.coerceIn(0, 1000),
                "allowSandboxTrials" to config.allowSandboxTrials,
                "enableCustomSurfaceEffectsForFree" to config.enableCustomSurfaceEffectsForFree,
                "updatedByEmail" to actorEmail.take(160),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (snap.exists()) {
                platformConfigRef().update(common).await()
            } else {
                val createMap = common + mapOf(
                    "configId" to "main",
                    "createdAt" to FieldValue.serverTimestamp()
                )
                platformConfigRef().set(createMap).await()
            }
            writeAdminAuditLog(
                actorUid = actorUid,
                actorEmail = actorEmail,
                action = "UPDATE_PLATFORM_CONFIG",
                targetId = "main",
                details = "Updated announcements/maintenance(${config.maintenanceMode})/freeEffects(${config.enableCustomSurfaceEffectsForFree})"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun fetchUserDirectory(): Result<List<UserSummaryRecord>> {
        val path = "user_directory"
        return try {
            requireUserId()
            val snaps = db.collection("user_directory").get().await()
            val items = snaps.toObjects(CloudUserDirectoryDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .map { doc ->
                    UserSummaryRecord(
                        userId = doc.userId.ifBlank { doc.id },
                        displayName = doc.displayName,
                        role = doc.role,
                        subscriptionPlan = doc.subscriptionPlan,
                        onboardingCompleted = doc.onboardingCompleted,
                        focusArea = doc.focusArea,
                        surfaceStyle = doc.surfaceStyle,
                        lastActiveMillis = doc.lastActiveMillis
                    )
                }
                .sortedByDescending { it.lastActiveMillis }
            Result.success(items)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    fun observeAdminAuditLogs(): Flow<List<AdminAuditLogItem>> = flow {
        requireUserId()
        emitAll(
            auditLogsColRef()
                .snapshots()
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, "admin_audit_logs", auth.currentUser?.uid.orEmpty())
                    emit(emptyList())
                }
                .combine(flow { emit(Unit) }) { snap, _ ->
                    snap.toObjects(CloudAdminAuditLogDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { doc ->
                            AdminAuditLogItem(
                                id = doc.id,
                                actorUid = doc.actorUid,
                                actorEmail = doc.actorEmail,
                                action = doc.action,
                                targetId = doc.targetId,
                                details = doc.details,
                                createdAtMillis = doc.createdAt?.toDate()?.time ?: 0L
                            )
                        }
                        .sortedByDescending { it.createdAtMillis }
                        .take(50)
                }
        )
    }

    suspend fun ownerSetUserPlan(
        targetUid: String,
        newPlan: MembershipPlan,
        grantOverride: Boolean,
        actorUid: String,
        actorEmail: String
    ): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            val uid = requireUserId()
            check(uid == actorUid)
            val overrideStr = if (grantOverride) newPlan.name else ""
            val updates = mapOf(
                "subscriptionPlan" to newPlan.name,
                "ownerGrantedPlan" to overrideStr,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userDocRef(targetUid).update(updates).await()
            runCatching { userDirRef(targetUid).update(updates).await() }
            writeAdminAuditLog(
                actorUid = actorUid,
                actorEmail = actorEmail,
                action = "OWNER_SET_USER_PLAN",
                targetId = targetUid,
                details = "Set plan=${newPlan.name}, ownerGrantedPlan='$overrideStr'"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun writeAdminAuditLog(
        actorUid: String,
        actorEmail: String,
        action: String,
        targetId: String,
        details: String
    ) {
        val logId = "log_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        val payload = mapOf(
            "actorUid" to actorUid,
            "actorEmail" to actorEmail.take(160),
            "action" to action.take(120),
            "targetId" to targetId.take(128),
            "details" to details.take(1000),
            "createdAt" to FieldValue.serverTimestamp()
        )
        runCatching { auditLogsColRef().document(logId).set(payload).await() }
    }

    suspend fun restoreFromCompressedCloudBackup(userId: String): Result<NexoraState> {
        val path = "users/$userId/entries/COMPRESSED_BACKUP_main"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val snap = entriesColRef(uid).document("COMPRESSED_BACKUP_main").get().await()
            val payload = snap.get("payload") as? Map<*, *>
                ?: throw IllegalStateException("No compressed cloud backup found yet.")
            val b64 = payload["gzipBase64"] as? String
                ?: throw IllegalStateException("Compressed backup payload missing.")
            val json = CloudCompression.decompressGzipBase64(b64)
            val parsed = stateCompactAdapter.fromJson(json)
                ?: throw IllegalStateException("Could not decode decompressed backup.")
            Result.success(parsed.copy(schemaVersion = 4))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMyAccountAndCloudData(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docs = entriesColRef(uid).get().await().documents
            for (chunk in docs.chunked(380)) {
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            runCatching { userDirRef(uid).delete().await() }
            userDocRef(uid).delete().await()
            auth.currentUser?.delete()?.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun mapVideoStage(raw: String): VideoStage = when (raw) {
        "RECORD" -> VideoStage.RECORDING
        "EDIT" -> VideoStage.EDITING
        "PUBLISHED" -> VideoStage.PUBLISH
        else -> enumOrDefault(raw, VideoStage.IDEA)
    }

    private fun cleanMap(vararg pairs: Pair<String, Any?>): Map<String, Any> {
        @Suppress("UNCHECKED_CAST")
        return mapOf(*pairs).filterValues { it != null } as Map<String, Any>
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String, default: T): T =
        enumValues<T>().firstOrNull { it.name == raw } ?: default

    private fun Map<String, Any?>.str(key: String, default: String = ""): String =
        (this[key] as? String) ?: default

    private fun Map<String, Any?>.intVal(key: String, default: Int = 0): Int =
        (this[key] as? Number)?.toInt() ?: default

    private fun Map<String, Any?>.longVal(key: String, default: Long = 0L): Long =
        (this[key] as? Number)?.toLong() ?: default

    private fun Map<String, Any?>.doubleVal(key: String, default: Double = 0.0): Double =
        (this[key] as? Number)?.toDouble() ?: default

    private fun Map<String, Any?>.boolVal(key: String, default: Boolean = false): Boolean =
        (this[key] as? Boolean) ?: default

    private fun Map<String, Any?>.strList(key: String): List<String> =
        (this[key] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()

    private fun Map<String, Any?>.mapList(key: String): List<Map<String, Any?>> =
        (this[key] as? List<*>)?.mapNotNull { item ->
            @Suppress("UNCHECKED_CAST")
            item as? Map<String, Any?>
        } ?: emptyList()
}
