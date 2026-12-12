package com.example.canvas

import com.example.model.BoardShape
import com.example.model.ShapeKind
import com.example.model.StrokePoint
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Lightweight on-device geometric sketch recognizer for the "Smart" pen tool.
 * Converts rough hand-drawn lines, circles, ovals, rectangles, and triangles into crisp vector shapes.
 */
object SmartShapeRecognizer {
    fun recognize(
        points: List<StrokePoint>,
        layerId: String,
        colorArgb: Long,
        strokeWidth: Float
    ): BoardShape? {
        if (points.size < 6) return null
        val first = points.first()
        val last = points.last()
        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxX = Float.MIN_VALUE
        var maxY = Float.MIN_VALUE
        var totalPathLen = 0f

        for (i in points.indices) {
            val pt = points[i]
            minX = min(minX, pt.x)
            minY = min(minY, pt.y)
            maxX = max(maxX, pt.x)
            maxY = max(maxY, pt.y)
            if (i > 0) {
                val prev = points[i - 1]
                totalPathLen += hypot(pt.x - prev.x, pt.y - prev.y)
            }
        }

        val width = maxX - minX
        val height = maxY - minY
        val diag = hypot(width, height)
        if (diag < 35f || totalPathLen < 35f) return null

        val chord = hypot(last.x - first.x, last.y - first.y)

        // 1. Straight line check
        if (chord / totalPathLen > 0.90f) {
            return BoardShape(
                layerId = layerId,
                kind = ShapeKind.LINE,
                startX = first.x,
                startY = first.y,
                endX = last.x,
                endY = last.y,
                colorArgb = colorArgb,
                strokeWidth = strokeWidth
            )
        }

        // 2. Closed shape check
        val isClosed = chord < diag * 0.38f
        if (!isClosed) return null

        val cx = (minX + maxX) / 2f
        val cy = (minY + maxY) / 2f
        val rx = (width / 2f).coerceAtLeast(1f)
        val ry = (height / 2f).coerceAtLeast(1f)

        // Compute normalized radial deviation from ideal ellipse
        var radialErrorSum = 0f
        var cornerHits = 0
        for (pt in points) {
            val nx = (pt.x - cx) / rx
            val ny = (pt.y - cy) / ry
            val r = hypot(nx, ny)
            radialErrorSum += abs(r - 1f)
            if (abs(nx) > 0.78f && abs(ny) > 0.78f) {
                cornerHits++
            }
        }
        val avgRadialErr = radialErrorSum / points.size
        val cornerRatio = cornerHits.toFloat() / points.size

        // Circle / Oval
        if (avgRadialErr < 0.16f && cornerRatio < 0.08f) {
            val aspect = min(width, height) / max(width, height)
            val kind = if (aspect > 0.80f) ShapeKind.CIRCLE else ShapeKind.OVAL
            return BoardShape(
                layerId = layerId,
                kind = kind,
                startX = minX,
                startY = minY,
                endX = maxX,
                endY = maxY,
                colorArgb = colorArgb,
                strokeWidth = strokeWidth
            )
        }

        // Triangle check: check top-center narrow vs bottom-wide distribution
        val topThird = points.filter { it.y < minY + height * 0.35f }
        val bottomThird = points.filter { it.y > minY + height * 0.65f }
        if (topThird.isNotEmpty() && bottomThird.isNotEmpty()) {
            val topSpan = (topThird.maxOf { it.x } - topThird.minOf { it.x })
            val botSpan = (bottomThird.maxOf { it.x } - bottomThird.minOf { it.x })
            if (topSpan < width * 0.45f && botSpan > width * 0.72f) {
                return BoardShape(
                    layerId = layerId,
                    kind = ShapeKind.TRIANGLE,
                    startX = minX,
                    startY = minY,
                    endX = maxX,
                    endY = maxY,
                    colorArgb = colorArgb,
                    strokeWidth = strokeWidth
                )
            }
        }

        // Rectangle fallback for closed boxy sketches
        if (cornerRatio >= 0.06f || avgRadialErr >= 0.16f) {
            return BoardShape(
                layerId = layerId,
                kind = ShapeKind.RECTANGLE,
                startX = minX,
                startY = minY,
                endX = maxX,
                endY = maxY,
                colorArgb = colorArgb,
                strokeWidth = strokeWidth
            )
        }

        return null
    }
}
