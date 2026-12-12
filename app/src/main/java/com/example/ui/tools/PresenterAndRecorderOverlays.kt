package com.example.ui.tools

import android.Manifest
import android.content.pm.PackageManager
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.CoralRecord
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SlateDark
import kotlin.math.roundToInt

@Composable
fun LiveFaceCamBubble(
    round: Boolean,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val hasCameraPermission = remember(context) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    }
    var posX by remember { mutableFloatStateOf(24f) }
    var posY by remember { mutableFloatStateOf(190f) }
    val shape = if (round) CircleShape else RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .offset { IntOffset(posX.roundToInt(), posY.roundToInt()) }
            .size(92.dp)
            .shadow(8.dp, shape)
            .clip(shape)
            .background(SlateDark)
            .border(2.5.dp, Color.White, shape)
            .pointerInput(Unit) {
                detectDragGestures { change, drag ->
                    change.consume()
                    posX += drag.x
                    posY += drag.y
                }
            }
            .testTag("face_cam_bubble")
    ) {
        if (hasCameraPermission) {
            val previewView = remember {
                PreviewView(context).apply {
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }
            }
            DisposableEffect(lifecycleOwner) {
                val future = ProcessCameraProvider.getInstance(context)
                val executor = ContextCompat.getMainExecutor(context)
                future.addListener({
                    runCatching {
                        val provider = future.get()
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        val selector = if (provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
                            CameraSelector.DEFAULT_FRONT_CAMERA
                        } else {
                            CameraSelector.DEFAULT_BACK_CAMERA
                        }
                        provider.unbindAll()
                        provider.bindToLifecycle(lifecycleOwner, selector, preview)
                    }
                }, executor)
                onDispose {
                    runCatching { future.get().unbindAll() }
                }
            }
            AndroidView(factory = { previewView }, modifier = Modifier.matchParentSize())
        } else {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.matchParentSize()) {
                Icon(Icons.Default.Person, contentDescription = "Teacher face cam placeholder", tint = Color.White, modifier = Modifier.size(42.dp))
            }
        }
        IconButton(
            onClick = onClose,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
                .size(22.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.55f))
        ) {
            Icon(Icons.Default.Close, contentDescription = "Close face cam", tint = Color.White, modifier = Modifier.size(12.dp))
        }
    }
}

@Composable
fun ActiveRecordingPill(
    seconds: Int,
    paused: Boolean,
    onTogglePause: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mins = seconds / 60
    val secs = seconds % 60
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = SlateDark,
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        modifier = modifier.testTag("active_recording_pill")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Icon(
                Icons.Default.FiberManualRecord,
                contentDescription = null,
                tint = if (paused) Color(0xFFF59E0B) else CoralRecord,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "%d:%02d".format(mins, secs),
                color = Color.White,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
            IconButton(onClick = onTogglePause, modifier = Modifier.size(30.dp)) {
                Icon(
                    if (paused) Icons.Default.PlayArrow else Icons.Default.Pause,
                    contentDescription = if (paused) "Resume recording" else "Pause recording",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(onClick = onStop, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Default.Stop, contentDescription = "Stop recording", tint = CoralRecord, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun PdfQuickHighlighterDock(
    selectedColorArgb: Long,
    strokeWidth: Float,
    onSelectHighlighterColor: (Long) -> Unit,
    onSelectStrokeSize: (Float) -> Unit,
    onHide: () -> Unit,
    modifier: Modifier = Modifier
) {
    val quickColors = listOf(0xFFFACC15L, 0xFF22C55EL, 0xFF38BDF8L, 0xFFF472B6L, 0xFFFB923CL)
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = SlateDark,
        shadowElevation = 8.dp,
        modifier = modifier.testTag("pdf_highlighter_dock")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            quickColors.forEach { argb ->
                val active = argb == selectedColorArgb
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(if (active) 2.5.dp else 0.dp, Color.White, CircleShape)
                        .clickable { onSelectHighlighterColor(argb) }
                )
            }
            Spacer(Modifier.width(4.dp))
            listOf(12f to 8.dp, 22f to 13.dp, 32f to 18.dp).forEach { (w, dotDp) ->
                val active = strokeWidth.roundToInt() in (w.toInt() - 4)..(w.toInt() + 4)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .border(if (active) 1.5.dp else 0.dp, Color.White, CircleShape)
                        .clickable { onSelectStrokeSize(w) }
                ) {
                    Box(modifier = Modifier.size(dotDp).clip(CircleShape).background(CoralRecord))
                }
            }
            IconButton(onClick = onHide, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.VisibilityOff, contentDescription = "Hide highlighter dock", tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun LivePresenterTopBar(
    roomCode: String,
    micMuted: Boolean,
    camOn: Boolean,
    studentPreview: Boolean,
    onToggleMic: () -> Unit,
    onToggleCam: () -> Unit,
    onToggleStudentPreview: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = SlateDark,
        shadowElevation = 8.dp,
        modifier = modifier.testTag("live_presenter_bar")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            IconButton(onClick = onToggleMic, modifier = Modifier.size(32.dp)) {
                Icon(
                    if (micMuted) Icons.Default.MicOff else Icons.Default.Mic,
                    contentDescription = "Toggle mic",
                    tint = if (micMuted) Color(0xFF94A3B8) else Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = onToggleCam,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(if (camOn) CoralRecord else Color.White.copy(alpha = 0.14f))
            ) {
                Icon(
                    if (camOn) Icons.Default.Videocam else Icons.Default.VideocamOff,
                    contentDescription = "Toggle camera",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF22C55E)))
            Text(
                text = if (studentPreview) "PREVIEW" else "LOCAL",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            )
            Text(
                text = "· $roomCode",
                color = Color(0xFFCBD5E1),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp
            )
            IconButton(onClick = onToggleStudentPreview, modifier = Modifier.size(32.dp)) {
                Icon(
                    if (studentPreview) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = "Toggle student view preview",
                    tint = Color(0xFFFACC15),
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(onClick = onClose, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Default.Close, contentDescription = "End presenter bar", tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
    }
}
