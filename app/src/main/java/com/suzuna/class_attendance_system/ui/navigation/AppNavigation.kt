package com.suzuna.class_attendance_system.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HowToVote
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.suzuna.class_attendance_system.R
import com.suzuna.class_attendance_system.ui.screen.classmanagement.ClassManagementScreen
import com.suzuna.class_attendance_system.ui.screen.rollcall.RollCallScreen
import com.suzuna.class_attendance_system.ui.screen.settings.SettingsScreen

data class BottomNavItem(
    @StringRes val labelRes: Int,
    val icon: ImageVector,
    val route: String
)

val bottomNavItems = listOf(
    BottomNavItem(R.string.nav_roll_call, Icons.Default.HowToVote, "roll_call"),
    BottomNavItem(R.string.nav_class_mgmt, Icons.Default.Group, "class_mgmt"),
    BottomNavItem(R.string.nav_settings, Icons.Default.Settings, "settings")
)

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    Scaffold(
        bottomBar = {
            NavigationBar {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination

                bottomNavItems.forEach { item ->
                    val selected = currentDestination?.hierarchy?.any {
                        it.route == item.route
                    } == true

                    NavigationBarItem(
                        icon = { Icon(item.icon, contentDescription = stringResource(item.labelRes)) },
                        label = { Text(stringResource(item.labelRes)) },
                        selected = selected,
                        onClick = {
                            navController.navigate(item.route) {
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
    ) { paddingValues ->
        NavHost(
            navController = navController,
            startDestination = "roll_call",
            modifier = Modifier.padding(paddingValues)
        ) {
            composable("roll_call") {
                RollCallScreen()
            }
            composable("class_mgmt") {
                ClassManagementScreen()
            }
            composable("settings") {
                SettingsScreen()
            }
        }
    }
}
