package com.example.sensor

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

data class CompassReading(
    val azimuthDegrees: Float = 0f,
    val accuracy: Int = SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM,
    val hasCompassSensor: Boolean = true,
    val needsCalibration: Boolean = false
)

class QiblaCompassManager(private val context: Context) {

    fun observeCompass(latitude: Double, longitude: Double): Flow<CompassReading> = callbackFlow {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnetSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        if (rotationSensor == null && (accelSensor == null || magnetSensor == null)) {
            trySend(CompassReading(azimuthDegrees = 0f, hasCompassSensor = false))
            awaitClose { }
            return@callbackFlow
        }

        val geomagneticField = GeomagneticField(
            latitude.toFloat(),
            longitude.toFloat(),
            0f,
            System.currentTimeMillis()
        )
        val declination = geomagneticField.declination

        val gravity = FloatArray(3)
        val geomagnetic = FloatArray(3)
        var hasGravity = false
        var hasMagnetic = false

        var sinAvg = 0.0
        var cosAvg = 1.0
        var initialized = false
        val alpha = 0.16

        fun emitSmoothed(rawMagneticAzimuthDeg: Double, accuracy: Int) {
            val trueNorthAzimuth = (rawMagneticAzimuthDeg + declination + 360.0) % 360.0
            val rad = trueNorthAzimuth * PI / 180.0
            if (!initialized) {
                sinAvg = sin(rad)
                cosAvg = cos(rad)
                initialized = true
            } else {
                sinAvg = (1.0 - alpha) * sinAvg + alpha * sin(rad)
                cosAvg = (1.0 - alpha) * cosAvg + alpha * cos(rad)
            }
            val smoothedDeg = ((atan2(sinAvg, cosAvg) * 180.0 / PI) + 360.0) % 360.0
            trySend(
                CompassReading(
                    azimuthDegrees = smoothedDeg.toFloat(),
                    accuracy = accuracy,
                    hasCompassSensor = true,
                    needsCalibration = accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW
                )
            )
        }

        val rotationMatrix = FloatArray(9)
        val orientation = FloatArray(3)

        val listener = object : SensorEventListener {
            private var lastAccuracy = SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM

            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        SensorManager.getOrientation(rotationMatrix, orientation)
                        val azimuthDeg = Math.toDegrees(orientation[0].toDouble())
                        emitSmoothed(azimuthDeg, lastAccuracy)
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(event.values, 0, gravity, 0, 3)
                        hasGravity = true
                        if (hasMagnetic && SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)) {
                            SensorManager.getOrientation(rotationMatrix, orientation)
                            emitSmoothed(Math.toDegrees(orientation[0].toDouble()), lastAccuracy)
                        }
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                        hasMagnetic = true
                        if (hasGravity && SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)) {
                            SensorManager.getOrientation(rotationMatrix, orientation)
                            emitSmoothed(Math.toDegrees(orientation[0].toDouble()), lastAccuracy)
                        }
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
                if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD || sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                    lastAccuracy = accuracy
                }
            }
        }

        if (rotationSensor != null) {
            sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
        } else {
            sensorManager.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_UI)
            sensorManager.registerListener(listener, magnetSensor, SensorManager.SENSOR_DELAY_UI)
        }

        awaitClose {
            sensorManager.unregisterListener(listener)
        }
    }
}
