package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.AiQuickAction
import com.example.data.FirebaseNexoraAiRepository
import com.example.data.NexoraDatabase
import com.example.data.authStateFlow
import com.example.data.configureAppCheck
import com.example.data.signOutGoogle
import com.example.model.AccentPreset
import com.example.ui.components.*
import com.example.ui.screens.*
import com.example.ui.theme.LocalNexoraClay
import com.example.ui.theme.NexoraTheme
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.viewmodel.NexoraViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Locale

data class PrimaryNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            AppContent()
        }
    }
}

@Composable
private fun AppContent() {
    val authFlow = remember { Firebase.auth.authStateFlow() }
    val currentUser by authFlow.collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
    val user = currentUser
    if (user == null) {
        NexoraTheme(darkTheme = true, accentPreset = AccentPreset.ZEN_TERMINAL) {
            AuthScreen(onAuthSuccess = {})
        }
    } else {
        key(user.uid) {
            AuthenticatedNexoraWorkspace(user = user)
        }
    }
}

@Composable
private fun AuthenticatedNexoraWorkspace(user: FirebaseUser) {
    val app = LocalContext.current.applicationContext
    val credentialManager = remember(app) { CredentialManager.create(app) }
    val authScope = rememberCoroutineScope()

    val viewModel: NexoraViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                NexoraViewModel(
                    dao = NexoraDatabase.getInstance(app).snapshotDao(),
                    cloudDb = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id)),
                    currentUserId = user.uid,
                    userDisplayName = user.displayName ?: "Commander",
                    userEmail = user.email,
                    aiRepository = FirebaseNexoraAiRepository(),
                    isEmailVerified = user.isEmailVerified
                )
            }
        }
    )

    val state by viewModel.state.collectAsStateWithLifecycle()
    val platformConfig by viewModel.platformConfig.collectAsStateWithLifecycle()
    val pomodoro by viewModel.pomodoro.collectAsStateWithLifecycle()
    val proposals by viewModel.proposals.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val aiMessages by viewModel.aiMessages.collectAsStateWithLifecycle()
    val aiLoading by viewModel.aiLoading.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val cloudSyncStatus by viewModel.cloudSyncStatus.collectAsStateWithLifecycle()
    val isCloudSyncError by viewModel.isCloudSyncError.collectAsStateWithLifecycle()

    val handleSignOut: () -> Unit = {
        signOutGoogle(
            credentialManager = credentialManager,
            scope = authScope,
            onBeforeSignOut = { viewModel.prepareForSignOut() }
        )
    }

    NexoraTheme(
        darkTheme = state.settings.darkTheme,
        accentPreset = state.settings.accentPreset,
        surfaceStyle = state.settings.surfaceStyle,
        largeTextMode = state.settings.extended.largeTextMode
    ) {
        val clay = LocalNexoraClay.current
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route ?: "dashboard"

        var showSearch by remember { mutableStateOf(false) }
        var showQuickAdd by remember { mutableStateOf(false) }
        var showNotifications by remember { mutableStateOf(false) }
        var showHelp by remember { mutableStateOf(false) }

        val snackbarHostState = remember { SnackbarHostState() }
        LaunchedEffect(toastMessage) {
            toastMessage?.let {
                snackbarHostState.showSnackbar(it)
                viewModel.clearToast()
            }
        }

        val primaryItems = remember {
            listOf(
                PrimaryNavItem("dashboard", "Home", Icons.Default.Home),
                PrimaryNavItem("planner", "Plan", Icons.Default.CalendarToday),
                PrimaryNavItem("sanctuary", "Calm", Icons.Default.Spa),
                PrimaryNavItem("ai", "AI", Icons.Default.AutoAwesome),
                PrimaryNavItem("tasks", "Tasks", Icons.Default.CheckCircle),
                PrimaryNavItem("more", "Hub", Icons.Default.Apps)
            )
        }
        val isPrimaryRoute = primaryItems.any { it.route == currentRoute }

        fun navigateTo(route: String) {
            navController.navigate(route) {
                if (primaryItems.any { it.route == route }) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                } else {
                    launchSingleTop = true
                }
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            LiquidGlassBackdrop()

            val useRail = maxWidth >= 720.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) {
                    Box(
                        modifier = Modifier
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start))
                            .padding(start = 12.dp, top = 12.dp, bottom = 12.dp)
                    ) {
                        LiquidGlassDock(cornerRadius = 28.dp) {
                            Column(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .padding(vertical = 14.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                NexoraLogoMark(size = 34.dp)
                                Spacer(Modifier.height(6.dp))
                                primaryItems.forEach { item ->
                                    val selected = currentRoute == item.route
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(
                                                if (selected) clay.accent.copy(alpha = 0.24f) else Color.Transparent
                                            )
                                            .clickable { navigateTo(item.route) }
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        Icon(
                                            item.icon,
                                            contentDescription = item.label,
                                            tint = if (selected) clay.accent else clay.textMuted
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            item.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) clay.accent else clay.textMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Scaffold(
                    containerColor = Color.Transparent,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets.safeDrawing,
                    topBar = {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.statusBars)
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            LiquidGlassDock(
                                cornerRadius = 26.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (!isPrimaryRoute) {
                                            IconButton(
                                                onClick = { navController.popBackStack() },
                                                modifier = Modifier.testTag("nav_back_btn")
                                            ) {
                                                Icon(
                                                    Icons.AutoMirrored.Filled.ArrowBack,
                                                    contentDescription = "Navigate back",
                                                    tint = clay.textPrimary
                                                )
                                            }
                                        } else {
                                            Spacer(Modifier.width(6.dp))
                                            NexoraLogoMark(size = 28.dp)
                                            Spacer(Modifier.width(8.dp))
                                        }
                                        Text(
                                            text = "NEXORA",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = clay.textPrimary
                                        )
                                        if (pomodoro.isRunning) {
                                            Spacer(Modifier.width(8.dp))
                                            val mm = pomodoro.remainingSeconds / 60
                                            val ss = pomodoro.remainingSeconds % 60
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable { navigateTo("focus") }
                                            ) {
                                                ClayTagBadge(
                                                    text = String.format(Locale.US, "%02d:%02d", mm, ss),
                                                    color = clay.accent
                                                )
                                            }
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { navigateTo("code_lab") },
                                            modifier = Modifier.testTag("topbar_code_lab_btn")
                                        ) {
                                            Icon(Icons.Default.Code, contentDescription = "Code & Zen Lab", tint = clay.coderTeal)
                                        }
                                        IconButton(
                                            onClick = { navigateTo("settings") },
                                            modifier = Modifier.testTag("cloud_account_btn")
                                        ) {
                                            Icon(
                                                imageVector = if (isCloudSyncError) Icons.Default.CloudOff else Icons.Default.CloudDone,
                                                contentDescription = "Google Account & Cloud Sync",
                                                tint = if (isCloudSyncError) StatusDanger else StatusSuccess
                                            )
                                        }
                                        IconButton(
                                            onClick = { showSearch = true },
                                            modifier = Modifier.testTag("global_search_btn")
                                        ) {
                                            Icon(Icons.Default.Search, contentDescription = "Global Search", tint = clay.textPrimary)
                                        }
                                        IconButton(
                                            onClick = { showQuickAdd = true },
                                            modifier = Modifier.testTag("global_quick_add_btn")
                                        ) {
                                            Icon(Icons.Default.AddCircleOutline, contentDescription = "Quick Add", tint = clay.accent)
                                        }
                                        IconButton(
                                            onClick = { showNotifications = true },
                                            modifier = Modifier.testTag("notifications_btn")
                                        ) {
                                            BadgedBox(
                                                badge = {
                                                    if (notifications.isNotEmpty()) {
                                                        Badge { Text("${notifications.size}") }
                                                    }
                                                }
                                            ) {
                                                Icon(Icons.Default.Notifications, contentDescription = "Notifications", tint = clay.textPrimary)
                                            }
                                        }
                                        IconButton(
                                            onClick = { viewModel.updateSettings { it.copy(darkTheme = !it.darkTheme) } },
                                            modifier = Modifier.testTag("theme_toggle_btn")
                                        ) {
                                            Icon(
                                                imageVector = if (state.settings.darkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                                contentDescription = "Toggle Theme",
                                                tint = clay.textPrimary
                                            )
                                        }
                                        IconButton(
                                            onClick = { showHelp = true },
                                            modifier = Modifier.testTag("help_btn")
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = "In-App Help", tint = clay.textMuted)
                                        }
                                    }
                                }
                            }
                        }
                    },
                    bottomBar = {
                        if (!useRail) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .windowInsetsPadding(WindowInsets.navigationBars)
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                LiquidGlassDock(
                                    cornerRadius = 30.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        primaryItems.forEach { item ->
                                            val selected = currentRoute == item.route
                                            val pillShape = RoundedCornerShape(22.dp)
                                            val pillScale by animateFloatAsState(
                                                targetValue = if (selected) 1.05f else 0.96f,
                                                animationSpec = spring(dampingRatio = 0.65f, stiffness = 380f),
                                                label = "navPill_${item.route}"
                                            )
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .graphicsLayer {
                                                        scaleX = pillScale
                                                        scaleY = pillScale
                                                    }
                                                    .clip(pillShape)
                                                    .background(
                                                        if (selected) Brush.verticalGradient(
                                                            listOf(clay.accent.copy(alpha = 0.28f), clay.accent.copy(alpha = 0.12f))
                                                        ) else Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                                                    )
                                                    .then(
                                                        if (selected) Modifier.border(
                                                            1.dp,
                                                            clay.accent.copy(alpha = 0.6f),
                                                            pillShape
                                                        ) else Modifier
                                                    )
                                                    .clickable { navigateTo(item.route) }
                                                    .padding(vertical = 6.dp, horizontal = 4.dp)
                                                    .testTag("bottom_nav_${item.route}")
                                            ) {
                                                Icon(
                                                    item.icon,
                                                    contentDescription = item.label,
                                                    tint = if (selected) clay.accent else clay.textMuted,
                                                    modifier = Modifier.size(21.dp)
                                                )
                                                Spacer(Modifier.height(2.dp))
                                                Text(
                                                    text = item.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (selected) clay.accent else clay.textMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(modifier = Modifier.widthIn(max = 900.dp).fillMaxSize()) {
                            NavHost(
                                navController = navController,
                                startDestination = "dashboard",
                                enterTransition = { fadeIn(tween(260)) + slideInVertically(tween(260)) { it / 18 } },
                                exitTransition = { fadeOut(tween(180)) + slideOutVertically(tween(180)) { -it / 28 } },
                                popEnterTransition = { fadeIn(tween(260)) + slideInVertically(tween(260)) { -it / 24 } },
                                popExitTransition = { fadeOut(tween(180)) + slideOutVertically(tween(180)) { it / 18 } }
                            ) {
                                composable("dashboard") {
                                    DashboardScreen(
                                        state = state,
                                        pomodoro = pomodoro,
                                        viewModel = viewModel,
                                        cloudSyncStatus = cloudSyncStatus,
                                        onNavigate = { navigateTo(it) },
                                        onOpenQuickAdd = { showQuickAdd = true }
                                    )
                                }
                                composable("code_lab") {
                                    CodeZenLabScreen(state = state, viewModel = viewModel, onNavigate = { navigateTo(it) })
                                }
                                composable("planner") {
                                    PlannerScreen(state = state, proposals = proposals, viewModel = viewModel)
                                }
                                composable("ai") {
                                    AiStudioScreen(
                                        aiMessages = aiMessages,
                                        aiLoading = aiLoading,
                                        noticeBanner = viewModel.aiNoticeBanner,
                                        viewModel = viewModel
                                    )
                                }
                                composable("tasks") {
                                    TasksScreen(state = state, viewModel = viewModel)
                                }
                                composable("focus") {
                                    FocusScreen(state = state, pomodoro = pomodoro, viewModel = viewModel)
                                }
                                composable("focus_analytics") {
                                    FocusAnalyticsScreen(state = state, viewModel = viewModel, onNavigate = { navigateTo(it) })
                                }
                                composable("feynman") {
                                    FeynmanTeachBackScreen(state = state, viewModel = viewModel)
                                }
                                composable("inventor") {
                                    InventorVaultScreen(state = state, viewModel = viewModel)
                                }
                                composable("arena") {
                                    ArenaScreen(state = state, viewModel = viewModel)
                                }
                                composable("codex") {
                                    PolymathCodexScreen(state = state, viewModel = viewModel)
                                }
                                composable("empire") {
                                    EmpireLedgerScreen(state = state, viewModel = viewModel)
                                }
                                composable("more") {
                                    MoreHubScreen(
                                        state = state,
                                        onNavigate = { navigateTo(it) },
                                        isOwner = viewModel.isOwner,
                                        platformConfig = platformConfig
                                    )
                                }
                                composable("sanctuary") {
                                    SanctuaryAndHabitsScreen(
                                        state = state,
                                        viewModel = viewModel,
                                        initialTab = 0,
                                        onOpenStressAi = {
                                            viewModel.runAiQuickAction(AiQuickAction.STRESS_SOS)
                                            navigateTo("ai")
                                        }
                                    )
                                }
                                composable("habits") {
                                    SanctuaryAndHabitsScreen(
                                        state = state,
                                        viewModel = viewModel,
                                        initialTab = 1,
                                        onOpenStressAi = {
                                            viewModel.runAiQuickAction(AiQuickAction.STRESS_SOS)
                                            navigateTo("ai")
                                        }
                                    )
                                }
                                composable("vault") {
                                    SanctuaryAndHabitsScreen(
                                        state = state,
                                        viewModel = viewModel,
                                        initialTab = 2,
                                        onOpenStressAi = {
                                            viewModel.runAiQuickAction(AiQuickAction.STRESS_SOS)
                                            navigateTo("ai")
                                        }
                                    )
                                }
                                composable("academics") {
                                    AcademicScreen(state = state, viewModel = viewModel)
                                }
                                composable("goals") {
                                    GoalsAndProjectsScreen(state = state, viewModel = viewModel, initialTab = 0)
                                }
                                composable("subsystems") {
                                    GoalsAndProjectsScreen(state = state, viewModel = viewModel, initialTab = 1)
                                }
                                composable("floppy") {
                                    StudiosScreen(state = state, viewModel = viewModel, initialTab = 0)
                                }
                                composable("impact") {
                                    StudiosScreen(state = state, viewModel = viewModel, initialTab = 1)
                                }
                                composable("leadership") {
                                    StudiosScreen(state = state, viewModel = viewModel, initialTab = 2)
                                }
                                composable("wellbeing") {
                                    LifeAndResourcesScreen(state = state, viewModel = viewModel, initialTab = 0)
                                }
                                composable("personal") {
                                    LifeAndResourcesScreen(state = state, viewModel = viewModel, initialTab = 1)
                                }
                                composable("budget") {
                                    LifeAndResourcesScreen(state = state, viewModel = viewModel, initialTab = 2)
                                }
                                composable("resources") {
                                    LifeAndResourcesScreen(state = state, viewModel = viewModel, initialTab = 3)
                                }
                                composable("reviews") {
                                    ReviewsAndSettingsScreen(
                                        state = state,
                                        viewModel = viewModel,
                                        initialTab = 0,
                                        onOpenHelp = { showHelp = true },
                                        onSignOut = handleSignOut,
                                        onNavigate = { navigateTo(it) }
                                    )
                                }
                                composable("settings") {
                                    ReviewsAndSettingsScreen(
                                        state = state,
                                        viewModel = viewModel,
                                        initialTab = 1,
                                        onOpenHelp = { showHelp = true },
                                        onSignOut = handleSignOut,
                                        onNavigate = { navigateTo(it) }
                                    )
                                }
                                composable("about_me") {
                                    ProfileAndMembershipScreen(
                                        state = state,
                                        viewModel = viewModel,
                                        initialTab = 0,
                                        onNavigate = { navigateTo(it) },
                                        onSignOut = handleSignOut
                                    )
                                }
                                composable("membership") {
                                    ProfileAndMembershipScreen(
                                        state = state,
                                        viewModel = viewModel,
                                        initialTab = 1,
                                        onNavigate = { navigateTo(it) },
                                        onSignOut = handleSignOut
                                    )
                                }
                                composable("owner_console") {
                                    OwnerConsoleScreen(viewModel = viewModel)
                                }
                                composable("iit_roadmap") {
                                    IitRoadmapScreen(state = state, viewModel = viewModel)
                                }
                                composable("knowledge_vault") {
                                    KnowledgeAndIdeasScreen(state = state, viewModel = viewModel, initialTab = 0)
                                }
                                composable("idea_incubator") {
                                    KnowledgeAndIdeasScreen(state = state, viewModel = viewModel, initialTab = 1)
                                }
                                composable("skill_tree") {
                                    SkillTreeAndMuseumScreen(state = state, viewModel = viewModel, initialTab = 0)
                                }
                                composable("achievements") {
                                    SkillTreeAndMuseumScreen(state = state, viewModel = viewModel, initialTab = 1)
                                }
                                composable("financial_lab") {
                                    FinancialLabScreen(state = state, viewModel = viewModel)
                                }
                            }
                        }
                    }
                }
            }

            if (!state.settings.onboardingCompleted) {
                Onboarding2Screen(
                    initialProfile = state.userProfile,
                    initialName = state.settings.userName,
                    initialAccent = state.settings.accentPreset,
                    initialSurfaceStyle = state.settings.surfaceStyle,
                    initialDarkTheme = state.settings.darkTheme,
                    onPreviewSurfaceStyle = { style -> viewModel.updateSurfaceStyle(style) },
                    onComplete = { profile, accent, style, dark ->
                        viewModel.completeOnboarding2(profile, accent, style, dark)
                    }
                )
            }
            if (showSearch) {
                GlobalSearchDialog(
                    state = state,
                    onDismiss = { showSearch = false },
                    onNavigate = { navigateTo(it) }
                )
            }
            if (showQuickAdd) {
                QuickAddCommandDialog(
                    state = state,
                    viewModel = viewModel,
                    onDismiss = { showQuickAdd = false }
                )
            }
            if (showNotifications) {
                NotificationsTrayDialog(
                    notifications = notifications,
                    onDismiss = { showNotifications = false },
                    onNavigate = { navigateTo(it) }
                )
            }
            if (showHelp) {
                HelpGuideDialog(onDismiss = { showHelp = false })
            }
        }
    }
}
