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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.Composable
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
    private val sensorDefinitions =
        listOf(
            SensorDefinition(Sensor.TYPE_ACCELEROMETER, "Accelerometer", "m/s2"),
            SensorDefinition(Sensor.TYPE_GYROSCOPE, "Gyroscope", "rad/s"),
            SensorDefinition(Sensor.TYPE_MAGNETIC_FIELD, "Magnetic Field", "uT"),
        )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        sensorDefinitions.forEach { definition ->
            sensorReadings[definition.type] =
                SensorReading(available = sensorManager.getDefaultSensor(definition.type) != null)
        }

        setContent {
            WearApp(sensorDefinitions, sensorReadings)
        }
    }

    override fun onResume() {
        super.onResume()
        sensorDefinitions.forEach { definition ->
            sensorManager.getDefaultSensor(definition.type)?.let { sensor ->
                sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME)
            }
        }
    }

    override fun onPause() {
        sensorManager.unregisterListener(this)
        super.onPause()
    }

    override fun onSensorChanged(event: SensorEvent) {
        sensorReadings[event.sensor.type] =
            SensorReading(
                values = event.values.take(3),
                accuracy = event.accuracy,
                timestampNanos = event.timestamp,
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
            Text("Accuracy: ${reading?.accuracyLabel() ?: "Waiting"}")
        }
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
                SensorDefinition(Sensor.TYPE_ACCELEROMETER, "Accelerometer", "m/s2"),
                SensorDefinition(Sensor.TYPE_GYROSCOPE, "Gyroscope", "rad/s"),
                SensorDefinition(Sensor.TYPE_MAGNETIC_FIELD, "Magnetic Field", "uT"),
            ),
        sensorReadings =
            mapOf(
                Sensor.TYPE_ACCELEROMETER to
                    SensorReading(
                        values = listOf(0.12f, 9.71f, -0.48f),
                        accuracy = SensorManager.SENSOR_STATUS_ACCURACY_HIGH,
                        timestampNanos = 1L,
                    ),
            ),
    )
}

data class SensorDefinition(
    val type: Int,
    val label: String,
    val unit: String,
)

data class SensorReading(
    val values: List<Float> = emptyList(),
    val accuracy: Int = SensorManager.SENSOR_STATUS_UNRELIABLE,
    val timestampNanos: Long = 0L,
    val available: Boolean = true,
)

private fun SensorReading.accuracyLabel(): String =
    when (accuracy) {
        SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> "High"
        SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> "Medium"
        SensorManager.SENSOR_STATUS_ACCURACY_LOW -> "Low"
        SensorManager.SENSOR_STATUS_UNRELIABLE -> "Unreliable"
        else -> "Unknown"
    }

private fun Float.format(): String = String.format(Locale.US, "%.2f", this)
