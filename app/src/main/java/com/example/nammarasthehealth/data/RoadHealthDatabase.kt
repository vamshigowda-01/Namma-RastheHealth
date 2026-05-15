package com.example.nammarasthehealth.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [RoadEntity::class, DamageReportEntity::class],
    version = 2,
    exportSchema = false
)
abstract class RoadHealthDatabase : RoomDatabase() {
    abstract fun roadHealthDao(): RoadHealthDao

    companion object {
        @Volatile
        private var instance: RoadHealthDatabase? = null

        fun getInstance(context: Context): RoadHealthDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    RoadHealthDatabase::class.java,
                    "namma_raste_health.db"
                ).addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE damage_reports ADD COLUMN condition TEXT NOT NULL DEFAULT 'Damage'")
            }
        }
    }
}
