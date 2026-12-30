package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.control.AndroidControlManager
import com.example.core.NovaPreferences
import com.example.core.configureAppCheck
import com.example.core.signOutUser
import com.example.data.repository.NovaAiRepository
import com.example.data.repository.NovaFirestoreRepository
import com.example.ui.components.DeviceActionApprovalDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BrowserScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.HubScreen
import com.example.ui.screens.NovaHomeScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.screens.VoiceScreen
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.NovaTheme
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.viewmodel.NovaViewModel
import com.example.voice.NovaVoiceEngine
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

private data class NovaNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val navItems = listOf(
    NovaNavItem("home", "NOVA", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    NovaNavItem("chat", "Chat", Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline),
    NovaNavItem("browser", "Browser", Icons.Rounded.Public, Icons.Outlined.Public),
    NovaNavItem("studio", "Studio", Icons.Rounded.VideoLibrary, Icons.Outlined.VideoLibrary),
    NovaNavItem("hub", "Hub", Icons.Rounded.Hub, Icons.Outlined.Hub),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must run FIRST with launch intent before any UI, ViewModel, or Firebase AI Logic call
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            NovaTheme {
                AppContent()
            }
        }
    }
}

@Composable
private fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = currentUser!!.uid
        val displayName = currentUser?.displayName ?: currentUser?.email?.substringBefore("@") ?: "Friend"
        key(uid) {
            NovaAppShell(currentUserId = uid, displayName = displayName)
        }
    }
}

@Composable
private fun NovaAppShell(
    currentUserId: String,
    displayName: String,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: NovaViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                NovaViewModel(
                    uid = currentUserId,
                    displayName = displayName,
                    repo = NovaFirestoreRepository(context.applicationContext),
                    aiRepo = NovaAiRepository(),
                    preferences = NovaPreferences(context.applicationContext),
                    voiceEngine = NovaVoiceEngine(context.applicationContext),
                    controlManager = AndroidControlManager(context.applicationContext),
                )
            }
        }
    )

    var selectedTab by remember { mutableIntStateOf(0) }
    var hubInitialSection by remember { mutableIntStateOf(0) }

    val voiceOverlayOpen by viewModel.voiceOverlayOpen.collectAsStateWithLifecycle()
    val pendingAction by viewModel.pendingAction.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val activeError by viewModel.activeError.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    BackHandler(enabled = selectedTab != 0 && !voiceOverlayOpen) {
        selectedTab = 0
    }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearSnackbar()
        }
    }
    LaunchedEffect(activeError) {
        activeError?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianVoid,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!isExpanded) {
                    NavigationBar(
                        containerColor = ObsidianSurface,
                        tonalElevation = 0.dp
                    ) {
                        navItems.forEachIndexed { index, item ->
                            val selected = selectedTab == index
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = index },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label,
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = { Text(item.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = EmeraldNeon,
                                    selectedTextColor = EmeraldNeon,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted,
                                    indicatorColor = EmeraldDeep
                                ),
                                modifier = Modifier.testTag("nav_${item.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize()) {
                if (isExpanded) {
                    NavigationRail(containerColor = ObsidianSurface) {
                        navItems.forEachIndexed { index, item ->
                            val selected = selectedTab == index
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = index },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = EmeraldNeon,
                                    selectedTextColor = EmeraldNeon,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted,
                                    indicatorColor = EmeraldDeep
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (selectedTab) {
                        0 -> NovaHomeScreen(
                            viewModel = viewModel,
                            onNavigateChat = { selectedTab = 1 },
                            onNavigateBrowser = { selectedTab = 2 },
                            onNavigateStudio = { selectedTab = 3 },
                            onNavigateHubTab = { section ->
                                hubInitialSection = section
                                selectedTab = 4
                            },
                            contentPadding = innerPadding
                        )
                        1 -> ChatScreen(viewModel = viewModel, contentPadding = innerPadding)
                        2 -> BrowserScreen(viewModel = viewModel, contentPadding = innerPadding)
                        3 -> StudioScreen(viewModel = viewModel, contentPadding = innerPadding)
                        else -> HubScreen(
                            viewModel = viewModel,
                            initialSection = hubInitialSection,
                            onSignOut = { signOutUser(credentialManager, scope) },
                            contentPadding = innerPadding
                        )
                    }
                }
            }
        }

        // Full-screen hands-free Voice & Avatar Dialogue Overlay
        AnimatedVisibility(
            visible = voiceOverlayOpen,
            enter = fadeIn() + slideInVertically { it / 6 },
            exit = fadeOut() + slideOutVertically { it / 6 }
        ) {
            VoiceScreen(
                viewModel = viewModel,
                onClose = { viewModel.closeVoiceOverlay() }
            )
        }

        // Explicit Authorization Dialog for Android Controls & External Actions
        pendingAction?.let { action ->
            DeviceActionApprovalDialog(
                action = action,
                onApprove = { viewModel.confirmPendingAction() },
                onDecline = { viewModel.dismissPendingAction() }
            )
        }
    }
}
