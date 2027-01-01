package com.me.aliftapp.tests

import android.view.View
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasParent
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.closeSoftKeyboard
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.me.aliftapp.data.local.AppDatabase
import com.me.aliftapp.data.local.EquipmentType
import com.me.aliftapp.data.local.MuscleGroup
import com.me.aliftapp.data.local.WorkoutSet
import com.me.aliftapp.data.local.preferences.WeightUnit
import com.me.aliftapp.data.repository.ExerciseRepository
import com.me.aliftapp.data.repository.UserRepository
import com.me.aliftapp.data.repository.WorkoutRepository
import com.me.aliftapp.ui.main.MainScreen
import com.me.aliftapp.ui.main.MainScreenViewModel
import com.me.aliftapp.ui.workout.ActiveWorkoutViewModel
import com.me.aliftapp.ui.workout.ExerciseFilter
import com.me.aliftapp.ui.workout.ExerciseSearchViewModel
import com.me.aliftapp.ui.workout.WorkoutScreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
    private var restCompletionCount = 0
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
        workout = ActiveWorkoutViewModel(workouts, settings.store) { restCompletionCount++ }
        search = ExerciseSearchViewModel(ExerciseRepository(database.exerciseDao()))
        runBlocking {
            database
                .exerciseDao()
                .insertAllExercises(
                    listOf(exerciseFixture("Bench Press"), exerciseFixture("Squat"))
                )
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
        scrollMainToText("No completed workouts yet.")
        compose.onNodeWithText("No completed workouts yet.").assertIsDisplayed()
        scrollMainToText("Start Empty Workout")
        compose.onNodeWithText("Start Empty Workout").performClick()
        compose.waitUntil(5_000) { workout.workoutState.value != null }

        compose.onNodeWithText("+ Add Exercise").performClick()
        awaitText("Bench Press")
        val searchField = compose.onNode(hasSetTextAction() and hasAnyAncestor(isDialog()))
        searchField.performTextReplacement("no match")
        compose.waitUntil(5_000) { search.exerciseList.value.isEmpty() }
        compose.onNodeWithText("Bench Press").assertDoesNotExist()
        compose.onNodeWithContentDescription("Clear search").performClick()
        awaitText("Squat")
        searchField.performTextReplacement("bEnCh")
        compose.waitUntil(5_000) {
            search.exerciseList.value.map { it.exerciseName } == listOf("Bench Press")
        }
        compose.onNodeWithText("Squat").assertDoesNotExist()
        compose.onNodeWithText("Bench Press").performClick()

        awaitText("reps")
        compose.onNode(setRow).performClick()
        compose.waitUntil(5_000) {
            workout.workoutState.value?.workoutSets?.singleOrNull()?.isCompleted == true
        }
        compose.waitUntil(5_000) {
            compose
                .onAllNodes(hasText("Rest ", substring = true))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        val finish = compose.onNode(hasText("✓") and hasClickAction() and !hasText("reps"))
        val activeSession = checkNotNull(workout.workoutState.value).session
        finish.performClick()
        compose.onNodeWithText("Finish workout?").assertIsDisplayed()
        compose.onNodeWithText("Finish and save your current workout.").assertIsDisplayed()
        compose.onNodeWithText("Cancel").performClick()
        compose.onNodeWithText("Finish workout?").assertDoesNotExist()
        assertEquals(
            activeSession,
            runBlocking { workouts.getActiveSessionStream().first()?.session },
        )

        finish.performClick()
        compose.onNodeWithText("Finish").performClick()

        compose.waitUntil(5_000) {
            main.userSessions.value == 1 &&
                main.userSets.value == 1 &&
                main.userUniqueExercises.value == 1 &&
                main.activeWorkout.value == null
        }
        compose.onNodeWithText("Start Empty Workout").assertIsDisplayed()
        compose.onNodeWithText("Total Workouts: 1").assertExists()
        compose.onNodeWithText("Total Unique Exercises: 1").assertExists()
        scrollMainToText("1 Set")
        compose.onNodeWithText("Exercise").assertIsDisplayed()
        compose.onNodeWithText("Set").assertIsDisplayed()
        compose.onNodeWithText("1 Set").assertIsDisplayed()
        compose.onNodeWithText("Bench Press").assertIsDisplayed()
        compose.onAllNodes(hasText("---")).assertCountEquals(4)
    }

    @Test
    fun recentWorkoutCardsShowSummariesAndSwipeThroughFiveWorkouts() {
        val start = 1_700_000_000_000L
        runBlocking {
            val exercises = listOf("Bench Press", "Squat", "Row", "Curl", "Lunge")
            val olderExercises = listOf("Deadlift", "Pull-up", "Dip", "Calf Raise")
            database
                .exerciseDao()
                .insertAllExercises(
                    (exercises.drop(2) + olderExercises).map { exerciseFixture(it) }
                )
            val sessions = database.sessionDao()
            for (index in 1..6) {
                val name = if (index == 6) " " else "History $index"
                val id = workouts.startNewSession(name)
                val session = checkNotNull(sessions.getSessionById(id))
                val workoutStart = start - (6 - index) * 86_400_000L
                sessions.updateSession(
                    session.copy(startTimestamp = workoutStart, endTimestamp = workoutStart + 1000)
                )
                val workoutExercises =
                    when (index) {
                        6 -> exercises
                        5 -> olderExercises
                        else -> emptyList()
                    }
                val sets =
                    workoutExercises.mapIndexed { order, exercise ->
                        WorkoutSet(
                            sessionId = id,
                            exerciseName = exercise,
                            setOrder = 1,
                            exerciseOrder = order + 1,
                            weight = 10.0,
                            reps = 2,
                            isCompleted = true,
                        )
                    }
                for (set in sets) database.workoutSetDao().insertWorkoutSet(set)
                if (index == 6) {
                    database
                        .workoutSetDao()
                        .insertWorkoutSet(sets.first().copy(setOrder = 2, weight = 5.0, reps = 3))
                }
            }
        }

        showScreens()
        compose.waitUntil(5_000) { main.threeMostRecentWorkouts.value.size == 5 }
        scrollMainToText("+2 more exercises")
        compose.onNodeWithText("Workout").assertIsDisplayed()
        val date = SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(start))
        compose.onNodeWithText(date).assertIsDisplayed()
        compose.onNodeWithText("115 KG").assertIsDisplayed()
        compose
            .onNode(hasText("5") and hasParent(hasAnyDescendant(hasText("Exercises"))))
            .assertIsDisplayed()
        compose
            .onNode(hasText("6") and hasParent(hasAnyDescendant(hasText("Sets"))))
            .assertIsDisplayed()
        compose.onNodeWithText("2 Sets").assertIsDisplayed()
        for (exercise in listOf("Bench Press", "Squat", "Row")) {
            compose.onNodeWithText(exercise).assertIsDisplayed()
        }
        compose.onNodeWithText("Curl").assertDoesNotExist()
        compose.onNodeWithText("Lunge").assertDoesNotExist()
        compose.onAllNodes(hasText("View") and hasClickAction())[0].assertIsDisplayed()

        runBlocking { settings.store.setWeightUnit(WeightUnit.LBS) }
        awaitText("253.5 LBS")
        compose.onNodeWithText("253.5 LBS").assertIsDisplayed()

        val pager =
            compose.onNode(
                SemanticsMatcher.keyIsDefined(SemanticsProperties.HorizontalScrollAxisRange)
            )
        for (index in 5 downTo 1) {
            pager.performTouchInput { swipeLeft(startX = width * 0.8f, endX = width * 0.15f) }
            if (index > 1) compose.onNodeWithText("History $index").assertIsDisplayed()
            if (index == 5) compose.onNodeWithText("+1 more exercise").assertIsDisplayed()
        }
        compose.onNodeWithText("History 2").assertIsDisplayed()
        compose.onNodeWithText("History 1").assertDoesNotExist()
    }

    private fun scrollMainToText(text: String) {
        compose
            .onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
            .performScrollToNode(hasText(text))
    }

    @Test
    fun exercisePickerFiltersResultsAndResetsWhenDismissedOrExerciseIsAdded() {
        runBlocking {
            workouts.startNewSession("Push day")
            database
                .exerciseDao()
                .insertAllExercises(
                    listOf(
                        exerciseFixture("Dumbbell Fly")
                            .copy(
                                equipment = setOf(EquipmentType.DUMBBELL),
                                primaryMuscles = setOf(MuscleGroup.CHEST),
                            ),
                        exerciseFixture("Dumbbell Curl")
                            .copy(
                                equipment = setOf(EquipmentType.DUMBBELL),
                                primaryMuscles = setOf(MuscleGroup.BICEPS),
                            ),
                    )
                )
        }
        showScreens(openWorkout = true)
        val addExercise = compose.onNodeWithText("+ Add Exercise")
        val toggle = compose.onNodeWithContentDescription("Toggle filters")
        val equipment = compose.onNode(hasText("Dumbbell") and isSelectable())
        val chest = compose.onNodeWithText("Chest")
        val searchField = compose.onNode(hasSetTextAction() and hasAnyAncestor(isDialog()))
        val clear = compose.onNodeWithText("Clear all")
        val badgeOne = compose.onNode(hasText("1") and hasAnyAncestor(isDialog()))
        val badgeTwo = compose.onNode(hasText("2") and hasAnyAncestor(isDialog()))

        addExercise.performClick()
        awaitText("Bench Press")
        toggle.assertIsOff()
        equipment.assertDoesNotExist()
        toggle.performClick()
        toggle.assertIsOn()
        val filterPanel =
            compose.onNode(
                hasScrollAction() and hasAnyDescendant(hasText("AVAILABLE EQUIPMENT")),
                useUnmergedTree = true,
            )
        val panelBounds = filterPanel.getUnclippedBoundsInRoot()
        assertTrue(panelBounds.bottom - panelBounds.top < 261.dp)
        clear.assertDoesNotExist()
        equipment.assertIsNotSelected().performClick().assertIsSelected()
        badgeOne.assertExists()
        equipment.performClick().assertIsNotSelected()
        badgeOne.assertDoesNotExist()
        equipment.performClick().assertIsSelected()
        chest.performScrollTo().assertIsNotSelected().performClick().assertIsSelected()
        badgeTwo.assertExists()

        toggle.performClick()
        toggle.assertIsOff()
        equipment.assertDoesNotExist()
        badgeTwo.assertExists()
        awaitText("Dumbbell Fly")
        compose.onNodeWithText("Dumbbell Curl").assertDoesNotExist()
        compose.onNodeWithText("Bench Press").assertDoesNotExist()

        searchField.performTextReplacement("Dumbbell")
        toggle.performClick()
        clear.assertIsDisplayed().performClick()
        clear.assertDoesNotExist()
        badgeTwo.assertDoesNotExist()
        equipment.assertIsNotSelected()
        chest.assertIsNotSelected()
        assertEquals("Dumbbell", search.searchQuery.value)
        toggle.performClick()
        awaitText("Dumbbell Curl")
        compose.onNodeWithText("Bench Press").assertDoesNotExist()

        toggle.performClick()
        equipment.performClick()
        closeSoftKeyboard()
        compose
            .onNodeWithContentDescription("Close sheet")
            .performSemanticsAction(SemanticsActions.OnClick)
        toggle.assertDoesNotExist()
        assertEquals("", search.searchQuery.value)
        assertEquals(ExerciseFilter(), search.filter.value)

        addExercise.performClick()
        awaitText("Bench Press")
        toggle.assertIsOff()
        badgeOne.assertDoesNotExist()
        searchField.performTextReplacement("Fly")
        toggle.performClick()
        equipment.performClick()
        toggle.performClick()
        awaitText("Dumbbell Fly")
        compose.onNodeWithText("Dumbbell Fly").performClick()
        toggle.assertDoesNotExist()
        assertEquals("", search.searchQuery.value)
        assertEquals(ExerciseFilter(), search.filter.value)
        compose.waitUntil(5_000) {
            workout.workoutState.value?.workoutSets?.singleOrNull()?.exerciseName == "Dumbbell Fly"
        }

        addExercise.performClick()
        val inPicker = hasAnyAncestor(isDialog())
        compose.onNode(hasText("Search exercise...") and inPicker).assertIsDisplayed()
        awaitText("Dumbbell Curl")
        compose.onNode(hasText("Dumbbell Fly") and inPicker).assertDoesNotExist()
    }

    @Test
    fun exerciseMenuSwapsThenDeletesOnlyTheSelectedExercise() {
        runBlocking {
            database.exerciseDao().insertExercise(exerciseFixture("Deadlift"))
            val id = workouts.startNewSession("Strength day")
            workouts.addSetToSession(id, "Bench Press")
            workouts.addSetToSession(id, "Squat")
            workouts.addSetToSession(id, "Bench Press")
        }

        showScreens(openWorkout = true)
        awaitText("Squat")
        val menus =
            compose.onAllNodes(hasClickAction() and hasContentDescription("Show more options"))
        menus[0].performClick()
        compose.onNodeWithText("Swap Exercise").performClick()
        val inPicker = hasAnyAncestor(isDialog())
        compose.onNode(hasText("Swap Bench Press...") and inPicker).assertIsDisplayed()
        val replacement = compose.onNode(hasText("Deadlift") and inPicker)
        awaitText("Deadlift")
        compose.onNode(hasText("Bench Press") and inPicker).assertDoesNotExist()
        compose.onNode(hasText("Squat") and inPicker).assertDoesNotExist()
        replacement.performClick()

        compose.waitUntil(5_000) {
            workout.workoutState.value?.workoutSets?.map { it.exerciseName } ==
                listOf("Deadlift", "Squat")
        }
        compose.onNodeWithText("Bench Press").assertDoesNotExist()
        compose.onNodeWithText("Deadlift").assertIsDisplayed()

        menus[0].performClick()
        compose.onNodeWithText("Delete Exercise").performClick()
        compose.waitUntil(5_000) {
            workout.workoutState.value?.workoutSets?.singleOrNull()?.exerciseName == "Squat"
        }
        compose.onNodeWithText("Deadlift").assertDoesNotExist()
        compose.onNodeWithText("Squat").assertIsDisplayed()
    }

    @Test
    fun editingWorkoutNameValidatesInputAndPersistsTrimmedName() {
        showScreens()
        compose.onNodeWithText("Start Empty Workout").performClick()
        compose.waitUntil(5_000) { workout.workoutState.value != null }

        val initialSession = checkNotNull(workout.workoutState.value).session
        val title = compose.onNode(hasSetTextAction())
        assertEquals("New Workout", initialSession.name)
        compose.onNodeWithText("New Workout").assertIsDisplayed()

        val enteredName = "  Upper body  "
        title.performTextReplacement(enteredName)
        title.assertTextEquals(enteredName)
        awaitWorkoutName("Upper body")

        for (invalidName in listOf("Upper\nbody", "x".repeat(41))) {
            title.performTextReplacement(invalidName)
            title.assertTextEquals(enteredName)
        }

        val sessions = database.sessionDao()
        assertEquals(
            initialSession.copy(name = "Upper body"),
            runBlocking { sessions.getSessionById(initialSession.sessionId) },
        )

        title.performTextReplacement("   ")
        awaitWorkoutName("New Workout")
        title.performTextReplacement("")
        compose.onNodeWithText("New Workout").assertIsDisplayed()
        assertEquals(
            initialSession,
            runBlocking { sessions.getSessionById(initialSession.sessionId) },
        )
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
        awaitText("reps")
        compose.onNode(setRow).performTouchInput { swipeLeft() }
        compose.waitUntil(5_000) { workout.workoutState.value?.workoutSets?.isEmpty() == true }
        compose.onNodeWithText("reps").assertDoesNotExist()

        val discard = compose.onNodeWithText("-")
        val activeSession = checkNotNull(workout.workoutState.value).session
        discard.performClick()
        compose.onNodeWithText("Discard workout?").assertIsDisplayed()
        compose
            .onNodeWithText("Are you sure you want to discard this workout? This cannot be undone.")
            .assertIsDisplayed()
        compose.onNodeWithText("Cancel").performClick()
        compose.onNodeWithText("Discard workout?").assertDoesNotExist()
        assertEquals(
            activeSession,
            runBlocking { workouts.getActiveSessionStream().first()?.session },
        )

        discard.performClick()
        compose.onNodeWithText("Discard").performClick()
        awaitText("Start Empty Workout")
        assertNull(runBlocking { workouts.getActiveSessionStream().first() })
        assertEquals(emptyList<Any>(), runBlocking { workouts.getMostRecentSessions().first() })
    }

    @Test
    fun workoutKeepsScreenAwakeOnlyWhileEnabledAndOnScreen() {
        var showingWorkout by mutableStateOf(true)
        lateinit var hostView: View
        compose.setContent {
            val view = LocalView.current
            SideEffect { hostView = view }
            MaterialTheme {
                if (showingWorkout) {
                    WorkoutScreen(workout, search, onOpenSettings = {}, onOpenMain = {})
                }
            }
        }

        compose.waitUntil(5_000) { workout.settingsState.value?.keepScreenAwake == false }
        compose.runOnIdle { assertFalse(hostView.keepScreenOn) }

        runBlocking { settings.store.setKeepScreenAwake(true) }
        compose.waitUntil(5_000) { workout.settingsState.value?.keepScreenAwake == true }
        compose.runOnIdle { assertTrue(hostView.keepScreenOn) }

        runBlocking { settings.store.setKeepScreenAwake(false) }
        compose.waitUntil(5_000) { workout.settingsState.value?.keepScreenAwake == false }
        compose.runOnIdle { assertFalse(hostView.keepScreenOn) }

        runBlocking { settings.store.setKeepScreenAwake(true) }
        compose.waitUntil(5_000) { workout.settingsState.value?.keepScreenAwake == true }
        compose.runOnIdle {
            assertTrue(hostView.keepScreenOn)
            showingWorkout = false
        }
        compose.runOnIdle { assertFalse(hostView.keepScreenOn) }
    }

    @Test
    fun completingASetWithZeroRestDoesNotStartATimerOrRequestVibration() {
        runBlocking {
            settings.store.setRestTimer(0)
            settings.store.setAutoStartRestTimer(true)
            settings.store.setVibrateOnceRestIsOver(true)
            val id = workouts.startNewSession("Push day")
            workouts.addSetToSession(id, "Bench Press")
        }

        showScreens(openWorkout = true)
        compose.waitUntil(5_000) {
            workout.settingsState.value?.let {
                it.restTimerSeconds == 0 && it.autoStartRestTimer && it.vibrateOnceRestIsOver
            } == true
        }
        awaitText("reps")
        compose.onNode(setRow).performClick()
        compose.waitUntil(5_000) {
            workout.workoutState.value?.workoutSets?.singleOrNull()?.isCompleted == true
        }

        compose.onNode(hasText("Rest ", substring = true)).assertDoesNotExist()
        compose.runOnIdle {
            assertFalse(workout.isRestTimerActive.value)
            assertEquals(0, workout.restTimeRemaining.value)
            assertEquals(0, restCompletionCount)
        }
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
        awaitText("reps")
        val set = compose.onNode(setRow)
        set.performClick()
        compose.waitUntil(5_000) {
            workout.workoutState.value?.workoutSets?.singleOrNull()?.isCompleted == true
        }
        compose.onNode(hasText("Rest ", substring = true)).assertDoesNotExist()
        set.performClick()
        compose.waitUntil(5_000) {
            workout.workoutState.value?.workoutSets?.singleOrNull()?.isCompleted == false
        }
        compose.onNode(setRow and hasText("1")).assertIsDisplayed()
    }

    @Test
    fun addSetAppendsToTheSelectedExerciseInTheActiveWorkout() {
        val sessionId = runBlocking {
            val id = workouts.startNewSession("Strength day")
            workouts.addSetToSession(id, "Bench Press")
            workouts.addSetToSession(id, "Squat")
            id
        }
        val session = database.sessionDao().getSessionWithSets(sessionId)
        val originalSets = runBlocking { session.first().workoutSets }
        val originalSquat = originalSets.single { it.exerciseName == "Squat" }

        showScreens(openWorkout = true)
        awaitText("Squat")
        val addSetButtons = compose.onAllNodes(hasText("+ Add Set") and hasClickAction())
        addSetButtons.assertCountEquals(2)
        addSetButtons[1].performScrollTo().assertIsDisplayed().performClick()

        compose.waitUntil(5_000) { workout.workoutState.value?.workoutSets?.size == 3 }
        val savedSets = runBlocking { session.first().workoutSets }
        val addedSet = (savedSets - originalSets.toSet()).single()
        assertEquals(
            originalSquat.copy(setId = addedSet.setId, setOrder = originalSquat.setOrder + 1),
            addedSet,
        )
        assertEquals(originalSets.toSet(), (savedSets - addedSet).toSet())
        compose.onAllNodes(setRow).assertCountEquals(3)
    }

    @Test
    fun editingSetWeightAndRepsValidatesInputAndPersistsChanges() {
        val sessionId = runBlocking {
            val id = workouts.startNewSession("Push day")
            workouts.addSetToSession(id, "Bench Press")
            val set = database.sessionDao().getSessionWithSets(id).first().workoutSets.single()
            workouts.updateSet(set.copy(weight = 20.0, reps = 8))
            id
        }
        showScreens(openWorkout = true)
        awaitText("reps")

        val fields = compose.onAllNodes(hasSetTextAction(), useUnmergedTree = true)
        fields.assertCountEquals(3)
        val weight = fields[1]
        val reps = fields[2]
        weight.assertTextEquals("20")
        reps.assertTextEquals("8")

        weight.performTextReplacement("22,50")
        weight.assertTextEquals("22.50")
        awaitSetValues(weight = 22.5, reps = 8)

        reps.performTextReplacement("12")
        reps.assertTextEquals("12")
        awaitSetValues(weight = 22.5, reps = 12)

        for (invalidWeight in listOf("2.2.5", "22kg", "1234567")) {
            weight.performTextReplacement(invalidWeight)
            weight.assertTextEquals("22.50")
        }
        for (invalidReps in listOf("1.2", "12345")) {
            reps.performTextReplacement(invalidReps)
            reps.assertTextEquals("12")
        }

        val savedSet = runBlocking {
            database.sessionDao().getSessionWithSets(sessionId).first().workoutSets.single()
        }
        assertEquals(22.5, savedSet.weight, 0.0)
        assertEquals(12, savedSet.reps)

        weight.performTextReplacement("")
        awaitSetValues(weight = 0.0, reps = 12)
        reps.performTextReplacement("")
        awaitSetValues(weight = 0.0, reps = 0)

        compose.onAllNodes(hasText("---"), useUnmergedTree = true).assertCountEquals(2)
    }

    @Test
    fun switchingUnitsConvertsTheDisplayAndPoundEditsPersistAsKilograms() {
        val sessionId = runBlocking {
            settings.store.setWeightUnit(WeightUnit.KG)
            val id = workouts.startNewSession("Push day")
            workouts.addSetToSession(id, "Bench Press")
            val set = database.sessionDao().getSessionWithSets(id).first().workoutSets.single()
            workouts.updateSet(set.copy(weight = 20.0, reps = 8))
            id
        }
        val session = database.sessionDao().getSessionWithSets(sessionId)
        showScreens(openWorkout = true)
        awaitText("kg")
        val weight = compose.onAllNodes(hasSetTextAction(), useUnmergedTree = true)[1]
        weight.assertTextEquals("20")

        runBlocking { settings.store.setWeightUnit(WeightUnit.LBS) }
        awaitText("lb")
        compose.onNodeWithText("kg").assertDoesNotExist()
        weight.assertTextEquals("44.1")
        assertEquals(20.0, runBlocking { session.first().workoutSets.single().weight }, 0.0)

        weight.performTextReplacement("100,5")
        weight.assertTextEquals("100.5")
        compose.waitUntil(5_000) {
            val set = workout.workoutState.value?.workoutSets?.singleOrNull()
            set != null && kotlin.math.abs(set.weight - 45.586033185) < 1e-9
        }
        val saved = runBlocking { session.first().workoutSets.single() }
        assertEquals(45.586033185, saved.weight, 1e-9)
        assertEquals(8, saved.reps)

        runBlocking { settings.store.setWeightUnit(WeightUnit.KG) }
        awaitText("kg")
        compose.onNodeWithText("lb").assertDoesNotExist()
        weight.assertTextEquals("45.6")
        assertEquals(saved, runBlocking { session.first().workoutSets.single() })
    }

    private val setRow = hasClickAction() and hasText("kg") and hasText("reps")

    private fun awaitWorkoutName(name: String) {
        compose.waitUntil(5_000) { workout.workoutState.value?.session?.name == name }
    }

    private fun awaitSetValues(weight: Double, reps: Int) {
        compose.waitUntil(5_000) {
            val set = workout.workoutState.value?.workoutSets?.singleOrNull()
            set?.weight == weight && set.reps == reps
        }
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
