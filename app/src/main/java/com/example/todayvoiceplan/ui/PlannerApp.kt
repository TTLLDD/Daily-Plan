package com.example.todayvoiceplan.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.todayvoiceplan.data.PlanRepository

private enum class Destination(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    TODAY("today", "今日", Icons.Outlined.Today),
    VOICE("voice", "语音", Icons.Outlined.Mic),
    DAILY("daily", "每日", Icons.Outlined.Checklist),
    WEEKLY("weekly", "周计划", Icons.Outlined.CalendarMonth),
    HISTORY("history", "历史", Icons.Outlined.History),
}

@Composable
fun PlannerApp(repository: PlanRepository) {
    val navController = rememberNavController()
    val factory = PlanViewModelFactory(repository)
    val backStack by navController.currentBackStackEntryAsState()
    val activeRoute = backStack?.destination?.route

    Scaffold(
        bottomBar = {
            NavigationBar {
                Destination.entries.forEach { destination ->
                    NavigationBarItem(
                        selected = activeRoute == destination.route,
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(destination.icon, contentDescription = destination.label) },
                        label = { Text(destination.label) },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Destination.TODAY.route,
            modifier = Modifier,
        ) {
            composable(Destination.TODAY.route) {
                TodayScreen(
                    viewModel = viewModel(factory = factory),
                    contentPadding = padding,
                )
            }
            composable(Destination.VOICE.route) {
                VoiceScreen(
                    viewModel = viewModel(factory = factory),
                    contentPadding = padding,
                )
            }
            composable(Destination.DAILY.route) {
                DailyScreen(
                    viewModel = viewModel(factory = factory),
                    contentPadding = padding,
                )
            }
            composable(Destination.WEEKLY.route) {
                WeeklyScreen(
                    viewModel = viewModel(factory = factory),
                    contentPadding = padding,
                )
            }
            composable(Destination.HISTORY.route) {
                HistoryScreen(
                    viewModel = viewModel(factory = factory),
                    contentPadding = padding,
                )
            }
        }
    }
}
