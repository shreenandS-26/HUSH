package org.relay.mesh.core.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.util.Log
import kotlin.math.sqrt

class DisasterSensorManager(
    private val context: Context,
    private val onDisasterDetected: (reason: String) -> Unit
) : SensorEventListener {

    companion object {
        private const val TAG = "DisasterSensor"
        private const val SHAKE_THRESHOLD_ACCELERATION = 15.0f // m/s^2 (Earthquake / structural collapse impact)
        private const val SHAKE_COOLDOWN_MS = 10000L // 10 second cooldown between auto-SOS triggers
    }

    private var sensorManager: SensorManager? = null
    private var accelerometer: Sensor? = null
    private var lastShakeTimestamp: Long = 0L
    private var isListening = false

    fun startListening() {
        if (isListening) return
        try {
            sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            accelerometer?.let {
                sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
                isListening = true
                Log.d(TAG, "Disaster accelerometer sensor active and listening for seismic shock threshold (>15 m/s²)")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to initialize accelerometer sensor: ${e.message}")
        }
    }

    fun stopListening() {
        if (!isListening) return
        try {
            sensorManager?.unregisterListener(this)
            isListening = false
            Log.d(TAG, "Disaster sensor stopped listening")
        } catch (_: Exception) {}
    }

    fun simulateDisasterEvent() {
        Log.d(TAG, "Manual Disaster Simulation triggered by user")
        onDisasterDetected.invoke("SIMULATED DISASTER: Seismic earthquake event triggered by hackathon simulator. Device shock threshold exceeded (>15.0 m/s²).")
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || event.sensor.type != Sensor.TYPE_ACCELEROMETER) return

        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]

        // Calculate total acceleration magnitude minus gravity (~9.8 m/s^2)
        val accelerationVector = sqrt((x * x + y * y + z * z).toDouble()).toFloat()
        val netAcceleration = kotlin.math.abs(accelerationVector - SensorManager.GRAVITY_EARTH)

        val currentTime = System.currentTimeMillis()
        if (netAcceleration > SHAKE_THRESHOLD_ACCELERATION) {
            if (currentTime - lastShakeTimestamp > SHAKE_COOLDOWN_MS) {
                lastShakeTimestamp = currentTime
                Log.w(TAG, "Disaster detected! Net Acceleration: $netAcceleration m/s²")
                onDisasterDetected.invoke(
                    "AUTOMATIC SEISMIC SOS: Accelerometer registered heavy impact / earthquake shock (${String.format("%.1f", netAcceleration)} m/s²)."
                )
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
