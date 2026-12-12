package com.example.ui.tools

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GeometryToolType
import com.example.model.ShapeKind
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CoralRecord
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private val WoodFill = Color(0xFFFDE6B0)
private val WoodBorder = Color(0xFF926227)

@Composable
fun GeometryBoxOverlay(
    activeTools: Set<GeometryToolType>,
    onCloseTool: (GeometryToolType) -> Unit,
    onStampShape: (ShapeKind, Float, Float, Float, Float) -> Unit,
    onStampLabel: (String, Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        if (GeometryToolType.RULER in activeTools) {
            InteractiveRuler(
                onClose = { onCloseTool(GeometryToolType.RULER) },
                onDrawEdge = { sx, sy, ex, ey, cmText ->
                    onStampShape(ShapeKind.LINE, sx, sy, ex, ey)
                    onStampLabel(cmText, (sx + ex) / 2f - 48f, (sy + ey) / 2f - 54f)
                }
            )
        }
        if (GeometryToolType.PROTRACTOR in activeTools) {
            InteractiveProtractor(
                onClose = { onCloseTool(GeometryToolType.PROTRACTOR) },
                onStampAngle = { cx, cy, armLen, toolRotDeg, angleDeg ->
                    val baseRad = Math.toRadians(toolRotDeg.toDouble())
                    val rayRad = Math.toRadians((toolRotDeg - angleDeg).toDouble())
                    onStampShape(
                        ShapeKind.LINE,
                        cx,
                        cy,
                        cx + (armLen * cos(baseRad)).toFloat(),
                        cy + (armLen * sin(baseRad)).toFloat()
                    )
                    onStampShape(
                        ShapeKind.LINE,
                        cx,
                        cy,
                        cx + (armLen * cos(rayRad)).toFloat(),
                        cy + (armLen * sin(rayRad)).toFloat()
                    )
                    val midRad = Math.toRadians((toolRotDeg - angleDeg / 2f).toDouble())
                    onStampLabel(
                        "${angleDeg.roundToInt()}°",
                        cx + (64f * cos(midRad)).toFloat() - 18f,
                        cy + (64f * sin(midRad)).toFloat() - 18f
                    )
                }
            )
        }
        if (GeometryToolType.COMPASS in activeTools) {
            InteractiveCompass(
                onClose = { onCloseTool(GeometryToolType.COMPASS) },
                onStampCircle = { cx, cy, radiusPx ->
                    onStampShape(
                        ShapeKind.CIRCLE,
                        cx - radiusPx,
                        cy - radiusPx,
                        cx + radiusPx,
                        cy + radiusPx
                    )
                }
            )
        }
        if (GeometryToolType.SET_SQUARE in activeTools) {
            InteractiveSetSquare(
                onClose = { onCloseTool(GeometryToolType.SET_SQUARE) },
                onStampRightTriangle = { left, top, sizePx ->
                    onStampShape(ShapeKind.RIGHT_TRIANGLE, left, top, left + sizePx, top + sizePx)
                }
            )
        }
    }
}

