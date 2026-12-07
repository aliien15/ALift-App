package com.me.aliftapp.tests

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.me.aliftapp.ui.main.WorkoutCalendar
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WorkoutCalendarTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun daysAlignWithWeekdayHeadersWhenWeekStartChanges() {
        val month = YearMonth.now()
        val mondayFirst = mutableStateOf(false)
        compose.setContent {
            MaterialTheme {
                WorkoutCalendar(workoutDays = setOf(1), weekStartOnMonday = mondayFirst.value)
            }
        }

        val title = month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))
        compose.onNodeWithText(title).assertIsDisplayed()
        for (day in 1..month.lengthOfMonth()) {
            compose.onNodeWithText(day.toString()).assertIsDisplayed()
        }
        compose.onNodeWithText((month.lengthOfMonth() + 1).toString()).assertDoesNotExist()
        val firstDayOfWeek = month.atDay(1).dayOfWeek.value
        assertFirstDayInColumn(firstDayOfWeek % 7)

        compose.runOnIdle { mondayFirst.value = true }
        assertFirstDayInColumn(firstDayOfWeek - 1)
    }

    private fun assertFirstDayInColumn(column: Int) {
        val headers =
            listOf("M", "T", "W", "F", "S")
                .flatMap { label ->
                    val nodes = compose.onAllNodesWithText(label)
                    nodes.fetchSemanticsNodes().indices.map { index ->
                        nodes[index].fetchSemanticsNode().boundsInRoot.center.x
                    }
                }
                .sorted()
        val firstDay = compose.onNodeWithText("1").fetchSemanticsNode().boundsInRoot.center.x
        assertEquals(7, headers.size)
        assertEquals(headers[column], firstDay, 2f)
    }
}
