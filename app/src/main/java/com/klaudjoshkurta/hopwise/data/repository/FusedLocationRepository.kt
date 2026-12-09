package com.klaudjoshkurta.hopwise.data.repository

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import android.os.Looper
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
 * Location from the fused provider: a one-shot coarse fix for finding nearby stops (balanced power
 * accuracy works with only ACCESS_COARSE_LOCATION), and live updates for the user's map pin.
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
                client.getCurrentLocation(currentPriority(), tokenSource.token).await()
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
        if (!hasPermission(Manifest.permission.ACCESS_COARSE_LOCATION)) {
            close()
            return@callbackFlow
        }
        val request = LocationRequest.Builder(currentPriority(), UPDATE_INTERVAL_MILLIS)
            .setMinUpdateIntervalMillis(MIN_UPDATE_INTERVAL_MILLIS)
            .setMinUpdateDistanceMeters(MIN_UPDATE_DISTANCE_METERS)
            .build()
        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { trySend(GeoPoint(it.latitude, it.longitude)) }
            }
        }
        try {
            client.requestLocationUpdates(request, callback, Looper.getMainLooper()).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Permission revoked or no location provider: end the stream quietly.
            close()
            return@callbackFlow
        }
        awaitClose { client.removeLocationUpdates(callback) }
    }.conflate()

    /** Precise when the user granted fine location; approximate (blurred by Android) otherwise. */
    private fun currentPriority(): Int =
        if (hasPermission(Manifest.permission.ACCESS_FINE_LOCATION)) Priority.PRIORITY_HIGH_ACCURACY
        else Priority.PRIORITY_BALANCED_POWER_ACCURACY

    private fun hasPermission(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    private companion object {
        const val TIMEOUT_MILLIS = 10_000L
        const val UPDATE_INTERVAL_MILLIS = 5_000L
        const val MIN_UPDATE_INTERVAL_MILLIS = 2_000L
        const val MIN_UPDATE_DISTANCE_METERS = 5f
    }
}
