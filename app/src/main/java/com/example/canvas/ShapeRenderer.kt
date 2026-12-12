package com.example.canvas

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.model.BoardShape
import com.example.model.ShapeKind
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

fun DrawScope.drawBoardShape(shape: BoardShape, isSelected: Boolean = false) {
    val color = Color(shape.colorArgb)
    val left = min(shape.startX, shape.endX)
    val top = min(shape.startY, shape.endY)
    val right = max(shape.startX, shape.endX)
    val bottom = max(shape.startY, shape.endY)
    val w = (right - left).coerceAtLeast(12f)
    val h = (bottom - top).coerceAtLeast(12f)
    val center = Offset((left + right) / 2f, (top + bottom) / 2f)

    rotate(degrees = shape.rotationDeg, pivot = center) {
        drawShapeGeometry(
            kind = shape.kind,
            start = Offset(shape.startX, shape.startY),
            end = Offset(shape.endX, shape.endY),
            left = left,
            top = top,
            width = w,
            height = h,
            color = color,
            strokeWidth = shape.strokeWidth,
            filled = shape.filled
        )
    }
    if (isSelected) {
        // Interactive selection frame, resize corners, and rotation knob are rendered by ShapeTransformOverlay
        Unit
    }
}

fun DrawScope.drawShapeGeometry(
    kind: ShapeKind,
    start: Offset,
    end: Offset,
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    color: Color,
    strokeWidth: Float,
    filled: Boolean = false
) {
    val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val dashed = Stroke(
        width = (strokeWidth * 0.78f).coerceAtLeast(1.5f),
        cap = StrokeCap.Round,
        join = StrokeJoin.Round,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(strokeWidth * 2.2f, strokeWidth * 2f), 0f)
    )
    val fillColor = color.copy(alpha = 0.16f)
    val cx = left + width / 2f
    val cy = top + height / 2f
    val right = left + width
    val bottom = top + height

    when (kind) {
        ShapeKind.LINE -> {
            drawLine(color, start, end, strokeWidth = strokeWidth, cap = StrokeCap.Round)
        }

        ShapeKind.ARROW -> {
            drawLine(color, start, end, strokeWidth = strokeWidth, cap = StrokeCap.Round)
            drawArrowHead(color, start, end, strokeWidth)
        }

        ShapeKind.DOUBLE_ARROW -> {
            drawLine(color, start, end, strokeWidth = strokeWidth, cap = StrokeCap.Round)
            drawArrowHead(color, start, end, strokeWidth)
            drawArrowHead(color, end, start, strokeWidth)
        }

        ShapeKind.RECTANGLE -> {
            if (filled) drawRect(fillColor, Offset(left, top), Size(width, height))
            drawRect(color, Offset(left, top), Size(width, height), style = stroke)
        }

        ShapeKind.ROUNDED_RECT -> {
            val r = min(width, height) * 0.22f
            if (filled) drawRoundRect(fillColor, Offset(left, top), Size(width, height), CornerRadius(r, r))
            drawRoundRect(color, Offset(left, top), Size(width, height), CornerRadius(r, r), style = stroke)
        }

        ShapeKind.CIRCLE -> {
            val rad = min(width, height) / 2f
            if (filled) drawCircle(fillColor, rad, Offset(cx, cy))
            drawCircle(color, rad, Offset(cx, cy), style = stroke)
        }

        ShapeKind.OVAL -> {
            if (filled) drawOval(fillColor, Offset(left, top), Size(width, height))
            drawOval(color, Offset(left, top), Size(width, height), style = stroke)
        }

        ShapeKind.TRIANGLE -> {
            val p = Path().apply {
                moveTo(cx, top)
                lineTo(right, bottom)
                lineTo(left, bottom)
                close()
            }
            if (filled) drawPath(p, fillColor, style = Fill)
            drawPath(p, color, style = stroke)
        }

        ShapeKind.RIGHT_TRIANGLE -> {
            val p = Path().apply {
                moveTo(left, top)
                lineTo(right, bottom)
                lineTo(left, bottom)
                close()
            }
            if (filled) drawPath(p, fillColor, style = Fill)
            drawPath(p, color, style = stroke)
            val sq = min(width, height) * 0.16f
            drawPath(
                Path().apply {
                    moveTo(left, bottom - sq)
                    lineTo(left + sq, bottom - sq)
                    lineTo(left + sq, bottom)
                },
                color,
                style = stroke
            )
        }

        ShapeKind.RHOMBUS, ShapeKind.FLOW_DECISION -> {
            val p = Path().apply {
                moveTo(cx, top)
                lineTo(right, cy)
                lineTo(cx, bottom)
                lineTo(left, cy)
                close()
            }
            if (filled) drawPath(p, fillColor, style = Fill)
            drawPath(p, color, style = stroke)
        }

        ShapeKind.PARALLELOGRAM -> {
            val skew = width * 0.22f
            val p = Path().apply {
                moveTo(left + skew, top)
                lineTo(right, top)
                lineTo(right - skew, bottom)
                lineTo(left, bottom)
                close()
            }
            if (filled) drawPath(p, fillColor, style = Fill)
            drawPath(p, color, style = stroke)
        }

        ShapeKind.TRAPEZOID -> {
            val inset = width * 0.2f
            val p = Path().apply {
                moveTo(left + inset, top)
                lineTo(right - inset, top)
                lineTo(right, bottom)
                lineTo(left, bottom)
                close()
            }
            if (filled) drawPath(p, fillColor, style = Fill)
            drawPath(p, color, style = stroke)
        }

        ShapeKind.PENTAGON -> drawRegularPolygon(cx, cy, min(width, height) / 2f, 5, -PI / 2, color, fillColor, stroke, filled)
        ShapeKind.HEXAGON -> drawRegularPolygon(cx, cy, min(width, height) / 2f, 6, 0.0, color, fillColor, stroke, filled)

        ShapeKind.STAR -> {
            val outer = min(width, height) / 2f
            val inner = outer * 0.42f
            val p = Path()
            for (i in 0 until 10) {
                val r = if (i % 2 == 0) outer else inner
                val angle = -PI / 2 + i * PI / 5
                val px = cx + (r * cos(angle)).toFloat()
                val py = cy + (r * sin(angle)).toFloat()
                if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
            }
            p.close()
            if (filled) drawPath(p, fillColor, style = Fill)
            drawPath(p, color, style = stroke)
        }

        ShapeKind.HEART -> {
            val p = Path().apply {
                moveTo(cx, top + height * 0.28f)
                cubicTo(left + width * 0.12f, top - height * 0.08f, left - width * 0.1f, top + height * 0.48f, cx, bottom)
                cubicTo(right + width * 0.1f, top + height * 0.48f, right - width * 0.12f, top - height * 0.08f, cx, top + height * 0.28f)
                close()
            }
            if (filled) drawPath(p, fillColor, style = Fill)
            drawPath(p, color, style = stroke)
        }

        ShapeKind.CROSS -> {
            val t = min(width, height) * 0.32f
            val p = Path().apply {
                moveTo(cx - t / 2, top)
                lineTo(cx + t / 2, top)
                lineTo(cx + t / 2, cy - t / 2)
                lineTo(right, cy - t / 2)
                lineTo(right, cy + t / 2)
                lineTo(cx + t / 2, cy + t / 2)
                lineTo(cx + t / 2, bottom)
                lineTo(cx - t / 2, bottom)
                lineTo(cx - t / 2, cy + t / 2)
                lineTo(left, cy + t / 2)
                lineTo(left, cy - t / 2)
                lineTo(cx - t / 2, cy - t / 2)
                close()
            }
            if (filled) drawPath(p, fillColor, style = Fill)
            drawPath(p, color, style = stroke)
        }

        ShapeKind.SEMICIRCLE -> {
            val p = Path().apply {
                arcTo(Rect(left, top, right, top + height * 2f), 180f, 180f, false)
                close()
            }
            if (filled) drawPath(p, fillColor, style = Fill)
            drawPath(p, color, style = stroke)
        }

        ShapeKind.SECTOR -> {
            val p = Path().apply {
                moveTo(left, bottom)
                lineTo(right, bottom)
                arcTo(Rect(left - width, bottom - height, right, bottom + height), 0f, -65f, false)
                close()
            }
            if (filled) drawPath(p, fillColor, style = Fill)
            drawPath(p, color, style = stroke)
        }

        ShapeKind.RIGHT_ANGLE -> {
            drawLine(color, Offset(left, top), Offset(left, bottom), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(left, bottom), Offset(right, bottom), strokeWidth, StrokeCap.Round)
            val sq = min(width, height) * 0.25f
            drawPath(
                Path().apply {
                    moveTo(left, bottom - sq)
                    lineTo(left + sq, bottom - sq)
                    lineTo(left + sq, bottom)
                },
                color,
                style = stroke
            )
        }

        // ==================== 3D SHAPES WITH DASHED HIDDEN EDGES ====================
        ShapeKind.CUBE, ShapeKind.CUBOID -> {
            val dx = width * if (kind == ShapeKind.CUBE) 0.26f else 0.22f
            val dy = height * 0.22f
            val frontW = width - dx
            val frontH = height - dy
            val fLeft = left
            val fTop = top + dy
            val bLeft = left + dx
            val bTop = top
            // Back hidden edges (dashed)
            drawLine(color.copy(alpha = 0.55f), Offset(bLeft, bTop), Offset(bLeft, bTop + frontH), strokeWidth * 0.78f, pathEffect = dashed.pathEffect)
            drawLine(color.copy(alpha = 0.55f), Offset(bLeft, bTop + frontH), Offset(bLeft + frontW, bTop + frontH), strokeWidth * 0.78f, pathEffect = dashed.pathEffect)
            drawLine(color.copy(alpha = 0.55f), Offset(fLeft, fTop + frontH), Offset(bLeft, bTop + frontH), strokeWidth * 0.78f, pathEffect = dashed.pathEffect)
            // Front face
            if (filled) drawRect(fillColor, Offset(fLeft, fTop), Size(frontW, frontH))
            drawRect(color, Offset(fLeft, fTop), Size(frontW, frontH), style = stroke)
            // Visible top & right edges
            drawLine(color, Offset(fLeft, fTop), Offset(bLeft, bTop), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(bLeft, bTop), Offset(bLeft + frontW, bTop), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(bLeft + frontW, bTop), Offset(fLeft + frontW, fTop), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(bLeft + frontW, bTop), Offset(bLeft + frontW, bTop + frontH), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(fLeft + frontW, fTop + frontH), Offset(bLeft + frontW, bTop + frontH), strokeWidth, StrokeCap.Round)
        }

        ShapeKind.CYLINDER, ShapeKind.FLOW_DATABASE -> {
            val ry = height * 0.16f
            // Top oval
            drawOval(color, Offset(left, top), Size(width, ry * 2f), style = stroke)
            // Side lines
            drawLine(color, Offset(left, top + ry), Offset(left, bottom - ry), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(right, top + ry), Offset(right, bottom - ry), strokeWidth, StrokeCap.Round)
            // Bottom front arc (solid) & back arc (dashed)
            drawArc(color, 0f, 180f, false, Offset(left, bottom - ry * 2f), Size(width, ry * 2f), style = stroke)
            drawArc(color.copy(alpha = 0.55f), 180f, 180f, false, Offset(left, bottom - ry * 2f), Size(width, ry * 2f), style = dashed)
            if (kind == ShapeKind.FLOW_DATABASE) {
                drawArc(color, 0f, 180f, false, Offset(left, cy - ry), Size(width, ry * 2f), style = stroke)
            }
        }

        ShapeKind.CONE -> {
            val ry = height * 0.16f
            drawLine(color, Offset(cx, top), Offset(left, bottom - ry), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(cx, top), Offset(right, bottom - ry), strokeWidth, StrokeCap.Round)
            drawArc(color, 0f, 180f, false, Offset(left, bottom - ry * 2f), Size(width, ry * 2f), style = stroke)
            drawArc(color.copy(alpha = 0.55f), 180f, 180f, false, Offset(left, bottom - ry * 2f), Size(width, ry * 2f), style = dashed)
        }

        ShapeKind.SPHERE -> {
            val rad = min(width, height) / 2f
            val sLeft = cx - rad
            val sTop = cy - rad
            val d = rad * 2f
            if (filled) drawCircle(fillColor, rad, Offset(cx, cy))
            drawCircle(color, rad, Offset(cx, cy), style = stroke)
            // Equator
            drawArc(color, 0f, 180f, false, Offset(sLeft, cy - rad * 0.34f), Size(d, rad * 0.68f), style = stroke)
            drawArc(color.copy(alpha = 0.55f), 180f, 180f, false, Offset(sLeft, cy - rad * 0.34f), Size(d, rad * 0.68f), style = dashed)
            // Vertical meridian
            drawArc(color, -90f, 180f, false, Offset(cx - rad * 0.34f, sTop), Size(rad * 0.68f, d), style = stroke)
            drawArc(color.copy(alpha = 0.55f), 90f, 180f, false, Offset(cx - rad * 0.34f, sTop), Size(rad * 0.68f, d), style = dashed)
        }

        ShapeKind.PYRAMID -> {
            val baseY = bottom - height * 0.14f
            val backApex = Offset(cx + width * 0.12f, bottom - height * 0.28f)
            val frontLeft = Offset(left, baseY)
            val frontRight = Offset(right, baseY)
            val frontMid = Offset(cx - width * 0.1f, bottom)
            val apex = Offset(cx, top)
            drawLine(color, apex, frontLeft, strokeWidth, StrokeCap.Round)
            drawLine(color, apex, frontRight, strokeWidth, StrokeCap.Round)
            drawLine(color, apex, frontMid, strokeWidth, StrokeCap.Round)
            drawLine(color, frontLeft, frontMid, strokeWidth, StrokeCap.Round)
            drawLine(color, frontMid, frontRight, strokeWidth, StrokeCap.Round)
            drawLine(color.copy(alpha = 0.55f), apex, backApex, strokeWidth * 0.78f, pathEffect = dashed.pathEffect)
            drawLine(color.copy(alpha = 0.55f), frontLeft, backApex, strokeWidth * 0.78f, pathEffect = dashed.pathEffect)
            drawLine(color.copy(alpha = 0.55f), frontRight, backApex, strokeWidth * 0.78f, pathEffect = dashed.pathEffect)
        }

        ShapeKind.TORUS -> {
            drawOval(color, Offset(left, top + height * 0.15f), Size(width, height * 0.7f), style = stroke)
            drawOval(color, Offset(left + width * 0.28f, top + height * 0.35f), Size(width * 0.44f, height * 0.3f), style = stroke)
            drawArc(color.copy(alpha = 0.65f), 195f, 150f, false, Offset(left + width * 0.22f, top + height * 0.28f), Size(width * 0.56f, height * 0.36f), style = dashed)
        }

        ShapeKind.PRISM -> {
            val dx = width * 0.28f
            val dy = height * 0.18f
            val fTop = Offset(left + (width - dx) * 0.5f, top + dy)
            val fBL = Offset(left, bottom)
            val fBR = Offset(right - dx, bottom)
            val bTop = Offset(fTop.x + dx, top)
            val bBL = Offset(fBL.x + dx, bottom - dy)
            val bBR = Offset(right, bottom - dy)
            drawPath(Path().apply { moveTo(fTop.x, fTop.y); lineTo(fBR.x, fBR.y); lineTo(fBL.x, fBL.y); close() }, color, style = stroke)
            drawLine(color, fTop, bTop, strokeWidth, StrokeCap.Round)
            drawLine(color, fBR, bBR, strokeWidth, StrokeCap.Round)
            drawLine(color, bTop, bBR, strokeWidth, StrokeCap.Round)
            drawLine(color.copy(alpha = 0.55f), fBL, bBL, strokeWidth * 0.78f, pathEffect = dashed.pathEffect)
            drawLine(color.copy(alpha = 0.55f), bTop, bBL, strokeWidth * 0.78f, pathEffect = dashed.pathEffect)
            drawLine(color.copy(alpha = 0.55f), bBL, bBR, strokeWidth * 0.78f, pathEffect = dashed.pathEffect)
        }

        ShapeKind.HEMISPHERE -> {
            val ry = height * 0.22f
            drawArc(color, 180f, 180f, false, Offset(left, top), Size(width, (height - ry) * 2f), style = stroke)
            drawArc(color, 0f, 180f, false, Offset(left, bottom - ry * 2f), Size(width, ry * 2f), style = stroke)
            drawArc(color.copy(alpha = 0.55f), 180f, 180f, false, Offset(left, bottom - ry * 2f), Size(width, ry * 2f), style = dashed)
        }

        ShapeKind.FRUSTUM -> {
            val topInset = width * 0.22f
            val ryTop = height * 0.11f
            val ryBot = height * 0.15f
            drawOval(color, Offset(left + topInset, top), Size(width - topInset * 2f, ryTop * 2f), style = stroke)
            drawLine(color, Offset(left + topInset, top + ryTop), Offset(left, bottom - ryBot), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(right - topInset, top + ryTop), Offset(right, bottom - ryBot), strokeWidth, StrokeCap.Round)
            drawArc(color, 0f, 180f, false, Offset(left, bottom - ryBot * 2f), Size(width, ryBot * 2f), style = stroke)
            drawArc(color.copy(alpha = 0.55f), 180f, 180f, false, Offset(left, bottom - ryBot * 2f), Size(width, ryBot * 2f), style = dashed)
        }

        // ==================== MATH & SCIENCE ====================
        ShapeKind.XY_AXES -> {
            drawLine(color, Offset(left, bottom), Offset(left, top), strokeWidth, StrokeCap.Round)
            drawArrowHead(color, Offset(left, bottom), Offset(left, top), strokeWidth)
            drawLine(color, Offset(left, bottom), Offset(right, bottom), strokeWidth, StrokeCap.Round)
            drawArrowHead(color, Offset(left, bottom), Offset(right, bottom), strokeWidth)
        }

        ShapeKind.NUMBER_LINE -> {
            drawLine(color, Offset(left, cy), Offset(right, cy), strokeWidth, StrokeCap.Round)
            drawArrowHead(color, Offset(right, cy), Offset(left, cy), strokeWidth)
            drawArrowHead(color, Offset(left, cy), Offset(right, cy), strokeWidth)
            val ticks = 6
            val tickH = (height * 0.16f).coerceIn(6f, 20f)
            for (i in 1 until ticks) {
                val tx = left + width * i / ticks.toFloat()
                drawLine(color, Offset(tx, cy - tickH), Offset(tx, cy + tickH), strokeWidth * 0.75f, StrokeCap.Round)
            }
        }

        ShapeKind.SINE_WAVE -> {
            val p = Path()
            val steps = 48
            for (i in 0..steps) {
                val frac = i / steps.toFloat()
                val px = left + frac * width
                val py = cy - sin(frac * 2.0 * PI).toFloat() * (height * 0.42f)
                if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
            }
            drawLine(color.copy(alpha = 0.35f), Offset(left, cy), Offset(right, cy), strokeWidth * 0.5f, pathEffect = dashed.pathEffect)
            drawPath(p, color, style = stroke)
        }

        ShapeKind.PARABOLA -> {
            val p = Path()
            val steps = 36
            for (i in 0..steps) {
                val u = (i / steps.toFloat()) * 2f - 1f // -1..1
                val px = cx + u * (width * 0.45f)
                val py = top + (u * u) * (height * 0.88f)
                if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
            }
            drawPath(p, color, style = stroke)
        }

        ShapeKind.CURVED_ARROW -> {
            val p = Path().apply {
                moveTo(left + width * 0.15f, bottom - height * 0.2f)
                quadraticTo(cx, top - height * 0.1f, right - width * 0.15f, bottom - height * 0.25f)
            }
            drawPath(p, color, style = stroke)
            drawArrowHead(color, Offset(cx, top + height * 0.2f), Offset(right - width * 0.15f, bottom - height * 0.25f), strokeWidth)
        }

        ShapeKind.COORD_GRAPH -> {
            // Subtle inner grid + 4-quadrant axes
            val gridSteps = 6
            val gridStroke = (strokeWidth * 0.4f).coerceAtLeast(1f)
            for (i in 1 until gridSteps) {
                val gx = left + width * i / gridSteps
                val gy = top + height * i / gridSteps
                drawLine(color.copy(alpha = 0.22f), Offset(gx, top), Offset(gx, bottom), gridStroke)
                drawLine(color.copy(alpha = 0.22f), Offset(left, gy), Offset(right, gy), gridStroke)
            }
            drawLine(color, Offset(left, cy), Offset(right, cy), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(cx, bottom), Offset(cx, top), strokeWidth, StrokeCap.Round)
            drawArrowHead(color, Offset(left, cy), Offset(right, cy), strokeWidth)
            drawArrowHead(color, Offset(cx, bottom), Offset(cx, top), strokeWidth)
        }

        ShapeKind.ATOM_BOHR -> {
            val rad = min(width, height) / 2f
            val orbitStroke = Stroke(width = (strokeWidth * 0.55f).coerceAtLeast(1.8f))
            // Two blue orbital shells + red Carbon nucleus + 6 electrons
            val orbitColor = Color(0xFF2563EB)
            drawCircle(orbitColor, rad * 0.92f, Offset(cx, cy), style = orbitStroke)
            drawCircle(orbitColor, rad * 0.58f, Offset(cx, cy), style = orbitStroke)
            drawCircle(Color(0xFFDC2626), rad * 0.26f, Offset(cx, cy))
            val eRadius = (rad * 0.07f).coerceIn(3f, 8f)
            // 2 inner electrons
            drawCircle(orbitColor, eRadius, Offset(cx, cy - rad * 0.58f))
            drawCircle(orbitColor, eRadius, Offset(cx, cy + rad * 0.58f))
            // 4 outer electrons
            for (i in 0 until 4) {
                val a = i * PI / 2.0
                drawCircle(
                    orbitColor,
                    eRadius,
                    Offset(cx + (rad * 0.92f * cos(a)).toFloat(), cy + (rad * 0.92f * sin(a)).toFloat())
                )
            }
        }

        ShapeKind.LAB_FLASK -> {
            val neckW = width * 0.26f
            val neckH = height * 0.34f
            val p = Path().apply {
                moveTo(cx - neckW * 0.65f, top)
                lineTo(cx + neckW * 0.65f, top)
                moveTo(cx - neckW * 0.5f, top)
                lineTo(cx - neckW * 0.5f, top + neckH)
                lineTo(left + width * 0.08f, bottom)
                lineTo(right - width * 0.08f, bottom)
                lineTo(cx + neckW * 0.5f, top + neckH)
                lineTo(cx + neckW * 0.5f, top)
            }
            drawPath(p, color, style = stroke)
            // Measurement tick lines inside flask
            drawLine(color, Offset(cx - width * 0.1f, bottom - height * 0.18f), Offset(cx + width * 0.1f, bottom - height * 0.18f), strokeWidth * 0.65f)
            drawLine(color, Offset(cx - width * 0.06f, bottom - height * 0.30f), Offset(cx + width * 0.06f, bottom - height * 0.30f), strokeWidth * 0.65f)
        }

        ShapeKind.LAB_BEAKER -> {
            val p = Path().apply {
                moveTo(left + width * 0.08f, top)
                lineTo(left + width * 0.18f, top + height * 0.1f)
                lineTo(left + width * 0.18f, bottom)
                lineTo(right - width * 0.14f, bottom)
                lineTo(right - width * 0.14f, top)
                lineTo(left + width * 0.08f, top)
            }
            drawPath(p, color, style = stroke)
            for (i in 1..3) {
                val y = bottom - height * (0.2f * i)
                drawLine(color, Offset(left + width * 0.24f, y), Offset(left + width * 0.42f, y), strokeWidth * 0.65f)
            }
        }

        // ==================== DIAGRAM TOOLS ====================
        ShapeKind.CALLOUT -> {
            val boxH = height * 0.74f
            val r = min(width, boxH) * 0.18f
            val p = Path().apply {
                moveTo(left + r, top)
                lineTo(right - r, top)
                quadraticTo(right, top, right, top + r)
                lineTo(right, top + boxH - r)
                quadraticTo(right, top + boxH, right - r, top + boxH)
                lineTo(left + width * 0.42f, top + boxH)
                lineTo(left + width * 0.22f, bottom)
                lineTo(left + width * 0.26f, top + boxH)
                lineTo(left + r, top + boxH)
                quadraticTo(left, top + boxH, left, top + boxH - r)
                lineTo(left, top + r)
                quadraticTo(left, top, left + r, top)
                close()
            }
            if (filled) drawPath(p, fillColor, style = Fill)
            drawPath(p, color, style = stroke)
        }

        ShapeKind.BRACKET -> {
            val p = Path().apply {
                moveTo(right, top)
                cubicTo(cx, top, cx, cy, left, cy)
                cubicTo(cx, cy, cx, bottom, right, bottom)
            }
            drawPath(p, color, style = stroke)
        }

        ShapeKind.VENN_DIAGRAM -> {
            val rad = min(width * 0.34f, height * 0.46f)
            drawCircle(color.copy(alpha = 0.12f), rad, Offset(cx - rad * 0.55f, cy))
            drawCircle(color.copy(alpha = 0.12f), rad, Offset(cx + rad * 0.55f, cy))
            drawCircle(color, rad, Offset(cx - rad * 0.55f, cy), style = stroke)
            drawCircle(color, rad, Offset(cx + rad * 0.55f, cy), style = stroke)
        }

        ShapeKind.TIMELINE -> {
            drawLine(color, Offset(left, cy), Offset(right, cy), strokeWidth, StrokeCap.Round)
            drawArrowHead(color, Offset(left, cy), Offset(right, cy), strokeWidth)
            val nodeR = (strokeWidth * 1.4f).coerceIn(5f, 14f)
            for (i in 0..2) {
                val nx = left + width * (0.2f + i * 0.28f)
                drawCircle(Color.White, nodeR, Offset(nx, cy))
                drawCircle(color, nodeR, Offset(nx, cy), style = stroke)
            }
        }
    }
}

