package id.devspec.app.ui.navigation

import android.net.Uri
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import id.devspec.app.BuildConfig
import id.devspec.app.data.util.AppUpdateInfo
import id.devspec.app.data.util.ThemePreferences
import id.devspec.app.data.util.UpdateChecker
import id.devspec.app.ui.components.UpdatePopupDialog
import id.devspec.app.ui.screens.AppDetailScreen
import id.devspec.app.ui.screens.AppsScreen
import id.devspec.app.ui.screens.BatteryMonitorScreen
import id.devspec.app.ui.screens.BatteryScreen
import id.devspec.app.ui.screens.BenchmarksScreen
import id.devspec.app.ui.screens.CameraScreen
import id.devspec.app.ui.screens.DashboardScreen
import id.devspec.app.ui.screens.HardwareScreen
import id.devspec.app.ui.screens.MoreMenuScreen
import id.devspec.app.ui.screens.NetworkScreen
import id.devspec.app.ui.screens.SensorsScreen
import id.devspec.app.ui.screens.SystemScreen
import id.devspec.app.ui.screens.TestsScreen
import id.devspec.app.ui.screens.ToolsScreen
import id.devspec.app.ui.viewmodel.DeviceViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class DevSpecRoute(
    val route: String,
    val title: String,
    val icon: ImageVector? = null,
    val outlinedIcon: ImageVector? = null
) {
    DASHBOARD("dashboard", "Dashboard", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    HARDWARE("hardware", "Hardware", Icons.Filled.Memory, Icons.Outlined.Memory),
    SYSTEM("system", "System", Icons.Filled.PhoneAndroid, Icons.Outlined.PhoneAndroid),
    BATTERY("battery", "Battery", Icons.Filled.BatteryChargingFull, Icons.Outlined.BatteryChargingFull),
    BATTERY_MONITOR("battery_monitor", "Battery monitor"),
    MORE("more", "More", Icons.Filled.GridView, Icons.Outlined.GridView),
    NETWORK("network", "Network"),
    CAMERA("camera", "Camera"),
    SENSORS("sensors", "Sensors"),
    APPS("apps", "Apps"),
    BENCHMARKS("benchmarks", "Benchmarks"),
    TESTS("tests", "Hardware Tests"),
    TOOLS("tools", "Tools")
}

private val bottomTabs = listOf(
    DevSpecRoute.DASHBOARD,
    DevSpecRoute.HARDWARE,
    DevSpecRoute.SYSTEM,
    DevSpecRoute.BATTERY,
    DevSpecRoute.MORE
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DevSpecNavHost(
    viewModel: DeviceViewModel,
    themePreferences: ThemePreferences
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: DevSpecRoute.DASHBOARD.route
    val isAppDetail = currentRoute.startsWith("app_detail/")
    val currentScreen = DevSpecRoute.entries.firstOrNull { it.route == currentRoute } ?: DevSpecRoute.DASHBOARD
    val isTopLevel = currentScreen in bottomTabs && !isAppDetail

    var availableUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
    var updateDismissed by remember { mutableStateOf(false) }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var hideTopBarForDetail by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun checkForOtaUpdate(manual: Boolean) {
        if (isCheckingUpdate) return
        scope.launch {
            if (manual) isCheckingUpdate = true
            val result = withContext(Dispatchers.IO) {
                UpdateChecker.checkLatestRelease(
                    currentVersion = BuildConfig.VERSION_NAME,
                    supportedAbis = Build.SUPPORTED_ABIS.toList()
                )
            }
            if (manual) isCheckingUpdate = false
            result.onSuccess { info ->
                if (info.isUpdateAvailable) {
                    availableUpdate = info
                    updateDismissed = false
                }
            }.onFailure {
                if (manual) {
                    snackbarHostState.showSnackbar("Gagal memeriksa update OTA")
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        checkForOtaUpdate(manual = false)
    }

    val pendingUpdate = availableUpdate
    if (pendingUpdate != null && !updateDismissed) {
        UpdatePopupDialog(
            updateInfo = pendingUpdate,
            onDismiss = { updateDismissed = true }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = if (isTopLevel) 84.dp else 0.dp)
            )
        },
        topBar = {
            if (!isAppDetail && !hideTopBarForDetail) {
                TopAppBar(
                    title = {
                        Text(
                            text = if (currentScreen == DevSpecRoute.DASHBOARD) "DevSpec" else currentScreen.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    navigationIcon = {
                        if (!isTopLevel) {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    )
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
        ) {
            NavHost(
                navController = navController,
                startDestination = DevSpecRoute.DASHBOARD.route,
                modifier = Modifier.fillMaxSize(),
            enterTransition = {
                fadeIn(animationSpec = tween(200)) +
                    slideInHorizontally(animationSpec = tween(220)) { it / 20 }
            },
            exitTransition = {
                fadeOut(animationSpec = tween(140))
            },
            popEnterTransition = {
                fadeIn(animationSpec = tween(180))
            },
            popExitTransition = {
                fadeOut(animationSpec = tween(160)) +
                    slideOutHorizontally(animationSpec = tween(200)) { it / 20 }
            }
        ) {
            composable(DevSpecRoute.DASHBOARD.route) {
                DashboardScreen(
                    viewModel = viewModel,
                    isRefreshing = isCheckingUpdate,
                    onRefresh = {
                        viewModel.refreshStaticInfo()
                        checkForOtaUpdate(manual = true)
                    }
                )
            }
            composable(DevSpecRoute.HARDWARE.route) { HardwareScreen(viewModel) }
            composable(DevSpecRoute.SYSTEM.route) { SystemScreen(viewModel) }
            composable(DevSpecRoute.BATTERY.route) {
                BatteryScreen(
                    viewModel = viewModel,
                    onOpenMonitor = { navController.navigate(DevSpecRoute.BATTERY_MONITOR.route) }
                )
            }
            composable(DevSpecRoute.BATTERY_MONITOR.route) {
                BatteryMonitorScreen(viewModel = viewModel)
            }
            composable(DevSpecRoute.MORE.route) {
                MoreMenuScreen(
                    themePreferences = themePreferences,
                    onNavigate = { route -> navController.navigate(route.route) }
                )
            }
            composable(DevSpecRoute.NETWORK.route) { NetworkScreen(viewModel) }
            composable(DevSpecRoute.CAMERA.route) { CameraScreen(viewModel) }
            composable(DevSpecRoute.SENSORS.route) {
                SensorsScreen(
                    viewModel = viewModel,
                    onDetailVisibleChange = { hideTopBarForDetail = it }
                )
            }
            composable(DevSpecRoute.APPS.route) {
                AppsScreen(
                    viewModel = viewModel,
                    onOpenAppDetail = { pkg ->
                        navController.navigate("app_detail/${Uri.encode(pkg)}")
                    }
                )
            }
            composable(
                route = "app_detail/{pkg}",
                arguments = listOf(navArgument("pkg") { type = NavType.StringType })
            ) { entry ->
                val pkg = entry.arguments?.getString("pkg")?.let { Uri.decode(it) }.orEmpty()
                AppDetailScreen(
                    packageName = pkg,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(DevSpecRoute.BENCHMARKS.route) { BenchmarksScreen(viewModel) }
            composable(DevSpecRoute.TESTS.route) { TestsScreen(viewModel) }
            composable(DevSpecRoute.TOOLS.route) { ToolsScreen(viewModel) }
        }

            if (isTopLevel) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                ) {
                    FloatingDockNavBar(
                        tabs = bottomTabs,
                        currentRoute = currentRoute,
                        onSelect = { tab ->
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingDockNavBar(
    tabs: List<DevSpecRoute>,
    currentRoute: String,
    onSelect: (DevSpecRoute) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val bgFade = MaterialTheme.colorScheme.background

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        bgFade.copy(alpha = 0.72f),
                        bgFade
                    )
                )
            )
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(30.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp,
            tonalElevation = 1.dp,
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { tab ->
                    val selected = currentRoute == tab.route
                    val pillColor by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            Color.Transparent
                        },
                        animationSpec = tween(220),
                        label = "dock_pill_bg_${tab.route}"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = tween(200),
                        label = "dock_pill_fg_${tab.route}"
                    )
                    val iconVector = if (selected) tab.icon else (tab.outlinedIcon ?: tab.icon)

                    Row(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(pillColor)
                            .clickable(
                                role = Role.Tab,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                if (!selected) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onSelect(tab)
                            }
                            .animateContentSize(
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                            .padding(horizontal = if (selected) 16.dp else 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (iconVector != null) {
                            Icon(
                                imageVector = iconVector,
                                contentDescription = tab.title,
                                tint = contentColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        AnimatedVisibility(
                            visible = selected,
                            enter = expandHorizontally(
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                            ) + fadeIn(animationSpec = tween(180)),
                            exit = shrinkHorizontally(
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                            ) + fadeOut(animationSpec = tween(120))
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = tab.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = contentColor,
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
}
