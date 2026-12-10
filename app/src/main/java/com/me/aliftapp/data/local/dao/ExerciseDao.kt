package com.me.aliftapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.me.aliftapp.data.local.Exercise
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseDao {
    @Insert suspend fun insertExercise(exercise: Exercise)

    @Insert suspend fun insertAllExercises(exercises: List<Exercise>)

    @Query("SELECT * FROM exercise ORDER BY exerciseName")
    fun getAllExercises(): Flow<List<Exercise>>

    @Query(
        "SELECT * FROM exercise WHERE exerciseName LIKE '%' || :query || '%' ORDER BY exerciseName"
    )
    fun getSearchedExercises(query: String): Flow<List<Exercise>>
}
