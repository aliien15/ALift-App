package com.me.aliftapp.data.repository

import com.me.aliftapp.data.local.Session
import com.me.aliftapp.data.local.SessionWithSets
import com.me.aliftapp.data.local.User
import com.me.aliftapp.data.local.WorkoutSet
import com.me.aliftapp.data.local.dao.SessionDao
import com.me.aliftapp.data.local.dao.UserDao
import com.me.aliftapp.data.local.dao.WorkoutSetDao
import kotlin.uuid.Uuid
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map

class WorkoutRepository(
    private val sessionDao: SessionDao,
    private val workoutSetDao: WorkoutSetDao,
    private val userDao: UserDao,
) {
    companion object {
        const val DEFAULT_WORKOUT_NAME = "New Workout"
    }

    fun getActiveSessionStream(): Flow<SessionWithSets?> {
        return sessionDao.getActiveSessionWithSets().map { sessionWithSets ->
            sessionWithSets?.copy(
                workoutSets =
                    sessionWithSets.workoutSets.sortedWith(
                        compareBy(
                            WorkoutSet::exerciseOrder,
                            WorkoutSet::setOrder,
                            WorkoutSet::setId,
                        )
                    )
            )
        }
    }

    suspend fun startNewSession(name: String): Long {
        // For testing purposes
        // TODO: Remove the user creation from here and put it somewhere else
        val currentUser =
            userDao.getCurrentUser().firstOrNull()
                ?: User(uuid = Uuid.random().toString(), name = "Robertino", currentStreak = 0)
                    .also { userDao.insertUser(it) }

        val newSession =
            Session(
                name = name,
                startTimestamp = System.currentTimeMillis(),
                uuid = currentUser.uuid,
            )

        return sessionDao.insertSession(newSession)
    }

    suspend fun addSetToSession(sessionId: Long, exerciseName: String) {
        val nextSetOrder = sessionDao.getLastSetNumberForExercise(sessionId, exerciseName) + 1
        val existingOrder = workoutSetDao.getExistingExerciseOrder(sessionId, exerciseName)
        val finalExerciseOrder = existingOrder ?: (sessionDao.getLastExerciseNumber(sessionId) + 1)

        val newSet =
            WorkoutSet(
                sessionId = sessionId,
                exerciseName = exerciseName,
                setOrder = nextSetOrder,
                exerciseOrder = finalExerciseOrder,
                weight = 0.0,
                reps = 0,
            )
        workoutSetDao.insertWorkoutSet(newSet)
    }

    suspend fun updateSet(set: WorkoutSet) {
        workoutSetDao.updateSet(set)
    }

    suspend fun finishSession(session: Session) {
        val completeSession = session.copy(endTimestamp = System.currentTimeMillis())
        sessionDao.updateSession(completeSession)
    }

    suspend fun discardSession(session: Session) {
        workoutSetDao.deleteAllSetsForSession(session.sessionId)
        sessionDao.discardSession(session.sessionId)
    }

    suspend fun updateSession(session: Session) {
        sessionDao.updateSession(session)
    }

    suspend fun deleteExerciseForSession(sessionId: Long, exerciseName: String) {
        workoutSetDao.deleteExerciseForSession(sessionId, exerciseName)
    }

    suspend fun deleteWorkoutSetById(setId: Long) {
        workoutSetDao.deleteWorkoutSetById(setId)
    }

    fun getThreeMostRecentSessions(): Flow<List<SessionWithSets>> =
        workoutSetDao.getThreeMostRecentSessions()

    suspend fun swapExercise(sessionId: Long, oldExerciseName: String, newExerciseName: String) {
        workoutSetDao.swapExercise(sessionId, oldExerciseName, newExerciseName)
    }
}
