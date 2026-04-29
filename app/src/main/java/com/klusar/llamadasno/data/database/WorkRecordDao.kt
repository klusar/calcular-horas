package com.klusar.llamadasno.data.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

/**
 * DAO (Data Access Object) para WorkRecordEntity.
 * Define las operaciones de base de datos para los registros de horas trabajadas.
 */
@Dao
interface WorkRecordDao {
    
    /**
     * Observa todos los registros ordenados por fecha descendente.
     * Retorna un Flow que emite cambios cuando la base de datos se actualiza.
     */
    @Query("SELECT * FROM work_records ORDER BY fecha DESC")
    fun getAllRecords(): Flow<List<WorkRecordEntity>>
    
    /**
     * Obtiene un registro específico por su ID.
     */
    @Query("SELECT * FROM work_records WHERE id = :id")
    suspend fun getRecordById(id: Int): WorkRecordEntity?
    
    /**
     * Verifica si existe un registro para una fecha específica.
     * La fecha se compara normalizada al inicio del día (timestamp).
     */
    @Query("SELECT COUNT(*) FROM work_records WHERE fecha = :fechaTimestamp")
    suspend fun existsByFecha(fechaTimestamp: Long): Int
    
    /**
     * Obtiene todos los registros dentro de un rango de fechas.
     * Útil para calcular resúmenes semanales, mensuales o anuales.
     */
    @Query("SELECT * FROM work_records WHERE fecha >= :startDate AND fecha <= :endDate ORDER BY fecha DESC")
    fun getRecordsByDateRange(startDate: Long, endDate: Long): Flow<List<WorkRecordEntity>>
    
    /**
     * Inserta un nuevo registro.
     * Lanza excepción si hay conflicto (fecha duplicada).
     */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(record: WorkRecordEntity): Long
    
    /**
     * Actualiza un registro existente.
     */
    @Update
    suspend fun update(record: WorkRecordEntity)
    
    /**
     * Elimina un registro por su ID.
     */
    @Query("DELETE FROM work_records WHERE id = :id")
    suspend fun deleteById(id: Int)
    
    /**
     * Obtiene el registro para una fecha específica.
     */
    @Query("SELECT * FROM work_records WHERE fecha = :fechaTimestamp")
    suspend fun getRecordByFecha(fechaTimestamp: Long): WorkRecordEntity?
}
