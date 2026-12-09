package com.klaudjoshkurta.hopwise.data.repository

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Looper
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.repository.LocationRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

/**
 * Location from the fused provider, approximate only: the app holds just ACCESS_COARSE_LOCATION,
 * so every request uses balanced power accuracy. A one-shot fix finds nearby stops; slow live
 * updates move the user's map pin.
 */
class FusedLocationRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val client: FusedLocationProviderClient,
) : LocationRepository {

    override suspend fun currentLocation(): DataResult<GeoPoint> {
        if (!hasCoarsePermission()) return DataResult.Failure(DataError.LocationPermissionMissing)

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

    override fun locationUpdates(): Flow<GeoPoint> = callbackFlow {
        val request = LocationRequest.Builder(Priority.PRIORITY_BALANCED_POWER_ACCURACY, UPDATE_INTERVAL_MILLIS)
            .setMinUpdateIntervalMillis(MIN_UPDATE_INTERVAL_MILLIS)
            .setMinUpdateDistanceMeters(MIN_UPDATE_DISTANCE_METERS)
            .build()
        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { trySend(GeoPoint(it.latitude, it.longitude)) }
            }
        }
        // Checked right at the call (not in a helper) so lint can see it. The permission can still
        // be revoked between the check and the call, hence the SecurityException catch.
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            close()
            return@callbackFlow
        }
        try {
            client.requestLocationUpdates(request, callback, Looper.getMainLooper()).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: SecurityException) {
            close()
            return@callbackFlow
        } catch (e: Exception) {
            // No location provider: end the stream quietly.
            close()
            return@callbackFlow
        }
        awaitClose { client.removeLocationUpdates(callback) }
    }.conflate()

    private fun hasCoarsePermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED

    private companion object {
        const val TIMEOUT_MILLIS = 10_000L
        // Approximate location only moves in coarse steps, so there's no point asking often.
        const val UPDATE_INTERVAL_MILLIS = 30_000L
        const val MIN_UPDATE_INTERVAL_MILLIS = 15_000L
        const val MIN_UPDATE_DISTANCE_METERS = 50f
    }
}
