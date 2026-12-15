package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [PresentationHistoryEntity::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun presentationHistoryDao(): PresentationHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE presentation_history ADD COLUMN course TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE presentation_history ADD COLUMN institution TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE presentation_history ADD COLUMN themeId TEXT NOT NULL DEFAULT 'AYZENIX_CYBER'")
                db.execSQL("ALTER TABLE presentation_history ADD COLUMN photoStyle TEXT NOT NULL DEFAULT 'DSLR_PHOTOJOURNALISM'")
                db.execSQL("ALTER TABLE presentation_history ADD COLUMN status TEXT NOT NULL DEFAULT 'GENERATED'")
                db.execSQL("ALTER TABLE presentation_history ADD COLUMN joinCode TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE presentation_history ADD COLUMN slidesJson TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE presentation_history ADD COLUMN updatedAtMillis INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE presentation_history SET updatedAtMillis = createdAtMillis WHERE updatedAtMillis = 0")
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE presentation_history ADD COLUMN layoutTemplateId TEXT NOT NULL DEFAULT 'AUTO_BALANCED'")
                db.execSQL("ALTER TABLE presentation_history ADD COLUMN thumbnailFileName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE presentation_history ADD COLUMN lastExportFormat TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE presentation_history ADD COLUMN lastExportedAtMillis INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "ayzenix_local.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .fallbackToDestructiveMigration(true)
                    .fallbackToDestructiveMigrationOnDowngrade(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
