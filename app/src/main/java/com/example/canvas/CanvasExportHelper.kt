package com.example.canvas

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.example.model.BoardPage
import com.example.model.PenStyle
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min

object CanvasExportHelper {

    fun renderPageToBitmap(
        page: BoardPage,
        widthPx: Int = 1080,
        heightPx: Int = 1920,
        pdfBitmap: Bitmap? = null
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx.coerceAtLeast(360), heightPx.coerceAtLeast(360), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(page.backgroundColorArgb.toInt())

        if (pdfBitmap != null && !pdfBitmap.isRecycled) {
            val scale = min(widthPx.toFloat() / pdfBitmap.width, heightPx.toFloat() / pdfBitmap.height)
            val dw = pdfBitmap.width * scale
            val dh = pdfBitmap.height * scale
            val left = (widthPx - dw) / 2f
            val top = (heightPx - dh) / 2f
            canvas.drawBitmap(pdfBitmap, null, RectF(left, top, left + dw, top + dh), null)
        }

        val visibleLayerIds = page.layers.filter { it.visible }.map { it.id }.toSet()

        // Draw strokes
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        for (stroke in page.strokes) {
            if (stroke.layerId !in visibleLayerIds || stroke.points.isEmpty()) continue
            paint.color = stroke.colorArgb.toInt()
            paint.alpha = (stroke.alpha * 255).toInt().coerceIn(0, 255)
            paint.strokeWidth = stroke.strokeWidth
            paint.pathEffect = if (stroke.penStyle == PenStyle.DASHED) {
                DashPathEffect(floatArrayOf(stroke.strokeWidth * 2.5f, stroke.strokeWidth * 2f), 0f)
            } else null

            val path = Path()
            stroke.points.forEachIndexed { idx, pt ->
                if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
            }
            canvas.drawPath(path, paint)
        }

        // Draw bounding outlines for shapes in export with rotation
        paint.pathEffect = null
        paint.alpha = 255
        for (shape in page.shapes) {
            if (shape.layerId !in visibleLayerIds) continue
            paint.color = shape.colorArgb.toInt()
            paint.strokeWidth = shape.strokeWidth
            val l = min(shape.startX, shape.endX)
            val t = min(shape.startY, shape.endY)
            val r = max(shape.startX, shape.endX)
            val b = max(shape.startY, shape.endY)
            val cx = (l + r) / 2f
            val cy = (t + b) / 2f
            canvas.save()
            canvas.rotate(shape.rotationDeg, cx, cy)
            if (shape.kind.name.contains("LINE") || shape.kind.name.contains("ARROW")) {
                canvas.drawLine(shape.startX, shape.startY, shape.endX, shape.endY, paint)
            } else if (shape.kind.name.contains("CIRCLE") || shape.kind.name.contains("OVAL") || shape.kind.name.contains("SPHERE")) {
                canvas.drawOval(RectF(l, t, r, b), paint)
            } else {
                canvas.drawRect(RectF(l, t, r, b), paint)
            }
            canvas.restore()
        }

        // Draw texts & formulas with rotation
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        for (txt in page.texts) {
            if (txt.layerId !in visibleLayerIds) continue
            textPaint.color = txt.colorArgb.toInt()
            textPaint.textSize = txt.fontSizeSp * 2.4f
            textPaint.isFakeBoldText = txt.bold
            canvas.save()
            canvas.rotate(txt.rotationDeg, txt.x, txt.y)
            txt.text.lines().forEachIndexed { idx, line ->
                canvas.drawText(line, txt.x, txt.y + (idx + 1) * textPaint.textSize * 1.25f, textPaint)
            }
            canvas.restore()
        }
        for (formula in page.formulas) {
            if (formula.layerId !in visibleLayerIds) continue
            textPaint.color = formula.colorArgb.toInt()
            textPaint.textSize = 48f * formula.scale
            textPaint.isFakeBoldText = false
            canvas.save()
            canvas.rotate(formula.rotationDeg, formula.x, formula.y)
            canvas.drawText(formula.displayLatex, formula.x, formula.y + 48f, textPaint)
            canvas.restore()
        }

        return bitmap
    }

    fun sharePageBitmap(context: Context, bitmap: Bitmap, boardTitle: String): Boolean {
        return runCatching {
            val dir = File(context.cacheDir, "boards").apply { mkdirs() }
            val safeName = boardTitle.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "smartboard" }
            val file = File(dir, "${safeName}_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, boardTitle)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share Whiteboard"))
            true
        }.getOrDefault(false)
    }
}
