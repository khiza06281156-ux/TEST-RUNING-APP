package com.example

import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.db.AppDatabase
import com.example.data.repository.RunningRepository
import com.example.ui.screens.ActiveRunScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.PostRunJournalScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.RunningViewModel
import com.example.ui.viewmodel.RunningViewModelFactory

class MainActivity : ComponentActivity() {

    // Permission request contract for GPS and Notifications on start
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        // No-op for now. Permissions might also be checked dynamically in screen composables
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Double check standard location and notify permissions
        requestDevicePermissions()

        // Instantiate single database, repository and factory
        val database = AppDatabase.getDatabase(applicationContext)
        val repository = RunningRepository(database.runDao())
        val factory = RunningViewModelFactory(repository)

        setContent {
            MyApplicationTheme {
                val navController = rememberNavController()
                val runningViewModel: RunningViewModel = viewModel(factory = factory)

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0) // Full bleed
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = "dashboard",
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        // 1. DYNAMIC WEEKLY PROGRESS LANDING (Dashboard)
                        composable("dashboard") {
                            DashboardScreen(
                                viewModel = runningViewModel,
                                onNavigateToActiveRun = {
                                    navController.navigate("active_run")
                                }
                            )
                        }

                        // 2. ACTIVE GPS TRACKING CONTROL (Active Pacer Race)
                        composable("active_run") {
                            ActiveRunScreen(
                                viewModel = runningViewModel,
                                onNavigateToJournal = {
                                    navController.navigate("post_run_journal") {
                                        // clear run from back history
                                        popUpTo("dashboard") { inclusive = false }
                                    }
                                }
                            )
                        }

                        // 3. POST-RUN FEEDBACK LOGGING (Mood and fatigue pain points)
                        composable("post_run_journal") {
                            PostRunJournalScreen(
                                viewModel = runningViewModel,
                                onNavigateBackToDashboard = {
                                    navController.popBackStack("dashboard", inclusive = false)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    private fun requestDevicePermissions() {
        val permissions = mutableListOf(
            android.Manifest.permission.ACCESS_FINE_LOCATION,
            android.Manifest.permission.ACCESS_COARSE_LOCATION
        )
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(android.Manifest.permission.POST_NOTIFICATIONS)
        }

        val missing = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (missing.isNotEmpty()) {
            requestPermissionLauncher.launch(missing.toTypedArray())
        }
    }
}
