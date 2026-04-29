package com.klusar.llamadasno.data.repository

import com.klusar.llamadasno.data.database.WorkRecordDao
import com.klusar.llamadasno.data.database.WorkRecordEntity
import kotlinx.coroutines.flow.Flow

/**
 * Repositorio para operaciones de registros de horas trabajadas.
 * Actúa como capa intermedia entre el ViewModel y la base de datos.
 */
class WorkRepository(private val workRecordDao: WorkRecordDao) {
    
    /**
     * Observa todos los registros ordenados por fecha descendente.
     */
    val allRecords: Flow<List<WorkRecordEntity>> = workRecordDao.getAllRecords()
    
    /**
     * Obtiene registros dentro de un rango de fechas específico.
     * Retorna un Flow para observación reactiva.
     */
    fun getRecordsByDateRange(startDate: Long, endDate: Long): Flow<List<WorkRecordEntity>> {
        return workRecordDao.getRecordsByDateRange(startDate, endDate)
    }
    
    /**
     * Verifica si ya existe un registro para una fecha dada.
     */
    suspend fun existsByFecha(fechaTimestamp: Long): Boolean {
        return workRecordDao.existsByFecha(fechaTimestamp) > 0
    }
    
    /**
     * Inserta un nuevo registro.
     * Retorna true si se insertó correctamente, false si hubo conflicto (fecha duplicada).
     */
    suspend fun insert(record: WorkRecordEntity): Boolean {
        return try {
            val result = workRecordDao.insert(record)
            result != -1L
        } catch (e: Exception) {
            // Conflicto de fecha duplicada u otro error
            false
        }
    }
    
    /**
     * Actualiza un registro existente.
     */
    suspend fun update(record: WorkRecordEntity) {
        workRecordDao.update(record)
    }
    
    /**
     * Elimina un registro por su ID.
     */
    suspend fun deleteById(id: Int) {
        workRecordDao.deleteById(id)
    }
    
    /**
     * Obtiene un registro por su ID.
     */
    suspend fun getRecordById(id: Int): WorkRecordEntity? {
        return workRecordDao.getRecordById(id)
    }
    
    /**
     * Obtiene un registro por fecha.
     */
    suspend fun getRecordByFecha(fechaTimestamp: Long): WorkRecordEntity? {
        return workRecordDao.getRecordByFecha(fechaTimestamp)
    }
}
