package com.tba5854.notifier

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.hilt.navigation.compose.hiltViewModel
import com.tba5854.notifier.ui.pages.history.HistoryPage
import com.tba5854.notifier.ui.pages.ongoing.OngoingPage
import com.tba5854.notifier.ui.pages.settings.SettingsPage
import com.tba5854.notifier.ui.theme.NotifierTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val notifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* granted or denied — proceed either way */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        enableEdgeToEdge()
        setContent {
            NotifierTheme {
                NotifierMainContent()
            }
        }
    }
}

@Composable
fun NotifierMainContent() {
    var currentDestination by rememberSaveable { mutableStateOf(AppDestinations.ONGOING) }

    NavigationSuiteScaffold(
        navigationSuiteItems = {
            AppDestinations.entries.forEach {
                item(
                    icon = { Icon(it.icon, contentDescription = it.label) },
                    label = { Text(it.label) },
                    selected = it == currentDestination,
                    onClick = { currentDestination = it }
                )
            }
        }
    ) {
        Scaffold(modifier = Modifier.fillMaxSize()) { _ ->
            when (currentDestination) {
                AppDestinations.ONGOING  -> OngoingPage(hiltViewModel())
                AppDestinations.HISTORY  -> HistoryPage(hiltViewModel())
                AppDestinations.SETTINGS -> SettingsPage()
            }
        }
    }
}

enum class AppDestinations(val label: String, val icon: ImageVector) {
    ONGOING("Ongoing", Icons.Default.PlayArrow),
    HISTORY("History", Icons.Default.DateRange),
    SETTINGS("Settings", Icons.Default.Settings),
}
