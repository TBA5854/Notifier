package com.tba5854.notifier.ui.nav

import androidx.compose.runtime.Composable
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.tba5854.notifier.ui.pages.demo.DemoPage
import com.tba5854.notifier.ui.pages.detail.DetailPage
import com.tba5854.notifier.ui.pages.history.HistoryPage
import com.tba5854.notifier.ui.pages.ongoing.OngoingPage
import com.tba5854.notifier.ui.pages.settings.SettingsPage

sealed class Screen(val route: String) {
    object Ongoing  : Screen("ongoing")
    object History  : Screen("history")
    object Settings : Screen("settings")
    object Demo     : Screen("demo")
    object Detail   : Screen("detail/{jobId}") {
        fun route(jobId: String) = "detail/$jobId"
    }
}

@Composable
fun AppNavHost(navController: NavHostController) {
    NavHost(navController = navController, startDestination = Screen.Ongoing.route) {
        composable(Screen.Ongoing.route) {
            OngoingPage(
                viewModel = hiltViewModel(),
                onJobClick = { jobId -> navController.navigate(Screen.Detail.route(jobId)) }
            )
        }
        composable(Screen.History.route) {
            HistoryPage(
                viewModel = hiltViewModel(),
                onJobClick = { jobId -> navController.navigate(Screen.Detail.route(jobId)) }
            )
        }
        composable(Screen.Settings.route) {
            SettingsPage(viewModel = hiltViewModel())
        }
        composable(Screen.Demo.route) {
            DemoPage()
        }
        composable(Screen.Detail.route) { backStackEntry ->
            val jobId = backStackEntry.arguments?.getString("jobId") ?: return@composable
            DetailPage(
                jobId = jobId,
                viewModel = hiltViewModel(),
                onBack = { navController.popBackStack() }
            )
        }
    }
}
