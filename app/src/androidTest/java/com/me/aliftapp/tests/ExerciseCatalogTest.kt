package com.me.aliftapp.tests

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.me.aliftapp.ALiftApp
import com.me.aliftapp.data.local.EquipmentType
import com.me.aliftapp.data.local.Exercise
import com.me.aliftapp.data.local.MuscleGroup
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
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
            entries.associate { entry ->
                val name = entry.getString("exerciseName")
                name to
                    Exercise(
                        exerciseName = name,
                        equipment = entry.enumSet<EquipmentType>("equipment"),
                        primaryMuscles = entry.enumSet<MuscleGroup>("primaryMuscles"),
                        secondaryMuscles = entry.enumSet<MuscleGroup>("secondaryMuscles"),
                    )
            }
        assertTrue(expected.isNotEmpty())
        assertEquals(entries.size, expected.size)

        val exercises =
            withTimeout(5.seconds) {
                app.database.exerciseDao().getAllExercises().first { rows ->
                    rows.map { it.exerciseName }.containsAll(expected.keys)
                }
            }
        val stored = exercises.associateBy { it.exerciseName }
        assertEquals(expected, stored.filterKeys { it in expected })
    }

    private inline fun <reified T : Enum<T>> JSONObject.enumSet(key: String): Set<T> {
        val values = getJSONArray(key)
        return (0 until values.length()).map { enumValueOf<T>(values.getString(it)) }.toSet()
    }
}
