package com.me.aliftapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.me.aliftapp.data.local.User
import com.me.aliftapp.data.local.UserWithSessions
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Insert suspend fun insertUser(user: User)

    @Query("DELETE FROM user WHERE uuid = :userUuid") suspend fun deleteUserByUuid(userUuid: String)

    @Query("SELECT * FROM user LIMIT 1") fun getCurrentUser(): Flow<User?>

    @Query("SELECT * FROM user LIMIT 1") fun getCurrentUserWithSets(): Flow<UserWithSessions?>

    @Query("SELECT currentStreak FROM user LIMIT 1") fun getCurrentUserStreak(): Flow<Int>
}
