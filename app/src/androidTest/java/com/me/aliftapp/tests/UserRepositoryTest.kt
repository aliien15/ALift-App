package com.me.aliftapp.tests

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.me.aliftapp.data.local.AppDatabase
import com.me.aliftapp.data.local.Exercise
import com.me.aliftapp.data.local.Session
import com.me.aliftapp.data.local.User
import com.me.aliftapp.data.local.WorkoutSet
import com.me.aliftapp.data.repository.UserRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UserRepositoryTest {
    private lateinit var database: AppDatabase
    private lateinit var repository: UserRepository
    private val user = User(uuid = "user-repository-test", name = "Alex", currentStreak = 7)

    @Before
    fun setup() {
        database =
            Room.inMemoryDatabaseBuilder(
                    ApplicationProvider.getApplicationContext(),
                    AppDatabase::class.java,
                )
                .build()
        repository = UserRepository(database.userDao(), database.sessionDao())
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun streakReflectsUserInsertionAndDeletion() = runTest {
        val streak = repository.getUserStreak()
        assertEquals(0, streak.first())

        database.userDao().insertUser(user)
        assertEquals(7, streak.first())

        database.userDao().deleteUserByUuid(user.uuid)
        assertEquals(0, streak.first())
    }

    @Test
    fun workoutIntervalUsesCompletedSessionStartAndAnExclusiveUpperBound() = runTest {
        database.userDao().insertUser(user)
        val sessionDao = database.sessionDao()
        val completed =
            Session(
                name = "Workout",
                uuid = user.uuid,
                startTimestamp = 1000L,
                endTimestamp = 3000L,
            )
        sessionDao.insertSession(completed.copy(startTimestamp = 999L))
        val atStart = sessionDao.insertSession(completed)
        val justBeforeEnd = sessionDao.insertSession(completed.copy(startTimestamp = 1999L))
        sessionDao.insertSession(completed.copy(startTimestamp = 2000L))
        sessionDao.insertSession(completed.copy(startTimestamp = 1500L, endTimestamp = null))

        val sessions = repository.getSessionsInTimeInterval(1000L, 2000L).first()
        assertEquals(setOf(atStart, justBeforeEnd), sessions.map { it.sessionId }.toSet())
    }

    @Test
    fun workoutTotalsCountCompletedSessionsSetsAndDistinctExercises() = runTest {
        val sessions = repository.getTotalUserSessions()
        val sets = repository.getTotalUserSets()
        val exercises = repository.getTotalUniqueExercises()
        assertEquals(0, sessions.first())
        assertEquals(0, sets.first())
        assertEquals(0, exercises.first())

        database.userDao().insertUser(user)
        database
            .exerciseDao()
            .insertAllExercises(listOf(Exercise("Bench Press", 2.5), Exercise("Squat", 5.0)))
        val sessionDao = database.sessionDao()
        val workout = Session(startTimestamp = 1000L, name = "Workout", uuid = user.uuid)
        val completedId = sessionDao.insertSession(workout.copy(endTimestamp = 2000L))
        val activeId = sessionDao.insertSession(workout.copy(startTimestamp = 3000L))
        val bench =
            WorkoutSet(
                sessionId = completedId,
                exerciseName = "Bench Press",
                setOrder = 1,
                exerciseOrder = 1,
                weight = 60.0,
                reps = 8,
                isCompleted = true,
            )
        val setDao = database.workoutSetDao()
        setDao.insertWorkoutSet(bench)
        setDao.insertWorkoutSet(bench.copy(setOrder = 2))
        setDao.insertWorkoutSet(
            bench.copy(exerciseName = "Squat", exerciseOrder = 2, isCompleted = false)
        )
        setDao.insertWorkoutSet(bench.copy(sessionId = activeId, exerciseName = "Squat"))

        assertEquals(1, sessions.first())
        assertEquals(2, sets.first())
        assertEquals(1, exercises.first())

        sessionDao.updateSession(
            workout.copy(sessionId = activeId, startTimestamp = 3000L, endTimestamp = 4000L)
        )

        assertEquals(2, sessions.first())
        assertEquals(3, sets.first())
        assertEquals(2, exercises.first())
    }
}
