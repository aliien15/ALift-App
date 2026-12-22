package com.me.aliftapp.tests

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.me.aliftapp.data.local.preferences.AppSettingsStore
import java.io.File
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking

internal class SettingsFixture(directory: File, dispatcher: CoroutineDispatcher = Dispatchers.IO) {
    private val scope = CoroutineScope(dispatcher)
    val preferences =
        PreferenceDataStoreFactory.create(scope = scope) {
            File(directory, "settings.preferences_pb")
        }
    val store = AppSettingsStore(preferences)

    fun close() = runBlocking { scope.coroutineContext.job.cancelAndJoin() }
}
