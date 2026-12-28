package com.northfield.brinevault.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface FermentJarDao {
    @Query("SELECT * FROM ferment_jars WHERE isArchived = 0 ORDER BY nextBurpDueAtMillis ASC")
    fun observeActiveJars(): Flow<List<FermentJarEntity>>

    @Query("SELECT * FROM ferment_jars ORDER BY updatedAtMillis DESC")
    fun observeAllJars(): Flow<List<FermentJarEntity>>

    @Query("SELECT * FROM ferment_jars WHERE isArchived = 0 ORDER BY nextBurpDueAtMillis ASC")
    suspend fun getActiveJarsOnce(): List<FermentJarEntity>

    @Query("SELECT * FROM ferment_jars ORDER BY updatedAtMillis DESC")
    suspend fun getAllJarsOnce(): List<FermentJarEntity>

    @Query("SELECT * FROM ferment_jars WHERE id = :jarId LIMIT 1")
    suspend fun getJarById(jarId: String): FermentJarEntity?

    @Upsert
    suspend fun upsertJar(jar: FermentJarEntity)

    @Upsert
    suspend fun upsertJars(jars: List<FermentJarEntity>)

    @Query("DELETE FROM ferment_jars WHERE id = :jarId")
    suspend fun deleteJar(jarId: String)
}

@Dao
interface PhLogDao {
    @Query("SELECT * FROM ph_logs WHERE jarId = :jarId ORDER BY recordedAtMillis ASC")
    fun observeLogsForJar(jarId: String): Flow<List<PhLogEntity>>

    @Query("SELECT * FROM ph_logs ORDER BY recordedAtMillis DESC")
    fun observeAllLogs(): Flow<List<PhLogEntity>>

    @Query("SELECT * FROM ph_logs ORDER BY recordedAtMillis DESC")
    suspend fun getAllLogsOnce(): List<PhLogEntity>

    @Upsert
    suspend fun upsertLog(log: PhLogEntity)
}

@Dao
interface BurpEventDao {
    @Query("SELECT * FROM burp_events WHERE jarId = :jarId ORDER BY recordedAtMillis DESC")
    fun observeBurpsForJar(jarId: String): Flow<List<BurpEventEntity>>

    @Upsert
    suspend fun upsertBurp(event: BurpEventEntity)
}

@Dao
interface BrineFormulaDao {
    @Query("SELECT * FROM brine_formulas ORDER BY isPreset DESC, title ASC")
    fun observeFormulas(): Flow<List<BrineFormulaEntity>>

    @Query("SELECT COUNT(*) FROM brine_formulas")
    suspend fun count(): Int

    @Upsert
    suspend fun upsertFormulas(formulas: List<BrineFormulaEntity>)
}
