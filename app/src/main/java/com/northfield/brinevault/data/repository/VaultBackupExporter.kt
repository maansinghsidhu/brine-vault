package com.northfield.brinevault.data.repository

import android.content.Context
import com.northfield.brinevault.data.export.BatchPdfExporter
import com.northfield.brinevault.data.local.BrineVaultDatabase
import com.northfield.brinevault.data.local.FermentJarEntity
import com.northfield.brinevault.domain.BurpScheduleEngine
import com.northfield.brinevault.domain.CsvExportSanitizer
import java.io.File

class VaultBackupExporter(
    private val context: Context,
    private val database: BrineVaultDatabase,
    private val onWidgetRefresh: () -> Unit = {},
) {
    private val jarDao = database.fermentJarDao()
    private val phDao = database.phLogDao()

    suspend fun buildCsvExportFile(): File {
        val jars = jarDao.getAllJarsOnce().map { it.toExportRecord() }
        val csv = CsvExportSanitizer.buildCsvLog(jars)
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "BrineVault_Ferments.csv")
        file.writeText(csv, Charsets.UTF_8)
        return file
    }

    suspend fun buildJsonBackupFile(nowMillis: Long = System.currentTimeMillis()): File {
        val jars = jarDao.getAllJarsOnce().map { it.toExportRecord() }
        val json = CsvExportSanitizer.encodeBackupJson(jars, nowMillis)
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "BrineVault_Backup.json")
        file.writeText(json, Charsets.UTF_8)
        return file
    }

    suspend fun importBackupBytes(rawBytes: ByteArray, nowMillis: Long = System.currentTimeMillis()): Result<Int> {
        val decoded = CsvExportSanitizer.decodeBackupJson(rawBytes)
        return decoded.map { bundle ->
            val entities = bundle.jars.map { rec ->
                FermentJarEntity(
                    id = rec.id,
                    name = rec.name,
                    fermentType = rec.fermentType,
                    method = rec.method,
                    vegWeightGrams = rec.vegWeightGrams,
                    waterWeightGrams = rec.waterWeightGrams,
                    saltGrams = rec.saltGrams,
                    targetSalinityPercent = rec.targetSalinityPercent,
                    ambientTempC = rec.ambientTempC,
                    startedAtMillis = rec.startedAtMillis,
                    targetDays = rec.targetDays,
                    currentPh = rec.currentPh,
                    lastBurpedAtMillis = null,
                    nextBurpDueAtMillis = BurpScheduleEngine.computeNextBurpDueAtMillis(
                        rec.startedAtMillis,
                        nowMillis,
                        rec.ambientTempC,
                    ),
                    burpCount = rec.burpCount,
                    isArchived = rec.isArchived,
                    updatedAtMillis = nowMillis,
                )
            }
            jarDao.upsertJars(entities)
            onWidgetRefresh()
            entities.size
        }
    }

    suspend fun buildSafetyPdf(jarId: String): File? {
        val jar = jarDao.getJarById(jarId) ?: return null
        val logs = phDao.getAllLogsOnce().filter { it.jarId == jarId }
        return BatchPdfExporter.exportSafetySheet(context, jar, logs)
    }
}
