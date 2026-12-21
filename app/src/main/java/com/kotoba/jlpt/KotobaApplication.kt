package com.kotoba.jlpt

import android.app.Application
import com.kotoba.jlpt.workers.KotobaNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class KotobaApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        KotobaNotificationHelper.ensureChannels(this)
        appScope.launch {
            container.seedImporter.ensureSeeded()
        }
    }

    override fun onTerminate() {
        super.onTerminate()
        container.ttsManager.shutdown()
    }
}
