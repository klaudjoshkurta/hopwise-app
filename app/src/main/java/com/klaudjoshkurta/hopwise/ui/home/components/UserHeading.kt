package com.klaudjoshkurta.hopwise.ui.home.components

import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import kotlin.math.abs
import kotlin.math.atan2

/** True bearing of the top of the display, independent of the direction of travel. */
@Composable
internal fun rememberUserHeading(point: GeoPoint): Float? {
    val view = LocalView.current
    val manager = remember(view) { view.context.getSystemService(SensorManager::class.java) } ?: return null
    val sensor = remember(manager) { manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) } ?: return null
    val correction = remember(point) {
        GeomagneticField(point.latitude.toFloat(), point.longitude.toFloat(), 0f, System.currentTimeMillis()).declination
    }
    var magnetic by remember { mutableStateOf<Float?>(null) }
    LifecycleResumeEffect(view, sensor) {
        val matrix = FloatArray(9)
        val listener = object : SensorEventListener {
            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
                if (accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE) magnetic = null
            }

            override fun onSensorChanged(event: SensorEvent) {
                if (event.accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE) {
                    magnetic = null
                    return
                }
                SensorManager.getRotationMatrixFromVector(matrix, event.values)
                val next = displayHeading(matrix, view.display?.rotation ?: Surface.ROTATION_0)
                val old = magnetic
                if (old == null || next == null || abs(old - next) >= 1f) magnetic = next
            }
        }
        manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onPauseOrDispose {
            manager.unregisterListener(listener)
            magnetic = null
        }
    }
    return magnetic?.let { (it + correction + 360f) % 360f }
}

internal fun displayHeading(matrix: FloatArray, rotation: Int): Float? {
    // Project the screen's up axis onto the east and north rows of the rotation matrix.
    val axis = if (rotation == Surface.ROTATION_90 || rotation == Surface.ROTATION_270) 0 else 1
    val sign = if (rotation == Surface.ROTATION_90 || rotation == Surface.ROTATION_180) -1 else 1
    val east = matrix[axis] * sign
    val north = matrix[3 + axis] * sign
    // A nearly vertical axis has no stable compass bearing.
    if (east * east + north * north < 0.01f) return null
    return Math.toDegrees(atan2(east, north).toDouble()).toFloat()
}
