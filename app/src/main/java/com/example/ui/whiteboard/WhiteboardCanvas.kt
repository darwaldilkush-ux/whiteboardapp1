package com.example.ui.whiteboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.canvas.drawBoardGrid
import com.example.canvas.drawBoardShape
import com.example.model.BoardFormula
import com.example.model.BoardImageItem
import com.example.model.BoardPage
import com.example.model.BoardShape
import com.example.model.BoardTable
import com.example.model.BoardText
import com.example.model.DrawStroke
import com.example.model.PenStyle
import com.example.model.StrokePoint
import com.example.model.ToolType
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.EmeraldChalk
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.tools.ResizeCorner
import com.example.ui.tools.TransformableItemBox
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

data class CanvasTransformCallbacks(
    val onSelectObject: (String?) -> Unit,
    val onSnapshotUndo: () -> Unit,
    val onMoveShape: (String, Float, Float) -> Unit,
    val onResizeShape: (String, Float, Float, Float, Float) -> Unit,
    val onScaleShapeUniform: (String, Float) -> Unit,
    val onRotateShape: (String, Float) -> Unit,
    val onMoveText: (String, Float, Float) -> Unit,
    val onResizeText: (String, Float, Float, Float) -> Unit,
    val onRotateText: (String, Float) -> Unit,
    val onMoveFormula: (String, Float, Float) -> Unit,
    val onScaleFormula: (String, Float, Float, Float) -> Unit,
    val onRotateFormula: (String, Float) -> Unit,
    val onMoveTable: (String, Float, Float) -> Unit,
    val onResizeTable: (String, Float, Float, Float, Float) -> Unit,
    val onRotateTable: (String, Float) -> Unit,
    val onMoveImage: (String, Float, Float) -> Unit,
    val onResizeImage: (String, Float, Float, Float, Float) -> Unit,
    val onRotateImage: (String, Float) -> Unit,
    val onDuplicateObject: (String) -> Unit,
    val onDeleteObject: (String) -> Unit
)

