package com.example.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.ui.components.BottomNavTab
import com.example.ui.components.ResolveAiBottomBar
import com.example.ui.components.ResolveAiChatTopBar
import com.example.ui.components.ResolveAiHomeTopBar
import com.example.ui.components.ResolveAiNavigationRail
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.HandoffBottomSheet
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.KnowledgeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TicketsScreen

private const val ROUTE_CHAT = "chat"

@Composable
fun ResolveAiApp(
    viewModel: ResolveAiViewModel,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: BottomNavTab.LIVE_CHAT.route
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearSnackbar()
        }
    }

    val selectedTab = BottomNavTab.entries.firstOrNull { it.route == currentRoute }
        ?: BottomNavTab.LIVE_CHAT
    val isChatRoute = currentRoute == ROUTE_CHAT

    fun navigateToTab(tab: BottomNavTab) {
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openChatRoute() {
        if (currentRoute != ROUTE_CHAT) {
            navController.navigate(ROUTE_CHAT) {
                launchSingleTop = true
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp && !isChatRoute

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavigationRail) {
                ResolveAiNavigationRail(
                    selectedTab = selectedTab,
                    onSelectTab = ::navigateToTab,
                )
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    if (isChatRoute) {
                        ResolveAiChatTopBar(
                            title = stringResource(R.string.ticket_details_title),
                            onBackClick = { navController.popBackStack() },
                            onOpenHandoffClick = { viewModel.openHandoffSheet() },
                            onSwitchOrderClick = { viewModel.setOrderSwitcherVisible(true) },
                            onResetChatClick = { viewModel.clearActiveConversation() },
                            onAvatarClick = {
                                navController.popBackStack()
                                navigateToTab(BottomNavTab.SETTINGS)
                            },
                        )
                    } else {
                        ResolveAiHomeTopBar(
                            subtitle = stringResource(selectedTab.labelRes),
                            onSearchClick = { navigateToTab(BottomNavTab.KNOWLEDGE) },
                            onAvatarClick = { navigateToTab(BottomNavTab.SETTINGS) },
                        )
                    }
                },
                bottomBar = {
                    if (!isChatRoute && !useNavigationRail) {
                        ResolveAiBottomBar(
                            selectedTab = selectedTab,
                            onSelectTab = ::navigateToTab,
                        )
                    }
                },
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = BottomNavTab.LIVE_CHAT.route,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    composable(BottomNavTab.LIVE_CHAT.route) {
                        HomeScreen(
                            activeTicket = uiState.activeTicket,
                            isVoiceListening = uiState.isVoiceListening,
                            onVoiceMicClick = { viewModel.toggleVoiceListening() },
                            onSubmitQuery = { query ->
                                viewModel.startChatWithQuery(query)
                                openChatRoute()
                            },
                            onResumeActiveTicket = {
                                viewModel.selectTicket(uiState.activeTicket.id)
                                openChatRoute()
                            },
                            onExploreAllSolutions = {
                                navigateToTab(BottomNavTab.KNOWLEDGE)
                            },
                            onStartInstantChat = {
                                viewModel.selectTicket(uiState.activeTicket.id)
                                openChatRoute()
                            },
                        )
                    }

                    composable(BottomNavTab.TICKETS.route) {
                        TicketsScreen(
                            tickets = uiState.tickets,
                            onTicketClick = { ticket ->
                                viewModel.selectTicket(ticket.id)
                                openChatRoute()
                            },
                        )
                    }

                    composable(BottomNavTab.KNOWLEDGE.route) {
                        KnowledgeScreen(
                            onLaunchSolution = { article ->
                                viewModel.startChatWithQuery(article.starterPrompt)
                                openChatRoute()
                            },
                        )
                    }

                    composable(BottomNavTab.SETTINGS.route) {
                        SettingsScreen(
                            settings = settings,
                            isFirebaseConfigured = uiState.isFirebaseConfigured,
                            onSelectTheme = { viewModel.setThemePreference(it) },
                            onToggleInstantAlerts = { viewModel.setInstantAlerts(it) },
                            onToggleShareTelemetry = { viewModel.setShareTelemetry(it) },
                            onToggleVoiceAssist = { viewModel.setVoiceAssist(it) },
                        )
                    }

                    composable(ROUTE_CHAT) {
                        ChatScreen(
                            ticket = uiState.activeTicket,
                            isStreamingReply = uiState.isStreamingReply,
                            isVoiceListening = uiState.isVoiceListening,
                            showOrderSwitcher = uiState.showOrderSwitcher,
                            showPhotoInspector = uiState.showPhotoInspector,
                            onSwitchOrderClick = { viewModel.setOrderSwitcherVisible(true) },
                            onDismissOrderSwitcher = { viewModel.setOrderSwitcherVisible(false) },
                            onSelectOrder = { viewModel.switchOrder(it) },
                            onExpandPhotoClick = { viewModel.setPhotoInspectorVisible(true) },
                            onDismissPhotoInspector = { viewModel.setPhotoInspectorVisible(false) },
                            onReportMissingClick = { viewModel.openHandoffSheet() },
                            onTalkToHumanClick = { viewModel.openHandoffSheet() },
                            onFeedbackVote = { viewModel.setFeedbackVote(it) },
                            onQuickReplyClick = { reply -> viewModel.sendMessage(reply) },
                            onVoiceMicClick = { viewModel.toggleVoiceListening() },
                            onSendMessage = { msg, bmp -> viewModel.sendMessage(msg, bmp) },
                        )
                    }
                }
            }
        }
    }

    if (uiState.showHandoffSheet) {
        HandoffBottomSheet(
            brief = uiState.handoffBrief,
            isRefreshingBrief = uiState.isRefreshingBrief,
            onDismiss = { viewModel.dismissHandoffSheet() },
            onContinueInLiveChat = { viewModel.continueInLiveChatWithAgent() },
            onRequestCallback = { viewModel.requestCallback() },
            onMarkResolved = { viewModel.markActiveTicketResolved() },
        )
    }
}
