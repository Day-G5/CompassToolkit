package com.dextral.toolkit.ui

import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dextral.toolkit.Prefs
import com.dextral.toolkit.core.LevelMath
import com.dextral.toolkit.sensors.Accel
import com.dextral.toolkit.sensors.Capabilities
import com.dextral.toolkit.sensors.accelFlow
import kotlin.math.cos
import kotlin.math.sin

private val LevelGreen = Color(0xFF2E9E5B)

private fun vibrate(ctx: Context) {
    val v = ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
    if (v.hasVibrator()) v.vibrate(VibrationEffect.createOneShot(40, VibrationEffect.DEFAULT_AMPLITUDE))
}

@Composable
fun LevelScreen(caps: Capabilities, prefs: Prefs) {
    if (!caps.tilt) {
        NoSensorCard("The bubble level (accelerometer)", "A tilt sensor is needed to measure angles.")
        return
    }
    val ctx = LocalContext.current
    val accel: Accel? by remember { accelFlow(ctx) }.collectAsStateWithLifecycle(null)
    var barMode by remember { mutableStateOf(false) }
    var vibrateOn by remember { mutableStateOf(prefs.vibrateLevel) }
    var zx by remember { mutableStateOf(prefs.zero("lvx")) }
    var zy by remember { mutableStateOf(prefs.zero("lvy")) }
    var zb by remember { mutableStateOf(prefs.zero("lvb")) }

    val a = accel ?: Accel(0f, 0f, 9.81f)
    val (rx, ry) = LevelMath.surfaceTilt(a.x, a.y, a.z)
    val tx = rx - zx; val ty = ry - zy
    val bar = LevelMath.barAngle(a.x, a.y) - zb
    val level = if (barMode) LevelMath.isLevel(bar) else LevelMath.isLevel(tx) && LevelMath.isLevel(ty)

    LaunchedEffect(level, vibrateOn, accel != null) { if (level && vibrateOn && accel != null) vibrate(ctx) }

    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(!barMode, { barMode = false }, { Text("Surface") })
            FilterChip(barMode, { barMode = true }, { Text("Bar (on edge)") })
        }
        val tint = if (level) LevelGreen else MaterialTheme.colorScheme.secondary
        val ring = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
        if (!barMode) {
            Canvas(Modifier.size(260.dp)) {
                val c = center; val r = size.minDimension / 2f - 6f
                drawCircle(ring, r, c, style = Stroke(4f))
                drawCircle(ring, r / 2, c, style = Stroke(2f))
                drawLine(ring, Offset(c.x - r, c.y), Offset(c.x + r, c.y), 1.5f)
                drawLine(ring, Offset(c.x, c.y - r), Offset(c.x, c.y + r), 1.5f)
                // bubble drifts toward the high side: x follows the reading, y is flipped (screen y grows downward)
                val bx = c.x + LevelMath.bubble(tx).toFloat() * (r - 24f)
                val by = c.y - LevelMath.bubble(ty).toFloat() * (r - 24f)
                drawCircle(tint, 24f, Offset(bx, by))
            }
            Text("X %+.1f°   Y %+.1f°".format(tx, ty), fontSize = 28.sp, fontWeight = FontWeight.Bold)
        } else {
            Canvas(Modifier.fillMaxWidth().height(90.dp)) {
                val w = size.width; val cy = size.height / 2
                drawRoundRect(ring, Offset(8f, cy - 26f), Size(w - 16f, 52f), androidx.compose.ui.geometry.CornerRadius(26f), style = Stroke(4f))
                drawLine(ring, Offset(w / 2 - 28f, cy - 26f), Offset(w / 2 - 28f, cy + 26f), 2f)
                drawLine(ring, Offset(w / 2 + 28f, cy - 26f), Offset(w / 2 + 28f, cy + 26f), 2f)
                drawCircle(tint, 22f, Offset(w / 2 + LevelMath.bubble(bar, 15.0).toFloat() * (w / 2 - 50f), cy))
            }
            Text("%+.1f°".format(bar), fontSize = 40.sp, fontWeight = FontWeight.Bold)
            Text("Stand the phone on its edge against the surface.", style = MaterialTheme.typography.bodySmall)
        }
        Text(if (level) "Level" else "Not level", color = tint, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Button({
                if (barMode) { zb = (LevelMath.barAngle(a.x, a.y)).toFloat(); prefs.setZero("lvb", zb) }
                else { zx = rx.toFloat(); zy = ry.toFloat(); prefs.setZero("lvx", zx); prefs.setZero("lvy", zy) }
            }) { Text("Zero here") }
            OutlinedButton({ zx = 0f; zy = 0f; zb = 0f; prefs.setZero("lvx", 0f); prefs.setZero("lvy", 0f); prefs.setZero("lvb", 0f) }) { Text("Reset") }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Vibrate when level"); Switch(vibrateOn, { vibrateOn = it; prefs.vibrateLevel = it })
        }
        if (accel == null) Text("Waiting for sensor…", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun ProtractorScreen(caps: Capabilities, prefs: Prefs) {
    if (!caps.tilt) {
        NoSensorCard("The inclinometer (accelerometer)", "A tilt sensor is needed to measure angles.")
        return
    }
    val ctx = LocalContext.current
    val accel: Accel? by remember { accelFlow(ctx) }.collectAsStateWithLifecycle(null)
    var held by remember { mutableStateOf<Double?>(null) }
    var zero by remember { mutableStateOf(prefs.zero("incl")) }
    val a = accel ?: Accel(0f, 0f, 9.81f)
    val raw = LevelMath.elevation(a.x, a.y, a.z)
    val angle = held ?: (raw - zero)
    val fg = MaterialTheme.colorScheme.onSurface
    val accent = MaterialTheme.colorScheme.secondary

    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Canvas(Modifier.fillMaxWidth().height(220.dp)) {
            val c = Offset(size.width / 2, size.height - 12f); val r = minOf(size.width / 2 - 12f, size.height - 24f)
            drawArc(fg.copy(alpha = 0.5f), 180f, 180f, false, Offset(c.x - r, c.y - r), Size(2 * r, 2 * r), style = Stroke(4f))
            for (d in 0..180 step 10) {
                val t = Math.toRadians(180.0 + d)
                val len = if (d % 30 == 0) 22f else 12f
                drawLine(fg, c + Offset(cos(t).toFloat(), sin(t).toFloat()) * (r - len), c + Offset(cos(t).toFloat(), sin(t).toFloat()) * r, 2f)
            }
            // needle: 0° points right (phone flat), +90° straight up; negative angles dip below the baseline and clamp there
            val t = Math.toRadians(-angle.coerceIn(-90.0, 90.0))
            drawLine(accent, c, c + Offset(cos(t).toFloat(), sin(t).toFloat()) * (r - 6f), 6f)
            drawCircle(accent, 9f, c)
        }
        Text("%+.1f°".format(angle), fontSize = 48.sp, fontWeight = FontWeight.Bold)
        Text("Aim the phone's top edge at what you want to measure (a roof, a tree). Hold keeps the reading.", style = MaterialTheme.typography.bodySmall)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (held == null) Button({ held = raw - zero }) { Text("Hold") } else OutlinedButton({ held = null }) { Text("Release") }
            OutlinedButton({ zero = raw.toFloat(); prefs.setZero("incl", zero); held = null }) { Text("Zero here") }
            OutlinedButton({ zero = 0f; prefs.setZero("incl", 0f) }) { Text("Reset") }
        }
        if (accel == null) Text("Waiting for sensor…", style = MaterialTheme.typography.bodySmall)
    }
}