@Composable
fun WhiteboardCanvas(
    state: WhiteboardUiState,
    onCommitStroke: (List<StrokePoint>) -> Unit,
    onCommitShape: (Float, Float, Float, Float) -> Unit,
    onEraseAt: (Float, Float) -> Unit,
    callbacks: CanvasTransformCallbacks,
    modifier: Modifier = Modifier
) {
    val page = state.currentPage
    val bgColor = Color(page.backgroundColorArgb)
    val visibleLayerIds = remember(page.layers) {
        page.layers.filter { it.visible }.map { it.id }.toSet()
    }

    val livePoints = remember { mutableStateListOf<StrokePoint>() }
    var shapeStart by remember { mutableStateOf<Offset?>(null) }
    var shapeEnd by remember { mutableStateOf<Offset?>(null) }
    var eraserCursor by remember { mutableStateOf<Offset?>(null) }
    var laserTrail by remember { mutableStateOf<List<Offset>>(emptyList()) }

    LaunchedEffect(laserTrail) {
        if (laserTrail.isNotEmpty()) {
            delay(850L)
            laserTrail = emptyList()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .testTag("whiteboard_canvas")
    ) {
        // 1. Imported PDF Page or Built-In Biology Slide Background
        if (state.currentPdfBitmap != null && !state.currentPdfBitmap.isRecycled) {
            Image(
                bitmap = state.currentPdfBitmap.asImageBitmap(),
                contentDescription = "PDF Slide Page",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            )
        } else if (page.builtInSlideKey != null) {
            BuiltInBiologyPdfSlide(
                slideKey = page.builtInSlideKey,
                modifier = Modifier.fillMaxSize()
            )
        }

        // 2. Main Vector Drawing Canvas (Grid + Committed Strokes + 45 Shapes + Live Preview)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(
                    state.activeTool,
                    state.activeShapeKind,
                    state.penColorArgb,
                    state.penStrokeWidth,
                    state.penAlpha,
                    state.penStyle,
                    state.eraserRadius,
                    state.currentPageIndex,
                    page.shapes
                ) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            when (state.activeTool) {
                                ToolType.PEN, ToolType.HIGHLIGHTER, ToolType.SMART_PEN -> {
                                    callbacks.onSelectObject(null)
                                    livePoints.clear()
                                    livePoints.add(StrokePoint(offset.x, offset.y))
                                }
                                ToolType.LASER -> {
                                    laserTrail = listOf(offset)
                                }
                                ToolType.SHAPE -> {
                                    callbacks.onSelectObject(null)
                                    shapeStart = offset
                                    shapeEnd = offset
                                }
                                ToolType.ERASER -> {
                                    callbacks.onSelectObject(null)
                                    eraserCursor = offset
                                    onEraseAt(offset.x, offset.y)
                                }
                                ToolType.SELECT -> {
                                    val hit = findHitShape(page, visibleLayerIds, offset)
                                    callbacks.onSelectObject(hit?.id)
                                    if (hit != null) callbacks.onSnapshotUndo()
                                }
                            }
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val pos = change.position
                            when (state.activeTool) {
                                ToolType.PEN, ToolType.HIGHLIGHTER, ToolType.SMART_PEN -> {
                                    livePoints.add(StrokePoint(pos.x, pos.y))
                                }
                                ToolType.LASER -> {
                                    laserTrail = (laserTrail + pos).takeLast(24)
                                }
                                ToolType.SHAPE -> {
                                    shapeEnd = pos
                                }
                                ToolType.ERASER -> {
                                    eraserCursor = pos
                                    onEraseAt(pos.x, pos.y)
                                }
                                ToolType.SELECT -> {
                                    val sel = state.selectedObjectId
                                    if (sel != null) {
                                        callbacks.onMoveShape(sel, dragAmount.x, dragAmount.y)
                                    }
                                }
                            }
                        },
                        onDragEnd = {
                            when (state.activeTool) {
                                ToolType.PEN, ToolType.HIGHLIGHTER, ToolType.SMART_PEN -> {
                                    if (livePoints.size >= 2) {
                                        onCommitStroke(livePoints.toList())
                                    }
                                    livePoints.clear()
                                }
                                ToolType.SHAPE -> {
                                    val s = shapeStart
                                    val e = shapeEnd
                                    if (s != null && e != null) {
                                        onCommitShape(s.x, s.y, e.x, e.y)
                                    }
                                    shapeStart = null
                                    shapeEnd = null
                                }
                                ToolType.ERASER -> {
                                    eraserCursor = null
                                }
                                else -> Unit
                            }
                        },
                        onDragCancel = {
                            livePoints.clear()
                            shapeStart = null
                            shapeEnd = null
                            eraserCursor = null
                        }
                    )
                }
                .pointerInput(state.activeTool, page.shapes) {
                    detectTapGestures { offset ->
                        if (state.activeTool == ToolType.ERASER) {
                            onEraseAt(offset.x, offset.y)
                        } else {
                            // Tapping any shape selects it immediately for drag, resize, and rotate!
                            val hit = findHitShape(page, visibleLayerIds, offset)
                            callbacks.onSelectObject(hit?.id)
                        }
                    }
                }
        ) {
            drawBoardGrid(bgColor, page.gridPattern)

            for (layer in page.layers) {
                if (!layer.visible) continue
                page.strokes.filter { it.layerId == layer.id }.forEach { stroke ->
                    drawStrokePath(stroke)
                }
                page.shapes.filter { it.layerId == layer.id }.forEach { shape ->
                    drawBoardShape(shape, isSelected = shape.id == state.selectedObjectId)
                }
            }

            if (livePoints.size >= 2) {
                drawStrokePath(
                    DrawStroke(
                        points = livePoints,
                        colorArgb = state.penColorArgb,
                        strokeWidth = state.penStrokeWidth,
                        alpha = state.penAlpha,
                        penStyle = state.penStyle
                    )
                )
            }

            val sStart = shapeStart
            val sEnd = shapeEnd
            if (sStart != null && sEnd != null) {
                drawBoardShape(
                    BoardShape(
                        kind = state.activeShapeKind,
                        startX = sStart.x,
                        startY = sStart.y,
                        endX = sEnd.x,
                        endY = sEnd.y,
                        colorArgb = state.penColorArgb,
                        strokeWidth = state.penStrokeWidth.coerceIn(4f, 14f),
                        filled = state.shapeFilled
                    )
                )
            }

            if (laserTrail.size >= 2) {
                val path = Path().apply {
                    moveTo(laserTrail.first().x, laserTrail.first().y)
                    laserTrail.drop(1).forEach { lineTo(it.x, it.y) }
                }
                drawPath(path, Color(0xFFFF1744).copy(alpha = 0.35f), style = Stroke(18f, cap = StrokeCap.Round))
                drawPath(path, Color(0xFFFF1744), style = Stroke(6f, cap = StrokeCap.Round))
                drawCircle(Color.White, radius = 6f, center = laserTrail.last())
            }

            eraserCursor?.let { cursor ->
                drawCircle(
                    color = Color(0xFF1A56DB).copy(alpha = 0.14f),
                    radius = state.eraserRadius,
                    center = cursor
                )
                drawCircle(
                    color = Color(0xFF1A56DB),
                    radius = state.eraserRadius,
                    center = cursor,
                    style = Stroke(2f)
                )
            }
        }

        // 3. Transformable Placed Images (Drag + 4-Corner Resize + 360° Rotate + Pinch/Twist)
        page.images.filter { it.layerId in visibleLayerIds }.forEach { img ->
            TransformableImageOverlay(
                item = img,
                isSelected = state.selectedObjectId == img.id,
                callbacks = callbacks
            )
        }

        // 4. Transformable Placed Tables (Drag + 4-Corner Resize + 360° Rotate + Pinch/Twist)
        page.tables.filter { it.layerId in visibleLayerIds }.forEach { table ->
            TransformableTableOverlay(
                table = table,
                isSelected = state.selectedObjectId == table.id,
                callbacks = callbacks
            )
        }

        // 5. Transformable Placed Math Formulas (Drag + Scale + 360° Rotate + Pinch/Twist)
        page.formulas.filter { it.layerId in visibleLayerIds }.forEach { formula ->
            TransformableFormulaOverlay(
                formula = formula,
                isSelected = state.selectedObjectId == formula.id,
                callbacks = callbacks
            )
        }

        // 6. Transformable Placed Texts & Sticky Notes (Drag + Font Resize + 360° Rotate + Pinch/Twist)
        page.texts.filter { it.layerId in visibleLayerIds }.forEach { textItem ->
            TransformableTextOverlay(
                item = textItem,
                isSelected = state.selectedObjectId == textItem.id,
                callbacks = callbacks
            )
        }

        // 7. Interactive Transform Overlay for Selected Vector Shape (Drag + 4-Corner Resize + 360° Rotate!)
        val selectedShape = page.shapes.find { it.id == state.selectedObjectId && it.layerId in visibleLayerIds }
        if (selectedShape != null) {
            SelectedShapeTransformOverlay(
                shape = selectedShape,
                callbacks = callbacks
            )
        }
    }
}

