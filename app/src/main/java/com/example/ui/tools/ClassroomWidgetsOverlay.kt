package com.example.ui.tools

import android.net.Uri
import android.widget.VideoView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddToPhotos
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.CobaltLight
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SlateDark
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun ClassroomWidgetsOverlay(
    showCalculator: Boolean,
    showTimer: Boolean,
    showVideo: Boolean,
    videoUriString: String?,
    onCloseCalculator: () -> Unit,
    onPasteCalculationToBoard: (String) -> Unit,
    onCloseTimer: () -> Unit,
    onCloseVideo: () -> Unit,
    onPickVideo: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        if (showVideo) {
            FloatingVideoWidget(
                videoUriString = videoUriString,
                onPickVideo = onPickVideo,
                onClose = onCloseVideo
            )
        }
        if (showCalculator) {
            FloatingCalculatorWidget(
                onPasteToBoard = onPasteCalculationToBoard,
                onClose = onCloseCalculator
            )
        }
        if (showTimer) {
            FloatingTimerWidget(onClose = onCloseTimer)
        }
    }
}

@Composable
private fun FloatingCalculatorWidget(
    onPasteToBoard: (String) -> Unit,
    onClose: () -> Unit
) {
    var posX by remember { mutableFloatStateOf(100f) }
    var posY by remember { mutableFloatStateOf(200f) }
    var widthDpVal by remember { mutableFloatStateOf(248f) }
    val density = LocalDensity.current
    var expression by remember { mutableStateOf("") }
    var display by remember { mutableStateOf("0") }
    var lastEquation by remember { mutableStateOf("") }
    var scientificMode by remember { mutableStateOf(false) }

    fun evaluate(expr: String): String {
        return runCatching {
            val cleaned = expr.replace("×", "*").replace("÷", "/").trim()
            if (cleaned.isEmpty()) return "0"
            val result = evalSimpleMath(cleaned)
            if (result % 1.0 == 0.0 && result < 1e12) result.toLong().toString()
            else "%.4f".format(result).trimEnd('0').trimEnd('.')
        }.getOrDefault("Error")
    }

    fun onKey(key: String) {
        when (key) {
            "C" -> {
                expression = ""
                display = "0"
                lastEquation = ""
            }
            "⌫" -> {
                expression = expression.dropLast(1)
                display = expression.ifEmpty { "0" }
            }
            "=" -> {
                val res = evaluate(expression.ifEmpty { display })
                lastEquation = "${expression.ifEmpty { display }} = $res"
                display = res
                expression = if (res == "Error") "" else res
            }
            "√" -> {
                val v = evaluate(expression.ifEmpty { display }).toDoubleOrNull()
                if (v != null && v >= 0.0) {
                    val r = sqrt(v)
                    val formatted = if (r % 1.0 == 0.0) r.toLong().toString() else "%.4f".format(r).trimEnd('0').trimEnd('.')
                    lastEquation = "√(${expression.ifEmpty { display }}) = $formatted"
                    display = formatted
                    expression = formatted
                }
            }
            "x²" -> {
                val v = evaluate(expression.ifEmpty { display }).toDoubleOrNull()
                if (v != null) {
                    val r = v * v
                    val formatted = if (r % 1.0 == 0.0) r.toLong().toString() else "%.4f".format(r).trimEnd('0').trimEnd('.')
                    lastEquation = "(${expression.ifEmpty { display }})² = $formatted"
                    display = formatted
                    expression = formatted
                }
            }
            "π" -> {
                expression += "3.1416"
                display = expression
            }
            else -> {
                expression += key
                display = expression
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFFF8FAFC),
        shadowElevation = 12.dp,
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        modifier = Modifier
            .offset { IntOffset(posX.roundToInt(), posY.roundToInt()) }
            .width(widthDpVal.dp)
            .testTag("widget_calculator")
    ) {
        Box {
            Column {
                // Royal blue draggable header matching reference
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CobaltPrimary)
                        .pointerInput(Unit) {
                            detectDragGestures { change, drag ->
                                change.consume()
                                posX += drag.x
                                posY += drag.y
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.DragIndicator, contentDescription = null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Calculator", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Text(
                        text = "Σ",
                        color = if (scientificMode) AmberAccent else Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { scientificMode = !scientificMode }
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                    IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close calculator", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }

            // Display card with Paste-to-Board button
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (lastEquation.isNotEmpty()) {
                            Text(
                                text = lastEquation.substringBefore("=") + "=",
                                color = Color(0xFF64748B),
                                fontSize = 11.sp,
                                fontFamily = JetBrainsMonoFontFamily,
                                maxLines = 1
                            )
                        }
                        Text(
                            text = display,
                            color = Color(0xFF0F172A),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = JetBrainsMonoFontFamily,
                            maxLines = 1
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            val toStamp = lastEquation.ifBlank { display }
                            onPasteToBoard(toStamp)
                        },
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(CobaltPrimary)
                            .testTag("calc_paste_to_board")
                    ) {
                        Icon(
                            Icons.Default.AddToPhotos,
                            contentDescription = "Paste result to board",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (scientificMode) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                ) {
                    listOf("√", "x²", "π", "(").forEach { k ->
                        CalcKey(k, bg = CobaltLight, fg = CobaltPrimary, modifier = Modifier.weight(1f)) { onKey(k) }
                    }
                }
            }

            val rows = listOf(
                listOf("C", "⌫", "%", "÷"),
                listOf("7", "8", "9", "×"),
                listOf("4", "5", "6", "-"),
                listOf("1", "2", "3", "+"),
                listOf("0", ".", "=")
            )
            val keyHeightDp = (widthDpVal * 0.16f).coerceIn(36f, 54f).dp
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(start = 10.dp, end = 10.dp, bottom = 18.dp)
            ) {
                rows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { key ->
                            val weight = if (key == "0") 2f else 1f
                            val isEq = key == "="
                            val isOp = key in listOf("÷", "×", "-", "+")
                            val isUtil = key in listOf("C", "⌫", "%")
                            val bg = when {
                                isEq -> CobaltPrimary
                                isOp -> CobaltLight
                                isUtil -> Color(0xFFE2E8F0)
                                else -> Color.White
                            }
                            val fg = when {
                                isEq -> Color.White
                                isOp -> CobaltPrimary
                                else -> Color(0xFF0F172A)
                            }
                            CalcKey(
                                label = key,
                                bg = bg,
                                fg = fg,
                                modifier = Modifier.weight(weight).height(keyHeightDp)
                            ) { onKey(key) }
                        }
                    }
                }
            }
            }

            WidgetResizeGrip(
                tint = Color(0xFF94A3B8),
                testTag = "calc_resize_grip",
                onDragDeltaPx = { dx, dy ->
                    val deltaDp = with(density) { (dx + dy * 0.45f).toDp().value }
                    widthDpVal = (widthDpVal + deltaDp).coerceIn(210f, 360f)
                },
                modifier = Modifier.align(Alignment.BottomEnd)
            )
        }
    }
}

