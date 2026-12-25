package com.klaudjoshkurta.hopwise.data.repository

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.os.Looper
import android.os.SystemClock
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
 * Location from the fused provider. With precise permission it asks for high accuracy (GPS), so
 * nearby places really are nearby; if the user chose approximate only, it falls back to balanced
 * power accuracy, which Android blurs to roughly a couple of kilometres. A one-shot fix finds
 * nearby places; live updates move the user's map pin.
 */
class FusedLocationRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val client: FusedLocationProviderClient,
) : LocationRepository {

    override suspend fun currentLocation(): DataResult<GeoPoint> {
        if (!hasAnyPermission()) return DataResult.Failure(DataError.LocationPermissionMissing)

        val priority = if (hasFinePermission()) Priority.PRIORITY_HIGH_ACCURACY
        else Priority.PRIORITY_BALANCED_POWER_ACCURACY
        val tokenSource = CancellationTokenSource()
        return try {
            val location = withTimeoutOrNull(TIMEOUT_MILLIS) {
                client.getCurrentLocation(priority, tokenSource.token).await()
            } ?: client.lastLocation.await()?.takeIf { it.isRecent() }
            if (location == null) DataResult.Failure(DataError.LocationUnavailable)
            else DataResult.Success(GeoPoint(location.latitude, location.longitude))
        } catch (e: CancellationException) {
            throw e
        } catch (e: SecurityException) {
            DataResult.Failure(DataError.LocationPermissionMissing)
        } catch (e: Exception) {
            DataResult.Failure(DataError.LocationUnavailable)
        } finally {
            tokenSource.cancel()
        }
    }

    override fun locationUpdates(): Flow<GeoPoint> = callbackFlow {
        // Checked right at the call (not in a helper) so lint can see it. The permission can still
        // be revoked between the check and the call, hence the SecurityException catch.
        val fine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        if (!fine && !coarse) {
            close()
            return@callbackFlow
        }
        val request = if (fine) {
            LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, PRECISE_UPDATE_INTERVAL_MILLIS)
                .setMinUpdateIntervalMillis(PRECISE_MIN_UPDATE_INTERVAL_MILLIS)
                .setMinUpdateDistanceMeters(PRECISE_MIN_UPDATE_DISTANCE_METERS)
                .build()
        } else {
            LocationRequest.Builder(Priority.PRIORITY_BALANCED_POWER_ACCURACY, APPROX_UPDATE_INTERVAL_MILLIS)
                .setMinUpdateIntervalMillis(APPROX_MIN_UPDATE_INTERVAL_MILLIS)
                .setMinUpdateDistanceMeters(APPROX_MIN_UPDATE_DISTANCE_METERS)
                .build()
        }
        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { trySend(GeoPoint(it.latitude, it.longitude)) }
            }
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

    private fun hasFinePermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED

    private fun hasAnyPermission(): Boolean =
        hasFinePermission() || ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED

    /** A cached fix is only worth showing if it's fresh; an old one puts the user somewhere they left. */
    private fun Location.isRecent(): Boolean =
        SystemClock.elapsedRealtimeNanos() - elapsedRealtimeNanos <= MAX_LAST_LOCATION_AGE_NANOS

    private companion object {
        const val TIMEOUT_MILLIS = 10_000L
        const val MAX_LAST_LOCATION_AGE_NANOS = 2 * 60 * 1_000_000_000L

        // Precise: frequent enough for the pin to follow someone walking between places.
        const val PRECISE_UPDATE_INTERVAL_MILLIS = 10_000L
        const val PRECISE_MIN_UPDATE_INTERVAL_MILLIS = 5_000L
        const val PRECISE_MIN_UPDATE_DISTANCE_METERS = 10f

        // Approximate location only moves in coarse steps, so there's no point asking often.
        const val APPROX_UPDATE_INTERVAL_MILLIS = 30_000L
        const val APPROX_MIN_UPDATE_INTERVAL_MILLIS = 15_000L
        const val APPROX_MIN_UPDATE_DISTANCE_METERS = 50f
    }
}
