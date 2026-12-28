package com.northfield.brinevault.data.repository

import android.content.Context
import com.northfield.brinevault.data.export.BatchPdfExporter
import com.northfield.brinevault.data.local.BrineFormulaEntity
import com.northfield.brinevault.data.local.BrineVaultDatabase
import com.northfield.brinevault.data.local.BurpEventEntity
import com.northfield.brinevault.data.local.FermentJarEntity
import com.northfield.brinevault.data.local.PhLogEntity
import com.northfield.brinevault.domain.BurpScheduleEngine
import com.northfield.brinevault.domain.CsvExportSanitizer
import com.northfield.brinevault.domain.ExportJarRecord
import com.northfield.brinevault.domain.FermentType
import com.northfield.brinevault.domain.SalinityCalculator
import com.northfield.brinevault.domain.SaltingMethod
import kotlinx.coroutines.flow.Flow
import java.io.File
import java.util.UUID

class FermentRepository(
    private val context: Context,
    private val database: BrineVaultDatabase,
    private val onScheduleBurp: (jarId: String, nextDueMillis: Long) -> Unit = { _, _ -> },
    private val onCancelBurp: (jarId: String) -> Unit = {},
    private val onWidgetRefresh: () -> Unit = {},
) {
    private val jarDao = database.fermentJarDao()
    private val phDao = database.phLogDao()
    private val burpDao = database.burpEventDao()
    private val formulaDao = database.brineFormulaDao()

    val activeJars: Flow<List<FermentJarEntity>> = jarDao.observeActiveJars()
    val allJars: Flow<List<FermentJarEntity>> = jarDao.observeAllJars()
    val allPhLogs: Flow<List<PhLogEntity>> = phDao.observeAllLogs()
    val formulas: Flow<List<BrineFormulaEntity>> = formulaDao.observeFormulas()

    suspend fun ensureDefaultPresets() {
        if (formulaDao.count() > 0) return
        val presets = listOf(
            BrineFormulaEntity(
                id = "preset_kimchi",
                title = "Traditional Napa Kimchi",
                fermentType = FermentType.KIMCHI.name,
                method = SaltingMethod.DRY_MASH.name,
                defaultSalinityPercent = 2.5,
                defaultDays = 7,
                tempRangeC = "18–22 °C",
                notes = "2.5% dry salt by cabbage + radish weight; vigorous CO2 days 1–4.",
                isPreset = true,
            ),
            BrineFormulaEntity(
                id = "preset_kraut",
                title = "Crisp Barrel Sauerkraut",
                fermentType = FermentType.SAUERKRAUT.name,
                method = SaltingMethod.DRY_MASH.name,
                defaultSalinityPercent = 2.0,
                defaultDays = 14,
                tempRangeC = "18–21 °C",
                notes = "2.0% pure non-iodized salt by shredded cabbage mass.",
                isPreset = true,
            ),
            BrineFormulaEntity(
                id = "preset_hotsauce",
                title = "Roasted Pepper Hot Sauce",
                fermentType = FermentType.HOT_SAUCE.name,
                method = SaltingMethod.SUBMERSION_BRINE.name,
                defaultSalinityPercent = 3.0,
                defaultDays = 14,
                tempRangeC = "20–25 °C",
                notes = "3.0% submersion brine (peppers + water) prevents surface kahm.",
                isPreset = true,
            ),
            BrineFormulaEntity(
                id = "preset_pickles",
                title = "Garlic Kosher Dill Pickles",
                fermentType = FermentType.PICKLES.name,
                method = SaltingMethod.SUBMERSION_BRINE.name,
                defaultSalinityPercent = 3.5,
                defaultDays = 7,
                tempRangeC = "19–23 °C",
                notes = "3.5% submersion brine with bay or oak leaf tannins for crunch.",
                isPreset = true,
            ),
            BrineFormulaEntity(
                id = "preset_tepache",
                title = "Spiced Pineapple Tepache",
                fermentType = FermentType.TEPACHE.name,
                method = SaltingMethod.SUBMERSION_BRINE.name,
                defaultSalinityPercent = 1.5,
                defaultDays = 4,
                tempRangeC = "22–27 °C",
                notes = "Fast 3–4 day wild yeast ferment; burp every 8–12 hours.",
                isPreset = true,
            ),
        )
        formulaDao.upsertFormulas(presets)
    }

    suspend fun createJar(
        name: String,
        fermentType: FermentType,
        method: SaltingMethod,
        vegWeightGrams: Double,
        waterWeightGrams: Double,
        targetSalinityPercent: Double,
        ambientTempC: Double,
        targetDays: Int,
        nowMillis: Long = System.currentTimeMillis(),
    ): FermentJarEntity {
        val calc = SalinityCalculator.calculate(
            method = method,
            vegWeightGrams = vegWeightGrams,
            waterWeightGrams = waterWeightGrams,
            targetSalinityPercent = targetSalinityPercent,
        )
        val nextBurp = BurpScheduleEngine.computeNextBurpDueAtMillis(
            startedAtMillis = nowMillis,
            burpAtMillis = nowMillis,
            ambientTempC = ambientTempC,
        )
        val entity = FermentJarEntity(
            id = UUID.randomUUID().toString(),
            name = name.trim().ifBlank { fermentType.displayName },
            fermentType = fermentType.name,
            method = method.name,
            vegWeightGrams = calc.vegWeightGrams,
            waterWeightGrams = calc.waterWeightGrams,
            saltGrams = calc.saltGrams,
            targetSalinityPercent = calc.targetSalinityPercent,
            ambientTempC = ambientTempC,
            startedAtMillis = nowMillis,
            targetDays = targetDays.coerceIn(2, 90),
            currentPh = null,
            lastBurpedAtMillis = null,
            nextBurpDueAtMillis = nextBurp,
            burpCount = 0,
            isArchived = false,
            updatedAtMillis = nowMillis,
        )
        jarDao.upsertJar(entity)
        onScheduleBurp(entity.id, nextBurp)
        onWidgetRefresh()
        return entity
    }

    suspend fun createSampleKimchiJar(nowMillis: Long = System.currentTimeMillis()): FermentJarEntity {
        val threeDaysAgo = nowMillis - 3L * 86_400_000L
        val jar = FermentJarEntity(
            id = "sample-kimchi-${nowMillis % 100_000}",
            name = "Napa Kimchi #1",
            fermentType = FermentType.KIMCHI.name,
            method = SaltingMethod.DRY_MASH.name,
            vegWeightGrams = 1200.0,
            waterWeightGrams = 0.0,
            saltGrams = 30.0,
            targetSalinityPercent = 2.5,
            ambientTempC = 21.0,
            startedAtMillis = threeDaysAgo,
            targetDays = 7,
            currentPh = 4.35,
            lastBurpedAtMillis = nowMillis - 10L * 3_600_000L,
            nextBurpDueAtMillis = nowMillis + 2L * 3_600_000L,
            burpCount = 4,
            isArchived = false,
            updatedAtMillis = nowMillis,
        )
        jarDao.upsertJar(jar)
        phDao.upsertLog(
            PhLogEntity(
                id = UUID.randomUUID().toString(),
                jarId = jar.id,
                dayNumber = 3,
                phValue = 4.35,
                notes = "Active tangy aroma, steady bubbles",
                recordedAtMillis = nowMillis - 3_600_000L,
            ),
        )
        onScheduleBurp(jar.id, jar.nextBurpDueAtMillis)
        onWidgetRefresh()
        return jar
    }

    suspend fun recordBurp(jarId: String, nowMillis: Long = System.currentTimeMillis()): FermentJarEntity? {
        val existing = jarDao.getJarById(jarId) ?: return null
        val day = BurpScheduleEngine.dayNumber(existing.startedAtMillis, nowMillis)
        val nextDue = BurpScheduleEngine.computeNextBurpDueAtMillis(
            startedAtMillis = existing.startedAtMillis,
            burpAtMillis = nowMillis,
            ambientTempC = existing.ambientTempC,
        )
        val updated = existing.copy(
            lastBurpedAtMillis = nowMillis,
            nextBurpDueAtMillis = nextDue,
            burpCount = existing.burpCount + 1,
            updatedAtMillis = nowMillis,
        )
        jarDao.upsertJar(updated)
        burpDao.upsertBurp(
            BurpEventEntity(
                id = UUID.randomUUID().toString(),
                jarId = jarId,
                recordedAtMillis = nowMillis,
                dayNumber = day,
            ),
        )
        onScheduleBurp(jarId, nextDue)
        onWidgetRefresh()
        return updated
    }

    suspend fun logPhReading(
        jarId: String,
        phValue: Double,
        notes: String,
        nowMillis: Long = System.currentTimeMillis(),
    ): FermentJarEntity? {
        val existing = jarDao.getJarById(jarId) ?: return null
        val safePh = phValue.coerceIn(2.0, 8.0)
        val day = BurpScheduleEngine.dayNumber(existing.startedAtMillis, nowMillis)
        val log = PhLogEntity(
            id = UUID.randomUUID().toString(),
            jarId = jarId,
            dayNumber = day,
            phValue = safePh,
            notes = notes.trim(),
            recordedAtMillis = nowMillis,
        )
        val updated = existing.copy(
            currentPh = safePh,
            updatedAtMillis = nowMillis,
        )
        phDao.upsertLog(log)
        jarDao.upsertJar(updated)
        onWidgetRefresh()
        return updated
    }

    suspend fun toggleArchive(jarId: String, nowMillis: Long = System.currentTimeMillis()) {
        val existing = jarDao.getJarById(jarId) ?: return
        val archived = !existing.isArchived
        jarDao.upsertJar(existing.copy(isArchived = archived, updatedAtMillis = nowMillis))
        if (archived) {
            onCancelBurp(jarId)
        } else {
            onScheduleBurp(jarId, existing.nextBurpDueAtMillis)
        }
        onWidgetRefresh()
    }

    suspend fun deleteJar(jarId: String) {
        jarDao.deleteJar(jarId)
        onCancelBurp(jarId)
        onWidgetRefresh()
    }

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

    suspend fun upsertFromCloud(jars: List<FermentJarEntity>) {
        if (jars.isNotEmpty()) {
            jarDao.upsertJars(jars)
            onWidgetRefresh()
        }
    }
}

fun FermentJarEntity.toExportRecord(): ExportJarRecord = ExportJarRecord(
    id = id,
    name = name,
    fermentType = fermentType,
    method = method,
    vegWeightGrams = vegWeightGrams,
    waterWeightGrams = waterWeightGrams,
    saltGrams = saltGrams,
    targetSalinityPercent = targetSalinityPercent,
    ambientTempC = ambientTempC,
    startedAtMillis = startedAtMillis,
    targetDays = targetDays,
    currentPh = currentPh,
    burpCount = burpCount,
    isArchived = isArchived,
)
