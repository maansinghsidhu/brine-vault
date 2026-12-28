package com.northfield.brinevault.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "ferment_jars")
data class FermentJarEntity(
    @PrimaryKey val id: String,
    val name: String,
    val fermentType: String,
    val method: String,
    val vegWeightGrams: Double,
    val waterWeightGrams: Double,
    val saltGrams: Double,
    val targetSalinityPercent: Double,
    val ambientTempC: Double,
    val startedAtMillis: Long,
    val targetDays: Int,
    val currentPh: Double?,
    val lastBurpedAtMillis: Long?,
    val nextBurpDueAtMillis: Long,
    val burpCount: Int,
    val isArchived: Boolean,
    val updatedAtMillis: Long,
)

@Entity(
    tableName = "ph_logs",
    foreignKeys = [
        ForeignKey(
            entity = FermentJarEntity::class,
            parentColumns = ["id"],
            childColumns = ["jarId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["jarId"])],
)
data class PhLogEntity(
    @PrimaryKey val id: String,
    val jarId: String,
    val dayNumber: Int,
    val phValue: Double,
    val notes: String,
    val recordedAtMillis: Long,
)

@Entity(
    tableName = "burp_events",
    foreignKeys = [
        ForeignKey(
            entity = FermentJarEntity::class,
            parentColumns = ["id"],
            childColumns = ["jarId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["jarId"])],
)
data class BurpEventEntity(
    @PrimaryKey val id: String,
    val jarId: String,
    val recordedAtMillis: Long,
    val dayNumber: Int,
)

@Entity(tableName = "brine_formulas")
data class BrineFormulaEntity(
    @PrimaryKey val id: String,
    val title: String,
    val fermentType: String,
    val method: String,
    val defaultSalinityPercent: Double,
    val defaultDays: Int,
    val tempRangeC: String,
    val notes: String,
    val isPreset: Boolean,
)
