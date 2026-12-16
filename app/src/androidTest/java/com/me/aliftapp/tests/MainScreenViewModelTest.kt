package com.me.aliftapp.tests

import androidx.lifecycle.viewModelScope
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.me.aliftapp.data.local.AppDatabase
import com.me.aliftapp.data.local.Session
import com.me.aliftapp.data.local.User
import com.me.aliftapp.data.repository.UserRepository
import com.me.aliftapp.data.repository.WorkoutRepository
import com.me.aliftapp.ui.main.MainScreenViewModel
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainScreenViewModelTest {
    @get:Rule val folder = TemporaryFolder()

    @Test
    fun calendarDeduplicatesLocalWorkoutDatesAndUpdatesWhenAWorkoutFinishes() = runTest {
        val settings = SettingsFixture(folder.root)
        val database =
            Room.inMemoryDatabaseBuilder(
                    ApplicationProvider.getApplicationContext(),
                    AppDatabase::class.java,
                )
                .build()
        val sessions = database.sessionDao()
        val users = database.userDao()
        val workouts = WorkoutRepository(sessions, database.workoutSetDao(), users)
        val viewModel =
            MainScreenViewModel(workouts, UserRepository(users, sessions), settings.store)
        try {
            val user = User(uuid = "calendar-user", name = "Alex", currentStreak = 0)
            users.insertUser(user)
            val zone = ZoneId.systemDefault()
            val month = YearMonth.now(zone)
            assertEquals(month, viewModel.displayedMonth.value)
            val firstDay = month.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
            val lastDay = month.atEndOfMonth().atStartOfDay(zone).toInstant().toEpochMilli()
            val session =
                Session(
                    uuid = user.uuid,
                    name = "Calendar workout",
                    startTimestamp = firstDay,
                    endTimestamp = firstDay + 1000,
                )
            sessions.insertSession(session)
            sessions.insertSession(session.copy(startTimestamp = firstDay + 500))
            val active = session.copy(startTimestamp = lastDay, endTimestamp = null)
            val activeId = sessions.insertSession(active)

            assertEquals(setOf(1), viewModel.displayedMonthWorkoutDays.first { it.isNotEmpty() })
            sessions.updateSession(active.copy(sessionId = activeId, endTimestamp = lastDay + 1000))
            assertEquals(
                setOf(1, month.lengthOfMonth()),
                viewModel.displayedMonthWorkoutDays.first { it.size == 2 },
            )

            val priorDay =
                month.minusMonths(1).atDay(2).atStartOfDay(zone).toInstant().toEpochMilli()
            sessions.insertSession(
                session.copy(startTimestamp = priorDay, endTimestamp = priorDay + 1000)
            )

            viewModel.previousMonth()
            assertEquals(month.minusMonths(1), viewModel.displayedMonth.value)
            val previousDays = viewModel.displayedMonthWorkoutDays.first { 2 in it }
            assertEquals(setOf(2), previousDays)

            viewModel.nextMonth()
            assertEquals(month, viewModel.displayedMonth.value)
            assertEquals(
                setOf(1, month.lengthOfMonth()),
                viewModel.displayedMonthWorkoutDays.first { it.size == 2 },
            )

            viewModel.nextMonth()
            assertEquals(month, viewModel.displayedMonth.value)
        } finally {
            viewModel.viewModelScope.cancel()
            settings.close()
            database.close()
        }
    }
}
