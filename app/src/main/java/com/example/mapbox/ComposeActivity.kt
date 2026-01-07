package com.example.mapbox

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.view.animation.Animation
import android.view.animation.RotateAnimation
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class ComposeActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private var magnetometer: Sensor? = null

    private val accelerometerReading = FloatArray(3)
    private val magnetometerReading = FloatArray(3)
    private val rotationMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)

    private lateinit var ivNeedle: ImageView
    private lateinit var tvDegree: TextView
    private lateinit var tvDirection: TextView

    private var currentDegree = 0f

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_compose)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Initialize views
        ivNeedle = findViewById(R.id.ivNeedle)
        tvDegree = findViewById(R.id.tvDegree)
        tvDirection = findViewById(R.id.tvDirection)

        // Initialize sensors
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
    }

    override fun onResume() {
        super.onResume()
        // Register sensor listeners when activity is active
        accelerometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
        magnetometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    override fun onPause() {
        super.onPause()
        // Unregister sensor listeners to save battery
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event?.let {
            when (it.sensor.type) {
                Sensor.TYPE_ACCELEROMETER -> {
                    System.arraycopy(it.values, 0, accelerometerReading, 0, accelerometerReading.size)
                }
                Sensor.TYPE_MAGNETIC_FIELD -> {
                    System.arraycopy(it.values, 0, magnetometerReading, 0, magnetometerReading.size)
                }
            }
            updateCompass()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Handle sensor accuracy changes if needed
        // You can show a message to user if accuracy is low
        when (accuracy) {
            SensorManager.SENSOR_STATUS_UNRELIABLE -> {
                // Sensor data is unreliable
            }
            SensorManager.SENSOR_STATUS_ACCURACY_LOW -> {
                // Low accuracy
            }
            SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> {
                // Medium accuracy
            }
            SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> {
                // High accuracy
            }
        }
    }

    private fun updateCompass() {
        SensorManager.getRotationMatrix(
            rotationMatrix,
            null,
            accelerometerReading,
            magnetometerReading
        )

        SensorManager.getOrientation(rotationMatrix, orientationAngles)

        // Convert radians to degrees
        var azimuth = Math.toDegrees(orientationAngles[0].toDouble()).toFloat()

        // Normalize to 0-360
        azimuth = (azimuth + 360) % 360

        // Smooth rotation animation
        val rotateAnimation = RotateAnimation(
            currentDegree,
            -azimuth,
            Animation.RELATIVE_TO_SELF, 0.5f,
            Animation.RELATIVE_TO_SELF, 0.5f
        )
        rotateAnimation.duration = 250
        rotateAnimation.fillAfter = true

        ivNeedle.startAnimation(rotateAnimation)
        currentDegree = -azimuth

        // Update degree text
        tvDegree.text = "${azimuth.toInt()}°"

        // Update direction text
        tvDirection.text = getDirection(azimuth)
    }

    private fun getDirection(azimuth: Float): String {
        return when {
            azimuth >= 337.5 || azimuth < 22.5 -> "North"
            azimuth >= 22.5 && azimuth < 67.5 -> "North-East"
            azimuth >= 67.5 && azimuth < 112.5 -> "East"
            azimuth >= 112.5 && azimuth < 157.5 -> "South-East"
            azimuth >= 157.5 && azimuth < 202.5 -> "South"
            azimuth >= 202.5 && azimuth < 247.5 -> "South-West"
            azimuth >= 247.5 && azimuth < 292.5 -> "West"
            azimuth >= 292.5 && azimuth < 337.5 -> "North-West"
            else -> "Unknown"
        }
    }
}