package com.klusar.llamadasno.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.klusar.llamadasno.data.database.WorkRecordEntity
import com.klusar.llamadasno.data.repository.SettingsData
import com.klusar.llamadasno.data.repository.SettingsRepository
import com.klusar.llamadasno.data.repository.WorkRepository
import com.klusar.llamadasno.utils.CalculatePayUseCase
import com.klusar.llamadasno.utils.DateUtils
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/**
 * Estado UI para la pantalla principal con resúmenes.
 */
data class MainUiState(
    val settings: SettingsData = SettingsData(),
    val currentWeekStart: Long = DateUtils.getStartOfWeek(System.currentTimeMillis()),
    val currentMonthStart: Long = DateUtils.getStartOfMonth(System.currentTimeMillis()),
    val currentYearStart: Long = DateUtils.getStartOfYear(System.currentTimeMillis()),
    
    // Datos semanales
    val weekHorasNormalesNetas: Double = 0.0,
    val weekHorasExtrasNetas: Double = 0.0,
    val weekPagoTotal: Double = 0.0,
    val weekObjetivoHoras: Double = 0.0,
    val weekProgreso: Float = 0f,
    
    // Datos mensuales
    val monthHorasNormalesNetas: Double = 0.0,
    val monthHorasExtrasNetas: Double = 0.0,
    val monthPagoTotal: Double = 0.0,
    val monthObjetivoHoras: Double = 0.0,
    val monthProgreso: Float = 0f,
    
    // Datos anuales
    val yearHorasNormalesNetas: Double = 0.0,
    val yearHorasExtrasNetas: Double = 0.0,
    val yearPagoTotal: Double = 0.0,
    val yearObjetivoHoras: Double = 0.0,
    val yearProgreso: Float = 0f,
    
    // Lista de todos los registros
    val allRecords: List<WorkRecordEntity> = emptyList(),
    
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)

/**
 * ViewModel para la pantalla principal (MainActivity).
 * 
 * Responsabilidades:
 * - Observar configuración global
 * - Calcular resúmenes para semana, mes y año actuales
 * - Navegación entre períodos (semana/mes/año anterior/siguiente)
 * - Proveer lista de registros
 */
