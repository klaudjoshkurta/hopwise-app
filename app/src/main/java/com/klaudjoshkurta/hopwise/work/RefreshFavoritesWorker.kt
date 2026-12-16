package com.klaudjoshkurta.hopwise.work

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import com.klaudjoshkurta.hopwise.widget.FavoriteStopWidgetReceiver
import androidx.hilt.work.HiltWorker
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.usecase.RefreshFavoriteArrivalsUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

/** Pushes fresh data to the home-screen widget. An interface so the worker test can fake it. */
fun interface WidgetUpdater {
    suspend fun updateAll()
}

/**
 * Periodically refreshes arrivals for favorite stops and redraws the widget.
 *
 * `@HiltWorker` + `@AssistedInject`: WorkManager creates workers itself and passes the Context and
 * WorkerParameters ("assisted" arguments); Hilt fills in the rest of the constructor.
 */
@HiltWorker
class RefreshFavoritesWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val refreshFavoriteArrivals: RefreshFavoriteArrivalsUseCase,
    private val widgetUpdater: WidgetUpdater,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val result = refreshFavoriteArrivals()
        // Redraw even on failure: "updated X ago" should still move forward.
        widgetUpdater.updateAll()
        return when (result) {
            is DataResult.Success -> Result.success()
            is DataResult.Failure -> when (result.error) {
                DataError.Network, DataError.RateLimited, is DataError.Http ->
                    if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.success()
                else -> Result.failure()
            }
        }
    }

    companion object {
        const val UNIQUE_NAME = "refresh_favorites"
        private const val MAX_RETRIES = 3

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_NAME)
        }

        fun reconcile(context: Context, hasFavorites: Boolean) {
            val provider = ComponentName(context, FavoriteStopWidgetReceiver::class.java)
            if (hasFavorites || AppWidgetManager.getInstance(context).getAppWidgetIds(provider).isNotEmpty()) {
                schedule(context)
            } else cancel(context)
        }

        /** Schedules the refresh every 15 minutes (WorkManager's minimum), only when online. */
        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<RefreshFavoritesWorker>(15, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(UNIQUE_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
