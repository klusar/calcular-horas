package com.klusar.llamadasno.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

/**
 * Extension property para crear DataStore de preferencias.
 */
val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/**
 * Objeto con las claves para las preferencias.
 */
object SettingsKeys {
    val HORAS_NORMALES_OBJETIVO = doublePreferencesKey("horas_normales_objetivo")
    val VALOR_HORA_NORMAL = doublePreferencesKey("valor_hora_normal")
    val VALOR_HORA_EXTRA = doublePreferencesKey("valor_hora_extra")
    val DESCANSO_MINUTOS = doublePreferencesKey("descanso_minutos")
    val RESTAR_DESCANSO_SOLO_SI_SUPERA = booleanPreferencesKey("restar_descanso_solo_si_supera")
    val DESCANSO_AFECTA_EXTRAS = booleanPreferencesKey("descanso_afecta_extras")
}

/**
 * Modelo de datos para la configuración global.
 */
data class SettingsData(
    val horasNormalesObjetivo: Double = 8.0,
    val valorHoraNormal: Double = 10.0,
    val valorHoraExtra: Double = 15.0,
    val descansoMinutos: Double = 30.0,
    val restarDescansoSoloSiSupera: Boolean = false,
    val descansoAfectaExtras: Boolean = false
)

/**
 * Repositorio para gestionar la configuración global de la aplicación.
 * Usa DataStore Preferences para almacenamiento persistente.
 */
class SettingsRepository(private val context: Context) {
    
    private val dataStore = context.dataStore
    
    /**
     * Flow que emite los datos de configuración actuales.
     * Maneja errores de lectura devolviendo valores por defecto.
     */
    val settingsFlow: Flow<SettingsData> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            SettingsData(
                horasNormalesObjetivo = preferences[SettingsKeys.HORAS_NORMALES_OBJETIVO] ?: 8.0,
                valorHoraNormal = preferences[SettingsKeys.VALOR_HORA_NORMAL] ?: 10.0,
                valorHoraExtra = preferences[SettingsKeys.VALOR_HORA_EXTRA] ?: 15.0,
                descansoMinutos = preferences[SettingsKeys.DESCANSO_MINUTOS] ?: 30.0,
                restarDescansoSoloSiSupera = preferences[SettingsKeys.RESTAR_DESCANSO_SOLO_SI_SUPERA] ?: false,
                descansoAfectaExtras = preferences[SettingsKeys.DESCANSO_AFECTA_EXTRAS] ?: false
            )
        }
    
    /**
     * Actualiza la configuración con nuevos valores.
     */
    suspend fun updateSettings(settings: SettingsData) {
        dataStore.edit { preferences ->
            preferences[SettingsKeys.HORAS_NORMALES_OBJETIVO] = settings.horasNormalesObjetivo
            preferences[SettingsKeys.VALOR_HORA_NORMAL] = settings.valorHoraNormal
            preferences[SettingsKeys.VALOR_HORA_EXTRA] = settings.valorHoraExtra
            preferences[SettingsKeys.DESCANSO_MINUTOS] = settings.descansoMinutos
            preferences[SettingsKeys.RESTAR_DESCANSO_SOLO_SI_SUPERA] = settings.restarDescansoSoloSiSupera
            preferences[SettingsKeys.DESCANSO_AFECTA_EXTRAS] = settings.descansoAfectaExtras
        }
    }
    
    /**
     * Obtiene un valor específico de configuración de forma síncrona.
     * Nota: Esto debe usarse con cuidado ya que bloquea hasta leer.
     * Mejor usar settingsFlow para observación reactiva.
     */
    suspend fun getSettingValue(key: Preferences.Key<Double>): Double? {
        return dataStore.data.map { it[key] }.firstOrNull()
    }
}
