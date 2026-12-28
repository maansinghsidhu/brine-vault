package com.northfield.brinevault.data.export

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.northfield.brinevault.data.local.FermentJarEntity
import com.northfield.brinevault.data.local.PhLogEntity
import com.northfield.brinevault.domain.BurpScheduleEngine
import com.northfield.brinevault.domain.PhSafetyMonitor
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object BatchPdfExporter {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842

    fun exportSafetySheet(
        context: Context,
        jar: FermentJarEntity,
        phLogs: List<PhLogEntity>,
        nowMillis: Long = System.currentTimeMillis(),
    ): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = jar.name.replace(Regex("[^A-Za-z0-9_-]"), "_").take(32).ifBlank { "batch" }
        val outFile = File(exportDir, "BrineVault_${safeName}_SafetySheet.pdf")

        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = pdf.startPage(pageInfo)
        val canvas = page.canvas

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(46, 111, 64)
            textSize = 22f
            isFakeBoldText = true
        }
        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(20, 29, 23)
            textSize = 14f
            isFakeBoldText = true
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(52, 65, 56)
            textSize = 12f
        }
        val linePaint = Paint().apply {
            color = Color.rgb(200, 214, 198)
            strokeWidth = 1.5f
        }

        val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val day = BurpScheduleEngine.dayNumber(jar.startedAtMillis, nowMillis)
        val phStatus = PhSafetyMonitor.evaluate(jar.currentPh)

        var y = 52f
        canvas.drawText("BrineVault — Ferment Batch Safety Sheet", 40f, y, titlePaint)
        y += 24f
        canvas.drawText("Generated ${dateFmt.format(Date(nowMillis))}", 40f, y, bodyPaint)
        y += 14f
        canvas.drawLine(40f, y, PAGE_WIDTH - 40f, y, linePaint)
        y += 28f

        canvas.drawText("Batch: ${jar.name} (${jar.fermentType})", 40f, y, headingPaint)
        y += 22f
        canvas.drawText(
            "Method: ${jar.method} · Day $day of ${jar.targetDays} · Ambient: ${jar.ambientTempC} °C",
            40f,
            y,
            bodyPaint,
        )
        y += 20f
        canvas.drawText(
            String.format(
                Locale.US,
                "Produce: %.1f g · Water: %.1f g · Salt: %.1f g (%.2f%% salinity)",
                jar.vegWeightGrams,
                jar.waterWeightGrams,
                jar.saltGrams,
                jar.targetSalinityPercent,
            ),
            40f,
            y,
            bodyPaint,
        )
        y += 20f
        canvas.drawText(
            "Burp Count: ${jar.burpCount} · Latest pH: ${jar.currentPh ?: "Not logged"} · Status: $phStatus",
            40f,
            y,
            bodyPaint,
        )
        y += 28f

        canvas.drawText("Food-Safety Acidification Benchmarks", 40f, y, headingPaint)
        y += 20f
        canvas.drawText("• < 4.6 pH: Safe acidification threshold (blocks Clostridium botulinum)", 48f, y, bodyPaint)
        y += 18f
        canvas.drawText("• < 4.2 pH: Shelf-stable lactic acidity range", 48f, y, bodyPaint)
        y += 28f

        canvas.drawText("Recorded pH Logs (${phLogs.size})", 40f, y, headingPaint)
        y += 20f
        if (phLogs.isEmpty()) {
            canvas.drawText("No pH readings logged yet for this batch.", 48f, y, bodyPaint)
        } else {
            phLogs.take(18).forEach { log ->
                canvas.drawText(
                    "Day ${log.dayNumber} · pH ${log.phValue} · ${dateFmt.format(Date(log.recordedAtMillis))} · ${log.notes}",
                    48f,
                    y,
                    bodyPaint,
                )
                y += 18f
            }
        }

        pdf.finishPage(page)
        FileOutputStream(outFile).use { pdf.writeTo(it) }
        pdf.close()
        return outFile
    }
}
