package com.me.aliftapp.tests

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.me.aliftapp.ALiftApp
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExerciseCatalogTest {
    @Test
    fun bundledExercisesAreAvailableThroughTheApplicationDatabase() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<ALiftApp>()
        val catalog =
            JSONArray(app.assets.open("exercises.json").bufferedReader().use { it.readText() })
        val entries = (0 until catalog.length()).map { catalog.getJSONObject(it) }
        val expected =
            entries.associate { it.getString("exerciseName") to it.getDouble("progressionWeight") }
        assertTrue(expected.isNotEmpty())
        assertEquals(entries.size, expected.size)

        val exercises =
            withTimeout(5.seconds) {
                app.database.exerciseDao().getAllExercisesWithEquipment().first { rows ->
                    rows.map { it.exercise.exerciseName }.containsAll(expected.keys)
                }
            }
        val stored =
            exercises.associate { it.exercise.exerciseName to it.exercise.progressionWeight }
        assertEquals(expected, stored.filterKeys { it in expected })
    }
}
