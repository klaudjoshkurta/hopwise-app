package com.klaudjoshkurta.hopwise.data.geofence

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import com.klaudjoshkurta.hopwise.domain.repository.MarkerRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Receives geofence ENTER transitions from Play Services and posts an arrival reminder
 * notification when the matching saved place still has open todos.
 */
@AndroidEntryPoint
class GeofenceBroadcastReceiver : BroadcastReceiver() {

    @Inject lateinit var markerRepository: MarkerRepository

    override fun onReceive(context: Context, intent: Intent) {
        val event = GeofencingEvent.fromIntent(intent) ?: return
        if (event.hasError()) return
        if (event.geofenceTransition != Geofence.GEOFENCE_TRANSITION_ENTER) return

        val triggeredIds = event.triggeringGeofences?.map { it.requestId }.orEmpty().toSet()
        if (triggeredIds.isEmpty()) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val markers = markerRepository.markers.first()
                markers
                    .filter { it.id in triggeredIds && it.remindOnArrival && it.todos.any { todo -> !todo.done } }
                    .forEach { marker ->
                        ArrivalNotificationHelper.showArrivalNotification(appContext, marker)
                    }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
