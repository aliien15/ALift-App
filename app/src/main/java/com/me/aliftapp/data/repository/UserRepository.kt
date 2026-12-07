package com.me.aliftapp.data.repository

import com.me.aliftapp.data.local.Session
import com.me.aliftapp.data.local.dao.SessionDao
import com.me.aliftapp.data.local.dao.UserDao
import kotlinx.coroutines.flow.Flow

class UserRepository(private val userDao: UserDao, private val sessionDao: SessionDao) {
    fun getUserStreak(): Flow<Int> {
        return userDao.getCurrentUserStreak()
    }

    fun getTotalUserSessions(): Flow<Int> {
        return sessionDao.getTotalCompletedSessions()
    }

    fun getTotalUserSets(): Flow<Int> {
        return sessionDao.getTotalCompletedSets()
    }

    fun getTotalUniqueExercises(): Flow<Int> {
        return sessionDao.getTotalUniqueExercisesPerformed()
    }

    fun getSessionsInTimeInterval(startTimeStamp: Long, endTimeStamp: Long): Flow<List<Session>> {
        return sessionDao.getAllWorkoutsInTimeInterval(startTimeStamp, endTimeStamp)
    }
}
