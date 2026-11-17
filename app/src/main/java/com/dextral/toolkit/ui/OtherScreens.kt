package com.dextral.toolkit.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.dextral.toolkit.Prefs
import com.dextral.toolkit.core.RulerMath
import com.dextral.toolkit.core.SoundMath
import com.dextral.toolkit.sensors.Capabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import kotlin.math.roundToInt

// ---------------------------------------------------------------- Ruler

private data class Reference(val name: String, val mm: Double, val round: Boolean)

private val REFERENCES = listOf(
    Reference("Bank card (85.6 mm wide)", 85.6, false),
    Reference("US quarter (24.26 mm)", 24.26, true),
    Reference("1 euro coin (23.25 mm)", 23.25, true),
)

@Composable
fun RulerScreen(prefs: Prefs) {
    val ctx = LocalContext.current
    val dm = ctx.resources.displayMetrics
    val xdpi = (if (dm.xdpi > 50f) dm.xdpi else dm.densityDpi.toFloat()).toDouble()
    val ydpi = (if (dm.ydpi > 50f) dm.ydpi else dm.densityDpi.toFloat()).toDouble()
    var scale by remember { mutableFloatStateOf(prefs.rulerScale) }
    var inches by remember { mutableStateOf(prefs.rulerInches) }
    var calibrating by remember { mutableStateOf(false) }
    val fg = MaterialTheme.colorScheme.onSurface
    val accent = MaterialTheme.colorScheme.secondary

    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { textSize = 13.sp.toPx(); color = fg.toArgb() }
            val pxPerMmY = RulerMath.mmToPx(1.0, ydpi * scale).toFloat()
            val pxPerMmX = RulerMath.mmToPx(1.0, xdpi * scale).toFloat()
            // Ticks run along the left edge (vertical) and the top edge (horizontal).
            fun ticks(lengthPx: Float, pxPerMm: Float, vertical: Boolean) {
                val unitMm = if (inches) RulerMath.MM_PER_INCH else 10.0
                val step = if (inches) 16 else 10 // subdivisions per unit
                val subMm = unitMm / step
                var i = 0
                while (true) {
                    val pos = (i * subMm * pxPerMm).toFloat()
                    if (pos > lengthPx) break
                    val major = i % step == 0
                    val half = i % (step / 2) == 0
                    val len = if (major) 56f else if (half) 38f else if (inches && i % 2 == 0) 28f else 20f
                    if (vertical) drawLine(fg, Offset(0f, pos), Offset(len, pos), if (major) 3f else 1.5f)
                    else drawLine(fg, Offset(pos, 0f), Offset(pos, len), if (major) 3f else 1.5f)
                    if (major && i > 0) {
                        val label = (i / step).toString()
                        if (vertical) drawContext.canvas.nativeCanvas.drawText(label, len + 8f, pos + paint.textSize / 3, paint)
                        else drawContext.canvas.nativeCanvas.drawText(label, pos - paint.measureText(label) / 2, len + paint.textSize + 4f, paint)
                    }
                    i++
                }
            }
            ticks(size.height, pxPerMmY, true)
            ticks(size.width, pxPerMmX, false)
        }
        Column(Modifier.align(Alignment.Center).padding(start = 60.dp, top = 60.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(if (inches) "inches" else "centimetres", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = accent)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button({ inches = !inches; prefs.rulerInches = inches }) { Text(if (inches) "Switch to cm" else "Switch to inch") }
                OutlinedButton({ calibrating = true }) { Text("Calibrate") }
            }
            Text("Many phones report wrong screen size. Calibrate against a bank card or coin for accurate readings.", style = MaterialTheme.typography.bodySmall)
            if (scale != 1f) Text("Calibrated: x%.3f".format(scale), style = MaterialTheme.typography.bodySmall)
        }
    }

    if (calibrating) {
        var ref by remember { mutableStateOf(REFERENCES[0]) }
        // width of the reference shape on screen, in px; the user stretches it until it matches the real object
        var widthPx by remember(ref) { mutableFloatStateOf(RulerMath.mmToPx(ref.mm, xdpi * scale).toFloat()) }
        val maxPx = dm.widthPixels * 0.9f
        AlertDialog(
            onDismissRequest = { calibrating = false },
            title = { Text("Calibrate ruler") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Lay your card or coin on the screen and drag the slider until the outline matches its width exactly.")
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        REFERENCES.forEachIndexed { i, r -> TextButton({ ref = r }) { Text(if (r === ref) "● ${i + 1}" else "○ ${i + 1}") } }
                    }
                    Text(ref.name, style = MaterialTheme.typography.bodySmall)
                    val line = fg
                    val w = widthPx
                    Canvas(Modifier.fillMaxWidth().height(140.dp)) {
                        val h = if (ref.round) w else w * 53.98f / 85.6f
                        val tl = Offset(8f, 8f)
                        if (ref.round) drawCircle(line, w / 2, tl + Offset(w / 2, w / 2), style = Stroke(3f))
                        else drawRoundRect(line, tl, Size(w, h), CornerRadius(12f), style = Stroke(3f))
                    }
                    Slider(widthPx, { widthPx = it }, valueRange = (maxPx * 0.2f)..maxPx)
                }
            },
            confirmButton = {
                TextButton({
                    scale = RulerMath.calibrationScale(ref.mm, widthPx.toDouble(), xdpi).toFloat().coerceIn(0.5f, 2f)
                    prefs.rulerScale = scale
                    calibrating = false
                }) { Text("Save") }
            },
            dismissButton = {
                Row {
                    TextButton({ scale = 1f; prefs.rulerScale = 1f; calibrating = false }) { Text("Reset") }
                    TextButton({ calibrating = false }) { Text("Cancel") }
                }
            },
        )
    }
}