private fun DrawScope.drawRegularPolygon(
    cx: Float,
    cy: Float,
    radius: Float,
    sides: Int,
    startAngleRad: Double,
    color: Color,
    fillColor: Color,
    stroke: Stroke,
    filled: Boolean
) {
    val p = Path()
    for (i in 0 until sides) {
        val a = startAngleRad + i * 2.0 * PI / sides
        val px = cx + (radius * cos(a)).toFloat()
        val py = cy + (radius * sin(a)).toFloat()
        if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
    }
    p.close()
    if (filled) drawPath(p, fillColor, style = Fill)
    drawPath(p, color, style = stroke)
}

private fun DrawScope.drawArrowHead(color: Color, from: Offset, to: Offset, strokeWidth: Float) {
    val dist = hypot(to.x - from.x, to.y - from.y)
    if (dist < 4f) return
    val angle = atan2(to.y - from.y, to.x - from.x)
    val headLen = (strokeWidth * 3.6f).coerceIn(10f, 36f)
    val wingAngle = 0.48f
    val p1 = Offset(
        to.x - headLen * cos(angle - wingAngle),
        to.y - headLen * sin(angle - wingAngle)
    )
    val p2 = Offset(
        to.x - headLen * cos(angle + wingAngle),
        to.y - headLen * sin(angle + wingAngle)
    )
    drawLine(color, to, p1, strokeWidth = strokeWidth, cap = StrokeCap.Round)
    drawLine(color, to, p2, strokeWidth = strokeWidth, cap = StrokeCap.Round)
}
