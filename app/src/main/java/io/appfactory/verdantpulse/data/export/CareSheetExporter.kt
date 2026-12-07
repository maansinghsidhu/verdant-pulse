package io.appfactory.verdantpulse.data.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import io.appfactory.verdantpulse.R
import io.appfactory.verdantpulse.domain.engine.PlantSitterCareSheet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicLong

data class ExportedArtifact(val file: File, val mimeType: String, val summary: String)

class CareSheetExporter(private val context: Context) {
    private val exportDir: File
        get() = File(context.cacheDir, "exports").apply { mkdirs() }

    suspend fun exportCareSheetPdf(sheet: PlantSitterCareSheet): Result<ExportedArtifact> =
        withContext(Dispatchers.IO) {
            runCatching {
                val document = PdfDocument()
                val outFile =
                    File(
                        exportDir,
                        "verdantpulse-care-sheet-${System.currentTimeMillis()}-${fileSeq.incrementAndGet()}.pdf",
                    )
                try {
                    val pageInfo = PdfDocument.PageInfo.Builder(PDF_WIDTH, PDF_HEIGHT, 1).create()
                    val page = document.startPage(pageInfo)
                    drawCareSheetCanvas(page.canvas, sheet, PDF_WIDTH.toFloat(), PDF_HEIGHT.toFloat())
                    document.finishPage(page)
                    FileOutputStream(outFile).use { stream -> document.writeTo(stream) }
                } finally {
                    document.close()
                }

                ExportedArtifact(
                    file = outFile,
                    mimeType = "application/pdf",
                    summary =
                    context.getString(
                        R.string.export_saved_pdf_format,
                        outFile.length() / 1024,
                        sheet.roomsInOrder.size,
                    ),
                )
            }
        }

    suspend fun exportCareCardPng(sheet: PlantSitterCareSheet): Result<ExportedArtifact> = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = Bitmap.createBitmap(PNG_WIDTH, PNG_HEIGHT, Bitmap.Config.ARGB_8888)
            val outFile =
                File(
                    exportDir,
                    "verdantpulse-care-card-${System.currentTimeMillis()}-${fileSeq.incrementAndGet()}.png",
                )
            try {
                val canvas = Canvas(bitmap)
                drawCareSheetCanvas(canvas, sheet, PNG_WIDTH.toFloat(), PNG_HEIGHT.toFloat())
                FileOutputStream(outFile).use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 96, stream)
                }
            } finally {
                bitmap.recycle()
            }

            ExportedArtifact(
                file = outFile,
                mimeType = "image/png",
                summary = context.getString(R.string.export_saved_png_format, outFile.length() / 1024),
            )
        }
    }

    suspend fun exportJsonBackupFile(jsonContent: String): Result<ExportedArtifact> = withContext(Dispatchers.IO) {
        runCatching {
            val outFile =
                File(
                    exportDir,
                    "verdantpulse-backup-${System.currentTimeMillis()}-${fileSeq.incrementAndGet()}.json",
                )
            outFile.writeText(jsonContent, Charsets.UTF_8)
            ExportedArtifact(
                file = outFile,
                mimeType = "application/json",
                summary = context.getString(R.string.export_saved_json_format, outFile.length()),
            )
        }
    }

    suspend fun clearExportCache(): Int = withContext(Dispatchers.IO) {
        val files = exportDir.listFiles().orEmpty()
        var removed = 0
        files.forEach { file ->
            if (file.isFile && file.delete()) {
                removed++
            }
        }
        removed
    }

    private fun drawCareSheetCanvas(canvas: Canvas, sheet: PlantSitterCareSheet, width: Float, height: Float) {
        val scale = width / PDF_WIDTH.toFloat()
        canvas.drawColor(Color.parseColor("#F7F3EB"))

        val headerBg = Paint().apply { color = Color.parseColor("#2E7D52") }
        canvas.drawRect(0f, 0f, width, 96f * scale, headerBg)

        val titlePaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 22f * scale
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
        val subtitlePaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CBEED9")
                textSize = 11f * scale
            }
        canvas.drawText(sheet.title, 28f * scale, 44f * scale, titlePaint)
        canvas.drawText("${sheet.dateRangeLabel}  ·  VerdantPulse Herbarium", 28f * scale, 70f * scale, subtitlePaint)

        var y = 122f * scale
        if (sheet.ownerNote.isNotBlank()) {
            val noteBg = Paint().apply { color = Color.parseColor("#EBE4D5") }
            canvas.drawRoundRect(
                RectF(24f * scale, y - 18f * scale, width - 24f * scale, y + 18f * scale),
                8f * scale,
                8f * scale,
                noteBg,
            )
            val notePaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#17221B")
                    textSize = 11f * scale
                }
            canvas.drawText("${sheet.noteLabel}: ${sheet.ownerNote.take(88)}", 34f * scale, y + 4f * scale, notePaint)
            y += 38f * scale
        }

        drawRoomsList(canvas, sheet, PageCanvasSpec(width, height, scale, y))
    }

    private data class PageCanvasSpec(val width: Float, val height: Float, val scale: Float, val startY: Float)

    private fun drawRoomsList(canvas: Canvas, sheet: PlantSitterCareSheet, spec: PageCanvasSpec) {
        val width = spec.width
        val height = spec.height
        val scale = spec.scale
        val roomPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#963918")
                textSize = 13f * scale
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
        val plantPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#17221B")
                textSize = 11.5f * scale
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
        val detailPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#4A594F")
                textSize = 10f * scale
            }
        val linePaint =
            Paint().apply {
                color = Color.parseColor("#D4CAB8")
                strokeWidth = 1f * scale
            }

        var y = spec.startY
        for (room in sheet.roomsInOrder) {
            if (y > height - 60f * scale) break
            canvas.drawText(room.uppercase(), 28f * scale, y, roomPaint)
            y += 6f * scale
            canvas.drawLine(28f * scale, y, width - 28f * scale, y, linePaint)
            y += 18f * scale

            for (item in sheet.instructionsByRoom[room].orEmpty()) {
                if (y > height - 48f * scale) break
                canvas.drawText("${item.nickname} (${item.botanicalName})", 32f * scale, y, plantPaint)
                y += 14f * scale
                canvas.drawText(
                    "${sheet.waterLabel}: ${item.waterInstruction} · ${item.soilCheckRule}",
                    32f * scale,
                    y,
                    detailPaint,
                )
                y += 13f * scale
                val extra =
                    buildString {
                        append(item.petSafetyBadge)
                        item.mistInstruction?.let { append(" · ${sheet.mistLabel}: $it") }
                    }
                canvas.drawText(extra, 32f * scale, y, detailPaint)
                y += 18f * scale
            }
            y += 8f * scale
        }
    }

    private companion object {
        const val PDF_WIDTH = 595
        const val PDF_HEIGHT = 842
        const val PNG_WIDTH = 1080
        const val PNG_HEIGHT = 1520
        val fileSeq = AtomicLong(0L)
    }
}