@Composable
private fun SelectedShapeTransformOverlay(
    shape: BoardShape,
    callbacks: CanvasTransformCallbacks
) {
    val density = LocalDensity.current
    val minX = min(shape.startX, shape.endX)
    val minY = min(shape.startY, shape.endY)
    val widthPx = (max(shape.startX, shape.endX) - minX).coerceAtLeast(48f)
    val heightPx = (max(shape.startY, shape.endY) - minY).coerceAtLeast(48f)
    val padPx = 14f

    val boxWidthDp = with(density) { (widthPx + padPx * 2f).toDp() }
    val boxHeightDp = with(density) { (heightPx + padPx * 2f).toDp() }

    TransformableItemBox(
        itemId = shape.id,
        xPx = minX - padPx,
        yPx = minY - padPx,
        rotationDeg = shape.rotationDeg,
        isSelected = true,
        onSelect = { callbacks.onSelectObject(shape.id) },
        onDragStartUndoSnapshot = { callbacks.onSnapshotUndo() },
        onMoveScreenDelta = { dx, dy -> callbacks.onMoveShape(shape.id, dx, dy) },
        onResizeCorner = { corner, ldx, ldy ->
            when (corner) {
                ResizeCorner.TOP_LEFT -> callbacks.onResizeShape(shape.id, ldx, ldy, 0f, 0f)
                ResizeCorner.TOP_RIGHT -> callbacks.onResizeShape(shape.id, 0f, ldy, ldx, 0f)
                ResizeCorner.BOTTOM_LEFT -> callbacks.onResizeShape(shape.id, ldx, 0f, 0f, ldy)
                ResizeCorner.BOTTOM_RIGHT -> callbacks.onResizeShape(shape.id, 0f, 0f, ldx, ldy)
            }
        },
        onPinchScale = { zoom -> callbacks.onScaleShapeUniform(shape.id, zoom) },
        onRotateTo = { deg -> callbacks.onRotateShape(shape.id, deg) },
        onDuplicate = { callbacks.onDuplicateObject(shape.id) },
        onDelete = { callbacks.onDeleteObject(shape.id) }
    ) {
        // Transparent hit box matching exact rotated shape bounds
        Box(
            modifier = Modifier
                .size(boxWidthDp, boxHeightDp)
                .background(CobaltPrimary.copy(alpha = 0.04f), RoundedCornerShape(6.dp))
                .testTag("selected_shape_transform_box")
        )
    }
}

