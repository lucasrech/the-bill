package com.lucasrech.thebill.report

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.lucasrech.thebill.R
import com.lucasrech.thebill.domain.report.ReportLine
import java.io.File

/** Desenha o relatório em páginas A4 (595 x 842 pontos). */
object ReportPdf {
    private const val WIDTH = 595
    private const val HEIGHT = 842
    private const val MARGIN = 48f
    private const val BRAND = 0xFF165E72.toInt()

    fun write(file: File, title: String, lines: List<ReportLine>, context: Context) {
        val regular = context.resources.getFont(R.font.atkinson_regular)
        val bold = context.resources.getFont(R.font.atkinson_bold)
        val titlePaint = paint(18f, bold).apply { color = BRAND }
        val headingPaint = paint(13f, bold).apply { color = BRAND }
        val textPaint = paint(11f, regular)
        val valuePaint = paint(11f, regular).apply { textAlign = Paint.Align.RIGHT }
        val document = PdfDocument()
        try {
            var number = 0
            var page: PdfDocument.Page? = null
            var y = 0f
            fun newPage(): Canvas {
                page?.let { document.finishPage(it) }
                number++
                val next = document.startPage(PdfDocument.PageInfo.Builder(WIDTH, HEIGHT, number).create())
                page = next
                y = MARGIN + 18f
                return next.canvas
            }
            var canvas = newPage()
            canvas.drawText(title, MARGIN, y, titlePaint)
            y += 26f
            lines.forEach { line ->
                // Um título não fica sozinho no pé da página.
                val needed = if (line.heading) 70f else 17f
                if (y + needed > HEIGHT - MARGIN) canvas = newPage()
                if (line.heading) {
                    y += 14f
                    canvas.drawText(line.label, MARGIN, y, headingPaint)
                    canvas.drawLine(MARGIN, y + 5f, WIDTH - MARGIN, y + 5f, textPaint)
                    y += 22f
                } else {
                    val space = WIDTH - 2 * MARGIN - valuePaint.measureText(line.value) - 12f
                    val fits = textPaint.breakText(line.label, true, space, null)
                    val label = if (fits < line.label.length) line.label.take(fits - 1) + "…" else line.label
                    canvas.drawText(label, MARGIN, y, textPaint)
                    canvas.drawText(line.value, WIDTH - MARGIN, y, valuePaint)
                    y += 17f
                }
            }
            page?.let { document.finishPage(it) }
            file.outputStream().use { document.writeTo(it) }
        } finally {
            document.close()
        }
    }

    private fun paint(size: Float, font: Typeface) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        typeface = font
    }
}
