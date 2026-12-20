package com.me.aliftapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.me.aliftapp.data.local.SessionWithSets
import com.me.aliftapp.data.local.WorkoutSet
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutSetDao {
    @Insert suspend fun insertWorkoutSet(workoutSet: WorkoutSet): Long

    @Query("DELETE FROM workout_set WHERE setId = :id") suspend fun deleteWorkoutSetById(id: Long)

    @Update suspend fun updateSet(set: WorkoutSet)

    @Query(
        "SELECT exerciseOrder FROM workout_set WHERE sessionId = :sessionId AND exerciseName = :exerciseName LIMIT 1"
    )
    suspend fun getExistingExerciseOrder(sessionId: Long, exerciseName: String): Int?

    @Query("DELETE FROM workout_set WHERE sessionId = :sessionId")
    suspend fun deleteAllSetsForSession(sessionId: Long)

    @Query("DELETE FROM workout_set WHERE sessionId = :sessionId AND exerciseName = :exerciseName")
    suspend fun deleteExerciseForSession(sessionId: Long, exerciseName: String)

    @Transaction
    @Query(
        "SELECT * FROM workout_session WHERE endTimestamp IS NOT NULL ORDER BY endTimestamp DESC LIMIT 3"
    )
    fun getThreeMostRecentSessions(): Flow<List<SessionWithSets>>

    @Transaction
    suspend fun swapExercise(sessionId: Long, oldExerciseName: String, newExerciseName: String) {
        if (oldExerciseName == newExerciseName) {
            return
        }

        if (getExistingExerciseOrder(sessionId, newExerciseName) != null) {
            return
        }

        getExistingExerciseOrder(sessionId, oldExerciseName)?.let { exerciseOrder ->
            deleteExerciseForSession(sessionId, oldExerciseName)
            insertWorkoutSet(
                WorkoutSet(
                    exerciseName = newExerciseName,
                    sessionId = sessionId,
                    exerciseOrder = exerciseOrder,
                    setOrder = 1,
                    weight = 0.0,
                    reps = 0,
                )
            )
        }
    }
}
