package com.example.telegramadmin.engine

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.telegramadmin.util.SecurePrefs
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.engineDataStore by preferencesDataStore(name = "engine_config")

/**
 * Carga y guarda la configuración dinámica del motor de forma local,
 * sin depender de ningún servidor propio.
 *
 * El interruptor de respuesta automática se apoya en [SecurePrefs] (ya
 * usado por el resto de la app para no duplicar la fuente de verdad); el
 * resto de parámetros del motor vive en un DataStore de preferencias
 * independiente.
 */
class ConfigurationManager(
    context: Context,
    private val securePrefs: SecurePrefs
) {
    private val dataStore = context.engineDataStore

    /** Configuración observable: se recalcula cada vez que algo cambia. */
    val configFlow: Flow<EngineConfig> = dataStore.data.map(::toConfig)

    /** Carga puntual, útil dentro de una corrutina que no necesita seguir observando. */
    suspend fun currentConfig(): EngineConfig = toConfig(dataStore.data.first())

    suspend fun setAutoReplyEnabled(enabled: Boolean) {
        securePrefs.autoReplyEnabled = enabled
    }

    suspend fun setPollIntervalSeconds(seconds: Int) {
        require(seconds > 0) { "El intervalo de polling debe ser mayor que cero" }
        dataStore.edit { prefs -> prefs[KEY_POLL_INTERVAL] = seconds }
    }

    suspend fun setMaxHistoryEntries(entries: Int) {
        require(entries > 0) { "El historial máximo debe ser mayor que cero" }
        dataStore.edit { prefs -> prefs[KEY_MAX_HISTORY] = entries }
    }

    suspend fun setFirstMatchOnly(firstMatchOnly: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_FIRST_MATCH_ONLY] = firstMatchOnly }
    }

    suspend fun setMaxRetries(retries: Int) {
        require(retries >= 0) { "Los reintentos no pueden ser negativos" }
        dataStore.edit { prefs -> prefs[KEY_MAX_RETRIES] = retries }
    }

    suspend fun setRetryBackoffMs(backoffMs: Long) {
        require(backoffMs >= 0) { "El backoff no puede ser negativo" }
        dataStore.edit { prefs -> prefs[KEY_RETRY_BACKOFF] = backoffMs }
    }

    suspend fun setVerboseLogging(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_VERBOSE_LOGGING] = enabled }
    }

    /** Restaura todos los parámetros del motor a sus valores por defecto. */
    suspend fun resetToDefaults() {
        dataStore.edit { it.clear() }
    }

    /** Aplica de una sola vez una configuración importada desde un archivo (ver ConfigExporter). */
    suspend fun applyImportedConfig(config: EngineConfig) {
        dataStore.edit { prefs ->
            prefs[KEY_POLL_INTERVAL] = config.pollIntervalSeconds
            prefs[KEY_MAX_HISTORY] = config.maxHistoryEntries
            prefs[KEY_FIRST_MATCH_ONLY] = config.firstMatchOnly
            prefs[KEY_MAX_RETRIES] = config.maxRetries
            prefs[KEY_RETRY_BACKOFF] = config.retryBackoffMs
            prefs[KEY_VERBOSE_LOGGING] = config.verboseLogging
        }
    }

    private fun toConfig(prefs: androidx.datastore.preferences.core.Preferences): EngineConfig =
        EngineConfig(
            autoReplyEnabled = securePrefs.autoReplyEnabled,
            pollIntervalSeconds = prefs[KEY_POLL_INTERVAL] ?: EngineConfig.DEFAULT_POLL_INTERVAL_SECONDS,
            maxHistoryEntries = prefs[KEY_MAX_HISTORY] ?: EngineConfig.DEFAULT_MAX_HISTORY_ENTRIES,
            firstMatchOnly = prefs[KEY_FIRST_MATCH_ONLY] ?: true,
            maxRetries = prefs[KEY_MAX_RETRIES] ?: EngineConfig.DEFAULT_MAX_RETRIES,
            retryBackoffMs = prefs[KEY_RETRY_BACKOFF] ?: EngineConfig.DEFAULT_RETRY_BACKOFF_MS,
            verboseLogging = prefs[KEY_VERBOSE_LOGGING] ?: false
        )

    companion object {
        private val KEY_POLL_INTERVAL = intPreferencesKey("poll_interval_seconds")
        private val KEY_MAX_HISTORY = intPreferencesKey("max_history_entries")
        private val KEY_FIRST_MATCH_ONLY = booleanPreferencesKey("first_match_only")
        private val KEY_MAX_RETRIES = intPreferencesKey("max_retries")
        private val KEY_RETRY_BACKOFF = longPreferencesKey("retry_backoff_ms")
        private val KEY_VERBOSE_LOGGING = booleanPreferencesKey("verbose_logging")
    }
}
