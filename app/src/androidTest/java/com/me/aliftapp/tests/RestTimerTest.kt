package com.me.aliftapp.tests

import androidx.lifecycle.viewModelScope
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.me.aliftapp.data.local.AppDatabase
import com.me.aliftapp.data.local.Session
import com.me.aliftapp.data.repository.WorkoutRepository
import com.me.aliftapp.ui.workout.ActiveWorkoutViewModel
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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
    private lateinit var repository: WorkoutRepository
    private lateinit var viewModel: ActiveWorkoutViewModel
    private var completionCount = 0

    @Before
    fun setup() {
        Dispatchers.setMain(dispatcher)
        settings = SettingsFixture(folder.root, UnconfinedTestDispatcher(dispatcher.scheduler))
        database =
            Room.inMemoryDatabaseBuilder(
                    ApplicationProvider.getApplicationContext(),
                    AppDatabase::class.java,
                )
                .build()
        repository =
            WorkoutRepository(database.sessionDao(), database.workoutSetDao(), database.userDao())
        viewModel = ActiveWorkoutViewModel(repository, settings.store) { completionCount++ }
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
            settings.store.setVibrateOnceRestIsOver(true)
            viewModel.startRestTimer(2)
            assertTrue(viewModel.isRestTimerActive.value)
            assertEquals(2, viewModel.restTimeRemaining.value)

            advanceTimeBy(999.milliseconds)
            runCurrent()
            assertEquals(2, viewModel.restTimeRemaining.value)

            advanceTimeBy(1.milliseconds)
            runCurrent()
            assertEquals(0, completionCount)
            assertEquals(1, viewModel.restTimeRemaining.value)
            assertTrue(viewModel.isRestTimerActive.value)

            advanceTimeBy(1.seconds)
            runCurrent()
            assertEquals(0, viewModel.restTimeRemaining.value)
            assertFalse(viewModel.isRestTimerActive.value)
            advanceTimeBy(5.seconds)
            runCurrent()
            assertEquals(1, completionCount)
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
    fun expirationUsesTheLatestVibrationSetting() =
        runTest(dispatcher) {
            settings.store.setVibrateOnceRestIsOver(true)
            viewModel.startRestTimer(1)
            settings.store.setVibrateOnceRestIsOver(false)

            advanceTimeBy(1.seconds)
            runCurrent()

            assertFalse(viewModel.isRestTimerActive.value)
            assertEquals(0, completionCount)
        }

    @Test
    fun nonPositiveDurationsCancelAnActiveCountdownWithoutNotifying() =
        runTest(dispatcher) {
            settings.store.setVibrateOnceRestIsOver(true)
            for (duration in listOf(0, -1)) {
                viewModel.startRestTimer(2)
                runCurrent()
                viewModel.startRestTimer(duration)

                assertEquals(0, viewModel.restTimeRemaining.value)
                assertFalse(viewModel.isRestTimerActive.value)
                advanceTimeBy(3.seconds)
                runCurrent()
                assertEquals(0, completionCount)
            }
        }

    @Test
    fun finishingAWorkoutMidRestDoesNotNotifyAfterItsOriginalDeadline() =
        runTest(dispatcher) {
            val session = startWorkoutWithActiveRest()
            viewModel.finishSession(session)

            assertCancelledRestEvenAfterDeadline()
            repository.getActiveSessionStream().first { it == null }
            val finished = repository.getThreeMostRecentSessions().first().single().session
            assertEquals(session.sessionId, finished.sessionId)
            assertTrue(finished.endTimestamp != null)
        }

    @Test
    fun discardingAWorkoutMidRestDoesNotNotifyAfterItsOriginalDeadline() =
        runTest(dispatcher) {
            val session = startWorkoutWithActiveRest()
            viewModel.discardSession(session)

            assertCancelledRestEvenAfterDeadline()
            repository.getActiveSessionStream().first { it == null }
            assertEquals(null, database.sessionDao().getSessionById(session.sessionId))
        }

    @Test
    fun restartingRestDoesNotNotifyAtThePreviousDeadline() =
        runTest(dispatcher) {
            settings.store.setVibrateOnceRestIsOver(true)
            viewModel.startRestTimer(2)
            advanceTimeBy(1.seconds)
            viewModel.startRestTimer(3)

            advanceTimeBy(1.seconds)
            runCurrent()
            assertTrue(viewModel.isRestTimerActive.value)
            assertEquals(0, completionCount)

            advanceTimeBy(2.seconds)
            runCurrent()
            assertFalse(viewModel.isRestTimerActive.value)
            assertEquals(1, completionCount)
        }

    private suspend fun TestScope.startWorkoutWithActiveRest(): Session {
        settings.store.setVibrateOnceRestIsOver(true)
        repository.startNewSession("Workout")
        val session = checkNotNull(repository.getActiveSessionStream().first()).session
        viewModel.startRestTimer(3)
        advanceTimeBy(1.seconds)
        runCurrent()
        assertTrue(viewModel.isRestTimerActive.value)
        assertEquals(2, viewModel.restTimeRemaining.value)
        return session
    }

    private fun TestScope.assertCancelledRestEvenAfterDeadline() {
        assertEquals(0, viewModel.restTimeRemaining.value)
        assertFalse(viewModel.isRestTimerActive.value)
        advanceTimeBy(3.seconds)
        runCurrent()
        assertEquals(0, completionCount)
    }
}
