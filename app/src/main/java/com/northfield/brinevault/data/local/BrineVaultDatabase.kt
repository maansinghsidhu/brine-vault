package com.northfield.brinevault.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        FermentJarEntity::class,
        PhLogEntity::class,
        BurpEventEntity::class,
        BrineFormulaEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class BrineVaultDatabase : RoomDatabase() {
    abstract fun fermentJarDao(): FermentJarDao

    abstract fun phLogDao(): PhLogDao

    abstract fun burpEventDao(): BurpEventDao

    abstract fun brineFormulaDao(): BrineFormulaDao

    companion object {
        @Volatile
        private var instance: BrineVaultDatabase? = null

        fun getInstance(context: Context): BrineVaultDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    BrineVaultDatabase::class.java,
                    "brine_vault.db",
                ).build().also { instance = it }
            }
    }
}
