package com.klusar.llamadasno.utils

import java.util.Calendar
import java.util.Date

/**
 * Utilidades para manejo de fechas y cálculos temporales.
 */
object DateUtils {
    
    /**
     * Obtiene el timestamp del inicio del día (00:00:00) para una fecha dada.
     * Esto normaliza la fecha para comparaciones.
     */
    fun getStartOfDay(timestamp: Long): Long {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = timestamp
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return calendar.timeInMillis
    }
    
    /**
     * Obtiene el timestamp del inicio del día actual.
     */
    fun getStartOfToday(): Long {
        return getStartOfDay(System.currentTimeMillis())
    }
    
    /**
     * Obtiene el inicio de la semana actual (domingo o lunes según configuración).
     * En este caso usamos lunes como inicio de semana (estándar ISO).
     */
    fun getStartOfWeek(timestamp: Long): Long {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = timestamp
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            // Ajustar al lunes de la semana actual
            val dayOfWeek = get(Calendar.DAY_OF_WEEK)
            val daysToSubtract = when (dayOfWeek) {
                Calendar.SUNDAY -> 6
                Calendar.MONDAY -> 0
                Calendar.TUESDAY -> 1
                Calendar.WEDNESDAY -> 2
                Calendar.THURSDAY -> 3
                Calendar.FRIDAY -> 4
                Calendar.SATURDAY -> 5
                else -> 0
            }
            add(Calendar.DAY_OF_YEAR, -daysToSubtract)
        }
        return calendar.timeInMillis
    }
    
    /**
     * Obtiene el fin de la semana actual (domingo).
     */
    fun getEndOfWeek(timestamp: Long): Long {
        val startOfWeek = getStartOfWeek(timestamp)
        val calendar = Calendar.getInstance().apply {
            timeInMillis = startOfWeek
            add(Calendar.DAY_OF_YEAR, 6) // Sumar 6 días para llegar a domingo
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return calendar.timeInMillis
    }
    
    /**
     * Obtiene el inicio del mes actual.
     */
    fun getStartOfMonth(timestamp: Long): Long {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = timestamp
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return calendar.timeInMillis
    }
    
    /**
     * Obtiene el fin del mes actual.
     */
    fun getEndOfMonth(timestamp: Long): Long {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = timestamp
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return calendar.timeInMillis
    }
    
    /**
     * Obtiene el inicio del año actual.
     */
    fun getStartOfYear(timestamp: Long): Long {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = timestamp
            set(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return calendar.timeInMillis
    }
    
    /**
     * Obtiene el fin del año actual.
     */
    fun getEndOfYear(timestamp: Long): Long {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = timestamp
            set(Calendar.DAY_OF_YEAR, getActualMaximum(Calendar.DAY_OF_YEAR))
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return calendar.timeInMillis
    }
    
    /**
     * Formatea un timestamp a string legible (dd/MM/yyyy).
     */
    fun formatDate(timestamp: Long): String {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = timestamp
        }
        val day = calendar.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
        val month = (calendar.get(Calendar.MONTH) + 1).toString().padStart(2, '0')
        val year = calendar.get(Calendar.YEAR)
        return "$day/$month/$year"
    }
    
    /**
     * Suma días a un timestamp.
     */
    fun addDays(timestamp: Long, days: Int): Long {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = timestamp
            add(Calendar.DAY_OF_YEAR, days)
        }
        return calendar.timeInMillis
    }
    
    /**
     * Suma semanas a un timestamp.
     */
    fun addWeeks(timestamp: Long, weeks: Int): Long {
        return addDays(timestamp, weeks * 7)
    }
    
    /**
     * Suma meses a un timestamp.
     */
    fun addMonths(timestamp: Long, months: Int): Long {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = timestamp
            add(Calendar.MONTH, months)
        }
        return calendar.timeInMillis
    }
    
    /**
     * Suma años a un timestamp.
     */
    fun addYears(timestamp: Long, years: Int): Long {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = timestamp
            add(Calendar.YEAR, years)
        }
        return calendar.timeInMillis
    }
}
