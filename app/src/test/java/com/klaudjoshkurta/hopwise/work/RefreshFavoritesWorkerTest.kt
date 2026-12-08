package com.klaudjoshkurta.hopwise.work

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.usecase.RefreshArrivalsUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.RefreshFavoriteArrivalsUseCase
import com.klaudjoshkurta.hopwise.testing.FakeArrivalsRepository
import com.klaudjoshkurta.hopwise.testing.FakeFavoritesRepository
import com.klaudjoshkurta.hopwise.testing.FakeStopsRepository
import com.klaudjoshkurta.hopwise.testing.stop
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RefreshFavoritesWorkerTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val favorites = FakeFavoritesRepository(listOf(stop("1"), stop("2")))
    private val arrivals = FakeArrivalsRepository()
    private var widgetUpdates = 0

    /** Builds the worker with fakes, the way HiltWorkerFactory would with real dependencies. */
    private fun worker(runAttemptCount: Int = 0): RefreshFavoritesWorker =
        TestListenableWorkerBuilder<RefreshFavoritesWorker>(context)
            .setRunAttemptCount(runAttemptCount)
            .setWorkerFactory(object : WorkerFactory() {
                override fun createWorker(appContext: Context, workerClassName: String, workerParameters: WorkerParameters): ListenableWorker =
                    RefreshFavoritesWorker(
                        appContext,
                        workerParameters,
                        RefreshFavoriteArrivalsUseCase(favorites, RefreshArrivalsUseCase(arrivals, FakeStopsRepository())),
                        WidgetUpdater { widgetUpdates++ },
                    )
            })
            .build()

    @Test
    fun refreshesEveryFavoriteAndUpdatesWidget() = runTest {
        assertEquals(ListenableWorker.Result.success(), worker().doWork())
        assertEquals(listOf("1", "2"), arrivals.refreshedStops)
        assertEquals(1, widgetUpdates)
    }

    @Test
    fun retriesOnNetworkErrorButStillUpdatesWidget() = runTest {
        arrivals.defaultRefreshResult = DataResult.Failure(DataError.Network)
        assertEquals(ListenableWorker.Result.retry(), worker().doWork())
        assertEquals(1, widgetUpdates)
    }

    @Test
    fun givesUpQuietlyAfterTooManyRetries() = runTest {
        arrivals.defaultRefreshResult = DataResult.Failure(DataError.Network)
        assertEquals(ListenableWorker.Result.success(), worker(runAttemptCount = 3).doWork())
    }

    @Test
    fun failsOnUnexpectedErrors() = runTest {
        arrivals.defaultRefreshResult = DataResult.Failure(DataError.Parse)
        assertEquals(ListenableWorker.Result.failure(), worker().doWork())
    }
}
