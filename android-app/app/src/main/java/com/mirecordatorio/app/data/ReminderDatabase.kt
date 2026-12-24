package com.mirecordatorio.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Base Room local (v3: teléfono opcional para recordatorios de llamada rápida).
 * Sin red y sin cuenta: los datos viven solo en el teléfono.
 * `fallbackToDestructiveMigration` es intencional en esta etapa de prototipo:
 * si cambia el esquema, se recrea la base (los datos de ejemplo se repueblan).
 */
@Database(
    entities = [ReminderEntity::class, HistoryEntity::class],
    version = 3,
    exportSchema = false
)
abstract class ReminderDatabase : RoomDatabase() {

    abstract fun reminderDao(): ReminderDao

    companion object {
        /** Conserva los recordatorios existentes al agregar el teléfono de llamada. */
        private val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE reminders ADD COLUMN phoneNumber TEXT NOT NULL DEFAULT ''")
            }
        }

        @Volatile
        private var instance: ReminderDatabase? = null

        fun getInstance(context: Context): ReminderDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ReminderDatabase::class.java,
                    "mi-recordatorio.db"
                ).addMigrations(MIGRATION_2_3).fallbackToDestructiveMigration().build().also { instance = it }
            }
    }
}
