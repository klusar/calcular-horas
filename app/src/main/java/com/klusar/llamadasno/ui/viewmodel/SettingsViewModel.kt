package com.klusar.llamadasno.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.klusar.llamadasno.data.repository.SettingsData
import com.klusar.llamadasno.data.repository.SettingsRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/**
 * Estado UI para la pantalla de configuración.
 */
data class SettingsUiState(
    val horasNormalesObjetivo: String = "8.0",
    val valorHoraNormal: String = "10.0",
    val valorHoraExtra: String = "15.0",
    val descansoMinutos: String = "30.0",
    val restarDescansoSoloSiSupera: Boolean = false,
    val descansoAfectaExtras: Boolean = false,
    
    val isSaving: Boolean = false,
    val showSuccess: Boolean = false,
    val errorMessage: String? = null
)

/**
 * ViewModel para la pantalla de configuración (SettingsActivity).
 * 
 * Responsabilidades:
 * - Cargar configuración actual desde DataStore
 * - Permitir edición de todos los parámetros globales
 * - Guardar cambios persistentemente
 */
class SettingsViewModel(
    private val settingsRepository: SettingsRepository
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()
    
    init {
        loadCurrentSettings()
    }
    
    /**
     * Carga la configuración actual desde el repositorio.
     */
    private fun loadCurrentSettings() {
        viewModelScope.launch {
            settingsRepository.settingsFlow.collect { settings ->
                _uiState.value = SettingsUiState(
                    horasNormalesObjetivo = settings.horasNormalesObjetivo.toString(),
                    valorHoraNormal = settings.valorHoraNormal.toString(),
                    valorHoraExtra = settings.valorHoraExtra.toString(),
                    descansoMinutos = settings.descansoMinutos.toString(),
                    restarDescansoSoloSiSupera = settings.restarDescansoSoloSiSupera,
                    descansoAfectaExtras = settings.descansoAfectaExtras
                )
            }
        }
    }
    
    /**
     * Actualiza el valor de horas normales objetivo.
     */
    fun setHorasNormalesObjetivo(value: String) {
        _uiState.update { it.copy(horasNormalesObjetivo = value) }
    }
    
    /**
     * Actualiza el valor por hora normal.
     */
    fun setValorHoraNormal(value: String) {
        _uiState.update { it.copy(valorHoraNormal = value) }
    }
    
    /**
     * Actualiza el valor por hora extra.
     */
    fun setValorHoraExtra(value: String) {
        _uiState.update { it.copy(valorHoraExtra = value) }
    }
    
    /**
     * Actualiza los minutos de descanso.
     */
    fun setDescansoMinutos(value: String) {
        _uiState.update { it.copy(descansoMinutos = value) }
    }
    
    /**
     * Alterna el checkbox de "restar descanso solo si supera objetivo".
     */
    fun toggleRestarDescansoSoloSiSupera() {
        _uiState.update { 
            it.copy(restarDescansoSoloSiSupera = !it.restarDescansoSoloSiSupera) 
        }
    }
    
    /**
     * Alterna el checkbox de "descanso afecta también a extras".
     */
    fun toggleDescansoAfectaExtras() {
        _uiState.update { 
            it.copy(descansoAfectaExtras = !it.descansoAfectaExtras) 
        }
    }
    
    /**
     * Valida que todos los campos tengan valores numéricos válidos.
     */
    private fun validateInputs(): Boolean {
        val state = _uiState.value
        
        val horasObjetivo = state.horasNormalesObjetivo.toDoubleOrNull()
        val valorNormal = state.valorHoraNormal.toDoubleOrNull()
        val valorExtra = state.valorHoraExtra.toDoubleOrNull()
        val descansoMin = state.descansoMinutos.toDoubleOrNull()
        
        return horasObjetivo != null && horasObjetivo > 0 &&
               valorNormal != null && valorNormal >= 0 &&
               valorExtra != null && valorExtra >= 0 &&
               descansoMin != null && descansoMin >= 0
    }
    
    /**
     * Guarda la configuración actual.
     */
    fun saveSettings() {
        viewModelScope.launch {
            val state = _uiState.value
            
            if (!validateInputs()) {
                _uiState.update { 
                    it.copy(errorMessage = "Por favor verifica que todos los valores sean numéricos y positivos") 
                }
                return@launch
            }
            
            _uiState.update { it.copy(isSaving = true) }
            
            val settings = SettingsData(
                horasNormalesObjetivo = state.horasNormalesObjetivo.toDoubleOrNull() ?: 8.0,
                valorHoraNormal = state.valorHoraNormal.toDoubleOrNull() ?: 10.0,
                valorHoraExtra = state.valorHoraExtra.toDoubleOrNull() ?: 15.0,
                descansoMinutos = state.descansoMinutos.toDoubleOrNull() ?: 30.0,
                restarDescansoSoloSiSupera = state.restarDescansoSoloSiSupera,
                descansoAfectaExtras = state.descansoAfectaExtras
            )
            
            try {
                settingsRepository.updateSettings(settings)
                _uiState.update { 
                    it.copy(
                        isSaving = false,
                        showSuccess = true,
                        errorMessage = null
                    ) 
                }
            } catch (e: Exception) {
                _uiState.update { 
                    it.copy(
                        isSaving = false,
                        errorMessage = "Error al guardar: ${e.message}"
                    ) 
                }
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
