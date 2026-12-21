package com.kotoba.jlpt

import android.content.Context
import com.kotoba.jlpt.core.audio.JapaneseTtsManager
import com.kotoba.jlpt.core.common.SystemTimeProvider
import com.kotoba.jlpt.core.common.TimeProvider
import com.kotoba.jlpt.core.database.KotobaDatabase
import com.kotoba.jlpt.core.preferences.PreferencesManager
import com.kotoba.jlpt.data.importer.SeedImporter
import com.kotoba.jlpt.data.repository.KotobaRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val timeProvider: TimeProvider = SystemTimeProvider()
    val database: KotobaDatabase = KotobaDatabase.getInstance(appContext)
    val preferences: PreferencesManager = PreferencesManager(appContext)
    val seedImporter: SeedImporter = SeedImporter(appContext, database)
    val repository: KotobaRepository = KotobaRepository(database, timeProvider)
    val ttsManager: JapaneseTtsManager by lazy { JapaneseTtsManager(appContext) }
}
