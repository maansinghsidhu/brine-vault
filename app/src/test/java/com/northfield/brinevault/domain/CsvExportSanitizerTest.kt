package com.northfield.brinevault.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvExportSanitizerTest {
    @Test
    fun formulaInjectionCellsArePrefixQuoted() {
        assertEquals("\"'=CMD|'/C calc'!A0\"", CsvExportSanitizer.sanitizeCell("=CMD|'/C calc'!A0"))
        assertEquals("\"'+123\"", CsvExportSanitizer.sanitizeCell("+123"))
        assertEquals("\"'-123\"", CsvExportSanitizer.sanitizeCell("-123"))
        assertEquals("\"'@SUM(A1)\"", CsvExportSanitizer.sanitizeCell("@SUM(A1)"))
        assertEquals("\"'\\tcmd\"".replace("\\t", "\t"), CsvExportSanitizer.sanitizeCell("\tcmd"))
        assertEquals("\"Safe Kimchi\"", CsvExportSanitizer.sanitizeCell("Safe Kimchi"))
    }

    @Test
    fun jsonBackupRoundTripAndOversizeRejection() {
        val sample = ExportJarRecord(
            id = "jar-1",
            name = "Garlic Kraut",
            fermentType = "SAUERKRAUT",
            method = "DRY_MASH",
            vegWeightGrams = 900.0,
            waterWeightGrams = 0.0,
            saltGrams = 18.0,
            targetSalinityPercent = 2.0,
            ambientTempC = 20.0,
            startedAtMillis = 1_700_000_000_000L,
            targetDays = 14,
            currentPh = 3.9,
            burpCount = 5,
            isArchived = false,
        )
        val encoded = CsvExportSanitizer.encodeBackupJson(listOf(sample), 1_700_100_000_000L)
        val decoded = CsvExportSanitizer.decodeBackupJson(encoded.toByteArray())
        assertTrue(decoded.isSuccess)
        assertEquals("Garlic Kraut", decoded.getOrThrow().jars.first().name)

        val oversized = ByteArray(CsvExportSanitizer.MAX_IMPORT_BYTES + 16)
        assertTrue(CsvExportSanitizer.decodeBackupJson(oversized).isFailure)
    }
}
