/* While this template provides a good starting point for using Wear Compose, you can always
 * take a look at https://github.com/android/wear-os-samples/tree/main/ComposeStarter to find the
 * most up to date changes to the libraries and their usages.
 */

package com.example.wearosexprements.presentation

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import androidx.wear.compose.ui.tooling.preview.WearPreviewFontScales
import com.example.wearosexprements.presentation.theme.WearOSExprementsTheme
import java.util.Locale

class MainActivity : ComponentActivity(), SensorEventListener {
    private lateinit var sensorManager: SensorManager
    private val sensorReadings = mutableStateMapOf<Int, SensorReading>()
    private val sensorDefinitions = mutableStateListOf<SensorDefinition>()
    private val targetSensors =
        listOf(
            SensorTarget(Sensor.TYPE_ACCELEROMETER, "Accelerometer", "m/s2"),
            SensorTarget(Sensor.TYPE_GYROSCOPE, "Gyroscope", "rad/s"),
            SensorTarget(Sensor.TYPE_MAGNETIC_FIELD, "Magnetic Field", "uT"),
        )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        targetSensors.forEach { target ->
            val sensor = sensorManager.getDefaultSensor(target.type)
            sensorDefinitions += SensorDefinition.from(target, sensor)
            sensorReadings[target.type] = SensorReading(available = sensor != null)
        }

        setContent {
            WearApp(sensorDefinitions, sensorReadings)
        }
    }

    override fun onResume() {
        super.onResume()
        targetSensors.forEach { target ->
            sensorManager.getDefaultSensor(target.type)?.let { sensor ->
                sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME)
            }
        }
    }

    override fun onPause() {
        sensorManager.unregisterListener(this)
        super.onPause()
    }

    override fun onSensorChanged(event: SensorEvent) {
        val previous = sensorReadings[event.sensor.type]
        sensorReadings[event.sensor.type] =
            SensorReading(
                values = event.values.take(3),
                accuracy = event.accuracy,
                timestampNanos = event.timestamp,
                intervalMillis = previous?.intervalMillis(event.timestamp),
                available = true,
            )
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
        val current = sensorReadings[sensor.type] ?: return
        sensorReadings[sensor.type] = current.copy(accuracy = accuracy)
    }
}

