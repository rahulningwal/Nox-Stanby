package com.example.system

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AmbientLightMonitor(context: Context) {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val lightSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_LIGHT)

    val isSupported: Boolean = lightSensor != null

    private val _lux = MutableStateFlow<Float?>(null)
    val lux: StateFlow<Float?> = _lux.asStateFlow()

    private var activeClients = 0
    private var listening = false

    private val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent?) {
            val value = event?.values?.firstOrNull() ?: return
            _lux.value = value.coerceAtLeast(0f)
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    @Synchronized
    fun start() {
        activeClients += 1
        if (listening || lightSensor == null) return
        sensorManager?.registerListener(listener, lightSensor, SensorManager.SENSOR_DELAY_NORMAL)
        listening = true
    }

    @Synchronized
    fun stop() {
        if (activeClients <= 0) return
        activeClients -= 1
        if (activeClients > 0 || !listening) return
        sensorManager?.unregisterListener(listener)
        listening = false
    }

    companion object {
        fun luxToBrightness(lux: Float): Float {
            return when {
                lux <= 2f -> 0.08f
                lux <= 15f -> 0.18f
                lux <= 60f -> 0.35f
                lux <= 200f -> 0.55f
                lux <= 600f -> 0.78f
                else -> 1.0f
            }
        }
    }
}