@Composable
private fun CalcKey(
    label: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bg,
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (label == "⌫") {
                Icon(Icons.Default.Backspace, contentDescription = "Backspace", tint = fg, modifier = Modifier.size(18.dp))
            } else {
                Text(label, color = fg, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            }
        }
    }
}

private fun evalSimpleMath(expr: String): Double = SimpleMathParser(expr).parseExpr()

private class SimpleMathParser(private val expr: String) {
    private var idx = 0

    private fun skipSpaces() {
        while (idx < expr.length && expr[idx].isWhitespace()) idx++
    }

    fun parseExpr(): Double {
        var left = parseTerm()
        while (true) {
            skipSpaces()
            if (idx >= expr.length) break
            val op = expr[idx]
            if (op == '+' || op == '-') {
                idx++
                val right = parseTerm()
                left = if (op == '+') left + right else left - right
            } else break
        }
        return left
    }

    private fun parseTerm(): Double {
        var left = parseFactor()
        while (true) {
            skipSpaces()
            if (idx >= expr.length) break
            val op = expr[idx]
            if (op == '*' || op == '/' || op == '%') {
                idx++
                val right = parseFactor()
                left = when (op) {
                    '*' -> left * right
                    '/' -> left / right
                    else -> left * (right / 100.0)
                }
            } else break
        }
        return left
    }

    private fun parseFactor(): Double {
        skipSpaces()
        if (idx < expr.length && expr[idx] == '-') {
            idx++
            return -parseFactor()
        }
        if (idx < expr.length && expr[idx] == '(') {
            idx++
            val inner = parseExpr()
            skipSpaces()
            if (idx < expr.length && expr[idx] == ')') idx++
            return inner
        }
        val start = idx
        while (idx < expr.length && (expr[idx].isDigit() || expr[idx] == '.')) idx++
        return expr.substring(start, idx).toDouble()
    }
}

