package com.example.todoapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.navigation.compose.*
import com.example.todoapp.di.AppModule
import com.example.todoapp.ui.screens.*
import com.example.todoapp.ui.theme.TodoAppTheme
import com.example.todoapp.ui.viewmodel.AuthViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            // Initialize AppModule with application context FIRST
            AppModule.initialize(applicationContext)

            enableEdgeToEdge()
            setContent {
                TodoAppTheme {
                    AppNavigation()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val authViewModel = AppModule.createAuthViewModel()
    val currentUser by authViewModel.currentUser.collectAsState()

    NavHost(
        navController = navController,
        startDestination = if (currentUser != null) "main" else "login"
    ) {
        composable("login") {
            LoginScreen(
                onLoginSuccess = { navController.navigate("main") },
                onNavigateToRegister = { navController.navigate("register") },
                viewModel = authViewModel
            )
        }

        composable("register") {
            RegisterScreen(
                onRegisterSuccess = { navController.navigate("main") },
                onNavigateToLogin = { navController.navigate("login") },
                viewModel = authViewModel
            )
        }

        composable("main") {
            MainScreen(
                navController = navController,
                authViewModel = authViewModel
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    navController: NavHostController,
    authViewModel: AuthViewModel
) {
    val currentUser by authViewModel.currentUser.collectAsState()
    val navControllerInner = rememberNavController()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "My Tasks",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
                },
                actions = {
                    currentUser?.let { user ->
                        IconButton(onClick = {
                            // Quick profile access
                        }) {
                            // Avatar with first letter of name
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = user.fullName.firstOrNull()?.toString() ?: "?",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                val currentRoute = navControllerInner.currentBackStackEntryAsState().value?.destination?.route

                NavigationBarItem(
                    icon = {
                        Icon(
                            Icons.Default.Home,
                            contentDescription = "Home"
                        )
                    },
                    label = { Text("Home") },
                    selected = currentRoute == "home",
                    onClick = {
                        navControllerInner.navigate("home") {
                            popUpTo(navControllerInner.graph.startDestinationId)
                            launchSingleTop = true
                        }
                    }
                )

                NavigationBarItem(
                    icon = {
                        Icon(
                            Icons.Default.DateRange,
                            contentDescription = "Calendar"
                        )
                    },
                    label = { Text("Calendar") },
                    selected = currentRoute == "calendar",
                    onClick = {
                        navControllerInner.navigate("calendar") {
                            popUpTo(navControllerInner.graph.startDestinationId)
                            launchSingleTop = true
                        }
                    }
                )

                NavigationBarItem(
                    icon = {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Create"
                        )
                    },
                    label = { Text("Create") },
                    selected = false,
                    onClick = {
                        // Quick create TODO
                        navControllerInner.navigate("create") {
                            launchSingleTop = true
                        }
                    }
                )

                NavigationBarItem(
                    icon = {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = "Profile"
                        )
                    },
                    label = { Text("Profile") },
                    selected = currentRoute == "profile",
                    onClick = {
                        navControllerInner.navigate("profile") {
                            popUpTo(navControllerInner.graph.startDestinationId)
                            launchSingleTop = true
                        }
                    }
                )
            }
        }
    ) { paddingValues ->
        NavHost(
            navController = navControllerInner,
            startDestination = "home",
            modifier = Modifier.padding(paddingValues)
        ) {
            composable("home") {
                TodoScreen(
                    authViewModel = authViewModel,
                    onNavigateToProfile = {
                        navControllerInner.navigate("profile")
                    }
                )
            }

            composable("calendar") {
                // Placeholder for calendar screen
                CalendarScreen()
            }

            composable("create") {
                // Quick create screen
                QuickCreateScreen(
                    onNavigateBack = {
                        navControllerInner.popBackStack()
                    }
                )
            }

            composable("profile") {
                ProfileScreen(
                    onNavigateBack = { navControllerInner.popBackStack() },
                    onLogout = {
                        authViewModel.logout()
                        navController.navigate("login") {
                            popUpTo("main") { inclusive = true }
                        }
                    },
                    viewModel = authViewModel
                )
            }
        }
    }
}
