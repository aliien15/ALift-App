package com.me.aliftapp

import android.app.Application
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.me.aliftapp.data.local.AppDatabase
import com.me.aliftapp.data.local.EquipmentType
import com.me.aliftapp.data.local.Exercise
import com.me.aliftapp.data.local.MuscleGroup
import com.me.aliftapp.data.local.preferences.AppSettingsStore
import java.io.BufferedReader
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

class ALiftApp : Application() {
    val database by lazy {
        Room.databaseBuilder(applicationContext, AppDatabase::class.java, "alift_database")
            .addCallback(
                object : RoomDatabase.Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(Dispatchers.IO).launch { populateInitialData() }
                    }
                }
            )
            .build()
    }

    val appSettingsStore by lazy { AppSettingsStore(applicationContext) }

    private suspend fun populateInitialData() {
        try {
            val jsonString =
                applicationContext.assets
                    .open("exercises.json")
                    .bufferedReader()
                    .use(BufferedReader::readText)

            val jsonArray = JSONArray(jsonString)
            val exercises: List<Exercise> =
                (0 until jsonArray.length()).map { index ->
                    val exercise = jsonArray.getJSONObject(index)
                    val exerciseName = exercise.getString("exerciseName")
                    val equipment = exercise.getEnumSet("equipment", EquipmentType::valueOf)
                    val primaryMuscles = exercise.getEnumSet("primaryMuscles", MuscleGroup::valueOf)
                    val secondaryMuscles =
                        exercise.getEnumSet("secondaryMuscles", MuscleGroup::valueOf)

                    require(equipment.isNotEmpty() && primaryMuscles.isNotEmpty()) {
                        "Each exercise must have at least 1 equipment and 1 muscle group"
                    }

                    Exercise(
                        exerciseName = exerciseName,
                        equipment = equipment,
                        primaryMuscles = primaryMuscles,
                        secondaryMuscles = secondaryMuscles,
                    )
                }

            database.exerciseDao().insertAllExercises(exercises)
        } catch (e: Exception) {
            if (e is CancellationException) {
                currentCoroutineContext().ensureActive()
            }
            e.printStackTrace()
        }
    }

    private fun <T> JSONObject.getEnumSet(key: String, mapper: (String) -> T): Set<T> {
        val array = optJSONArray(key) ?: return emptySet()
        return (0 until array.length()).mapTo(mutableSetOf()) { mapper(array.getString(it)) }
    }

    override fun onCreate() {
        super.onCreate()
    }
}
