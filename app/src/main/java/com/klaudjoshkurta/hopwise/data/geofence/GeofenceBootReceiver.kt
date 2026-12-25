package com.klaudjoshkurta.hopwise.data.geofence

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.klaudjoshkurta.hopwise.domain.repository.MarkerRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Re-registers active arrival geofences after device reboot or app update.
 */
@AndroidEntryPoint
class GeofenceBootReceiver : BroadcastReceiver() {

    @Inject lateinit var markerRepository: MarkerRepository
    @Inject lateinit var geofenceManager: GeofenceManager

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val markers = markerRepository.markers.first()
                geofenceManager.sync(markers, forceReRegister = true)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
