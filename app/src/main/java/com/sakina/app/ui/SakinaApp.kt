package com.sakina.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

private sealed class Screen(val route: String, val label: String) {
    data object Home : Screen("home", "Today")
    data object History : Screen("history", "History")
    data object Friend : Screen("friend", "Friend")
    data object Settings : Screen("settings", "Settings")
}

@Composable
fun SakinaRoot(
    viewModel: SakinaViewModel,
    onRequestLocation: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val navController = rememberNavController()
    val items = listOf(Screen.Home, Screen.History, Screen.Friend, Screen.Settings)

    Scaffold(
        bottomBar = {
            NavigationBar {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination
                items.forEach { screen ->
                    val selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(screen.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = when (screen) {
                                    Screen.Home -> Icons.Rounded.Spa
                                    Screen.History -> Icons.Rounded.History
                                    Screen.Friend -> Icons.Rounded.Group
                                    Screen.Settings -> Icons.Rounded.Settings
                                },
                                contentDescription = screen.label
                            )
                        },
                        label = { Text(screen.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Home.route) {
                HomeScreen(state = state, onToggle = viewModel::togglePrayer)
            }
            composable(Screen.History.route) {
                HistoryScreen(state = state)
            }
            composable(Screen.Friend.route) {
                FriendScreen(
                    state = state,
                    onCreateCode = viewModel::createFriendPair,
                    onJoinCode = viewModel::joinFriendPair,
                    onDisconnect = viewModel::disconnectFriend
                )
            }
            composable(Screen.Settings.route) {
                SettingsScreen(
                    state = state,
                    onNameChange = viewModel::setDisplayName,
                    onMethodChange = viewModel::setMethod,
                    onNotificationsChange = viewModel::setNotificationsEnabled,
                    onRequestLocation = {
                        viewModel.setUseCurrentLocation(true)
                        onRequestLocation()
                    },
                    onResetLocation = viewModel::resetLocationToCairo,
                    onTestNotification = viewModel::sendTestNotification
                )
            }
        }
    }
}
