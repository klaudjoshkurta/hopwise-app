package com.klaudjoshkurta.hopwise.data.geofence

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingClient
import com.google.android.gms.location.GeofencingRequest
import com.klaudjoshkurta.hopwise.domain.geofence.GeofenceSpec
import com.klaudjoshkurta.hopwise.domain.geofence.diffGeofences
import com.klaudjoshkurta.hopwise.domain.geofence.eligibleGeofenceSpecs
import com.klaudjoshkurta.hopwise.domain.model.SavedMarker
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

private const val GEOFENCE_PENDING_INTENT_REQUEST_CODE = 4201
private const val GEOFENCE_PREFS_NAME = "geofence_state"
private const val KEY_REGISTERED_GEOFENCES = "registered_geofences"

/**
 * Manages Android Play Services geofences for saved places with arrival reminders enabled.
 *
 * Syncs incrementally so unchanged geofences remain registered (and uses `initialTrigger = 0`),
 * preventing repeat arrival notifications when checking off todos or restarting the app while
 * already inside a place.
 */
@Singleton
class GeofenceManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val geofencingClient: GeofencingClient,
) {
    private val syncMutex = Mutex()

    // Device-local state (excluded from Auto Backup) tracking what is currently registered with OS.
    private val prefs by lazy {
        context.getSharedPreferences(GEOFENCE_PREFS_NAME, Context.MODE_PRIVATE)
    }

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
        // Android geofencing requires precise (FINE) location; approximate alone cannot trigger reliably.
        val hasPreciseLocation =
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        if (!hasPreciseLocation) return false
        val hasBackground = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        if (!hasBackground) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    /**
     * Incrementally reconciles registered geofences with the currently eligible places
     * (`remindOnArrival && open todos`). Pass [forceReRegister] = `true` after boot or package
     * replacement when the OS has cleared previously registered geofences.
     */
    @SuppressLint("MissingPermission")
    suspend fun sync(markers: List<SavedMarker>, forceReRegister: Boolean = false) = syncMutex.withLock {
        val desired = eligibleGeofenceSpecs(markers)
        val registered = if (forceReRegister) emptyMap() else readRegistered()

        if (!hasRequiredPermissions()) {
            if (registered.isNotEmpty() || forceReRegister) {
                removeAllSilently()
                writeRegistered(emptyMap())
            }
            return@withLock
        }

        if (forceReRegister) {
            removeAllSilently()
            if (desired.isEmpty()) {
                writeRegistered(emptyMap())
                return@withLock
            }
            if (addGeofences(desired)) {
                writeRegistered(desired.associateBy { it.id })
            } else {
                writeRegistered(emptyMap())
            }
            return@withLock
        }

        val diff = diffGeofences(registered, desired)
        if (diff.isEmpty) return@withLock

        val updated = registered.toMutableMap()

        if (diff.toRemove.isNotEmpty()) {
            val removed = try {
                geofencingClient.removeGeofences(diff.toRemove).await()
                true
            } catch (_: Exception) {
                false
            }
            if (removed) {
                diff.toRemove.forEach(updated::remove)
            }
        }

        if (diff.toAdd.isNotEmpty() && addGeofences(diff.toAdd)) {
            diff.toAdd.forEach { spec -> updated[spec.id] = spec }
        }

        writeRegistered(updated)
    }

    @SuppressLint("MissingPermission")
    private suspend fun addGeofences(specs: List<GeofenceSpec>): Boolean {
        val geofences = specs.map { spec ->
            Geofence.Builder()
                .setRequestId(spec.id)
                .setCircularRegion(spec.latitude, spec.longitude, spec.radiusMeters.toFloat())
                .setExpirationDuration(Geofence.NEVER_EXPIRE)
                .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER)
                .build()
        }

        // Initial trigger 0 prevents firing immediately when registering while already inside.
        val request = GeofencingRequest.Builder()
            .setInitialTrigger(0)
            .addGeofences(geofences)
            .build()

        return try {
            geofencingClient.addGeofences(request, geofencePendingIntent).await()
            true
        } catch (_: SecurityException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    private suspend fun removeAllSilently() {
        try {
            geofencingClient.removeGeofences(geofencePendingIntent).await()
        } catch (_: Exception) {
            // Ignore errors removing stale geofences (e.g., none registered or Play Services unavailable).
        }
    }

    private suspend fun readRegistered(): Map<String, GeofenceSpec> = withContext(Dispatchers.IO) {
        val raw = prefs.getString(KEY_REGISTERED_GEOFENCES, null) ?: return@withContext emptyMap()
        try {
            Json.decodeFromString<List<GeofenceSpec>>(raw).associateBy { it.id }
        } catch (_: SerializationException) {
            emptyMap()
        } catch (_: IllegalArgumentException) {
            emptyMap()
        }
    }

    private suspend fun writeRegistered(specs: Map<String, GeofenceSpec>) = withContext(Dispatchers.IO) {
        prefs.edit {
            if (specs.isEmpty()) {
                remove(KEY_REGISTERED_GEOFENCES)
            } else {
                putString(KEY_REGISTERED_GEOFENCES, Json.encodeToString(specs.values.toList()))
            }
        }
    }
}