@Composable
private fun InteractiveRuler(
    onClose: () -> Unit,
    onDrawEdge: (Float, Float, Float, Float, String) -> Unit
) {
    val density = LocalDensity.current
    var posX by remember { mutableFloatStateOf(40f) }
    var posY by remember { mutableFloatStateOf(260f) }
    var rotationDeg by remember { mutableFloatStateOf(0f) }
    var rulerWidthPx by remember { mutableFloatStateOf(with(density) { 310.dp.toPx() }) }
    val currentRot by rememberUpdatedState(rotationDeg)

    val rulerWidthDp = with(density) { rulerWidthPx.toDp() }
    val rulerHeightDp = 58.dp
    val cmCount = ((rulerWidthPx / with(density) { 26.dp.toPx() }).roundToInt()).coerceIn(6, 20)
    val marginDp = 24.dp
    val marginPx = with(density) { marginDp.toPx() }

    Box(
        modifier = Modifier
            .offset { IntOffset((posX - marginPx).roundToInt(), (posY - marginPx).roundToInt()) }
            .graphicsLayer { rotationZ = rotationDeg }
            .padding(marginDp)
            .testTag("geometry_ruler")
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = WoodFill.copy(alpha = 0.94f),
            border = BorderStroke(1.5.dp, WoodBorder),
            shadowElevation = 6.dp,
            modifier = Modifier
                .size(rulerWidthDp, rulerHeightDp)
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, rotateDelta ->
                        val screenPan = localDeltaToScreen(pan.x, pan.y, currentRot)
                        posX += screenPan.x
                        posY += screenPan.y
                        if (zoom != 1f) {
                            rulerWidthPx = (rulerWidthPx * zoom).coerceIn(
                                with(density) { 190.dp.toPx() },
                                with(density) { 420.dp.toPx() }
                            )
                        }
                        if (rotateDelta != 0f) {
                            rotationDeg = normalizeDegrees(rotationDeg + rotateDelta)
                        }
                    }
                }
        ) {
            Box(Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val margin = 20f
                    val usable = size.width - margin * 2f
                    val stepPx = usable / cmCount
                    for (i in 0..(cmCount * 5)) {
                        val x = margin + i * (stepPx / 5f)
                        val isCm = i % 5 == 0
                        val tickH = if (isCm) 20f else 10f
                        drawLine(WoodBorder, Offset(x, 0f), Offset(x, tickH), strokeWidth = if (isCm) 2.2f else 1.2f)
                        drawLine(
                            WoodBorder.copy(alpha = 0.65f),
                            Offset(x, size.height),
                            Offset(x, size.height - tickH * 0.7f),
                            strokeWidth = if (isCm) 1.8f else 1f
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp)
                ) {
                    SmallToolCircle(CoralRecord, Icons.Default.Close, "Close ruler", onClose)
                    Text(
                        text = "$cmCount cm · ${rotationDeg.roundToInt()}°",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = WoodBorder
                    )
                    SmallToolCircle(Color(0xFF0E8A5F), Icons.Default.Check, "Draw line along ruler") {
                        val rad = Math.toRadians(rotationDeg.toDouble())
                        val half = rulerWidthPx * 0.44f
                        val cx = posX + rulerWidthPx / 2f
                        val cy = posY + with(density) { rulerHeightDp.toPx() } / 2f
                        val topNormalX = (sin(rad) * with(density) { rulerHeightDp.toPx() } / 2f).toFloat()
                        val topNormalY = (-cos(rad) * with(density) { rulerHeightDp.toPx() } / 2f).toFloat()
                        val edgeCx = cx + topNormalX
                        val edgeCy = cy + topNormalY
                        val sx = edgeCx - (half * cos(rad)).toFloat()
                        val sy = edgeCy - (half * sin(rad)).toFloat()
                        val ex = edgeCx + (half * cos(rad)).toFloat()
                        val ey = edgeCy + (half * sin(rad)).toFloat()
                        onDrawEdge(sx, sy, ex, ey, "d = %.1f cm".format(cmCount * 0.88f))
                    }
                }
            }
        }

        // Smooth Continuous Rotation Handle on Right End
        var rotRelX by remember { mutableFloatStateOf(160f) }
        var rotRelY by remember { mutableFloatStateOf(0f) }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = 18.dp)
                .size(34.dp)
                .shadow(4.dp, CircleShape)
                .clip(CircleShape)
                .background(CobaltPrimary)
                .border(2.dp, Color.White, CircleShape)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = {
                            val r = (rulerWidthPx / 2f + 24f)
                            val rad = Math.toRadians(currentRot.toDouble())
                            rotRelX = (r * cos(rad)).toFloat()
                            rotRelY = (r * sin(rad)).toFloat()
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val sd = localDeltaToScreen(dragAmount.x, dragAmount.y, currentRot)
                            rotRelX += sd.x
                            rotRelY += sd.y
                            rotationDeg = normalizeDegrees(Math.toDegrees(atan2(rotRelY.toDouble(), rotRelX.toDouble())).toFloat())
                        }
                    )
                }
                .testTag("ruler_rotate_knob")
        ) {
            Icon(Icons.Default.RotateRight, contentDescription = "Drag to rotate ruler", tint = Color.White, modifier = Modifier.size(18.dp))
        }

        // Smooth Resize Handle on Bottom-Right
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 8.dp, y = 14.dp)
                .size(28.dp)
                .shadow(3.dp, CircleShape)
                .clip(CircleShape)
                .background(Color.White)
                .border(2.dp, CobaltPrimary, CircleShape)
                .pointerInput(Unit) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        rulerWidthPx = (rulerWidthPx + drag.x).coerceIn(
                            with(density) { 190.dp.toPx() },
                            with(density) { 420.dp.toPx() }
                        )
                    }
                }
                .testTag("ruler_resize_knob")
        ) {
            Icon(Icons.Default.OpenInFull, contentDescription = "Drag to resize ruler", tint = CobaltPrimary, modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
private fun InteractiveProtractor(
    onClose: () -> Unit,
    onStampAngle: (Float, Float, Float, Float, Float) -> Unit
) {
    val density = LocalDensity.current
    var posX by remember { mutableFloatStateOf(70f) }
    var posY by remember { mutableFloatStateOf(360f) }
    var toolRotationDeg by remember { mutableFloatStateOf(0f) }
    var angleDeg by remember { mutableFloatStateOf(60f) }
    var widthPx by remember { mutableFloatStateOf(with(density) { 260.dp.toPx() }) }
    val currentToolRot by rememberUpdatedState(toolRotationDeg)

    val heightPx = widthPx * 0.64f
    val widthDp = with(density) { widthPx.toDp() }
    val heightDp = with(density) { heightPx.toDp() }
    val padDp = 24.dp
    val padPx = with(density) { padDp.toPx() }

    Box(
        modifier = Modifier
            .offset { IntOffset((posX - padPx).roundToInt(), (posY - padPx).roundToInt()) }
            .graphicsLayer { rotationZ = toolRotationDeg }
            .padding(padDp)
            .testTag("geometry_protractor")
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(widthDp, heightDp)
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, rotateDelta ->
                            val sd = localDeltaToScreen(pan.x, pan.y, currentToolRot)
                            posX += sd.x
                            posY += sd.y
                            if (zoom != 1f) {
                                widthPx = (widthPx * zoom).coerceIn(
                                    with(density) { 200.dp.toPx() },
                                    with(density) { 360.dp.toPx() }
                                )
                            }
                            if (rotateDelta != 0f) {
                                toolRotationDeg = normalizeDegrees(toolRotationDeg + rotateDelta)
                            }
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val radius = size.width * 0.46f
                    val origin = Offset(size.width / 2f, size.height - 20f)
                    val bodyPath = Path().apply {
                        arcTo(
                            androidx.compose.ui.geometry.Rect(
                                origin.x - radius,
                                origin.y - radius,
                                origin.x + radius,
                                origin.y + radius
                            ),
                            180f,
                            180f,
                            false
                        )
                        close()
                    }
                    drawPath(bodyPath, WoodFill.copy(alpha = 0.88f))
                    drawPath(bodyPath, WoodBorder, style = Stroke(3f))
                    val innerR = radius * 0.56f
                    drawArc(
                        color = Color.White.copy(alpha = 0.65f),
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset(origin.x - innerR, origin.y - innerR),
                        size = Size(innerR * 2f, innerR * 2f)
                    )
                    drawArc(
                        color = WoodBorder.copy(alpha = 0.6f),
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = Offset(origin.x - innerR, origin.y - innerR),
                        size = Size(innerR * 2f, innerR * 2f),
                        style = Stroke(2f)
                    )
                    for (deg in 0..180 step 10) {
                        val rad = -deg * PI / 180.0
                        val isMajor = deg % 30 == 0
                        val r0 = radius
                        val r1 = radius - if (isMajor) 22f else 11f
                        drawLine(
                            color = WoodBorder,
                            start = Offset(origin.x + (r0 * cos(rad)).toFloat(), origin.y + (r0 * sin(rad)).toFloat()),
                            end = Offset(origin.x + (r1 * cos(rad)).toFloat(), origin.y + (r1 * sin(rad)).toFloat()),
                            strokeWidth = if (isMajor) 2.4f else 1.2f
                        )
                    }
                    val activeRad = -angleDeg * PI / 180.0
                    val rayEnd = Offset(
                        origin.x + (radius * 1.06f * cos(activeRad)).toFloat(),
                        origin.y + (radius * 1.06f * sin(activeRad)).toFloat()
                    )
                    drawLine(Color(0xFF78350F), origin, rayEnd, strokeWidth = 4f, cap = StrokeCap.Round)
                    drawCircle(Color(0xFF78350F), radius = 9f, center = rayEnd)
                    drawCircle(Color(0xFF78350F), radius = 5f, center = origin)
                    drawArc(
                        color = CobaltPrimary,
                        startAngle = 0f,
                        sweepAngle = -angleDeg,
                        useCenter = false,
                        topLeft = Offset(origin.x - 40f, origin.y - 40f),
                        size = Size(80f, 80f),
                        style = Stroke(3.5f)
                    )
                }

                // Live angle pill readout
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF78350F),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(top = 34.dp)
                ) {
                    Text(
                        text = "${angleDeg.roundToInt()}°",
                        color = Color.White,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }

            // Bottom control bar: Close, Angle slider, Rotate knob, Resize knob, Stamp button
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = WoodFill,
                border = BorderStroke(1.5.dp, WoodBorder),
                shadowElevation = 4.dp,
                modifier = Modifier.width(widthDp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    SmallToolCircle(CoralRecord, Icons.Default.Close, "Close protractor", onClose)
                    Slider(
                        value = angleDeg,
                        onValueChange = { angleDeg = it },
                        valueRange = 5f..175f,
                        modifier = Modifier.weight(1f).height(28.dp)
                    )
                    // Continuous Rotate Protractor Knob
                    var rX by remember { mutableFloatStateOf(0f) }
                    var rY by remember { mutableFloatStateOf(100f) }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(CobaltPrimary)
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = {
                                        val rad = Math.toRadians((currentToolRot + 90f).toDouble())
                                        rX = (100f * cos(rad)).toFloat()
                                        rY = (100f * sin(rad)).toFloat()
                                    },
                                    onDrag = { change, drag ->
                                        change.consume()
                                        val sd = localDeltaToScreen(drag.x, drag.y, currentToolRot)
                                        rX += sd.x
                                        rY += sd.y
                                        toolRotationDeg = normalizeDegrees((Math.toDegrees(atan2(rY.toDouble(), rX.toDouble())) - 90.0).toFloat())
                                    }
                                )
                            }
                            .testTag("protractor_rotate_knob")
                    ) {
                        Icon(Icons.Default.RotateRight, contentDescription = "Drag to rotate protractor", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                    SmallToolCircle(Color(0xFF0E8A5F), Icons.Default.Check, "Stamp angle onto board") {
                        onStampAngle(posX + widthPx / 2f, posY + heightPx - 20f, widthPx * 0.44f, toolRotationDeg, angleDeg)
                    }
                }
            }
        }
    }
}

