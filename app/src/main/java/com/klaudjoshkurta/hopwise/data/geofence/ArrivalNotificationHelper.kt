package com.klaudjoshkurta.hopwise.data.geofence

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.klaudjoshkurta.hopwise.MainActivity
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.domain.model.SavedMarker

object ArrivalNotificationHelper {

    const val CHANNEL_ID = "arrival_reminders"
    const val EXTRA_MARKER_ID = "com.klaudjoshkurta.hopwise.extra.MARKER_ID"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.reminder_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.reminder_channel_description)
        }
        manager.createNotificationChannel(channel)
    }

    fun showArrivalNotification(context: Context, marker: SavedMarker) {
        val openCount = marker.todos.count { !it.done }
        if (openCount <= 0) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        ensureChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_MARKER_ID, marker.id)
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            marker.id.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val openLabel = context.resources.getQuantityString(R.plurals.marker_open_todos, openCount, openCount)
        val title = context.getString(R.string.reminder_notification_title, marker.name, openLabel)
        val body = context.getString(R.string.reminder_notification_body)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_marker_map_pin)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(marker.id.hashCode(), notification)
        } catch (_: SecurityException) {
            // Permission revoked concurrently; fail silently.
        }
    }
}
