package com.me.aliftapp.tests

import androidx.lifecycle.viewModelScope
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.me.aliftapp.data.local.AppDatabase
import com.me.aliftapp.data.repository.WorkoutRepository
import com.me.aliftapp.ui.workout.ActiveWorkoutViewModel
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class RestTimerTest {
    @get:Rule val folder = TemporaryFolder()
    private val dispatcher = StandardTestDispatcher()
    private lateinit var database: AppDatabase
    private lateinit var settings: SettingsFixture
    private lateinit var viewModel: ActiveWorkoutViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(dispatcher)
        settings = SettingsFixture(folder.root)
        database =
            Room.inMemoryDatabaseBuilder(
                    ApplicationProvider.getApplicationContext(),
                    AppDatabase::class.java,
                )
                .build()
        val repository =
            WorkoutRepository(database.sessionDao(), database.workoutSetDao(), database.userDao())
        viewModel = ActiveWorkoutViewModel(repository, settings.store)
    }

    @After
    fun teardown() {
        viewModel.viewModelScope.cancel()
        Dispatchers.resetMain()
        settings.close()
        database.close()
    }

    @Test
    fun countdownTicksOnSecondBoundariesAndExpiresAtZero() =
        runTest(dispatcher) {
            viewModel.startRestTimer(2)
            assertTrue(viewModel.isRestTimerActive.value)
            assertEquals(2, viewModel.restTimeRemaining.value)

            advanceTimeBy(999.milliseconds)
            runCurrent()
            assertEquals(2, viewModel.restTimeRemaining.value)

            advanceTimeBy(1.milliseconds)
            runCurrent()
            assertEquals(1, viewModel.restTimeRemaining.value)
            assertTrue(viewModel.isRestTimerActive.value)

            advanceTimeBy(1.seconds)
            runCurrent()
            assertEquals(0, viewModel.restTimeRemaining.value)
            assertFalse(viewModel.isRestTimerActive.value)
        }

    @Test
    fun restartingCancelsThePreviousTickAndStartsAFreshInterval() =
        runTest(dispatcher) {
            viewModel.startRestTimer(3)
            advanceTimeBy(500.milliseconds)

            viewModel.startRestTimer(5)
            advanceTimeBy(999.milliseconds)
            runCurrent()
            assertEquals(5, viewModel.restTimeRemaining.value)

            advanceTimeBy(1.milliseconds)
            runCurrent()
            assertEquals(4, viewModel.restTimeRemaining.value)
            assertTrue(viewModel.isRestTimerActive.value)
        }

    @Test
    fun stoppingClearsTheStateAndPreventsPendingTicks() =
        runTest(dispatcher) {
            viewModel.startRestTimer(3)
            advanceTimeBy(500.milliseconds)
            viewModel.stopRestTimer()

            advanceTimeBy(5.seconds)
            runCurrent()
            assertEquals(0, viewModel.restTimeRemaining.value)
            assertFalse(viewModel.isRestTimerActive.value)
        }

    @Test
    fun zeroSecondCountdownCompletesImmediately() =
        runTest(dispatcher) {
            viewModel.startRestTimer(0)
            runCurrent()

            assertEquals(0, viewModel.restTimeRemaining.value)
            assertFalse(viewModel.isRestTimerActive.value)
        }
}
