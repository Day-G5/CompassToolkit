package com.dextral.toolkit.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.GeomagneticField
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dextral.toolkit.Prefs
import com.dextral.toolkit.core.AngleMath
import com.dextral.toolkit.sensors.Capabilities
import com.dextral.toolkit.sensors.CompassReading
import com.dextral.toolkit.sensors.compassFlow
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun NoSensorCard(what: String, detail: String) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp)) {
                Text("Your phone doesn't have this sensor", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("$what isn't available on this device. $detail", Modifier.padding(top = 8.dp))
                Text("The other tools still work.", Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

private fun lastKnown(context: Context): Location? {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) return null
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    return try {
        lm.getProviders(true).mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }.maxByOrNull { it.time }
    } catch (_: SecurityException) { null }
}

@Composable
fun CompassScreen(caps: Capabilities, prefs: Prefs) {
    if (!caps.compass) {
        NoSensorCard("The compass (magnetometer)", "Without a magnetic sensor a phone can't find north.")
        return
    }
    val ctx = LocalContext.current
    val reading: CompassReading? by remember { compassFlow(ctx) }.collectAsStateWithLifecycle(null)
    var wantTrue by remember { mutableStateOf(prefs.trueNorth) }
    var locked by remember { mutableStateOf<Double?>(null) }
    var locationTick by remember { mutableStateOf(0) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        wantTrue = granted; prefs.trueNorth = granted; locationTick++
    }
    // Declination is computed once from the last known (coarse) fix; nothing is stored or sent.
    val declination by produceState<Double?>(null, wantTrue, locationTick) {
        value = if (!wantTrue) null else lastKnown(ctx)?.let {
            GeomagneticField(it.latitude.toFloat(), it.longitude.toFloat(), it.altitude.toFloat(), System.currentTimeMillis()).declination.toDouble()
        }
    }
    val trueActive = wantTrue && declination != null
    val heading = reading?.let { if (trueActive) AngleMath.toTrueNorth(it.magneticDeg, declination!!) else it.magneticDeg } ?: 0.0
    val low = reading?.let { it.accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW } ?: false

    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("${heading.roundToInt() % 360}° ${AngleMath.cardinal(heading)}", fontSize = 44.sp, fontWeight = FontWeight.Bold)
        Text(if (trueActive) "True north (declination %+.1f°)".format(declination) else "Magnetic north", style = MaterialTheme.typography.bodySmall)
        Dial(heading, locked, Modifier.size(280.dp))
        locked?.let {
            val off = AngleMath.delta(it, heading)
            Text("Locked ${it.roundToInt() % 360}° — you are %+.0f° off".format(off), color = MaterialTheme.colorScheme.secondary)
        }
        if (low) Card { Text("Compass needs calibration: move your phone in a figure-8 (∞) a few times, away from metal and magnets.", Modifier.padding(12.dp)) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (locked == null) Button({ locked = heading }) { Text("Lock bearing") } else OutlinedButton({ locked = null }) { Text("Unlock") }
            Text("True north")
            Switch(wantTrue, { on ->
                if (!on) { wantTrue = false; prefs.trueNorth = false }
                else if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) { wantTrue = true; prefs.trueNorth = true }
                else launcher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
            })
        }
        if (wantTrue && declination == null) Text("No location fix yet — showing magnetic north. Open a maps app once to get one.", style = MaterialTheme.typography.bodySmall)
        if (reading == null) Text("Waiting for sensor…", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun Dial(heading: Double, locked: Double?, modifier: Modifier) {
    val fg = MaterialTheme.colorScheme.onSurface
    val accent = MaterialTheme.colorScheme.secondary
    val primary = MaterialTheme.colorScheme.primary
    Canvas(modifier) {
        val c = center; val r = size.minDimension / 2f - 8f
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = android.graphics.Paint.Align.CENTER; textSize = 18.sp.toPx(); color = fg.toArgb()
        }
        drawCircle(fg.copy(alpha = 0.4f), r, c, style = androidx.compose.ui.graphics.drawscope.Stroke(3f))
        rotate(-heading.toFloat(), c) {
            for (d in 0 until 360 step 10) {
                val major = d % 90 == 0
                val a = Math.toRadians(d.toDouble() - 90.0)
                val len = if (major) 22f else if (d % 30 == 0) 16f else 9f
                drawLine(if (d == 0) accent else fg, c + Offset(cos(a).toFloat(), sin(a).toFloat()) * (r - len), c + Offset(cos(a).toFloat(), sin(a).toFloat()) * r, if (major) 4f else 2f)
                if (major) {
                    val label = arrayOf("N", "E", "S", "W")[d / 90]
                    val p = c + Offset(cos(a).toFloat(), sin(a).toFloat()) * (r - 44f)
                    rotate(d.toFloat(), p) { drawContext.canvas.nativeCanvas.drawText(label, p.x, p.y + 7.sp.toPx(), paint) }
                }
            }
            locked?.let { l -> marker(c, r, l, accent) }
        }
        // fixed pointer at the top (the direction the phone's top edge faces)
        drawLine(primary, c, Offset(c.x, c.y - r + 26f), 8f)
        drawCircle(primary, 10f, c)
    }
}

private fun DrawScope.marker(c: Offset, r: Float, deg: Double, color: Color) {
    val a = Math.toRadians(deg - 90.0)
    val dir = Offset(cos(a).toFloat(), sin(a).toFloat())
    drawLine(color, c + dir * (r * 0.55f), c + dir * r, 6f)
    drawCircle(color, 9f, c + dir * r)
}
