package com.klaudjoshkurta.hopwise

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.klaudjoshkurta.hopwise.work.RefreshFavoritesWorker
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * `@HiltAndroidApp` generates the app-wide DI container. Implementing Configuration.Provider
 * lets WorkManager build workers through Hilt (the default initializer is removed in the manifest).
 */
@HiltAndroidApp
class HopwiseApplication : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        RefreshFavoritesWorker.schedule(this)
    }
}
