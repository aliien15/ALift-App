package com.me.aliftapp.tests

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.me.aliftapp.data.local.AppDatabase
import com.me.aliftapp.data.local.Session
import com.me.aliftapp.data.local.User
import com.me.aliftapp.data.repository.WorkoutRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WorkoutRepositoryTest {
    private lateinit var database: AppDatabase
    private lateinit var repository: WorkoutRepository
    private val user = User(uuid = "repository-test-user", name = "Alex", currentStreak = 0)

    @Before
    fun setup() {
        database =
            Room.inMemoryDatabaseBuilder(
                    ApplicationProvider.getApplicationContext(),
                    AppDatabase::class.java,
                )
                .allowMainThreadQueries()
                .build()
        repository =
            WorkoutRepository(database.sessionDao(), database.workoutSetDao(), database.userDao())
    }

    @After
    fun teardown() {
        database.close()
    }

    private suspend fun startSession(name: String = "Push Day"): Long {
        database.userDao().insertUser(user)
        database
            .exerciseDao()
            .insertAllExercises(
                listOf(exerciseFixture("Bench Press"), exerciseFixture("Overhead Press"))
            )
        return repository.startNewSession(name)
    }

    @Test
    fun activeSessionIsNullWhenDatabaseIsEmpty() = runTest {
        assertNull(repository.getActiveSessionStream().first())
    }

    @Test
    fun startingSessionPersistsNameUserAndStartTime() = runTest {
        val before = System.currentTimeMillis()
        val sessionId = startSession()
        val after = System.currentTimeMillis()

        assertTrue(sessionId > 0)
        val session = database.sessionDao().getSessionById(sessionId)
        assertNotNull(session)
        assertEquals("Push Day", session!!.name)
        assertEquals(user.uuid, session.uuid)
        assertTrue(session.startTimestamp in before..after)
        assertNull(session.endTimestamp)
        val active = repository.getActiveSessionStream().first()
        assertEquals(session, active?.session)
        assertTrue(active!!.workoutSets.isEmpty())
    }

    @Test
    fun firstSetStartsAtOneWithZeroWeightAndReps() = runTest {
        val sessionId = startSession()

        repository.addSetToSession(sessionId, "Bench Press")

        val set = database.sessionDao().getSessionWithSets(sessionId).first().workoutSets.single()
        assertTrue(set.setId > 0)
        assertEquals(sessionId, set.sessionId)
        assertEquals("Bench Press", set.exerciseName)
        assertEquals(1, set.setOrder)
        assertEquals(1, set.exerciseOrder)
        assertEquals(0.0, set.weight, 0.0)
        assertEquals(0, set.reps)
    }

    @Test
    fun addingSetsKeepsExerciseOrderAndNumbersEachExerciseSeparately() = runTest {
        val sessionId = startSession()
        repository.addSetToSession(sessionId, "Bench Press")
        repository.addSetToSession(sessionId, "Overhead Press")
        repository.addSetToSession(sessionId, "Bench Press")

        val sets = database.sessionDao().getSessionWithSets(sessionId).first().workoutSets
        assertEquals(3, sets.size)
        val benchSets = sets.filter { it.exerciseName == "Bench Press" }
        assertEquals(listOf(1, 2), benchSets.map { it.setOrder }.sorted())
        assertTrue(benchSets.all { it.exerciseOrder == 1 })
        val overheadSet = sets.single { it.exerciseName == "Overhead Press" }
        assertEquals(1, overheadSet.setOrder)
        assertEquals(2, overheadSet.exerciseOrder)
    }

    @Test
    fun activeSessionSortsByExerciseOrderThenSetOrderThenId() = runTest {
        val sessionId = startSession()
        repository.addSetToSession(sessionId, "Bench Press")
        repository.addSetToSession(sessionId, "Overhead Press")
        repository.addSetToSession(sessionId, "Bench Press")
        val sets = database.sessionDao().getSessionWithSets(sessionId).first().workoutSets
        val firstBench = sets.single { it.exerciseName == "Bench Press" && it.setOrder == 1 }
        val secondBench = sets.single { it.exerciseName == "Bench Press" && it.setOrder == 2 }
        val overhead = sets.single { it.exerciseName == "Overhead Press" }
        repository.updateSet(firstBench.copy(setOrder = 2))
        database.workoutSetDao().insertWorkoutSet(secondBench.copy(setId = 0, setOrder = 1))

        val ordered = checkNotNull(repository.getActiveSessionStream().first()).workoutSets
        assertEquals(4, ordered.size)
        assertEquals(secondBench.copy(setId = ordered.first().setId, setOrder = 1), ordered.first())
        assertEquals(listOf(firstBench.copy(setOrder = 2), secondBench, overhead), ordered.drop(1))
    }

    @Test
    fun swapReplacesAllOldSetsWithOneBlankSetInTheSamePosition() = runTest {
        val sessionId = startSession()
        database.exerciseDao().insertExercise(exerciseFixture("Squat"))
        repository.addSetToSession(sessionId, "Bench Press")
        repository.addSetToSession(sessionId, "Overhead Press")
        repository.addSetToSession(sessionId, "Bench Press")
        val initial = checkNotNull(repository.getActiveSessionStream().first()).workoutSets
        val first = initial.first()
        repository.updateSet(first.copy(weight = 60.0, reps = 8, isCompleted = true))

        repository.swapExercise(sessionId, "Bench Press", "Squat")

        val updated = checkNotNull(repository.getActiveSessionStream().first()).workoutSets
        assertEquals(2, updated.size)
        assertEquals(
            first.copy(setId = updated.first().setId, exerciseName = "Squat"),
            updated.first(),
        )
        assertEquals(initial.last(), updated.last())
    }

    @Test
    fun swapIgnoresSameExerciseExistingReplacementAndMissingSource() = runTest {
        val sessionId = startSession()
        database.exerciseDao().insertExercise(exerciseFixture("Squat"))
        repository.addSetToSession(sessionId, "Bench Press")
        repository.addSetToSession(sessionId, "Overhead Press")
        val initial = repository.getActiveSessionStream().first()

        for ((source, replacement) in
            listOf(
                "Bench Press" to "Bench Press",
                "Bench Press" to "Overhead Press",
                "Missing" to "Squat",
            )) {
            repository.swapExercise(sessionId, source, replacement)
            assertEquals(initial, repository.getActiveSessionStream().first())
        }
    }

    @Test
    fun newSessionStartsItsOwnSetAndExerciseOrdering() = runTest {
        val firstId = startSession()
        repository.addSetToSession(firstId, "Bench Press")
        repository.addSetToSession(firstId, "Overhead Press")
        repository.finishSession(database.sessionDao().getSessionById(firstId)!!)
        val secondId = repository.startNewSession("Second workout")

        repository.addSetToSession(secondId, "Overhead Press")

        val set = database.sessionDao().getSessionWithSets(secondId).first().workoutSets.single()
        assertEquals(secondId, set.sessionId)
        assertEquals(1, set.setOrder)
        assertEquals(1, set.exerciseOrder)
        assertEquals(2, database.sessionDao().getSessionWithSets(firstId).first().workoutSets.size)
    }

    @Test
    fun updatingSetPersistsChangesWithoutInsertingAnotherSet() = runTest {
        val sessionId = startSession()
        repository.addSetToSession(sessionId, "Bench Press")
        val original =
            database.sessionDao().getSessionWithSets(sessionId).first().workoutSets.single()
        val updated = original.copy(weight = 62.5, reps = 8)

        repository.updateSet(updated)

        assertEquals(
            listOf(updated),
            database.sessionDao().getSessionWithSets(sessionId).first().workoutSets,
        )
        assertEquals(listOf(updated), repository.getActiveSessionStream().first()!!.workoutSets)
    }

    @Test
    fun finishingSessionSetsEndTimeAndClearsActiveSession() = runTest {
        val activeStream = repository.getActiveSessionStream()
        assertNull(activeStream.first())
        val sessionId = startSession()
        val original: Session = activeStream.first()!!.session
        repository.addSetToSession(sessionId, "Bench Press")
        val before = System.currentTimeMillis()

        repository.finishSession(original)

        val after = System.currentTimeMillis()
        val finished = database.sessionDao().getSessionById(sessionId)!!
        assertNotNull(finished.endTimestamp)
        assertTrue(finished.endTimestamp!! in before..after)
        assertEquals(original.copy(endTimestamp = finished.endTimestamp), finished)
        assertNull(activeStream.first())
        assertEquals(
            1,
            database.sessionDao().getSessionWithSets(sessionId).first().workoutSets.size,
        )
    }

    @Test
    fun discardingActiveSessionPreservesPreviousWorkout() = runTest {
        val previousId = startSession()
        repository.addSetToSession(previousId, "Bench Press")
        val previous = checkNotNull(repository.getActiveSessionStream().first())
        repository.finishSession(previous.session)

        val activeId = repository.startNewSession("Second workout")
        repository.addSetToSession(activeId, "Overhead Press")
        val active = checkNotNull(repository.getActiveSessionStream().first())

        repository.discardSession(active.session)

        assertNull(repository.getActiveSessionStream().first())
        assertNull(database.sessionDao().getSessionById(activeId))
        val recent = repository.getMostRecentSessions().first().single()
        assertEquals(previousId, recent.session.sessionId)
        assertEquals(previous.workoutSets, recent.workoutSets)
    }

    @Test
    fun deletingSetByIdPreservesOtherSetsOfTheSameExercise() = runTest {
        val sessionId = startSession()
        repeat(2) { repository.addSetToSession(sessionId, "Bench Press") }
        val active = repository.getActiveSessionStream()
        val before = checkNotNull(active.first())
        val removed = before.workoutSets.single { it.setOrder == 1 }
        val retained = before.workoutSets.single { it.setOrder == 2 }

        repository.deleteWorkoutSetById(removed.setId)

        assertEquals(before.copy(workoutSets = listOf(retained)), active.first())
    }

    @Test
    fun deletingExerciseRemovesAllItsSetsOnlyFromTheRequestedSession() = runTest {
        val previousId = startSession()
        repository.addSetToSession(previousId, "Bench Press")
        val previous = checkNotNull(repository.getActiveSessionStream().first())
        repository.finishSession(previous.session)
        val activeId = repository.startNewSession("Second workout")
        repeat(2) { repository.addSetToSession(activeId, "Bench Press") }
        repository.addSetToSession(activeId, "Overhead Press")
        val active = repository.getActiveSessionStream()
        val before = checkNotNull(active.first())
        val retained = before.workoutSets.single { it.exerciseName == "Overhead Press" }

        repository.deleteExerciseForSession(activeId, "Bench Press")

        assertEquals(before.copy(workoutSets = listOf(retained)), active.first())
        assertEquals(
            previous.workoutSets,
            database.sessionDao().getSessionWithSets(previousId).first().workoutSets,
        )
    }

    @Test
    fun recentSessionsExcludeAnActiveWorkoutEvenWhenHistoryHasRoom() = runTest {
        val completedId = startSession("Completed")
        val completed = checkNotNull(database.sessionDao().getSessionById(completedId))
        repository.finishSession(completed)
        repository.startNewSession("Still training")

        val recent = repository.getMostRecentSessions().first()
        assertEquals(listOf(completedId), recent.map { it.session.sessionId })
    }

    @Test
    fun recentSessionsReturnsFiveWorkoutsInDescendingFinishOrder() = runTest {
        val sessionId = startSession()
        repository.addSetToSession(sessionId, "Bench Press")
        val active = checkNotNull(repository.getActiveSessionStream().first())
        val sessionDao = database.sessionDao()
        val newest = active.session.copy(startTimestamp = 1000L, endTimestamp = 5000L)
        sessionDao.updateSession(newest)
        val earlierIds =
            listOf(2000L, 4000L, 1500L, 3000L, 2500L).map { endTime ->
                sessionDao.insertSession(newest.copy(sessionId = 0, endTimestamp = endTime))
            }

        val recent = repository.getMostRecentSessions().first()

        assertEquals(
            listOf(sessionId, earlierIds[1], earlierIds[3], earlierIds[4], earlierIds[0]),
            recent.map { it.session.sessionId },
        )
        assertEquals(active.workoutSets, recent.first().workoutSets)
    }
}
