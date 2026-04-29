package com.klusar.llamadasno.ui.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.klusar.llamadasno.data.database.WorkRecordEntity
import com.klusar.llamadasno.data.repository.SettingsData
import com.klusar.llamadasno.data.repository.SettingsRepository
import com.klusar.llamadasno.utils.CalculatePayUseCase
import com.klusar.llamadasno.utils.DateUtils
import com.klusar.llamadasno.utils.PayCalculationResult
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/**
 * Estado UI para el diálogo de añadir/editar registro.
 */
data class AddEditUiState(
    val recordId: Int? = null,
    val fechaTimestamp: Long = DateUtils.getStartOfToday(),
    val horasNormalesBruto: String = "",
    val horasExtrasBruto: String = "",
    
    // Resultado del cálculo en tiempo real
    val calculoResultado: PayCalculationResult? = null,
    
    // Configuración actual para cálculos
    val settings: SettingsData = SettingsData(),
    
    // Validaciones
    val errorMessage: String? = null,
    val isValid: Boolean = false,
    val isSaving: Boolean = false,
    val showSuccess: Boolean = false
)

/**
 * ViewModel para el diálogo de añadir o editar un registro.
 * 
 * Responsabilidades:
 * - Gestionar formulario de entrada de datos
 * - Calcular en tiempo real las horas netas y pago
 * - Validar datos antes de guardar
 * - Insertar o actualizar registro en base de datos
 */
class AddEditViewModel(
    private val workRepository: WorkRepository,
    private val settingsRepository: SettingsRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(AddEditUiState())
    val uiState: StateFlow<AddEditUiState> = _uiState.asStateFlow()
    
    // Verificar si estamos editando un registro existente
    private val recordId: Int? = savedStateHandle.get<Int>("record_id")
    
    init {
        observeData()
        if (recordId != null) {
            loadExistingRecord(recordId)
        }
    }
    
    /**
     * Observa cambios en la configuración para recalcular en tiempo real.
     */
    private fun observeData() {
        viewModelScope.launch {
            settingsRepository.settingsFlow.collect { settings ->
                val currentState = _uiState.value
                _uiState.value = currentState.copy(settings = settings)
                
                // Recalcular si hay datos válidos
                if (currentState.horasNormalesBruto.isNotEmpty() || 
                    currentState.horasExtrasBruto.isNotEmpty()) {
                    calculatePreview(currentState, settings)
                }
            }
        }
    }
    
    /**
     * Carga un registro existente para edición.
     */
    private fun loadExistingRecord(id: Int) {
        viewModelScope.launch {
            val record = workRepository.getRecordById(id)
            record?.let {
                _uiState.value = _uiState.value.copy(
                    recordId = it.id,
                    fechaTimestamp = it.fecha,
                    horasNormalesBruto = it.horasNormalesBruto.toString(),
                    horasExtrasBruto = it.horasExtrasBruto.toString()
                )
                // Recalcular con los datos cargados
                calculatePreview(_uiState.value, _uiState.value.settings)
            }
        }
    }
    
    /**
     * Actualiza la fecha seleccionada.
     */
    fun setFechaTimestamp(timestamp: Long) {
        val normalizedTimestamp = DateUtils.getStartOfDay(timestamp)
        _uiState.update { it.copy(fechaTimestamp = normalizedTimestamp) }
        validateForm()
    }
    
    /**
     * Actualiza las horas normales ingresadas.
     */
    fun setHorasNormales(horas: String) {
        _uiState.update { it.copy(horasNormalesBruto = horas) }
        calculatePreview()
        validateForm()
    }
    
    /**
     * Actualiza las horas extras ingresadas.
     */
    fun setHorasExtras(horas: String) {
        _uiState.update { it.copy(horasExtrasBruto = horas) }
        calculatePreview()
        validateForm()
    }
    
    /**
     * Calcula la vista previa del pago y horas netas.
     */
    private fun calculatePreview(
        state: AddEditUiState = _uiState.value,
        settings: SettingsData = state.settings
    ) {
        val horasNormales = state.horasNormalesBruto.toDoubleOrNull() ?: 0.0
        val horasExtras = state.horasExtrasBruto.toDoubleOrNull() ?: 0.0
        
        val result = CalculatePayUseCase.calculate(
            horasNormalesBruto = horasNormales,
            horasExtrasBruto = horasExtras,
            settings = settings
        )
        
        _uiState.update { it.copy(calculoResultado = result) }
    }
    
    /**
     * Valida el formulario antes de guardar.
     */
    private fun validateForm() {
        val state = _uiState.value
        
        val horasNormales = state.horasNormalesBruto.toDoubleOrNull() ?: 0.0
        val horasExtras = state.horasExtrasBruto.toDoubleOrNull() ?: 0.0
        val totalHoras = horasNormales + horasExtras
        
        // Validaciones
        val error = when {
            horasNormales < 0 -> "Las horas normales no pueden ser negativas"
            horasExtras < 0 -> "Las horas extras no pueden ser negativas"
            totalHoras > 24 -> "El total de horas no puede superar 24 horas diarias"
            else -> null
        }
        
        _uiState.update { 
            it.copy(
                errorMessage = error,
                isValid = error == null && 
                         (horasNormales > 0 || horasExtras > 0)
            )
        }
    }
    
    /**
     * Guarda el registro (inserta o actualiza).
     */
    fun saveRecord() {
        viewModelScope.launch {
            val state = _uiState.value
            
            if (!state.isValid) return@launch
            
            _uiState.update { it.copy(isSaving = true) }
            
            val horasNormales = state.horasNormalesBruto.toDoubleOrNull() ?: 0.0
            val horasExtras = state.horasExtrasBruto.toDoubleOrNull() ?: 0.0
            
            // Calcular valores finales
            val calculo = CalculatePayUseCase.calculate(
                horasNormalesBruto = horasNormales,
                horasExtrasBruto = horasExtras,
                settings = state.settings
            )
            
            val record = WorkRecordEntity(
                id = state.recordId ?: 0,
                fecha = state.fechaTimestamp,
                horasNormalesBruto = horasNormales,
                horasExtrasBruto = horasExtras,
                horasNormalesNetas = calculo.horasNormalesNetas,
                horasExtrasNetas = calculo.horasExtrasNetas,
                pagoDiario = calculo.pagoTotal,
                descansoAplicadoMinutos = calculo.descansoAplicadoMinutos
            )
            
            val success = if (state.recordId == null) {
                // Verificar duplicado antes de insertar
                if (workRepository.existsByFecha(state.fechaTimestamp)) {
                    _uiState.update { 
                        it.copy(
                            isSaving = false,
                            errorMessage = "Ya existe un registro para esta fecha"
                        )
                    }
                    false
                } else {
                    workRepository.insert(record)
                }
            } else {
                workRepository.update(record)
                true
            }
            
            _uiState.update { 
                it.copy(
                    isSaving = false,
                    showSuccess = success,
                    errorMessage = if (success) null else it.errorMessage
                )
            }
        }
    }
    
    /**
     * Resetea el estado de éxito después de mostrarlo.
     */
    fun resetSuccessState() {
        _uiState.update { it.copy(showSuccess = false) }
    }
    
    /**
     * Limpia el mensaje de error.
     */
    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