@Composable
private fun InteractiveCompass(
    onClose: () -> Unit,
    onStampCircle: (Float, Float, Float) -> Unit
) {
    var centerX by remember { mutableFloatStateOf(320f) }
    var centerY by remember { mutableFloatStateOf(460f) }
    var radiusPx by remember { mutableFloatStateOf(165f) }
    var sweepAngleDeg by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val radiusDp = with(density) { radiusPx.toDp() }
    val canvasPadDp = 42.dp
    val canvasPadPx = with(density) { canvasPadDp.toPx() }

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    (centerX - radiusPx - canvasPadPx).roundToInt(),
                    (centerY - radiusPx - canvasPadPx).roundToInt()
                )
            }
            .testTag("geometry_compass")
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size((radiusDp * 2) + (canvasPadDp * 2))
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, rotate ->
                            centerX += pan.x
                            centerY += pan.y
                            if (zoom != 1f) radiusPx = (radiusPx * zoom).coerceIn(70f, 280f)
                            if (rotate != 0f) sweepAngleDeg = normalizeDegrees(sweepAngleDeg + rotate)
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    drawCircle(
                        color = CobaltPrimary.copy(alpha = 0.55f),
                        radius = radiusPx,
                        center = c,
                        style = Stroke(
                            width = 3f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                        )
                    )
                    val rad = Math.toRadians(sweepAngleDeg.toDouble())
                    val pencilTip = Offset(
                        c.x + (radiusPx * cos(rad)).toFloat(),
                        c.y + (radiusPx * sin(rad)).toFloat()
                    )
                    val hinge = Offset(c.x, c.y - radiusPx * 0.92f)
                    drawLine(Color(0xFF334155), hinge, c, strokeWidth = 10f, cap = StrokeCap.Round)
                    drawLine(CobaltPrimary, hinge, pencilTip, strokeWidth = 10f, cap = StrokeCap.Round)
                    drawCircle(Color(0xFF1E293B), radius = 16f, center = hinge)
                    drawCircle(CobaltPrimary, radius = 7f, center = c)
                    drawCircle(CobaltPrimary, radius = 10f, center = pencilTip)
                }

                // Direct Draggable Pencil-Tip Radius & Sweep Handle
                val tipRad = Math.toRadians(sweepAngleDeg.toDouble())
                val tipX = (radiusPx + canvasPadPx) + (radiusPx * cos(tipRad)).toFloat()
                val tipY = (radiusPx + canvasPadPx) + (radiusPx * sin(tipRad)).toFloat()
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .offset { IntOffset((tipX - 18f).roundToInt(), (tipY - 18f).roundToInt()) }
                        .size(36.dp)
                        .shadow(4.dp, CircleShape)
                        .clip(CircleShape)
                        .background(CobaltPrimary)
                        .border(2.dp, Color.White, CircleShape)
                        .pointerInput(Unit) {
                            detectDragGestures { change, drag ->
                                change.consume()
                                val curRad = Math.toRadians(sweepAngleDeg.toDouble())
                                val nx = (radiusPx * cos(curRad)).toFloat() + drag.x
                                val ny = (radiusPx * sin(curRad)).toFloat() + drag.y
                                radiusPx = hypot(nx, ny).coerceIn(70f, 280f)
                                sweepAngleDeg = normalizeDegrees(Math.toDegrees(atan2(ny.toDouble(), nx.toDouble())).toFloat())
                            }
                        }
                        .testTag("compass_tip_handle")
                ) {
                    Icon(Icons.Default.OpenInFull, contentDescription = "Drag compass radius", tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.4f)),
                shadowElevation = 4.dp,
                modifier = Modifier.width(240.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    SmallToolCircle(CoralRecord, Icons.Default.Close, "Close compass", onClose)
                    Slider(
                        value = radiusPx,
                        onValueChange = { radiusPx = it },
                        valueRange = 70f..280f,
                        modifier = Modifier.weight(1f).height(28.dp)
                    )
                    SmallToolCircle(Color(0xFF0E8A5F), Icons.Default.Check, "Draw circle with compass") {
                        onStampCircle(centerX, centerY, radiusPx)
                    }
                }
            }
        }
    }
}

