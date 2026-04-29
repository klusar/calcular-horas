package com.klusar.llamadasno.utils

import com.klusar.llamadasno.data.repository.SettingsData

/**
 * Resultado del cálculo de pago y horas netas.
 */
data class PayCalculationResult(
    val horasNormalesNetas: Double,
    val horasExtrasNetas: Double,
    val descansoAplicadoMinutos: Double,
    val pagoTotal: Double
)

/**
 * Caso de uso para calcular el pago diario basado en las reglas de negocio.
 * 
 * LÓGICA DE CÁLCULO DEL DESCANSO (IMPLEMENTACIÓN OBLIGATORIA):
 * 
 * 1. Determinar si se aplica el descanso:
 *    - Si "restarDescansoSoloSiSupera" = true:
 *        El descanso solo se aplica si horasNormalesBruto > horasNormalesObjetivo
 *    - Si "restarDescansoSoloSiSupera" = false:
 *        El descanso siempre se aplica (si hay horas trabajadas)
 * 
 * 2. Calcular descansoEfectivo en horas:
 *    descansoEfectivo = if (seAplicaDescanso) descansoMinutos / 60.0 else 0.0
 * 
 * 3. Aplicar descuento según configuración "descansoAfectaExtras":
 * 
 *    CASO A: descansoAfectaExtras = true
 *        - El descanso se resta del total (normales + extras)
 *        - TotalBruto = horasNormalesBruto + horasExtrasBruto
 *        - TotalNeto = max(0, TotalBruto - descansoEfectivo)
 *        - horasNormalesNetas = min(TotalNeto, horasNormalesObjetivo)
 *          (prorrateo: las normales no pueden superar el objetivo)
 *        - horasExtrasNetas = max(0, TotalNeto - horasNormalesNetas)
 * 
 *    CASO B: descansoAfectaExtras = false
 *        - El descanso se aplica solo a horas normales
 *        - horasNormalesNetas = max(0, horasNormalesBruto - descansoEfectivo)
 *        - horasExtrasNetas = horasExtrasBruto (sin modificación)
 * 
 * 4. Calcular pago:
 *    pagoTotal = (horasNormalesNetas * valorHoraNormal) + (horasExtrasNetas * valorHoraExtra)
 */
object CalculatePayUseCase {
    
    /**
     * Calcula las horas netas y el pago total para un registro diario.
     * 
     * @param horasNormalesBruto Horas normales trabajadas antes del descuento
     * @param horasExtrasBruto Horas extras trabajadas antes del descuento
     * @param settings Configuración global con valores y reglas
     * @return Resultado con horas netas, descanso aplicado y pago total
     */
    fun calculate(
        horasNormalesBruto: Double,
        horasExtrasBruto: Double,
        settings: SettingsData
    ): PayCalculationResult {
        
        // Validaciones básicas
        val horasNormalesValidas = maxOf(0.0, horasNormalesBruto)
        val horasExtrasValidas = maxOf(0.0, horasExtrasBruto)
        
        // Paso 1: Determinar si se aplica el descanso
        val seAplicaDescanso = if (settings.restarDescansoSoloSiSupera) {
            // Solo si supera el objetivo diario
            horasNormalesValidas > settings.horasNormalesObjetivo
        } else {
            // Siempre se aplica (si hay horas trabajadas)
            horasNormalesValidas > 0 || horasExtrasValidas > 0
        }
        
        // Paso 2: Calcular descanso efectivo en horas
        val descansoEfectivo = if (seAplicaDescanso) {
            settings.descansoMinutos / 60.0
        } else {
            0.0
        }
        
        // Paso 3: Aplicar descuento según configuración
        val (horasNormalesNetas, horasExtrasNetas) = if (settings.descansoAfectaExtras) {
            // CASO A: El descanso afecta a normales + extras
            calcularConDescansoEnExtras(
                horasNormalesBruto = horasNormalesValidas,
                horasExtrasBruto = horasExtrasValidas,
                descansoEfectivo = descansoEfectivo,
                objetivoDiario = settings.horasNormalesObjetivo
            )
        } else {
            // CASO B: El descanso solo afecta a normales
            calcularConDescansoSoloNormales(
                horasNormalesBruto = horasNormalesValidas,
                horasExtrasBruto = horasExtrasValidas,
                descansoEfectivo = descansoEfectivo
            )
        }
        
        // Paso 4: Calcular pago total
        val pagoTotal = (horasNormalesNetas * settings.valorHoraNormal) + 
                        (horasExtrasNetas * settings.valorHoraExtra)
        
        return PayCalculationResult(
            horasNormalesNetas = horasNormalesNetas,
            horasExtrasNetas = horasExtrasNetas,
            descansoAplicadoMinutos = if (seAplicaDescanso) settings.descansoMinutos else 0.0,
            pagoTotal = pagoTotal
        )
    }
    
    /**
     * Calcula horas netas cuando el descanso afecta tanto a normales como a extras.
     * El descuento se aplica al total y luego se prorratea.
     */
    private fun calcularConDescansoEnExtras(
        horasNormalesBruto: Double,
        horasExtrasBruto: Double,
        descansoEfectivo: Double,
        objetivoDiario: Double
    ): Pair<Double, Double> {
        // Total bruto combinado
        val totalBruto = horasNormalesBruto + horasExtrasBruto
        
        // Aplicar descuento al total
        val totalNeto = maxOf(0.0, totalBruto - descansoEfectivo)
        
        // Prorrateo: las horas normales netas no pueden exceder el objetivo
        val horasNormalesNetas = minOf(totalNeto, objetivoDiario)
        
        // El resto son horas extras
        val horasExtrasNetas = maxOf(0.0, totalNeto - horasNormalesNetas)
        
        return Pair(horasNormalesNetas, horasExtrasNetas)
    }
    
    /**
     * Calcula horas netas cuando el descanso solo afecta a horas normales.
     * Las extras permanecen intactas.
     */
    private fun calcularConDescansoSoloNormales(
        horasNormalesBruto: Double,
        horasExtrasBruto: Double,
        descansoEfectivo: Double
    ): Pair<Double, Double> {
        // Aplicar descuento solo a normales
        val horasNormalesNetas = maxOf(0.0, horasNormalesBruto - descansoEfectivo)
        
        // Extras sin modificación
        val horasExtrasNetas = horasExtrasBruto
        
        return Pair(horasNormalesNetas, horasExtrasNetas)
    }
}
