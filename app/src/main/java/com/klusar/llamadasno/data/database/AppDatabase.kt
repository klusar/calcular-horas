package com.klusar.llamadasno.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/**
 * Base de datos principal de la aplicación usando Room.
 * 
 * Contiene:
 * - WorkRecordEntity: Tabla de registros de horas trabajadas
 * 
 * Usa Converters para manejar tipos Date.
 */
@Database(
    entities = [WorkRecordEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    
    abstract fun workRecordDao(): WorkRecordDao
    
    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null
        
        /**
         * Obtiene la instancia singleton de la base de datos.
         * Usa double-checked locking para thread-safety.
         */
        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "work_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
