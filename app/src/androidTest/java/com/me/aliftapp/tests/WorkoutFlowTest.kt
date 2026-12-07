package com.me.aliftapp.tests

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.me.aliftapp.data.local.AppDatabase
import com.me.aliftapp.data.local.Exercise
import com.me.aliftapp.data.repository.ExerciseRepository
import com.me.aliftapp.data.repository.UserRepository
import com.me.aliftapp.data.repository.WorkoutRepository
import com.me.aliftapp.ui.main.MainScreen
import com.me.aliftapp.ui.main.MainScreenViewModel
import com.me.aliftapp.ui.workout.ActiveWorkoutViewModel
import com.me.aliftapp.ui.workout.ExerciseSearchViewModel
import com.me.aliftapp.ui.workout.WorkoutScreen
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WorkoutFlowTest {
    @get:Rule val compose = createComposeRule()
    @get:Rule val folder = TemporaryFolder()

    private lateinit var database: AppDatabase
    private lateinit var settings: SettingsFixture
    private lateinit var workouts: WorkoutRepository
    private lateinit var main: MainScreenViewModel
    private lateinit var workout: ActiveWorkoutViewModel
    private lateinit var search: ExerciseSearchViewModel

    @Before
    fun setup() {
        database =
            Room.inMemoryDatabaseBuilder(
                    ApplicationProvider.getApplicationContext(),
                    AppDatabase::class.java,
                )
                .build()
        settings = SettingsFixture(folder.root)
        workouts =
            WorkoutRepository(database.sessionDao(), database.workoutSetDao(), database.userDao())
        val users = UserRepository(database.userDao(), database.sessionDao())
        main = MainScreenViewModel(workouts, users, settings.store)
        workout = ActiveWorkoutViewModel(workouts, settings.store)
        search = ExerciseSearchViewModel(ExerciseRepository(database.exerciseDao()))
        runBlocking {
            database
                .exerciseDao()
                .insertAllExercises(listOf(Exercise("Bench Press", 2.5), Exercise("Squat", 5.0)))
        }
    }

    @After
    fun teardown() {
        compose.runOnIdle {
            main.viewModelScope.cancel()
            workout.viewModelScope.cancel()
            search.viewModelScope.cancel()
        }
        settings.close()
        database.close()
    }

    @Test
    fun startingLoggingAndFinishingAWorkoutUpdatesHistoryAndStats() {
        showScreens()
        compose.onNodeWithText("Start Empty Workout").performClick()
        compose.waitUntil(5_000) { workout.workoutState.value != null }

        compose.onNodeWithText("+ Add Exercise").performClick()
        awaitText("Bench Press")
        val searchField = compose.onNode(hasSetTextAction())
        searchField.performTextReplacement("no match")
        compose.waitUntil(5_000) { search.exerciseList.value.isEmpty() }
        compose.onNodeWithText("Bench Press").assertDoesNotExist()
        compose.onNodeWithContentDescription("Clear search").performClick()
        awaitText("Squat")
        searchField.performTextReplacement("bEnCh")
        compose.waitUntil(5_000) {
            search.exerciseList.value.map { it.exercise.exerciseName } == listOf("Bench Press")
        }
        compose.onNodeWithText("Squat").assertDoesNotExist()
        compose.onNodeWithText("Bench Press").performClick()

        awaitText("--- reps")
        compose.onNode(hasText("--- reps") and hasClickAction()).performClick()
        compose.waitUntil(5_000) {
            workout.workoutState.value?.workoutSets?.singleOrNull()?.isCompleted == true
        }
        compose.waitUntil(5_000) {
            compose
                .onAllNodes(hasText("Rest ", substring = true))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        compose.onNode(hasText("✓") and hasClickAction() and !hasText("--- reps")).performClick()

        compose.waitUntil(5_000) {
            main.userSessions.value == 1 &&
                main.userSets.value == 1 &&
                main.userUniqueExercises.value == 1 &&
                main.activeWorkout.value == null
        }
        compose.onNodeWithText("Start Empty Workout").assertIsDisplayed()
        compose.onNodeWithText("Total Workouts: 1").assertExists()
        compose.onNodeWithText("Total Unique Exercises: 1").assertExists()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("1 exercise • 1 set"))
        compose.onNodeWithText("1 exercise • 1 set").assertIsDisplayed()
    }

    @Test
    fun resumingAnExistingWorkoutAllowsSwipingASetAndDiscarding() {
        runBlocking {
            val id = workouts.startNewSession("Leg day")
            workouts.addSetToSession(id, "Squat")
            val sessions = database.sessionDao()
            val active = checkNotNull(sessions.getSessionById(id))
            sessions.updateSession(active.copy(startTimestamp = active.startTimestamp + 60_000))
        }
        showScreens()
        awaitText("Resume Workout")
        compose.onNodeWithText("Resume Workout").performClick()
        awaitText("Leg day")
        compose.onNodeWithText("00:00").assertIsDisplayed()
        awaitText("--- reps")
        compose.onNode(hasText("--- reps") and hasClickAction()).performTouchInput { swipeLeft() }
        compose.waitUntil(5_000) { workout.workoutState.value?.workoutSets?.isEmpty() == true }
        compose.onNodeWithText("--- reps").assertDoesNotExist()

        compose.onNodeWithText("-").performClick()
        awaitText("Start Empty Workout")
        assertNull(runBlocking { workouts.getActiveSessionStream().first() })
        assertEquals(
            emptyList<Any>(),
            runBlocking { workouts.getThreeMostRecentSessions().first() },
        )
    }

    @Test
    fun togglingASetWithAutomaticRestDisabledDoesNotStartTheTimer() {
        runBlocking {
            settings.store.setAutoStartRestTimer(false)
            val id = workouts.startNewSession("Push day")
            workouts.addSetToSession(id, "Bench Press")
        }
        showScreens(openWorkout = true)
        compose.waitUntil(5_000) { workout.settingsState.value?.autoStartRestTimer == false }
        awaitText("--- reps")
        val set = compose.onNode(hasText("--- reps") and hasClickAction())
        set.performClick()
        compose.waitUntil(5_000) {
            workout.workoutState.value?.workoutSets?.singleOrNull()?.isCompleted == true
        }
        compose.onNode(hasText("Rest ", substring = true)).assertDoesNotExist()
        set.performClick()
        compose.waitUntil(5_000) {
            workout.workoutState.value?.workoutSets?.singleOrNull()?.isCompleted == false
        }
        compose.onNode(hasText("1") and hasText("--- reps")).assertIsDisplayed()
    }

    private fun showScreens(openWorkout: Boolean = false) {
        var showingWorkout by mutableStateOf(openWorkout)
        compose.setContent {
            MaterialTheme {
                if (showingWorkout) {
                    WorkoutScreen(
                        workout,
                        search,
                        onOpenSettings = {},
                        onOpenMain = { showingWorkout = false },
                    )
                } else {
                    MainScreen(main, onOpenSettings = {}, onOpenWorkout = { showingWorkout = true })
                }
            }
        }
    }

    private fun awaitText(text: String) {
        compose.waitUntil(5_000) {
            compose.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
