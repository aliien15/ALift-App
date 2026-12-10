package com.me.aliftapp.data.repository

import com.me.aliftapp.data.local.Exercise
import com.me.aliftapp.data.local.dao.ExerciseDao
import kotlinx.coroutines.flow.Flow

class ExerciseRepository(private val exerciseDao: ExerciseDao) {
    fun getAllExercises(): Flow<List<Exercise>> {
        return exerciseDao.getAllExercises()
    }

    fun getSearchedExercises(query: String): Flow<List<Exercise>> {
        return exerciseDao.getSearchedExercises(query)
    }
}
