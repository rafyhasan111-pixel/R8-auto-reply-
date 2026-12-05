package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Rule
import androidx.compose.material.icons.automirrored.outlined.Rule
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.MainUiState
import com.example.ui.MainViewModel
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FacebookWebScreen
import com.example.ui.screens.LogsScreen
import com.example.ui.screens.RulesScreen
import com.example.ui.screens.SetupScreen
import com.example.ui.theme.MsgAutoReplyTheme

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_FB_WEB = "fb_web"
const val ROUTE_RULES = "rules"
const val ROUTE_LOGS = "logs"
const val ROUTE_SETUP = "setup"

private data class NavDestinationItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val navItems = listOf(
    NavDestinationItem(
        route = ROUTE_DASHBOARD,
        labelRes = R.string.nav_dashboard,
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_dashboard"
    ),
    NavDestinationItem(
        route = ROUTE_FB_WEB,
        labelRes = R.string.nav_fb_web,
        selectedIcon = Icons.Filled.AccountCircle,
        unselectedIcon = Icons.Outlined.AccountCircle,
        testTag = "nav_fb_web"
    ),
    NavDestinationItem(
        route = ROUTE_RULES,
        labelRes = R.string.nav_rules,
        selectedIcon = Icons.AutoMirrored.Filled.Rule,
        unselectedIcon = Icons.AutoMirrored.Outlined.Rule,
        testTag = "nav_rules"
    ),
    NavDestinationItem(
        route = ROUTE_LOGS,
        labelRes = R.string.nav_logs,
        selectedIcon = Icons.Filled.History,
        unselectedIcon = Icons.Outlined.History,
        testTag = "nav_logs"
    ),
    NavDestinationItem(
        route = ROUTE_SETUP,
        labelRes = R.string.nav_setup,
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_setup"
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MsgAutoReplyTheme {
                MsgAutoReplyApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MsgAutoReplyApp(
    viewModel: MainViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_DASHBOARD
    val snackbarHostState = remember { SnackbarHostState() }

    val isAnyChannelReady =
        (uiState.settings.pageApiEnabled && uiState.settings.hasPageCredentials) ||
            uiState.systemState.isNotificationAccessGranted

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSystemStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    val navigateTo: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                    },
                    actions = {
                        TopStatusBadge(
                            uiState = uiState,
                            isAnyChannelReady = isAnyChannelReady
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        navItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = {
                                    NavTabIcon(
                                        item = item,
                                        selected = selected,
                                        showSetupBadge = item.route == ROUTE_SETUP && !isAnyChannelReady
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        navItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = {
                                    NavTabIcon(
                                        item = item,
                                        selected = selected,
                                        showSetupBadge = item.route == ROUTE_SETUP && !isAnyChannelReady
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_DASHBOARD,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = if (currentRoute == ROUTE_FB_WEB) 900.dp else 720.dp)
                    ) {
                        composable(ROUTE_DASHBOARD) {
                            DashboardScreen(
                                uiState = uiState,
                                onToggleAutoReply = viewModel::setAutoReplyEnabled,
                                onSaveDefaultReply = viewModel::saveDefaultReplyMessage,
                                onSaveAccountLabel = viewModel::saveFacebookAccountLabel,
                                onToggleMessenger = viewModel::setMonitorMessenger,
                                onToggleMessengerLite = viewModel::setMonitorMessengerLite,
                                onToggleFacebookApp = viewModel::setMonitorFacebookApp,
                                onToggleIgnoreGroups = viewModel::setIgnoreGroupChats,
                                onSelectCooldown = viewModel::setCooldownMinutes,
                                onOpenInAppFacebook = { navigateTo(ROUTE_FB_WEB) },
                                onOpenInstalledFacebookApp = viewModel::openInstalledFacebookApp,
                                onNavigateToSetup = { navigateTo(ROUTE_SETUP) },
                                onSendTestSimulation = viewModel::triggerTestSimulation,
                                onPermissionUpdated = viewModel::refreshSystemStatus
                            )
                        }
                        composable(ROUTE_FB_WEB) {
                            FacebookWebScreen(
                                isLoggedInInApp = uiState.systemState.isInAppFbLoggedIn,
                                onSessionChanged = viewModel::refreshSystemStatus,
                                onNavigateToSetup = { navigateTo(ROUTE_SETUP) }
                            )
                        }
                        composable(ROUTE_RULES) {
                            RulesScreen(
                                rules = uiState.rules,
                                onAddRule = viewModel::addKeywordRule,
                                onToggleRule = viewModel::toggleRuleEnabled,
                                onDeleteRule = viewModel::deleteRule
                            )
                        }
                        composable(ROUTE_LOGS) {
                            LogsScreen(
                                logs = uiState.logs,
                                totalSentCount = uiState.totalSentCount,
                                todaySentCount = uiState.todaySentCount,
                                onClearLogs = viewModel::clearAllLogs
                            )
                        }
                        composable(ROUTE_SETUP) {
                            SetupScreen(
                                settings = uiState.settings,
                                systemState = uiState.systemState,
                                isVerifyingPage = uiState.isVerifyingPage,
                                onConnectPage = viewModel::connectFacebookPage,
                                onTogglePageApiMode = viewModel::togglePageApiMode,
                                onDisconnectPage = viewModel::disconnectFacebookPage,
                                onOpenInAppFacebook = { navigateTo(ROUTE_FB_WEB) },
                                onPermissionUpdated = viewModel::refreshSystemStatus,
                                onOpenSpecificApp = viewModel::openSpecificApp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NavTabIcon(
    item: NavDestinationItem,
    selected: Boolean,
    showSetupBadge: Boolean
) {
    val icon = if (selected) item.selectedIcon else item.unselectedIcon
    if (showSetupBadge) {
        BadgedBox(badge = { Badge() }) {
            Icon(
                imageVector = icon,
                contentDescription = stringResource(item.labelRes)
            )
        }
    } else {
        Icon(
            imageVector = icon,
            contentDescription = stringResource(item.labelRes)
        )
    }
}

@Composable
private fun TopStatusBadge(
    uiState: MainUiState,
    isAnyChannelReady: Boolean
) {
    val isLive = uiState.settings.isAutoReplyEnabled && isAnyChannelReady

    val (bg, fg, label) = when {
        !isAnyChannelReady -> Triple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            "SETUP NEEDED"
        )
        isLive -> Triple(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            "LIVE"
        )
        else -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            "PAUSED"
        )
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        modifier = Modifier
            .padding(end = 12.dp)
            .testTag("top_status_badge")
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}
