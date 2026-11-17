package com.dextral.toolkit.sensors

import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.dextral.toolkit.core.AngleMath
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlin.math.abs

/** What this phone can do. Checked once; each tool shows a friendly card when its hardware is missing. */
class Capabilities(context: Context) {
    private val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val pm = context.packageManager
    private fun has(type: Int) = sm.getDefaultSensor(type) != null

    val rotationVector = has(Sensor.TYPE_ROTATION_VECTOR)
    val accelerometer = has(Sensor.TYPE_ACCELEROMETER)
    val magnetometer = has(Sensor.TYPE_MAGNETIC_FIELD)
    val compass = rotationVector || (accelerometer && magnetometer)
    val tilt = accelerometer
    val microphone = pm.hasSystemFeature(PackageManager.FEATURE_MICROPHONE)
    val flashlight = pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)
}

/** Magnetic heading (0..360) and sensor accuracy (SensorManager.SENSOR_STATUS_*). */
data class CompassReading(val magneticDeg: Double, val accuracy: Int)

/** Low-passed accelerometer vector in m/s^2. */
data class Accel(val x: Float, val y: Float, val z: Float)

private fun azimuth(r: FloatArray): Double {
    val out = FloatArray(9)
    // Phone held upright: the usual azimuth is unstable, so use the camera-axis convention instead.
    if (abs(r[8]) < 0.5f) {
        SensorManager.remapCoordinateSystem(r, SensorManager.AXIS_X, SensorManager.AXIS_Z, out)
    } else {
        r.copyInto(out)
    }
    val o = FloatArray(3)
    SensorManager.getOrientation(out, o)
    return Math.toDegrees(o[0].toDouble())
}

/**
 * Heading from TYPE_ROTATION_VECTOR, or accelerometer + magnetometer (each low-passed) as a fallback.
 * Only registered while collected, so collect it lifecycle-aware.
 */
fun compassFlow(context: Context): Flow<CompassReading> = callbackFlow {
    val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    val rot = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    val acc = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    val mag = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
    if (rot == null && (acc == null || mag == null)) { close(); return@callbackFlow }

    var heading = Double.NaN
    var accuracy = SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM
    val g = FloatArray(3); val m = FloatArray(3)
    var haveG = false; var haveM = false
    val r = FloatArray(9)

    fun emit(deg: Double, alpha: Double) {
        heading = if (heading.isNaN()) AngleMath.normalize360(deg) else AngleMath.lowPassAngle(heading, deg, alpha)
        trySend(CompassReading(heading, accuracy))
    }

    val listener = object : SensorEventListener {
        override fun onSensorChanged(e: SensorEvent) {
            when (e.sensor.type) {
                Sensor.TYPE_ROTATION_VECTOR -> {
                    SensorManager.getRotationMatrixFromVector(r, e.values)
                    emit(azimuth(r), 0.25)
                }
                Sensor.TYPE_ACCELEROMETER -> {
                    for (i in 0..2) g[i] = if (haveG) AngleMath.lowPass(g[i], e.values[i], 0.2f) else e.values[i]
                    haveG = true
                }
                Sensor.TYPE_MAGNETIC_FIELD -> {
                    for (i in 0..2) m[i] = if (haveM) AngleMath.lowPass(m[i], e.values[i], 0.2f) else e.values[i]
                    haveM = true
                    if (haveG && SensorManager.getRotationMatrix(r, null, g, m)) emit(azimuth(r), 0.3)
                }
            }
        }

        override fun onAccuracyChanged(sensor: Sensor, a: Int) {
            if (sensor.type == Sensor.TYPE_ROTATION_VECTOR || sensor.type == Sensor.TYPE_MAGNETIC_FIELD) accuracy = a
        }
    }
    if (rot != null) {
        sm.registerListener(listener, rot, SensorManager.SENSOR_DELAY_UI)
        // The rotation vector does not report accuracy itself on many phones; watch the magnetometer's too.
        mag?.let { sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
    } else {
        sm.registerListener(listener, acc, SensorManager.SENSOR_DELAY_UI)
        sm.registerListener(listener, mag, SensorManager.SENSOR_DELAY_UI)
    }
    awaitClose { sm.unregisterListener(listener) }
}

/** Gravity-ish vector for level / inclinometer, low-passed. Emits nothing if there is no accelerometer. */
fun accelFlow(context: Context): Flow<Accel> = callbackFlow {
    val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    val acc = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    if (acc == null) { close(); return@callbackFlow }
    val v = FloatArray(3); var have = false
    val listener = object : SensorEventListener {
        override fun onSensorChanged(e: SensorEvent) {
            for (i in 0..2) v[i] = if (have) AngleMath.lowPass(v[i], e.values[i], 0.15f) else e.values[i]
            have = true
            trySend(Accel(v[0], v[1], v[2]))
        }
        override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
    }
    sm.registerListener(listener, acc, SensorManager.SENSOR_DELAY_UI)
    awaitClose { sm.unregisterListener(listener) }
}
