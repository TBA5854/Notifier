package com.tba5854.notifier

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.tba5854.notifier.ui.nav.AppNavHost
import com.tba5854.notifier.ui.nav.Screen
import com.tba5854.notifier.ui.pages.onboarding.OnboardingPage
import com.tba5854.notifier.ui.theme.NotifierTheme
import com.tba5854.notifier.utils.RedisPrefs
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var prefs: RedisPrefs

    private val notifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        enableEdgeToEdge()
        setContent {
            NotifierTheme {
                val savedUrl by prefs.redisUrl.collectAsState(initial = "LOADING")
                when {
                    savedUrl == "LOADING" -> { }
                    savedUrl == null      -> OnboardingPage(onComplete = { })
                    else                  -> NotifierMainContent()
                }
            }
        }
    }
}

@Composable
fun NotifierMainContent() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val bottomNavScreens = listOf(
        NavItem(Screen.Ongoing.route,  "Ongoing",  Icons.Default.PlayArrow),
        NavItem(Screen.History.route,  "History",  Icons.Default.DateRange),
        NavItem(Screen.Settings.route, "Settings", Icons.Default.Settings),
        // NavItem(Screen.Demo.route,     "Demo",     Icons.Default.Star),
    )

    val showBottomNav = currentRoute in bottomNavScreens.map { it.route }

    NavigationSuiteScaffold(
        navigationSuiteItems = {
            if (showBottomNav) {
                bottomNavScreens.forEach { item ->
                    item(
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label) },
                        selected = currentRoute == item.route,
                        onClick = {
                            navController.navigate(item.route) {
                                popUpTo(Screen.Ongoing.route) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    ) {
        AppNavHost(navController = navController)
    }
}

data class NavItem(val route: String, val label: String, val icon: ImageVector)
