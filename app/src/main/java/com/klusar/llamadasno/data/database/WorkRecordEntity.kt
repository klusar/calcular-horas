package com.klusar.llamadasno.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entidad WorkRecordEntity - Representa un registro de horas trabajadas en la base de datos Room.
 * 
 * Campos:
 * - id: Identificador único autoincremental
 * - fecha: Fecha del registro (timestamp en milisegundos)
 * - horasNormalesBruto: Horas normales trabajadas antes de aplicar descanso
 * - horasExtrasBruto: Horas extras trabajadas antes de aplicar descanso
 * - horasNormalesNetas: Horas normales después de aplicar el descuento de descanso
 * - horasExtrasNetas: Horas extras después de aplicar el descuento de descanso (si corresponde)
 * - pagoDiario: Pago total calculado para este día
 * - descansoAplicadoMinutos: Minutos de descanso aplicados en este registro
 */
@Entity(tableName = "work_records")
data class WorkRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    
    val fecha: Long, // Timestamp en milisegundos
    
    val horasNormalesBruto: Double,
    val horasExtrasBruto: Double,
    
    val horasNormalesNetas: Double,
    val horasExtrasNetas: Double,
    
    val pagoDiario: Double,
    
    val descansoAplicadoMinutos: Double
)
