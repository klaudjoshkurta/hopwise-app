package com.klaudjoshkurta.hopwise.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.repository.LocationRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

/**
 * One-shot coarse location from the fused provider. Balanced power accuracy is enough to find
 * stops within a few hundred metres and works with only ACCESS_COARSE_LOCATION.
 */
class FusedLocationRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val client: FusedLocationProviderClient,
) : LocationRepository {

    override suspend fun currentLocation(): DataResult<GeoPoint> {
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return DataResult.Failure(DataError.LocationPermissionMissing)

        return try {
            val tokenSource = CancellationTokenSource()
            val location = withTimeoutOrNull(TIMEOUT_MILLIS) {
                client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, tokenSource.token).await()
            } ?: client.lastLocation.await()
            if (location == null) DataResult.Failure(DataError.LocationUnavailable)
            else DataResult.Success(GeoPoint(location.latitude, location.longitude))
        } catch (e: CancellationException) {
            throw e
        } catch (e: SecurityException) {
            DataResult.Failure(DataError.LocationPermissionMissing)
        } catch (e: Exception) {
            DataResult.Failure(DataError.LocationUnavailable)
        }
    }

    private companion object {
        const val TIMEOUT_MILLIS = 10_000L
    }
}
