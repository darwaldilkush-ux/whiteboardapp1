package com.example.ui.tools

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CoralRecord
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SlateDark
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class ResizeCorner {
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT
}

fun localDeltaToScreen(localDx: Float, localDy: Float, rotationDeg: Float): Offset {
    val rad = Math.toRadians(rotationDeg.toDouble())
    val c = cos(rad).toFloat()
    val s = sin(rad).toFloat()
    return Offset(
        x = localDx * c - localDy * s,
        y = localDx * s + localDy * c
    )
}

fun normalizeDegrees(deg: Float): Float {
    var d = deg % 360f
    if (d < 0f) d += 360f
    return d
}

/**
 * Unified interactive wrapper for any whiteboard component (shapes, text, formulas, tables, images).
 * Provides:
 * - 1-finger drag to move (rotation-aware, zero jitter)
 * - 2-finger pinch to resize & twist to rotate
 * - 4 corner handles for smooth resizing
 * - Top-center rotation handle with live degree badge
 * - Quick-action bar for Duplicate, Reset Angle, and Delete
 */
@Composable
fun TransformableItemBox(
    itemId: String,
    xPx: Float,
    yPx: Float,
    rotationDeg: Float,
    isSelected: Boolean,
    showCornerHandles: Boolean = true,
    onSelect: () -> Unit,
    onDragStartUndoSnapshot: () -> Unit,
    onMoveScreenDelta: (dx: Float, dy: Float) -> Unit,
    onResizeCorner: (corner: ResizeCorner, localDx: Float, localDy: Float) -> Unit,
    onPinchScale: (zoomFactor: Float) -> Unit,
    onRotateTo: (newDeg: Float) -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    content: @Composable BoxScope.() -> Unit
) {
    val density = LocalDensity.current
    val currentRotation by rememberUpdatedState(rotationDeg)
    val currentSelected by rememberUpdatedState(isSelected)
    val latestOnSelect by rememberUpdatedState(onSelect)
    val latestOnDragStartUndo by rememberUpdatedState(onDragStartUndoSnapshot)
    val latestOnMoveScreenDelta by rememberUpdatedState(onMoveScreenDelta)
    val latestOnPinchScale by rememberUpdatedState(onPinchScale)
    val latestOnRotateTo by rememberUpdatedState(onRotateTo)

    var contentWidthPx by remember { mutableFloatStateOf(160f) }
    var contentHeightPx by remember { mutableFloatStateOf(100f) }
    var isActivelyRotating by remember { mutableStateOf(false) }

    // Extra padding around the content box inside the rotated container so handles are never clipped
    val handleMarginDp = 48.dp
    val handleMarginPx = with(density) { handleMarginDp.toPx() }
    val stemHeightPx = with(density) { 26.dp.toPx() }

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    (xPx - handleMarginPx).roundToInt(),
                    (yPx - handleMarginPx).roundToInt()
                )
            }
            .graphicsLayer {
                rotationZ = rotationDeg
            }
            .padding(handleMarginDp)
    ) {
        // Main interactive content container
        Box(
            modifier = Modifier
                .onSizeChanged { sz ->
                    if (sz.width > 0) contentWidthPx = sz.width.toFloat()
                    if (sz.height > 0) contentHeightPx = sz.height.toFloat()
                }
                .then(
                    if (isSelected) {
                        Modifier.border(
                            width = 2.dp,
                            color = CobaltPrimary,
                            shape = RoundedCornerShape(8.dp)
                        )
                    } else Modifier
                )
                .pointerInput(itemId) {
                    detectTapGestures {
                        latestOnSelect()
                    }
                }
                .pointerInput(itemId) {
                    detectTransformGestures { _, pan, zoom, gestureRotate ->
                        if (!currentSelected) latestOnSelect()
                        if (pan != Offset.Zero) {
                            val screenDelta = localDeltaToScreen(pan.x, pan.y, currentRotation)
                            latestOnMoveScreenDelta(screenDelta.x, screenDelta.y)
                        }
                        if (zoom != 1f) {
                            latestOnPinchScale(zoom)
                        }
                        if (gestureRotate != 0f) {
                            latestOnRotateTo(normalizeDegrees(currentRotation + gestureRotate))
                        }
                    }
                }
        ) {
            content()
        }

        if (isSelected) {
            // Top-center vertical stem + Rotation Handle
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-44).dp)
            ) {
                var fingerRelX by remember { mutableFloatStateOf(0f) }
                var fingerRelY by remember { mutableFloatStateOf(-100f) }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .shadow(4.dp, CircleShape)
                        .clip(CircleShape)
                        .background(CobaltPrimary)
                        .border(2.dp, Color.White, CircleShape)
                        .pointerInput(itemId) {
                            detectDragGestures(
                                onDragStart = {
                                    latestOnDragStartUndo()
                                    isActivelyRotating = true
                                    val startRad = Math.toRadians(currentRotation - 90.0)
                                    val radius = (contentHeightPx / 2f + stemHeightPx + 18f).coerceAtLeast(64f)
                                    fingerRelX = (radius * cos(startRad)).toFloat()
                                    fingerRelY = (radius * sin(startRad)).toFloat()
                                },
                                onDragEnd = { isActivelyRotating = false },
                                onDragCancel = { isActivelyRotating = false },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val screenDelta = localDeltaToScreen(dragAmount.x, dragAmount.y, currentRotation)
                                    fingerRelX += screenDelta.x
                                    fingerRelY += screenDelta.y
                                    val rawDeg = (Math.toDegrees(atan2(fingerRelY.toDouble(), fingerRelX.toDouble())) + 90.0).toFloat()
                                    val normalized = normalizeDegrees(rawDeg)
                                    // Gentle magnetic snap within 2.5° of cardinal 0/90/180/270 angles
                                    val snapped = listOf(0f, 90f, 180f, 270f, 360f).firstOrNull {
                                        kotlin.math.abs(normalized - it) < 2.5f
                                    }?.let { it % 360f } ?: normalized
                                    latestOnRotateTo(snapped)
                                }
                            )
                        }
                        .testTag("rotate_handle_$itemId")
                ) {
                    Icon(
                        imageVector = Icons.Default.RotateRight,
                        contentDescription = "Rotate item",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(10.dp)
                        .background(CobaltPrimary)
                )
            }

            // Live Angle Badge when rotating
            if (isActivelyRotating) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SlateDark,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = (-74).dp)
                ) {
                    Text(
                        text = "${rotationDeg.roundToInt()}°",
                        color = Color.White,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            // 4 Corner Resize Handles
            if (showCornerHandles) {
                CornerResizeKnob(
                    itemId = itemId,
                    corner = ResizeCorner.TOP_LEFT,
                    onDragStart = onDragStartUndoSnapshot,
                    onResize = onResizeCorner,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = (-14).dp, y = (-14).dp)
                )
                CornerResizeKnob(
                    itemId = itemId,
                    corner = ResizeCorner.TOP_RIGHT,
                    onDragStart = onDragStartUndoSnapshot,
                    onResize = onResizeCorner,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 14.dp, y = (-14).dp)
                )
                CornerResizeKnob(
                    itemId = itemId,
                    corner = ResizeCorner.BOTTOM_LEFT,
                    onDragStart = onDragStartUndoSnapshot,
                    onResize = onResizeCorner,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = (-14).dp, y = 14.dp)
                )
                CornerResizeKnob(
                    itemId = itemId,
                    corner = ResizeCorner.BOTTOM_RIGHT,
                    onDragStart = onDragStartUndoSnapshot,
                    onResize = onResizeCorner,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 14.dp, y = 14.dp)
                )
            }

            // Bottom floating quick action bar: Duplicate, Reset 0°, Delete
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SlateDark.copy(alpha = 0.94f),
                shadowElevation = 6.dp,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = 40.dp)
                    .testTag("selection_action_bar_$itemId")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onDuplicate)
                            .testTag("duplicate_item_$itemId")
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                    if (rotationDeg.roundToInt() % 360 != 0) {
                        Text(
                            text = "${rotationDeg.roundToInt()}°",
                            color = Color(0xFFFACC15),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onDragStartUndoSnapshot()
                                    onRotateTo(0f)
                                }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onDelete)
                            .testTag("delete_item_$itemId")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = CoralRecord, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun CornerResizeKnob(
    itemId: String,
    corner: ResizeCorner,
    onDragStart: () -> Unit,
    onResize: (ResizeCorner, Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val latestOnDragStart by rememberUpdatedState(onDragStart)
    val latestOnResize by rememberUpdatedState(onResize)

    // 32dp generous finger target housing a crisp 14dp visual knob
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(32.dp)
            .pointerInput(itemId, corner) {
                detectDragGestures(
                    onDragStart = { latestOnDragStart() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        latestOnResize(corner, dragAmount.x, dragAmount.y)
                    }
                )
            }
            .testTag("resize_${corner.name.lowercase()}_$itemId")
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .shadow(3.dp, CircleShape)
                .clip(CircleShape)
                .background(Color.White)
                .border(2.5.dp, CobaltPrimary, CircleShape)
        )
    }
}