class MainViewModel(
    private val workRepository: WorkRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()
    
    // Flows para navegación temporal
    private val _weekOffset = MutableStateFlow(0)
    private val _monthOffset = MutableStateFlow(0)
    private val _yearOffset = MutableStateFlow(0)
    
    init {
        observeData()
    }
    
    /**
     * Configura la observación reactiva de datos.
     * Combina configuración, registros y offsets temporales.
     */
    private fun observeData() {
        viewModelScope.launch {
            combine(
                settingsRepository.settingsFlow,
                workRepository.allRecords,
                _weekOffset,
                _monthOffset,
                _yearOffset
            ) { settings, records, weekOff, monthOff, yearOff ->
                
                // Calcular rangos de fechas con offsets
                val now = System.currentTimeMillis()
                val weekStartRef = DateUtils.addWeeks(DateUtils.getStartOfWeek(now), weekOff)
                val weekEndRef = DateUtils.getEndOfWeek(weekStartRef)
                
                val monthStartRef = DateUtils.addMonths(DateUtils.getStartOfMonth(now), monthOff)
                val monthEndRef = DateUtils.getEndOfMonth(monthStartRef)
                
                val yearStartRef = DateUtils.addYears(DateUtils.getStartOfYear(now), yearOff)
                val yearEndRef = DateUtils.getEndOfYear(yearStartRef)
                
                // Filtrar registros por período
                val weekRecords = records.filter { 
                    it.fecha in weekStartRef..weekEndRef 
                }
                val monthRecords = records.filter { 
                    it.fecha in monthStartRef..monthEndRef 
                }
                val yearRecords = records.filter { 
                    it.fecha in yearStartRef..yearEndRef 
                }
                
                // Calcular totales
                val weekTotals = calculateTotals(weekRecords, settings)
                val monthTotals = calculateTotals(monthRecords, settings)
                val yearTotals = calculateTotals(yearRecords, settings)
                
                // Calcular objetivos según período
                val weekDays = 5.0 // Días laborables típicos
                val monthDays = 21.0 // Días laborables típicos
                val yearDays = 252.0 // Días laborables típicos (52 semanas * 5 días - festivos)
                
                MainUiState(
                    settings = settings,
                    currentWeekStart = weekStartRef,
                    currentMonthStart = monthStartRef,
                    currentYearStart = yearStartRef,
                    
                    weekHorasNormalesNetas = weekTotals.first,
                    weekHorasExtrasNetas = weekTotals.second,
                    weekPagoTotal = weekTotals.third,
                    weekObjetivoHoras = settings.horasNormalesObjetivo * weekDays,
                    weekProgreso = if (settings.horasNormalesObjetivo * weekDays > 0) 
                        (weekTotals.first / (settings.horasNormalesObjetivo * weekDays)).toFloat() 
                        else 0f,
                    
                    monthHorasNormalesNetas = monthTotals.first,
                    monthHorasExtrasNetas = monthTotals.second,
                    monthPagoTotal = monthTotals.third,
                    monthObjetivoHoras = settings.horasNormalesObjetivo * monthDays,
                    monthProgreso = if (settings.horasNormalesObjetivo * monthDays > 0) 
                        (monthTotals.first / (settings.horasNormalesObjetivo * monthDays)).toFloat() 
                        else 0f,
                    
                    yearHorasNormalesNetas = yearTotals.first,
                    yearHorasExtrasNetas = yearTotals.second,
                    yearPagoTotal = yearTotals.third,
                    yearObjetivoHoras = settings.horasNormalesObjetivo * yearDays,
                    yearProgreso = if (settings.horasNormalesObjetivo * yearDays > 0) 
                        (yearTotals.first / (settings.horasNormalesObjetivo * yearDays)).toFloat() 
                        else 0f,
                    
                    allRecords = records,
                    isLoading = false
                )
            }.collect { state ->
                _uiState.value = state
            }
        }
    }
    
    /**
     * Calcula totales de horas y pago para una lista de registros.
     * Retorna Triple(horasNormalesNetas, horasExtrasNetas, pagoTotal)
     */
    private fun calculateTotals(
        records: List<WorkRecordEntity>,
        settings: SettingsData
    ): Triple<Double, Double, Double> {
        val horasNormales = records.sumOf { it.horasNormalesNetas }
        val horasExtras = records.sumOf { it.horasExtrasNetas }
        val pagoTotal = records.sumOf { it.pagoDiario }
        return Triple(horasNormales, horasExtras, pagoTotal)
    }
    
    /**
     * Navega a la semana anterior.
     */
    fun previousWeek() {
        viewModelScope.launch {
            _weekOffset.emit(_weekOffset.value - 1)
        }
    }
    
    /**
     * Navega a la semana siguiente.
     */
    fun nextWeek() {
        viewModelScope.launch {
            _weekOffset.emit(_weekOffset.value + 1)
        }
    }
    
    /**
     * Navega al mes anterior.
     */
    fun previousMonth() {
        viewModelScope.launch {
            _monthOffset.emit(_monthOffset.value - 1)
        }
    }
    
    /**
     * Navega al mes siguiente.
     */
    fun nextMonth() {
        viewModelScope.launch {
            _monthOffset.emit(_monthOffset.value + 1)
        }
    }
    
    /**
     * Navega al año anterior.
     */
    fun previousYear() {
        viewModelScope.launch {
            _yearOffset.emit(_yearOffset.value - 1)
        }
    }
    
    /**
     * Navega al año siguiente.
     */
    fun nextYear() {
        viewModelScope.launch {
            _yearOffset.emit(_yearOffset.value + 1)
        }
    }
    
    /**
     * Resetea los offsets a la posición actual (hoy).
     */
    fun resetToCurrentPeriod() {
        viewModelScope.launch {
            _weekOffset.emit(0)
            _monthOffset.emit(0)
            _yearOffset.emit(0)
        }
    }
    
    /**
     * Elimina un registro por su ID.
     */
    fun deleteRecord(id: Int) {
        viewModelScope.launch {
            workRepository.deleteById(id)
        }
    }
}
