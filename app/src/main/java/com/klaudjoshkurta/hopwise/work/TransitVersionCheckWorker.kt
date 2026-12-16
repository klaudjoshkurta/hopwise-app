package com.klaudjoshkurta.hopwise.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.*
import com.klaudjoshkurta.hopwise.data.remote.safeApiCall
import com.klaudjoshkurta.hopwise.data.remote.supabase.SupabaseTransitApi
import com.klaudjoshkurta.hopwise.data.repository.NetworkStore
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.repository.TransitSyncRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

@HiltWorker
class TransitVersionCheckWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val api: SupabaseTransitApi,
    private val store: NetworkStore,
    private val sync: TransitSyncRepository,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val changed = safeApiCall { api.currentVersion().id != store.version() }
        if (changed is DataResult.Success && changed.data) sync.sync(force = true)
        return Result.success()
    }

    companion object {
        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<TransitVersionCheckWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(1, TimeUnit.DAYS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork("transit_version", ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
