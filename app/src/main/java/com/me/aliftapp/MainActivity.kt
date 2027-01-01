package com.me.aliftapp

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.me.aliftapp.data.local.preferences.Theme
import com.me.aliftapp.data.repository.ExerciseRepository
import com.me.aliftapp.data.repository.UserRepository
import com.me.aliftapp.data.repository.WorkoutRepository
import com.me.aliftapp.ui.main.MainScreen
import com.me.aliftapp.ui.main.MainScreenViewModel
import com.me.aliftapp.ui.settings.SettingsScreen
import com.me.aliftapp.ui.settings.SettingsViewModel
import com.me.aliftapp.ui.theme.ALiftAppTheme
import com.me.aliftapp.ui.workout.ActiveWorkoutViewModel
import com.me.aliftapp.ui.workout.ExerciseSearchViewModel
import com.me.aliftapp.ui.workout.WorkoutScreen
import com.me.aliftapp.util.VibrationUtils

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val settingsStore = (application as ALiftApp).appSettingsStore
        val database = (application as ALiftApp).database
        val context = applicationContext

        setContent {
            val settingsViewModel: SettingsViewModel =
                viewModel(factory = SettingsViewModel.provideFactory(settingsStore))

            val settings by settingsViewModel.settingsState.collectAsStateWithLifecycle()

            val isDarkMode =
                when (settings.theme) {
                    Theme.LIGHT -> false
                    Theme.DARK -> true
                    Theme.SYSTEM -> isSystemInDarkTheme()
                }

            LaunchedEffect(isDarkMode) {
                val barStyle =
                    if (isDarkMode) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }

                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            }

            val workoutViewModel: ActiveWorkoutViewModel =
                viewModel(
                    factory =
                        object : ViewModelProvider.Factory {
                            @Suppress("UNCHECKED_CAST")
                            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                val repository =
                                    WorkoutRepository(
                                        database.sessionDao(),
                                        database.workoutSetDao(),
                                        database.userDao(),
                                    )
                                return ActiveWorkoutViewModel(repository, settingsStore) {
                                    VibrationUtils.vibrate(context)
                                }
                                    as T
                            }
                        }
                )

            val mainScreenViewModel: MainScreenViewModel =
                viewModel(
                    factory =
                        object : ViewModelProvider.Factory {
                            @Suppress("UNCHECKED_CAST")
                            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                val workoutRepository =
                                    WorkoutRepository(
                                        database.sessionDao(),
                                        database.workoutSetDao(),
                                        database.userDao(),
                                    )
                                val userRepository =
                                    UserRepository(database.userDao(), database.sessionDao())
                                return MainScreenViewModel(
                                    workoutRepository,
                                    userRepository,
                                    settingsStore,
                                )
                                    as T
                            }
                        }
                )

            val exerciseSearchViewModel: ExerciseSearchViewModel =
                viewModel(
                    factory =
                        object : ViewModelProvider.Factory {
                            @Suppress("UNCHECKED_CAST")
                            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                val repository = ExerciseRepository(database.exerciseDao())
                                return ExerciseSearchViewModel(repository) as T
                            }
                        }
                )

            ALiftAppTheme(darkTheme = isDarkMode) {
                val navController = rememberNavController()
                NavHost(
                    navController = navController,
                    startDestination = Routes.MAIN,
                    enterTransition = { EnterTransition.None },
                    exitTransition = { ExitTransition.None },
                    popEnterTransition = { EnterTransition.None },
                    popExitTransition = { ExitTransition.None },
                    modifier = Modifier.background(MaterialTheme.colorScheme.background),
                ) {
                    composable(Routes.MAIN) {
                        MainScreen(
                            mainScreenViewModel = mainScreenViewModel,
                            onOpenSettings = {
                                navController.navigate(Routes.SETTINGS) { launchSingleTop = true }
                            },
                            onOpenWorkout = {
                                navController.navigate(Routes.WORKOUT) { launchSingleTop = true }
                            },
                        )
                    }
                    composable(Routes.WORKOUT) {
                        WorkoutScreen(
                            workoutViewModel = workoutViewModel,
                            exerciseSearchViewModel = exerciseSearchViewModel,
                            onOpenSettings = {
                                navController.navigate(Routes.SETTINGS) { launchSingleTop = true }
                            },
                            onOpenMain = {
                                navController.navigate(Routes.MAIN) { launchSingleTop = true }
                            },
                        )
                    }
                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            viewModel = settingsViewModel,
                            onNavigateBack = { navController.popBackStack() },
                        )
                    }
                }
            }
        }
    }

    // Basically an ID for each menu, so Nav can handle the navigation between the different menus
    private object Routes {
        const val WORKOUT = "workout"
        const val SETTINGS = "settings"
        const val MAIN = "Main"
    }
}