@Composable
private fun FloatingTimerWidget(onClose: () -> Unit) {
    var posX by remember { mutableFloatStateOf(40f) }
    var posY by remember { mutableFloatStateOf(520f) }
    var widthDpVal by remember { mutableFloatStateOf(226f) }
    val density = LocalDensity.current
    var totalSeconds by remember { mutableIntStateOf(60) }
    var remainingSeconds by remember { mutableIntStateOf(60) }
    var running by remember { mutableStateOf(false) }

    LaunchedEffect(running, remainingSeconds) {
        if (running && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds -= 1
            if (remainingSeconds == 0) running = false
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SlateDark,
        shadowElevation = 12.dp,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        modifier = Modifier
            .offset { IntOffset(posX.roundToInt(), posY.roundToInt()) }
            .width(widthDpVal.dp)
            .pointerInput(Unit) {
                detectDragGestures { change, drag ->
                    change.consume()
                    posX += drag.x
                    posY += drag.y
                }
            }
            .testTag("widget_timer")
    ) {
        Box {
            Column(
                modifier = Modifier.padding(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.DragIndicator, contentDescription = null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Timer", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    IconButton(onClick = onClose, modifier = Modifier.size(26.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close timer", tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(16.dp))
                    }
                }

                // Tabular amber countdown matching Image 4
                val mins = remainingSeconds / 60
                val secs = remainingSeconds % 60
                Text(
                    text = "%02d:%02d".format(mins, secs),
                    color = AmberAccent,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (widthDpVal * 0.168f).coerceIn(30f, 54f).sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                LinearProgressIndicator(
                    progress = { if (totalSeconds > 0) remainingSeconds.toFloat() / totalSeconds else 0f },
                    color = AmberAccent,
                    trackColor = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                )

                // Quick preset durations
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("30s" to 30, "1m" to 60, "5m" to 300, "10m" to 600).forEach { (label, secsVal) ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (totalSeconds == secsVal) AmberAccent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    running = false
                                    totalSeconds = secsVal
                                    remainingSeconds = secsVal
                                }
                        ) {
                            Text(
                                text = label,
                                color = if (totalSeconds == secsVal) AmberAccent else Color.White.copy(alpha = 0.8f),
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            running = false
                            remainingSeconds = totalSeconds
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.14f)),
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.weight(1f).height(40.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reset", fontSize = 12.sp)
                    }
                    Button(
                        onClick = {
                            if (remainingSeconds == 0) remainingSeconds = totalSeconds
                            running = !running
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = SlateDark),
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.weight(1f).height(40.dp)
                    ) {
                        Icon(if (running) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(2.dp))
                        Text(if (running) "Pause" else "Start", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            WidgetResizeGrip(
                tint = Color.White.copy(alpha = 0.55f),
                testTag = "timer_resize_grip",
                onDragDeltaPx = { dx, dy ->
                    val deltaDp = with(density) { (dx + dy * 0.45f).toDp().value }
                    widthDpVal = (widthDpVal + deltaDp).coerceIn(195f, 340f)
                },
                modifier = Modifier.align(Alignment.BottomEnd)
            )
        }
    }
}

@Composable
private fun FloatingVideoWidget(
    videoUriString: String?,
    onPickVideo: () -> Unit,
    onClose: () -> Unit
) {
    var posX by remember { mutableFloatStateOf(36f) }
    var posY by remember { mutableFloatStateOf(110f) }
    var widthDpVal by remember { mutableFloatStateOf(300f) }
    var videoHeightDp by remember { mutableFloatStateOf(170f) }
    val density = LocalDensity.current
    var isPlaying by remember { mutableStateOf(true) }

    val transition = rememberInfiniteTransition(label = "solar_orbit")
    val orbitAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_angle"
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF0A0F1D),
        shadowElevation = 12.dp,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
        modifier = Modifier
            .offset { IntOffset(posX.roundToInt(), posY.roundToInt()) }
            .width(widthDpVal.dp)
            .pointerInput(Unit) {
                detectDragGestures { change, drag ->
                    change.consume()
                    posX += drag.x
                    posY += drag.y
                }
            }
            .testTag("widget_video")
    ) {
        Box {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CobaltPrimary)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.DragIndicator, contentDescription = null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Video", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    IconButton(onClick = onPickVideo, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.VideoLibrary, contentDescription = "Pick local video", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close video", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }

                if (videoUriString != null) {
                    AndroidView(
                        factory = { ctx ->
                            VideoView(ctx).apply {
                                setVideoURI(Uri.parse(videoUriString))
                                setOnPreparedListener { mp ->
                                    mp.isLooping = true
                                    start()
                                }
                            }
                        },
                        update = { vv ->
                            if (isPlaying && !vv.isPlaying) vv.start()
                            else if (!isPlaying && vv.isPlaying) vv.pause()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(videoHeightDp.dp)
                    )
                } else {
                    // Built-in interactive Solar System orbital animation matching Image 4
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(videoHeightDp.dp)
                            .background(Color(0xFF070B16))
                            .padding(12.dp)
                    ) {
                        Column {
                            Text("The Solar System", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("Planets orbit the Sun · Tap gallery icon for local video", color = Color(0xFF94A3B8), fontSize = 10.sp)
                        }
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cx = size.width * 0.52f
                            val cy = size.height * 0.58f
                            val scale = (minOf(size.width / 260f, size.height / 145f)).coerceIn(0.65f, 1.8f)
                            val effectiveAngle = if (isPlaying) orbitAngle else 45f
                            // Sun
                            drawCircle(Color(0xFFF59E0B).copy(alpha = 0.25f), radius = 26f * scale, center = Offset(cx, cy))
                            drawCircle(Color(0xFFFACC15), radius = 15f * scale, center = Offset(cx, cy))

                            val orbits = listOf(
                                Triple(44f * scale, 22f * scale, Color(0xFF38BDF8)), // Earth
                                Triple(74f * scale, 38f * scale, Color(0xFFF97316)), // Jupiter
                                Triple(104f * scale, 52f * scale, Color(0xFFFDE68A)) // Saturn
                            )
                            orbits.forEachIndexed { idx, (rx, ry, pColor) ->
                                drawOval(
                                    color = Color.White.copy(alpha = 0.22f),
                                    topLeft = Offset(cx - rx, cy - ry),
                                    size = androidx.compose.ui.geometry.Size(rx * 2f, ry * 2f),
                                    style = Stroke(1.2f)
                                )
                                val rad = (effectiveAngle * (1.4f - idx * 0.35f) + idx * 120f) * PI / 180.0
                                val px = cx + (rx * cos(rad)).toFloat()
                                val py = cy + (ry * sin(rad)).toFloat()
                                drawCircle(pColor, radius = (if (idx == 1) 7f else 5.5f) * scale, center = Offset(px, py))
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0F172A))
                        .padding(start = 10.dp, end = 28.dp, top = 6.dp, bottom = 6.dp)
                ) {
                    IconButton(onClick = { isPlaying = !isPlaying }, modifier = Modifier.size(32.dp)) {
                        Icon(
                            if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pause video" else "Play video",
                            tint = Color.White
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (orbitAngle % 360f) / 360f },
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.2f),
                        modifier = Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp))
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isPlaying) "LIVE" else "PAUSED",
                        color = Color.White.copy(alpha = 0.75f),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp
                    )
                }
            }

            WidgetResizeGrip(
                tint = Color.White.copy(alpha = 0.75f),
                testTag = "video_resize_grip",
                onDragDeltaPx = { dx, dy ->
                    val dxDp = with(density) { dx.toDp().value }
                    val dyDp = with(density) { dy.toDp().value }
                    widthDpVal = (widthDpVal + dxDp).coerceIn(220f, 420f)
                    videoHeightDp = (videoHeightDp + dyDp).coerceIn(120f, 280f)
                },
                modifier = Modifier.align(Alignment.BottomEnd)
            )
        }
    }
}

@Composable
private fun WidgetResizeGrip(
    tint: Color,
    testTag: String,
    onDragDeltaPx: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.BottomEnd,
        modifier = modifier
            .size(32.dp)
            .pointerInput(Unit) {
                detectDragGestures { change, drag ->
                    change.consume()
                    onDragDeltaPx(drag.x, drag.y)
                }
            }
            .padding(5.dp)
            .testTag(testTag)
    ) {
        Canvas(modifier = Modifier.size(14.dp)) {
            val stroke = 2.dp.toPx()
            val w = size.width
            val h = size.height
            drawLine(tint, Offset(w * 0.15f, h), Offset(w, h * 0.15f), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(tint, Offset(w * 0.48f, h), Offset(w, h * 0.48f), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(tint, Offset(w * 0.80f, h), Offset(w, h * 0.80f), strokeWidth = stroke, cap = StrokeCap.Round)
        }
    }
}
