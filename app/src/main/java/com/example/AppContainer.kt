package com.example

import android.content.Context
import com.example.core.audio.JapaneseTtsManager
import com.example.core.common.SystemTimeProvider
import com.example.core.common.TimeProvider
import com.example.core.database.KotobaDatabase
import com.example.core.preferences.PreferencesManager
import com.example.data.importer.SeedImporter
import com.example.data.repository.KotobaRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val timeProvider: TimeProvider = SystemTimeProvider()
    val database: KotobaDatabase = KotobaDatabase.getInstance(appContext)
    val preferences: PreferencesManager = PreferencesManager(appContext)
    val seedImporter: SeedImporter = SeedImporter(appContext, database)
    val repository: KotobaRepository = KotobaRepository(database, timeProvider)
    val ttsManager: JapaneseTtsManager by lazy { JapaneseTtsManager(appContext) }
}
