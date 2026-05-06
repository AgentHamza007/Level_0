package com.example.thunder

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary      = Color(0xFFBC13FE),
                    background   = Color(0xFF121212),
                    surface      = Color(0xFF1E1E1E),
                    onBackground = Color.White,
                    onSurface    = Color.White
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    val app = application as TaskApplication

                    val habitViewModel: HabitViewModel = viewModel(
                        factory = HabitViewModelFactory(
                            app.database.habitDao(),
                            app.database.periodSnapshotDao(),
                            app.database.categoryDao()
                        )
                    )
                    val taskViewModel: TaskViewModel = viewModel(
                        factory = TaskViewModelFactory(app.database.taskDao())
                    )

                    MainScreen(habitViewModel, taskViewModel)
                }
            }
        }
    }
}

@Composable
fun MainScreen(habitViewModel: HabitViewModel, taskViewModel: TaskViewModel) {
    val navController = rememberNavController()

    val tabs = listOf(
        Triple("Habits",  Icons.Default.GridOn,    "Habits"),
        Triple("Manage",  Icons.Default.Edit,       "Manage"),
        Triple("Stats",   Icons.Default.Timeline,   "Stats"),
        Triple("Weekly",  Icons.Default.DateRange,  "Weekly"),
        Triple("Reports", Icons.Default.Assessment, "Reports")
    )

    Scaffold(
        bottomBar = {
            NavigationBar {
                val entry        by navController.currentBackStackEntryAsState()
                val currentRoute = entry?.destination?.route

                tabs.forEach { (route, icon, label) ->
                    NavigationBarItem(
                        icon = {
                            Icon(
                                imageVector        = icon,
                                contentDescription = label,
                                tint               = if (currentRoute == route) Color(0xFFBC13FE) else Color.Gray
                            )
                        },
                        label           = null,
                        alwaysShowLabel = false,
                        selected        = currentRoute == route,
                        onClick         = {
                            navController.navigate(route) {
                                popUpTo(navController.graph.startDestinationId)
                                launchSingleTop = true
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController    = navController,
            startDestination = "Habits",
            modifier         = Modifier.padding(innerPadding)
        ) {
            composable("Habits")  { HabitTableScreen(habitViewModel) }
            composable("Manage")  { ManageHabitsScreen(habitViewModel) }
            composable("Stats")   { StatsScreen(habitViewModel) }
            composable("Weekly")  { WeeklySummaryScreen(habitViewModel) }
            composable("Reports") { ReportsScreen(habitViewModel) }
        }
    }
}