@Composable
private fun InteractiveSetSquare(
    onClose: () -> Unit,
    onStampRightTriangle: (Float, Float, Float) -> Unit
) {
    val density = LocalDensity.current
    var posX by remember { mutableFloatStateOf(90f) }
    var posY by remember { mutableFloatStateOf(480f) }
    var sizePx by remember { mutableFloatStateOf(with(density) { 220.dp.toPx() }) }
    var rotationDeg by remember { mutableFloatStateOf(0f) }
    val currentRot by rememberUpdatedState(rotationDeg)
    val sizeDp = with(density) { sizePx.toDp() }
    val padDp = 24.dp
    val padPx = with(density) { padDp.toPx() }

    Box(
        modifier = Modifier
            .offset { IntOffset((posX - padPx).roundToInt(), (posY - padPx).roundToInt()) }
            .graphicsLayer { rotationZ = rotationDeg }
            .padding(padDp)
            .size(sizeDp)
            .testTag("geometry_set_square")
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, rotateDelta ->
                        val sd = localDeltaToScreen(pan.x, pan.y, currentRot)
                        posX += sd.x
                        posY += sd.y
                        if (zoom != 1f) {
                            sizePx = (sizePx * zoom).coerceIn(
                                with(density) { 150.dp.toPx() },
                                with(density) { 350.dp.toPx() }
                            )
                        }
                        if (rotateDelta != 0f) {
                            rotationDeg = normalizeDegrees(rotationDeg + rotateDelta)
                        }
                    }
                }
        ) {
            val outer = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            val inner = Path().apply {
                moveTo(size.width * 0.2f, size.height * 0.42f)
                lineTo(size.width * 0.58f, size.height * 0.8f)
                lineTo(size.width * 0.2f, size.height * 0.8f)
                close()
            }
            drawPath(outer, WoodFill.copy(alpha = 0.88f))
            drawPath(outer, WoodBorder, style = Stroke(3.5f))
            drawPath(inner, Color.White.copy(alpha = 0.78f))
            drawPath(inner, WoodBorder.copy(alpha = 0.65f), style = Stroke(2f))
            for (i in 1..6) {
                val frac = i / 7f
                drawLine(WoodBorder, Offset(0f, size.height * frac), Offset(14f, size.height * frac), 2f)
                drawLine(WoodBorder, Offset(size.width * frac, size.height), Offset(size.width * frac, size.height - 14f), 2f)
            }
        }

        // Top-Left Continuous Rotate Knob (matching Image 5!)
        var rX by remember { mutableFloatStateOf(-80f) }
        var rY by remember { mutableFloatStateOf(-80f) }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = (-14).dp, y = (-14).dp)
                .size(34.dp)
                .shadow(4.dp, CircleShape)
                .clip(CircleShape)
                .background(CobaltPrimary)
                .border(2.dp, Color.White, CircleShape)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = {
                            val rad = Math.toRadians((currentRot - 135f).toDouble())
                            val dist = sizePx * 0.7f
                            rX = (dist * cos(rad)).toFloat()
                            rY = (dist * sin(rad)).toFloat()
                        },
                        onDrag = { change, drag ->
                            change.consume()
                            val sd = localDeltaToScreen(drag.x, drag.y, currentRot)
                            rX += sd.x
                            rY += sd.y
                            rotationDeg = normalizeDegrees((Math.toDegrees(atan2(rY.toDouble(), rX.toDouble())) + 135.0).toFloat())
                        }
                    )
                }
                .testTag("set_square_rotate_knob")
        ) {
            Icon(Icons.Default.RotateRight, contentDescription = "Drag to rotate set square", tint = Color.White, modifier = Modifier.size(18.dp))
        }

        // Bottom-Right Continuous Resize Knob (matching Image 5!)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 14.dp, y = 14.dp)
                .size(34.dp)
                .shadow(4.dp, CircleShape)
                .clip(CircleShape)
                .background(CobaltPrimary)
                .border(2.dp, Color.White, CircleShape)
                .pointerInput(Unit) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        val delta = (drag.x + drag.y) * 0.65f
                        sizePx = (sizePx + delta).coerceIn(
                            with(density) { 150.dp.toPx() },
                            with(density) { 350.dp.toPx() }
                        )
                    }
                }
                .testTag("set_square_resize_knob")
        ) {
            Icon(Icons.Default.OpenInFull, contentDescription = "Drag to resize set square", tint = Color.White, modifier = Modifier.size(16.dp))
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, bottom = 16.dp)
        ) {
            SmallToolCircle(CoralRecord, Icons.Default.Close, "Close set square", onClose)
            SmallToolCircle(Color(0xFF0E8A5F), Icons.Default.Check, "Stamp right triangle") {
                onStampRightTriangle(posX, posY, sizePx)
            }
        }
    }
}

@Composable
private fun SmallToolCircle(
    bg: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(bg)
    ) {
        Icon(icon, contentDescription = contentDescription, tint = Color.White, modifier = Modifier.size(16.dp))
    }
}
