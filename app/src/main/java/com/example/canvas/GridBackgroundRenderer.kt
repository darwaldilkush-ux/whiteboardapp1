package com.example.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.example.model.GridPattern

fun DrawScope.drawBoardGrid(backgroundColor: Color, pattern: GridPattern) {
    if (pattern == GridPattern.NONE) return
    val isDarkBg = backgroundColor.luminance() < 0.45f
    val lineColor = if (isDarkBg) Color.White.copy(alpha = 0.14f) else Color(0xFF0F172A).copy(alpha = 0.10f)
    val majorColor = if (isDarkBg) Color.White.copy(alpha = 0.26f) else Color(0xFF1E3A8A).copy(alpha = 0.16f)

    when (pattern) {
        GridPattern.SQUARE -> {
            val step = 56f
            var x = 0f
            while (x <= size.width) {
                drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.5f)
                x += step
            }
            var y = 0f
            while (y <= size.height) {
                drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.5f)
                y += step
            }
        }

        GridPattern.GRAPH -> {
            val step = 28f
            var xi = 0
            while (xi * step <= size.width) {
                val x = xi * step
                val isMajor = xi % 5 == 0
                drawLine(if (isMajor) majorColor else lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = if (isMajor) 2f else 1f)
                xi++
            }
            var yi = 0
            while (yi * step <= size.height) {
                val y = yi * step
                val isMajor = yi % 5 == 0
                drawLine(if (isMajor) majorColor else lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = if (isMajor) 2f else 1f)
                yi++
            }
        }

        GridPattern.DOTS -> {
            val step = 48f
            val dotColor = if (isDarkBg) Color.White.copy(alpha = 0.30f) else Color(0xFF334155).copy(alpha = 0.25f)
            var x = step / 2f
            while (x <= size.width) {
                var y = step / 2f
                while (y <= size.height) {
                    drawCircle(dotColor, radius = 2.6f, center = Offset(x, y))
                    y += step
                }
                x += step
            }
        }

        GridPattern.RULED -> {
            val step = 58f
            var y = 120f
            while (y <= size.height) {
                drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.5f)
                y += step
            }
            val marginColor = if (isDarkBg) Color(0xFFFCA5A5).copy(alpha = 0.3f) else Color(0xFFEF4444).copy(alpha = 0.28f)
            drawLine(marginColor, Offset(96f, 0f), Offset(96f, size.height), strokeWidth = 2f)
        }

        GridPattern.ISOMETRIC -> {
            val step = 64f
            val dx = step
            val dy = step * 0.57735f
            var x = -size.height * 2f
            while (x <= size.width + size.height * 2f) {
                drawLine(lineColor, Offset(x, 0f), Offset(x + size.height * 1.732f, size.height), strokeWidth = 1.2f)
                drawLine(lineColor, Offset(x, 0f), Offset(x - size.height * 1.732f, size.height), strokeWidth = 1.2f)
                x += dx
            }
            var vx = 0f
            while (vx <= size.width) {
                drawLine(lineColor, Offset(vx, 0f), Offset(vx, size.height), strokeWidth = 1.1f)
                vx += dx / 2f
            }
            // Unused dy kept for clarity
            if (dy < 0f) Unit
        }

        GridPattern.NONE -> Unit
    }
}
