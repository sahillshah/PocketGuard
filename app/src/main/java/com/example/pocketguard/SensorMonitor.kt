package com.example.pocketguard

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

class SensorMonitor(
    context: Context,
    private val listener: SensorMonitorListener
) : SensorEventListener {

    interface SensorMonitorListener {
        fun onProximityChanged(value: Float)
        fun onLightChanged(value: Float)
        fun onMotionChanged(value: Float)
    }

    private val sensorManager =
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    private val proximitySensor =
        sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY)

    private val lightSensor =
        sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)

    private val accelerometerSensor =
        sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)


    fun startMonitoring() {

        proximitySensor?.let {
            sensorManager.registerListener(
                this,
                it,
                SensorManager.SENSOR_DELAY_NORMAL
            )
        }

        lightSensor?.let {
            sensorManager.registerListener(
                this,
                it,
                SensorManager.SENSOR_DELAY_NORMAL
            )
        }

        accelerometerSensor?.let {
            sensorManager.registerListener(
                this,
                it,
                SensorManager.SENSOR_DELAY_GAME
            )
        }
    }


    fun stopMonitoring() {
        sensorManager.unregisterListener(this)
    }


    override fun onSensorChanged(event: SensorEvent) {

        when (event.sensor.type) {

            Sensor.TYPE_PROXIMITY -> {
                val proximity = event.values[0]
                listener.onProximityChanged(proximity)
            }

            Sensor.TYPE_LIGHT -> {
                val light = event.values[0]
                listener.onLightChanged(light)
            }

            Sensor.TYPE_ACCELEROMETER -> {

                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]

                val magnitude =
                    kotlin.math.sqrt(
                        x * x +
                                y * y +
                                z * z
                    )

                listener.onMotionChanged(magnitude)
            }
        }
    }


    override fun onAccuracyChanged(
        sensor: Sensor?,
        accuracy: Int
    ) {
        // Accuracy changes are not required for this version.
    }
}