@Composable
fun WearApp(
    sensorDefinitions: List<SensorDefinition>,
    sensorReadings: Map<Int, SensorReading>,
) {
    WearOSExprementsTheme {
        AppScaffold {
            val listState = rememberTransformingLazyColumnState()
            val transformationSpec = rememberTransformationSpec()
            ScreenScaffold(
                scrollState = listState,
            ) { contentPadding ->
                TransformingLazyColumn(contentPadding = contentPadding, state = listState) {
                    item {
                        ListHeader(
                            modifier =
                                Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
                            transformation = SurfaceTransformation(transformationSpec),
                        ) {
                            Text("Motion Sensors")
                        }
                    }
                    sensorDefinitions.forEach { definition ->
                        item {
                            SensorCard(
                                definition = definition,
                                reading = sensorReadings[definition.type],
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .transformedHeight(this, transformationSpec),
                                transformation = SurfaceTransformation(transformationSpec),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SensorCard(
    definition: SensorDefinition,
    reading: SensorReading?,
    modifier: Modifier = Modifier,
    transformation: SurfaceTransformation? = null,
) {
    Card(
        onClick = {},
        modifier = modifier,
        transformation = transformation,
        enabled = false,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 2.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(definition.label)
            if (reading?.available == false) {
                Text("Not available")
                return@Column
            }

            val values = reading?.values.orEmpty()
            AxisValue("X", values.getOrNull(0), definition.unit)
            AxisValue("Y", values.getOrNull(1), definition.unit)
            AxisValue("Z", values.getOrNull(2), definition.unit)
            if (definition.type == Sensor.TYPE_ACCELEROMETER) {
                InfoValue("|a|", values.magnitude()?.let { "${it.format()} ${definition.unit}" } ?: "--")
            }
            Text("Accuracy: ${reading?.accuracyLabel() ?: "Waiting"}")
            InfoValue("Rate", reading?.rateLabel() ?: "--")
            InfoValue("Sensor", definition.sensorName ?: "Not found")
            InfoValue("Vendor", definition.vendor ?: "--")
            InfoValue("Range", "${definition.maximumRange.format()} ${definition.unit}")
            InfoValue("Resolution", "${definition.resolution.format(4)} ${definition.unit}")
            InfoValue("Min delay", definition.minDelayLabel())
        }
    }
}

@Composable
private fun InfoValue(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label)
        Text(value)
    }
}

@Composable
private fun AxisValue(
    axis: String,
    value: Float?,
    unit: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(axis)
        Text("${value?.format() ?: "--"} $unit")
    }
}

@WearPreviewDevices
@WearPreviewFontScales
@Composable
fun DefaultPreview() {
    WearApp(
        sensorDefinitions =
            listOf(
                SensorDefinition(
                    type = Sensor.TYPE_ACCELEROMETER,
                    label = "Accelerometer",
                    unit = "m/s2",
                    sensorName = "Preview accelerometer",
                    vendor = "Preview",
                    maximumRange = 156.8f,
                    resolution = 0.001f,
                    minDelayMicros = 5000,
                ),
                SensorDefinition(
                    type = Sensor.TYPE_GYROSCOPE,
                    label = "Gyroscope",
                    unit = "rad/s",
                    sensorName = "Preview gyroscope",
                    vendor = "Preview",
                    maximumRange = 34.9f,
                    resolution = 0.001f,
                    minDelayMicros = 5000,
                ),
                SensorDefinition(
                    type = Sensor.TYPE_MAGNETIC_FIELD,
                    label = "Magnetic Field",
                    unit = "uT",
                    sensorName = "Preview magnetometer",
                    vendor = "Preview",
                    maximumRange = 1200f,
                    resolution = 0.15f,
                    minDelayMicros = 10000,
                ),
            ),
        sensorReadings =
            mapOf(
                Sensor.TYPE_ACCELEROMETER to
                    SensorReading(
                        values = listOf(0.12f, 9.71f, -0.48f),
                        accuracy = SensorManager.SENSOR_STATUS_ACCURACY_HIGH,
                        timestampNanos = 1L,
                        intervalMillis = 20f,
                    ),
            ),
    )
}

data class SensorTarget(
    val type: Int,
    val label: String,
    val unit: String,
)

data class SensorDefinition(
    val type: Int,
    val label: String,
    val unit: String,
    val sensorName: String? = null,
    val vendor: String? = null,
    val maximumRange: Float = 0f,
    val resolution: Float = 0f,
    val minDelayMicros: Int = 0,
) {
    companion object {
        fun from(
            target: SensorTarget,
            sensor: Sensor?,
        ): SensorDefinition =
            SensorDefinition(
                type = target.type,
                label = target.label,
                unit = target.unit,
                sensorName = sensor?.name,
                vendor = sensor?.vendor,
                maximumRange = sensor?.maximumRange ?: 0f,
                resolution = sensor?.resolution ?: 0f,
                minDelayMicros = sensor?.minDelay ?: 0,
            )
    }
}

data class SensorReading(
    val values: List<Float> = emptyList(),
    val accuracy: Int = SensorManager.SENSOR_STATUS_UNRELIABLE,
    val timestampNanos: Long = 0L,
    val intervalMillis: Float? = null,
    val available: Boolean = true,
) {
    fun intervalMillis(currentTimestampNanos: Long): Float? {
        if (timestampNanos == 0L) return null
        return (currentTimestampNanos - timestampNanos) / 1_000_000f
    }
}

private fun SensorReading.accuracyLabel(): String =
    when (accuracy) {
        SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> "High"
        SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> "Medium"
        SensorManager.SENSOR_STATUS_ACCURACY_LOW -> "Low"
        SensorManager.SENSOR_STATUS_UNRELIABLE -> "Unreliable"
        else -> "Unknown"
    }

private fun SensorReading.rateLabel(): String =
    intervalMillis
        ?.takeIf { it > 0f }
        ?.let { interval -> "${(1000f / interval).format(1)} Hz (${interval.format(1)} ms)" }
        ?: "--"

private fun SensorDefinition.minDelayLabel(): String =
    if (minDelayMicros > 0) {
        "${(minDelayMicros / 1000f).format(1)} ms"
    } else {
        "On change"
    }

private fun List<Float>.magnitude(): Float? {
    if (size < 3) return null
    return kotlin.math.sqrt((this[0] * this[0] + this[1] * this[1] + this[2] * this[2]).toDouble())
        .toFloat()
}

private fun Float.format(decimals: Int = 2): String =
    String.format(Locale.US, "%.${decimals}f", this)