// ---------------------------------------------------------------- Sound meter

@Composable
fun SoundScreen(caps: Capabilities) {
    if (!caps.microphone) {
        NoSensorCard("The sound meter (microphone)", "A microphone is needed to measure noise.")
        return
    }
    val ctx = LocalContext.current
    var granted by remember { mutableStateOf(ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) }
    var denied by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it; denied = !it }
    var running by remember { mutableStateOf(false) }
    var db by remember { mutableFloatStateOf(0f) }
    var minDb by remember { mutableFloatStateOf(Float.NaN) }
    var maxDb by remember { mutableFloatStateOf(Float.NaN) }
    var sum by remember { mutableFloatStateOf(0f) }
    var n by remember { mutableIntStateOf(0) }

    // Samples are read, reduced to one number and discarded; nothing is stored or sent. Stops when the tab/app leaves.
    LaunchedEffect(running, granted) {
        if (!running || !granted) return@LaunchedEffect
        withContext(Dispatchers.IO) {
            val rate = 44100
            val min = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
            if (min <= 0) return@withContext
            val rec = try {
                @Suppress("MissingPermission")
                AudioRecord(MediaRecorder.AudioSource.MIC, rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(min, rate / 4))
            } catch (_: Exception) { null }
            if (rec == null || rec.state != AudioRecord.STATE_INITIALIZED) { rec?.release(); return@withContext }
            val buf = ShortArray(rate / 4)
            try {
                rec.startRecording()
                while (isActive) {
                    val read = rec.read(buf, 0, buf.size)
                    if (read <= 0) continue
                    val v = SoundMath.rmsToDb(SoundMath.rms(buf, read)).toFloat()
                    withContext(Dispatchers.Main) {
                        db = v
                        minDb = if (minDb.isNaN()) v else minOf(minDb, v)
                        maxDb = if (maxDb.isNaN()) v else maxOf(maxDb, v)
                        sum += v; n++
                    }
                }
            } finally {
                rec.stop(); rec.release()
            }
        }
    }
    DisposableEffect(Unit) { onDispose { running = false } }

    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)) {
        Text("%.0f dB".format(db), fontSize = 64.sp, fontWeight = FontWeight.Bold)
        Text(if (running) SoundMath.label(db.toDouble()) else "Stopped", color = MaterialTheme.colorScheme.secondary)
        if (n > 0) Text("min %.0f   avg %.0f   max %.0f".format(minDb, sum / n, maxDb))
        if (!granted) {
            Text("The microphone is used only while you measure here. Audio is never saved or sent anywhere.", style = MaterialTheme.typography.bodySmall)
            Button({ launcher.launch(Manifest.permission.RECORD_AUDIO) }) { Text("Allow microphone") }
            if (denied) Text("Microphone permission denied. You can allow it in the phone's app settings.", style = MaterialTheme.typography.bodySmall)
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button({ running = !running }) { Text(if (running) "Stop" else "Start") }
                OutlinedButton({ minDb = Float.NaN; maxDb = Float.NaN; sum = 0f; n = 0 }) { Text("Reset") }
            }
        }
        Text("Approximate only: phone microphones and auto-gain differ, so readings can be off by 10 dB or more. Not for safety or legal use.", style = MaterialTheme.typography.bodySmall)
    }
}

// ---------------------------------------------------------------- Flashlight

@Composable
fun FlashlightScreen(caps: Capabilities) {
    if (!caps.flashlight) {
        NoSensorCard("The flashlight (camera flash)", "This phone has no camera flash LED.")
        return
    }
    val ctx = LocalContext.current
    val cm = remember { ctx.getSystemService(Context.CAMERA_SERVICE) as CameraManager }
    val cameraId = remember {
        runCatching { cm.cameraIdList.firstOrNull { cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true } }.getOrNull()
    }
    var on by remember { mutableStateOf(false) }
    var available by remember { mutableStateOf(true) }
    if (cameraId == null) {
        NoSensorCard("The flashlight", "No usable flash was found.")
        return
    }
    DisposableEffect(cameraId) {
        val cb = object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(id: String, enabled: Boolean) { if (id == cameraId) { on = enabled; available = true } }
            override fun onTorchModeUnavailable(id: String) { if (id == cameraId) available = false }
        }
        cm.registerTorchCallback(cb, Handler(Looper.getMainLooper()))
        onDispose { cm.unregisterTorchCallback(cb) }
    }
    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)) {
        Button(
            onClick = { runCatching { cm.setTorchMode(cameraId, !on) } },
            enabled = available,
            modifier = Modifier.size(160.dp),
            shape = androidx.compose.foundation.shape.CircleShape,
        ) { Text(if (on) "ON" else "OFF", fontSize = 32.sp, fontWeight = FontWeight.Bold) }
        Text(if (!available) "The flash is in use by another app." else if (on) "Tap to turn off" else "Tap to turn on")
    }
}
