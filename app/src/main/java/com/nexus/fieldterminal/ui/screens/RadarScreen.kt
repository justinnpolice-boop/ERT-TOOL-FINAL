package com.nexus.fieldterminal.ui.screens

import android.content.Context
import android.graphics.Paint
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.nexus.fieldterminal.gps.GpsTracker
import com.nexus.fieldterminal.ui.components.ertText
import com.nexus.fieldterminal.ui.theme.ErtColors

/** Brújula real: sensor de rotación (si existe) o rumbo GPS en movimiento. Sin objetivos simulados. */
@Composable
fun RadarScreen() {
    val ctx = LocalContext.current
    val gps by GpsTracker.state.collectAsState()
    var hd by remember { mutableStateOf<Float?>(null) }
    val sm = remember { ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    val sensor = remember { sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) }
    DisposableEffect(Unit) {
        val l = object : SensorEventListener {
            val rm = FloatArray(9); val o = FloatArray(3)
            override fun onSensorChanged(e: SensorEvent) {
                SensorManager.getRotationMatrixFromVector(rm, e.values); SensorManager.getOrientation(rm, o)
                hd = ((Math.toDegrees(o[0].toDouble()) + 360) % 360).toFloat()
            }
            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        if (sensor != null) sm.registerListener(l, sensor, SensorManager.SENSOR_DELAY_GAME)
        onDispose { sm.unregisterListener(l) }
    }
    val moving = (gps.speedKmh ?: 0f) > 3f && gps.bearing != null
    val dir = if (moving) gps.bearing else (hd ?: gps.bearing)
    val src = if (moving) "RUMBO GPS" else if (hd != null) "BRÚJULA (sensor, asume equipo horizontal)" else if (gps.bearing != null) "RUMBO GPS (último)" else null
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(260.dp)) {
            val c = center; val r = size.minDimension / 2 - 4f
            listOf(1f, .66f, .33f).forEach { drawCircle(ErtColors.Cyan, r * it, c, style = Stroke(3f)) }
            if (dir != null) {
                val p = Paint().apply { textSize = 40f; textAlign = Paint.Align.CENTER; isAntiAlias = true }
                rotate(-dir, c) {
                    listOf("N", "E", "S", "O").forEachIndexed { i, t ->
                        rotate(i * 90f, c) { p.color = if (i == 0) android.graphics.Color.parseColor("#F2B705") else android.graphics.Color.WHITE
                            drawIntoCanvas { it.nativeCanvas.drawText(t, c.x, c.y - r * 0.78f, p) } }
                    }
                }
                val a = Path().apply { moveTo(c.x, c.y - r * 0.5f); lineTo(c.x - 14f, c.y + 14f); lineTo(c.x + 14f, c.y + 14f); close() }
                drawPath(a, ErtColors.Gold)
            }
        }
        Column {
            Text(dir?.let { "RUMBO %.0f°".format(it) } ?: "SIN RUMBO", style = ertText(30, ErtColors.Gold, true))
            Text(src ?: "Sin sensor de brújula ni rumbo GPS (hay que moverse). No se muestran objetivos falsos.", style = ertText(15, ErtColors.Dim))
            Text("Norte magnético (sin corrección de declinación)", style = ertText(13, ErtColors.Dim))
            Text("VELOCIDAD ${gps.speedKmh?.let { "%.0f km/h".format(it) } ?: "—"}", style = ertText(20))
            Text(gps.status, style = ertText(18, if (gps.status == "GPS ACTIVE") ErtColors.Ok else ErtColors.Warning))
        }
    }
}
