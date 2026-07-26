package com.example.lightapp

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.work.*
import com.example.lightapp.presentation.NewsDetailScreen
import com.example.lightapp.presentation.NewsListScreen
import com.example.lightapp.presentation.NewsViewModel
import com.example.lightapp.ui.theme.LightAppTheme
import dagger.hilt.android.AndroidEntryPoint
import java.util.concurrent.TimeUnit

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    companion object {
        private const val PREFS_NAME = "app_prefs"
        private const val KEY_DARK_THEME = "dark_theme"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }

        val syncRequest = PeriodicWorkRequestBuilder<NewsSyncWorker>(1, TimeUnit.HOURS)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "news_sync",
            ExistingPeriodicWorkPolicy.KEEP,
            syncRequest
        )

        val prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        val savedDarkTheme = prefs.getBoolean(KEY_DARK_THEME, false)

        setContent {
            var isDarkTheme by remember { mutableStateOf(savedDarkTheme) }
            val toggleTheme: () -> Unit = {
                isDarkTheme = !isDarkTheme
                prefs.edit().putBoolean(KEY_DARK_THEME, isDarkTheme).apply()
            }

            val viewModel: NewsViewModel = hiltViewModel()

            LightAppTheme(darkTheme = isDarkTheme) {
                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route

                val tabs = listOf("news", "favorites")

                Scaffold(
                    bottomBar = {
                        NavigationBar {
                            tabs.forEach { route ->
                                val selected = currentRoute == route
                                NavigationBarItem(
                                    icon = {
                                        Icon(
                                            imageVector = if (route == "news") Icons.Filled.Home else Icons.Filled.Favorite,
                                            contentDescription = null
                                        )
                                    },
                                    label = { Text(if (route == "news") "Новости" else "Избранное") },
                                    selected = selected,
                                    onClick = {
                                        if (route != currentRoute) {
                                            navController.navigate(route) {
                                                popUpTo("news") { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = "news",
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        composable("news") {
                            NewsListScreen(
                                viewModel = viewModel,
                                showFavoritesOnly = false,
                                onNewsClick = { news ->
                                    navController.navigate("detail/${news.id}")
                                },
                                isDarkTheme = isDarkTheme,
                                onToggleTheme = toggleTheme
                            )
                        }
                        composable("favorites") {
                            NewsListScreen(
                                viewModel = viewModel,
                                showFavoritesOnly = true,
                                onNewsClick = { news ->
                                    navController.navigate("detail/${news.id}")
                                },
                                isDarkTheme = isDarkTheme,
                                onToggleTheme = toggleTheme
                            )
                        }
                        composable(
                            "detail/{newsId}",
                            arguments = listOf(navArgument("newsId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val newsId = backStackEntry.arguments?.getString("newsId") ?: return@composable
                            val news = viewModel.getNewsById(newsId)
                            if (news != null) {
                                NewsDetailScreen(
                                    news = news,
                                    onBack = { navController.popBackStack() },
                                    viewModel = viewModel
                                )
                            } else {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text("Новость не найдена")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}