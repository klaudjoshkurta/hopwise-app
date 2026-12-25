package com.klaudjoshkurta.hopwise.data.geofence

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingClient
import com.google.android.gms.location.GeofencingRequest
import com.klaudjoshkurta.hopwise.domain.geofence.eligibleGeofenceMarkers
import com.klaudjoshkurta.hopwise.domain.model.SavedMarker
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await

private const val GEOFENCE_PENDING_INTENT_REQUEST_CODE = 4201
private const val MIN_GEOFENCE_RADIUS_METERS = 100

/**
 * Manages Android Play Services geofences for saved places with arrival reminders enabled.
 * Syncs reactively so only places with `remindOnArrival == true` and at least one open todo
 * remain registered.
 */
@Singleton
class GeofenceManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val geofencingClient: GeofencingClient,
) {
    private val syncMutex = Mutex()

    private val geofencePendingIntent: PendingIntent by lazy {
        val intent = Intent(context, GeofenceBroadcastReceiver::class.java)
        // Android 12+ requires FLAG_MUTABLE so Play Services can attach GeofencingEvent extras.
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        PendingIntent.getBroadcast(context, GEOFENCE_PENDING_INTENT_REQUEST_CODE, intent, flags)
    }

    fun hasRequiredPermissions(): Boolean {
        val hasForeground =
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        if (!hasForeground) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    /**
     * Replaces active geofences with the currently eligible places (remindOnArrival && open todos).
     * Automatically clears geofences when none qualify or background location is unavailable.
     */
    @SuppressLint("MissingPermission")
    suspend fun sync(markers: List<SavedMarker>) = syncMutex.withLock {
        val eligible = eligibleGeofenceMarkers(markers)
        try {
            geofencingClient.removeGeofences(geofencePendingIntent).await()
        } catch (_: Exception) {
            // Ignore errors removing stale geofences (e.g., none registered or Play Services unavailable).
        }

        if (eligible.isEmpty() || !hasRequiredPermissions()) return@withLock

        val geofences = eligible.map { marker ->
            Geofence.Builder()
                .setRequestId(marker.id)
                .setCircularRegion(
                    marker.latitude,
                    marker.longitude,
                    marker.radiusMeters.coerceAtLeast(MIN_GEOFENCE_RADIUS_METERS).toFloat(),
                )
                .setExpirationDuration(Geofence.NEVER_EXPIRE)
                .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER)
                .build()
        }

        val request = GeofencingRequest.Builder()
            .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER)
            .addGeofences(geofences)
            .build()

        try {
            geofencingClient.addGeofences(request, geofencePendingIntent).await()
        } catch (_: SecurityException) {
            // Permission revoked concurrently; nothing to register.
        } catch (_: Exception) {
            // Play Services unavailable or location disabled on device; retry on next sync/boot.
        }
    }
}
