package com.liquidfreenotes.app.data

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.liquidfreenotes.app.model.NoteDoc
import com.liquidfreenotes.app.model.ToolType
import java.io.File
import java.io.FileOutputStream

object PdfExporter {

    /**
     * Exports a multi-page [NoteDoc] to a native PDF using Android's built-in PdfDocument API
     * (zero external library bloat, zero WebView overhead).
     */
    fun exportAndShare(context: Context, note: NoteDoc): Result<File> = runCatching {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = note.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(40).ifBlank { "note" }
        val outFile = File(dir, "${safeName}.pdf")

        val pdf = PdfDocument()
        val pageWidth = 1080
        val pageHeight = 1440

        note.pages.forEachIndexed { idx, page ->
            val info = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, idx + 1).create()
            val pdfPage = pdf.startPage(info)
            val canvas = pdfPage.canvas
            canvas.drawColor(Color.WHITE)

            // Title & page marker
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#182420")
                textSize = 36f
                isFakeBoldText = true
            }
            canvas.drawText(note.title, 64f, 84f, titlePaint)

            val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#6B7C75")
                textSize = 20f
            }
            canvas.drawText("Page ${idx + 1} of ${note.pages.size} • ${page.template.label}", 64f, 118f, metaPaint)

            // Typed text
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1E2925")
                textSize = 26f
            }
            var y = 180f
            page.typedText.lines().forEach { line ->
                canvas.drawText(line.take(64), 64f, y, textPaint)
                y += 38f
            }

            // Ink strokes
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            page.strokes.forEach { stroke ->
                if (stroke.points.size < 2) return@forEach
                strokePaint.color = stroke.colorArgb.toInt()
                strokePaint.strokeWidth = stroke.widthDp * 1.4f
                strokePaint.alpha = when (stroke.tool) {
                    ToolType.HIGHLIGHTER -> 90
                    ToolType.PENCIL -> 185
                    else -> 255
                }
                val path = Path()
                path.moveTo(stroke.points.first().x, stroke.points.first().y)
                for (i in 1 until stroke.points.size) {
                    val p = stroke.points[i]
                    path.lineTo(p.x, p.y)
                }
                canvas.drawPath(path, strokePaint)
            }

            // Recall tapes
            val tapePaint = Paint(Paint.ANTI_ALIAS_FLAG)
            page.recallTapes.forEach { tape ->
                if (!tape.isRevealed) {
                    tapePaint.color = tape.colorArgb.toInt()
                    canvas.drawRoundRect(
                        tape.x, tape.y, tape.x + tape.width, tape.y + tape.height,
                        14f, 14f, tapePaint
                    )
                }
            }

            pdf.finishPage(pdfPage)
        }

        FileOutputStream(outFile).use { pdf.writeTo(it) }
        pdf.close()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share ${note.title}.pdf"))
        outFile
    }
}
