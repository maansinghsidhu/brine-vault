package com.northfield.brinevault.domain

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object CsvExportSanitizer {
    const val MAX_IMPORT_BYTES = 2 * 1024 * 1024
    const val MAX_IMPORT_JARS = 500
    private val FORMULA_TRIGGERS = charArrayOf('=', '+', '-', '@', '\t', '\r')

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
    }

    fun sanitizeCell(raw: String): String {
        val trimmedStart = raw.trimStart()
        val hasTrimmedTrigger = trimmedStart.isNotEmpty() && trimmedStart[0] in FORMULA_TRIGGERS
        val hasRawTrigger = raw.isNotEmpty() && raw[0] in FORMULA_TRIGGERS
        val needsPrefix = hasTrimmedTrigger || hasRawTrigger
        val safeValue = if (needsPrefix) "'$raw" else raw
        val escaped = safeValue.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    fun buildCsvLog(jars: List<ExportJarRecord>): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val header = listOf(
            "id",
            "name",
            "ferment_type",
            "method",
            "veg_g",
            "water_g",
            "salt_g",
            "salinity_pct",
            "ambient_c",
            "started_date",
            "target_days",
            "current_ph",
            "burp_count",
            "archived",
        ).joinToString(",")
        val rows = jars.map { jar ->
            listOf(
                sanitizeCell(jar.id),
                sanitizeCell(jar.name),
                sanitizeCell(jar.fermentType),
                sanitizeCell(jar.method),
                jar.vegWeightGrams.toString(),
                jar.waterWeightGrams.toString(),
                jar.saltGrams.toString(),
                jar.targetSalinityPercent.toString(),
                jar.ambientTempC.toString(),
                sanitizeCell(dateFormat.format(Date(jar.startedAtMillis))),
                jar.targetDays.toString(),
                jar.currentPh?.toString() ?: "",
                jar.burpCount.toString(),
                jar.isArchived.toString(),
            ).joinToString(",")
        }
        return (listOf(header) + rows).joinToString("\n")
    }

    fun encodeBackupJson(jars: List<ExportJarRecord>, nowMillis: Long): String {
        val bundle = ExportBundle(
            schemaVersion = 1,
            exportedAtMillis = nowMillis,
            jars = jars.take(MAX_IMPORT_JARS),
        )
        return json.encodeToString(bundle)
    }

    fun decodeBackupJson(rawBytes: ByteArray): Result<ExportBundle> {
        if (rawBytes.size > MAX_IMPORT_BYTES) {
            return Result.failure(IllegalArgumentException("Backup file exceeds 2 MB limit."))
        }
        return runCatching {
            val decoded = json.decodeFromString<ExportBundle>(rawBytes.decodeToString())
            require(decoded.jars.size <= MAX_IMPORT_JARS) {
                "Backup exceeds $MAX_IMPORT_JARS jar limit."
            }
            decoded
        }
    }
}
