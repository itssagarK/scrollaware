package com.sagar.scrollaware

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.sagar.scrollaware.data.AnalyticsRepository
import com.sagar.scrollaware.data.UsageRepository
import com.sagar.scrollaware.data.local.ScrollAwareDatabase
import com.sagar.scrollaware.monitoring.MonitorState
import com.sagar.scrollaware.ui.screens.AnalyticsScreen
import com.sagar.scrollaware.ui.screens.DashboardScreen
import com.sagar.scrollaware.ui.screens.OnboardingScreen
import com.sagar.scrollaware.ui.screens.SettingsScreen
import com.sagar.scrollaware.ui.theme.ScrollAwareTheme
import com.sagar.scrollaware.ui.viewmodel.UsageViewModel
import android.content.Context

sealed class Screen(val route: String, val label: String, val icon: ImageVector) {
    object Dashboard : Screen("dashboard", "Dashboard", Icons.Default.Dashboard)
    object Analytics : Screen("analytics", "Analytics", Icons.Default.Analytics)
    object Settings : Screen("settings", "Settings", Icons.Default.Settings)
}

/**
 * The main entry point of the application.
 */
class MainActivity : ComponentActivity() {
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val sharedPrefs = getSharedPreferences("scrollaware_prefs", Context.MODE_PRIVATE)
        var onboardingShown by mutableStateOf(sharedPrefs.getBoolean("onboarding_shown", false))

        val database = ScrollAwareDatabase.getDatabase(applicationContext)
        val usageRepository = UsageRepository(applicationContext)
        val analyticsRepository = AnalyticsRepository(applicationContext, database.usageDao())
        val viewModel = UsageViewModel(usageRepository, analyticsRepository, applicationContext)
        
        enableEdgeToEdge()
        setContent {
            val uiState by viewModel.uiState.collectAsState()

            ScrollAwareTheme {
                if (!onboardingShown && !uiState.isAccessibilityEnabled) {
                    OnboardingScreen(onDismiss = {
                        sharedPrefs.edit().putBoolean("onboarding_shown", true).apply()
                        onboardingShown = true
                    })
                } else {
                    val context = LocalContext.current
                    val lifecycleOwner = LocalLifecycleOwner.current
                
                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { isGranted -> }

                LaunchedEffect(Unit) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        if (ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) != PackageManager.PERMISSION_GRANTED
                        ) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                }

                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            viewModel.checkPermission()
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

                val navController = rememberNavController()
                val screens = listOf(Screen.Dashboard, Screen.Analytics, Screen.Settings)

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        NavigationBar {
                            val navBackStackEntry by navController.currentBackStackEntryAsState()
                            val currentDestination = navBackStackEntry?.destination
                            screens.forEach { screen ->
                                NavigationBarItem(
                                    icon = { Icon(screen.icon, contentDescription = null) },
                                    label = { Text(screen.label) },
                                    selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                                    onClick = {
                                        navController.navigate(screen.route) {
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
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = Screen.Dashboard.route,
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        composable(Screen.Dashboard.route) {
                            DashboardScreen(viewModel)
                        }
                        composable(Screen.Analytics.route) {
                            AnalyticsScreen(viewModel)
                        }
                        composable(Screen.Settings.route) {
                            SettingsScreen(viewModel)
                        }
                    }
                    }
                }
            }
        }
    }
}