@Composable
private fun TransformableTextOverlay(
    item: BoardText,
    isSelected: Boolean,
    callbacks: CanvasTransformCallbacks
) {
    TransformableItemBox(
        itemId = item.id,
        xPx = item.x,
        yPx = item.y,
        rotationDeg = item.rotationDeg,
        isSelected = isSelected,
        onSelect = { callbacks.onSelectObject(item.id) },
        onDragStartUndoSnapshot = { callbacks.onSnapshotUndo() },
        onMoveScreenDelta = { dx, dy -> callbacks.onMoveText(item.id, dx, dy) },
        onResizeCorner = { corner, ldx, ldy ->
            val deltaSp = when (corner) {
                ResizeCorner.BOTTOM_RIGHT -> (ldx + ldy) * 0.08f
                ResizeCorner.TOP_LEFT -> -(ldx + ldy) * 0.08f
                ResizeCorner.TOP_RIGHT -> (ldx - ldy) * 0.08f
                ResizeCorner.BOTTOM_LEFT -> (-ldx + ldy) * 0.08f
            }
            callbacks.onResizeText(item.id, deltaSp, 0f, 0f)
        },
        onPinchScale = { zoom ->
            val deltaSp = (zoom - 1f) * item.fontSizeSp
            callbacks.onResizeText(item.id, deltaSp, 0f, 0f)
        },
        onRotateTo = { deg -> callbacks.onRotateText(item.id, deg) },
        onDuplicate = { callbacks.onDuplicateObject(item.id) },
        onDelete = { callbacks.onDeleteObject(item.id) }
    ) {
        Surface(
            shape = RoundedCornerShape(if (item.isStickyNote) 12.dp else 8.dp),
            color = if (item.isStickyNote) Color(item.stickyBgArgb) else Color.Transparent,
            shadowElevation = if (item.isStickyNote) 4.dp else 0.dp
        ) {
            Text(
                text = item.text,
                color = Color(item.colorArgb),
                fontSize = item.fontSizeSp.sp,
                fontWeight = if (item.bold) FontWeight.Bold else FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun TransformableFormulaOverlay(
    formula: BoardFormula,
    isSelected: Boolean,
    callbacks: CanvasTransformCallbacks
) {
    val color = Color(formula.colorArgb)
    TransformableItemBox(
        itemId = formula.id,
        xPx = formula.x,
        yPx = formula.y,
        rotationDeg = formula.rotationDeg,
        isSelected = isSelected,
        onSelect = { callbacks.onSelectObject(formula.id) },
        onDragStartUndoSnapshot = { callbacks.onSnapshotUndo() },
        onMoveScreenDelta = { dx, dy -> callbacks.onMoveFormula(formula.id, dx, dy) },
        onResizeCorner = { corner, ldx, ldy ->
            val delta = when (corner) {
                ResizeCorner.BOTTOM_RIGHT -> (ldx + ldy) * 0.0035f
                ResizeCorner.TOP_LEFT -> -(ldx + ldy) * 0.0035f
                ResizeCorner.TOP_RIGHT -> (ldx - ldy) * 0.0035f
                ResizeCorner.BOTTOM_LEFT -> (-ldx + ldy) * 0.0035f
            }
            callbacks.onScaleFormula(formula.id, delta, 0f, 0f)
        },
        onPinchScale = { zoom ->
            callbacks.onScaleFormula(formula.id, (zoom - 1f) * formula.scale, 0f, 0f)
        },
        onRotateTo = { deg -> callbacks.onRotateFormula(formula.id, deg) },
        onDuplicate = { callbacks.onDuplicateObject(formula.id) },
        onDelete = { callbacks.onDeleteObject(formula.id) }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            if (formula.numerator != null && formula.denominator != null) {
                if (formula.prefix.isNotBlank()) {
                    Text(
                        text = "${formula.prefix} ",
                        color = color,
                        fontSize = (26f * formula.scale).sp,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Medium
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = formula.numerator,
                        color = color,
                        fontSize = (22f * formula.scale).sp,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    HorizontalDivider(
                        color = color,
                        thickness = (2f * formula.scale).coerceIn(1.5f, 4f).dp,
                        modifier = Modifier.width(
                            (max(formula.numerator.length, formula.denominator.length)
                                .coerceAtLeast(4) * 14f * formula.scale).dp
                        )
                    )
                    Text(
                        text = formula.denominator,
                        color = color,
                        fontSize = (22f * formula.scale).sp,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            } else {
                Text(
                    text = formula.displayLatex,
                    color = color,
                    fontSize = (26f * formula.scale).sp,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun TransformableTableOverlay(
    table: BoardTable,
    isSelected: Boolean,
    callbacks: CanvasTransformCallbacks
) {
    val density = LocalDensity.current
    val widthDp = with(density) { table.width.toDp() }
    val borderColor = Color(table.borderColorArgb)

    TransformableItemBox(
        itemId = table.id,
        xPx = table.x,
        yPx = table.y,
        rotationDeg = table.rotationDeg,
        isSelected = isSelected,
        onSelect = { callbacks.onSelectObject(table.id) },
        onDragStartUndoSnapshot = { callbacks.onSnapshotUndo() },
        onMoveScreenDelta = { dx, dy -> callbacks.onMoveTable(table.id, dx, dy) },
        onResizeCorner = { corner, ldx, ldy ->
            when (corner) {
                ResizeCorner.BOTTOM_RIGHT -> callbacks.onResizeTable(table.id, ldx, ldy, 0f, 0f)
                ResizeCorner.TOP_LEFT -> callbacks.onResizeTable(table.id, -ldx, -ldy, ldx, ldy)
                ResizeCorner.TOP_RIGHT -> callbacks.onResizeTable(table.id, ldx, -ldy, 0f, ldy)
                ResizeCorner.BOTTOM_LEFT -> callbacks.onResizeTable(table.id, -ldx, ldy, ldx, 0f)
            }
        },
        onPinchScale = { zoom ->
            val dw = table.width * (zoom - 1f)
            val dh = table.height * (zoom - 1f)
            callbacks.onResizeTable(table.id, dw, dh, -dw / 2f, -dh / 2f)
        },
        onRotateTo = { deg -> callbacks.onRotateTable(table.id, deg) },
        onDuplicate = { callbacks.onDuplicateObject(table.id) },
        onDelete = { callbacks.onDeleteObject(table.id) }
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = Color.White.copy(alpha = 0.95f),
            border = BorderStroke(1.5.dp, borderColor),
            shadowElevation = 2.dp,
            modifier = Modifier.width(widthDp)
        ) {
            Column {
                for (r in 0 until table.rows) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (r == 0) Color(table.headerBgArgb) else Color.Transparent)
                    ) {
                        for (c in 0 until table.cols) {
                            val cellText = table.cells.getOrElse(r * table.cols + c) { "" }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .border(0.5.dp, borderColor.copy(alpha = 0.45f))
                                    .padding(horizontal = 6.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = cellText.ifBlank { if (r == 0) "Col ${c + 1}" else "—" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (r == 0) FontWeight.Bold else FontWeight.Normal,
                                    color = Color(0xFF0F172A),
                                    textAlign = TextAlign.Center,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TransformableImageOverlay(
    item: BoardImageItem,
    isSelected: Boolean,
    callbacks: CanvasTransformCallbacks
) {
    val density = LocalDensity.current
    val widthDp = with(density) { item.width.toDp() }
    val heightDp = with(density) { item.height.toDp() }

    TransformableItemBox(
        itemId = item.id,
        xPx = item.x,
        yPx = item.y,
        rotationDeg = item.rotationDeg,
        isSelected = isSelected,
        onSelect = { callbacks.onSelectObject(item.id) },
        onDragStartUndoSnapshot = { callbacks.onSnapshotUndo() },
        onMoveScreenDelta = { dx, dy -> callbacks.onMoveImage(item.id, dx, dy) },
        onResizeCorner = { corner, ldx, ldy ->
            when (corner) {
                ResizeCorner.BOTTOM_RIGHT -> callbacks.onResizeImage(item.id, ldx, ldy, 0f, 0f)
                ResizeCorner.TOP_LEFT -> callbacks.onResizeImage(item.id, -ldx, -ldy, ldx, ldy)
                ResizeCorner.TOP_RIGHT -> callbacks.onResizeImage(item.id, ldx, -ldy, 0f, ldy)
                ResizeCorner.BOTTOM_LEFT -> callbacks.onResizeImage(item.id, -ldx, ldy, ldx, 0f)
            }
        },
        onPinchScale = { zoom ->
            val dw = item.width * (zoom - 1f)
            val dh = item.height * (zoom - 1f)
            callbacks.onResizeImage(item.id, dw, dh, -dw / 2f, -dh / 2f)
        },
        onRotateTo = { deg -> callbacks.onRotateImage(item.id, deg) },
        onDuplicate = { callbacks.onDuplicateObject(item.id) },
        onDelete = { callbacks.onDeleteObject(item.id) }
    ) {
        Box(
            modifier = Modifier
                .size(widthDp, heightDp)
                .shadow(if (isSelected) 8.dp else 3.dp, RoundedCornerShape(10.dp))
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF0F172A))
        ) {
            AsyncImage(
                model = item.uriOrUrl,
                contentDescription = item.caption.ifBlank { "Whiteboard Image" },
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

private fun DrawScope.drawStrokePath(stroke: DrawStroke) {
    if (stroke.points.size < 2) return
    val path = Path()
    val pts = stroke.points
    path.moveTo(pts.first().x, pts.first().y)
    for (i in 1 until pts.size) {
        val prev = pts[i - 1]
        val curr = pts[i]
        val midX = (prev.x + curr.x) / 2f
        val midY = (prev.y + curr.y) / 2f
        path.quadraticTo(prev.x, prev.y, midX, midY)
    }
    path.lineTo(pts.last().x, pts.last().y)

    val pathEffect = if (stroke.penStyle == PenStyle.DASHED) {
        PathEffect.dashPathEffect(floatArrayOf(stroke.strokeWidth * 2.4f, stroke.strokeWidth * 2f), 0f)
    } else null

    val width = if (stroke.penStyle == PenStyle.MARKER) stroke.strokeWidth * 1.4f else stroke.strokeWidth
    drawPath(
        path = path,
        color = Color(stroke.colorArgb).copy(alpha = stroke.alpha),
        style = Stroke(
            width = width,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
            pathEffect = pathEffect
        )
    )
}

/**
 * Rotation-aware hit testing for shapes so even rotated shapes can be tapped accurately!
 */
private fun findHitShape(page: BoardPage, visibleLayers: Set<String>, pt: Offset): BoardShape? {
    return page.shapes.asReversed().firstOrNull { shape ->
        if (shape.layerId !in visibleLayers) return@firstOrNull false
        val minX = min(shape.startX, shape.endX)
        val maxX = max(shape.startX, shape.endX)
        val minY = min(shape.startY, shape.endY)
        val maxY = max(shape.startY, shape.endY)
        val cx = (minX + maxX) / 2f
        val cy = (minY + maxY) / 2f

        // Rotate tap point into the shape's unrotated local frame
        val rad = Math.toRadians(-shape.rotationDeg.toDouble())
        val dx = pt.x - cx
        val dy = pt.y - cy
        val localX = cx + (dx * cos(rad) - dy * sin(rad)).toFloat()
        val localY = cy + (dx * sin(rad) + dy * cos(rad)).toFloat()

        val pad = 28f
        localX in (minX - pad)..(maxX + pad) && localY in (minY - pad)..(maxY + pad)
    }
}

@Composable
private fun BuiltInBiologyPdfSlide(slideKey: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .padding(horizontal = 24.dp, vertical = 74.dp)
            .fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (slideKey == "photosynthesis_1") {
            Text(
                text = "CHAPTER 6 · BIOLOGY",
                color = EmeraldChalk,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Photosynthesis",
                color = Color(0xFF1E293B),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            val bullets = listOf(
                "Green plants make their own food in their leaves.",
                "Chlorophyll in the chloroplasts absorbs sunlight.",
                "CO₂ enters through the stomata; water comes from the roots.",
                "The plant makes glucose and gives out oxygen."
            )
            bullets.forEach { bullet ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("●", color = EmeraldChalk, fontSize = 12.sp)
                    Text(bullet, color = Color(0xFF334155), style = MaterialTheme.typography.bodyLarge)
                }
            }
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFF0FDF4),
                border = BorderStroke(1.5.dp, EmeraldChalk.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(14.dp)
                ) {
                    Text(
                        text = "carbon dioxide + water  →  glucose + oxygen",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color(0xFF1E293B)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "6CO₂ + 6H₂O  →  C₆H₁₂O₆ + 6O₂",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = CobaltPrimary,
                        fontSize = 16.sp
                    )
                }
            }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
            ) {
                val sunCenter = Offset(size.width * 0.25f, size.height * 0.32f)
                drawCircle(Color(0xFFFACC15), radius = 32f, center = sunCenter)
                drawOval(
                    color = Color(0xFF4CAF50),
                    topLeft = Offset(size.width * 0.44f, size.height * 0.35f),
                    size = androidx.compose.ui.geometry.Size(size.width * 0.44f, size.height * 0.48f)
                )
                drawLine(
                    color = Color(0xFF1B5E20),
                    start = Offset(size.width * 0.44f, size.height * 0.59f),
                    end = Offset(size.width * 0.88f, size.height * 0.59f),
                    strokeWidth = 3f
                )
                drawLine(
                    color = Color(0xFFF59E0B),
                    start = Offset(sunCenter.x + 28f, sunCenter.y + 24f),
                    end = Offset(size.width * 0.52f, size.height * 0.48f),
                    strokeWidth = 4f,
                    cap = StrokeCap.Round
                )
            }
        } else {
            Text(
                text = "CHAPTER 6 · LAB REVIEW",
                color = EmeraldChalk,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Light & Dark Reactions",
                color = Color(0xFF1E293B),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Annotate this slide with your highlighter, pen, or shapes during class.",
                color = Color(0xFF475569),
                style = MaterialTheme.typography.bodyLarge
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFEFF6FF),
                border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("1. Light-Dependent Stage (Thylakoid)", fontWeight = FontWeight.Bold, color = CobaltPrimary)
                    Text("Splits H₂O molecules, produces ATP, NADPH, and releases O₂ gas.", style = MaterialTheme.typography.bodyMedium)
                    HorizontalDivider(color = CobaltPrimary.copy(alpha = 0.15f))
                    Text("2. Calvin Cycle (Stroma)", fontWeight = FontWeight.Bold, color = EmeraldChalk)
                    Text("Uses ATP + NADPH to fix atmospheric CO₂ into glucose (C₆H₁₂O₆).", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
