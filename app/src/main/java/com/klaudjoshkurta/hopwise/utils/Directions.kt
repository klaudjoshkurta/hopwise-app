package com.klaudjoshkurta.hopwise.utils

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint

/** Opens walking directions to [destination] in a maps app (or the browser). */
fun Context.openWalkingDirections(destination: GeoPoint) {
    val uri = "https://www.google.com/maps/dir/?api=1&destination=${destination.latitude},${destination.longitude}&travelmode=walking".toUri()
    try {
        startActivity(Intent(Intent.ACTION_VIEW, uri))
    } catch (_: ActivityNotFoundException) {
        // No browser or maps app to handle it; nothing useful to do.
    }
}
