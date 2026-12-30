package id.yourspec.app.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import id.yourspec.app.BuildConfig
import id.yourspec.app.data.util.AppUpdateInfo
import id.yourspec.app.data.util.ThemePreferences
import id.yourspec.app.data.util.UpdateChecker
import id.yourspec.app.ui.components.UpdatePopupDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import id.yourspec.app.ui.screens.AppDetailScreen
import id.yourspec.app.ui.screens.AppsScreen
import id.yourspec.app.ui.screens.BatteryMonitorScreen
import id.yourspec.app.ui.screens.BatteryScreen
import id.yourspec.app.ui.screens.BenchmarksScreen
import id.yourspec.app.ui.screens.CameraScreen
import id.yourspec.app.ui.screens.DashboardScreen
import id.yourspec.app.ui.screens.HardwareScreen
import id.yourspec.app.ui.screens.MoreMenuScreen
import id.yourspec.app.ui.screens.NetworkScreen
import id.yourspec.app.ui.screens.SensorsScreen
import id.yourspec.app.ui.screens.SystemScreen
import id.yourspec.app.ui.screens.TestsScreen
import id.yourspec.app.ui.screens.ToolsScreen
import id.yourspec.app.ui.viewmodel.DeviceViewModel

enum class YourSpecRoute(val route: String, val title: String, val icon: ImageVector? = null) {
    DASHBOARD("dashboard", "Dashboard", Icons.Default.Dashboard),
    HARDWARE("hardware", "Hardware", Icons.Default.Memory),
    SYSTEM("system", "System", Icons.Default.PhoneAndroid),
    BATTERY("battery", "Battery", Icons.Default.BatteryChargingFull),
    BATTERY_MONITOR("battery_monitor", "Battery monitor"),
    MORE("more", "More", Icons.Default.GridView),
    NETWORK("network", "Network"),
    CAMERA("camera", "Camera"),
    SENSORS("sensors", "Sensors"),
    APPS("apps", "Apps"),
    BENCHMARKS("benchmarks", "Benchmarks"),
    TESTS("tests", "Hardware Tests"),
    TOOLS("tools", "Tools")
}

private val bottomTabs = listOf(
    YourSpecRoute.DASHBOARD,
    YourSpecRoute.HARDWARE,
    YourSpecRoute.SYSTEM,
    YourSpecRoute.BATTERY,
    YourSpecRoute.MORE
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YourSpecNavHost(
    viewModel: DeviceViewModel,
    themePreferences: ThemePreferences
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: YourSpecRoute.DASHBOARD.route
    val isAppDetail = currentRoute.startsWith("app_detail/")
    val currentScreen = YourSpecRoute.entries.firstOrNull { it.route == currentRoute } ?: YourSpecRoute.DASHBOARD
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
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (!isAppDetail && !hideTopBarForDetail) {
                TopAppBar(
                    title = {
                        Text(
                            text = if (currentScreen == YourSpecRoute.DASHBOARD) "Your spec" else currentScreen.title,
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
        },
        bottomBar = {
            if (isTopLevel) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    bottomTabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                tab.icon?.let { Icon(it, contentDescription = tab.title) }
                            },
                            label = { Text(tab.title, maxLines = 1) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = YourSpecRoute.DASHBOARD.route,
            modifier = Modifier.padding(innerPadding),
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
            composable(YourSpecRoute.DASHBOARD.route) {
                DashboardScreen(
                    viewModel = viewModel,
                    isRefreshing = isCheckingUpdate,
                    onRefresh = {
                        viewModel.refreshStaticInfo()
                        checkForOtaUpdate(manual = true)
                    }
                )
            }
            composable(YourSpecRoute.HARDWARE.route) { HardwareScreen(viewModel) }
            composable(YourSpecRoute.SYSTEM.route) { SystemScreen(viewModel) }
            composable(YourSpecRoute.BATTERY.route) {
                BatteryScreen(
                    viewModel = viewModel,
                    onOpenMonitor = { navController.navigate(YourSpecRoute.BATTERY_MONITOR.route) }
                )
            }
            composable(YourSpecRoute.BATTERY_MONITOR.route) {
                BatteryMonitorScreen(viewModel = viewModel)
            }
            composable(YourSpecRoute.MORE.route) {
                MoreMenuScreen(
                    themePreferences = themePreferences,
                    onNavigate = { route -> navController.navigate(route.route) }
                )
            }
            composable(YourSpecRoute.NETWORK.route) { NetworkScreen(viewModel) }
            composable(YourSpecRoute.CAMERA.route) { CameraScreen(viewModel) }
            composable(YourSpecRoute.SENSORS.route) {
                SensorsScreen(
                    viewModel = viewModel,
                    onDetailVisibleChange = { hideTopBarForDetail = it }
                )
            }
            composable(YourSpecRoute.APPS.route) {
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
            composable(YourSpecRoute.BENCHMARKS.route) { BenchmarksScreen(viewModel) }
            composable(YourSpecRoute.TESTS.route) { TestsScreen(viewModel) }
            composable(YourSpecRoute.TOOLS.route) { ToolsScreen(viewModel) }
        }
    }
}
