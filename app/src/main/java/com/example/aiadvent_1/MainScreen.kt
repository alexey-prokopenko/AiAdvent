package com.example.aiadvent_1

import android.app.Application
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.aiadvent_1.chat.ChatHistoryDatabase
import com.example.aiadvent_1.profile.UserProfileRepository
import com.example.aiadvent_1.ui.screens.ChatTab
import com.example.aiadvent_1.ui.screens.DocumentsTab
import com.example.aiadvent_1.ui.screens.SettingsTab
import com.example.aiadvent_1.viewmodels.UnifiedViewModel

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Chat : Screen("chat", "Чат", Icons.Default.Chat)
    object Documents : Screen("documents", "Документы", Icons.Default.Description)
    object Settings : Screen("settings", "Настройки", Icons.Default.Settings)
}

val bottomNavItems = listOf(
    Screen.Chat,
    Screen.Documents,
    Screen.Settings
)

@Composable
fun MainScreen() {
    val navController = rememberNavController()
    val context = LocalContext.current
    
    // Create a single shared ViewModel for all tabs
    val viewModel: UnifiedViewModel = viewModel(
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                val database = ChatHistoryDatabase.getDatabase(context)
                val userProfileRepo = UserProfileRepository(context)
                return UnifiedViewModel(context, database.chatHistoryDao(), userProfileRepo) as T
            }
        }
    )
    
    Scaffold(
        bottomBar = {
            BottomNavigationBar(navController)
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Chat.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Chat.route) {
                ChatTab(viewModel = viewModel)
            }
            composable(Screen.Documents.route) {
                DocumentsTab()
            }
            composable(Screen.Settings.route) {
                SettingsTab(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun BottomNavigationBar(navController: NavHostController) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    
    NavigationBar {
        bottomNavItems.forEach { screen ->
            NavigationBarItem(
                icon = { Icon(screen.icon, contentDescription = screen.title) },
                label = { Text(screen.title) },
                selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                onClick = {
                    navController.navigate(screen.route) {
                        // Pop up to the start destination of the graph to
                        // avoid building up a large stack of destinations
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        // Avoid multiple copies of the same destination when
                        // reselecting the same item
                        launchSingleTop = true
                        // Restore state when reselecting a previously selected item
                        restoreState = true
                    }
                }
            )
        }
    }
}

// Import actual tabs from ui.screens package
