package com.klusar.llamadasno.data.database

import androidx.room.TypeConverter
import java.util.Date

/**
 * Converters para Room - Convierte tipos no soportados nativamente
 * como Date a Long y viceversa.
 */
class Converters {
    
    @TypeConverter
    fun fromTimestamp(value: Long?): Date? {
        return value?.let { Date(it) }
    }

    @TypeConverter
    fun dateToTimestamp(date: Date?): Long? {
        return date?.time
    }
}
