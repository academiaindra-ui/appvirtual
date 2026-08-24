package com.example.telegramadmin.ui.settings

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.example.telegramadmin.data.repository.TelegramRepository
import com.example.telegramadmin.engine.ConfigurationManager
import com.example.telegramadmin.engine.EngineConfig
import com.example.telegramadmin.util.ConfigExporter
import com.example.telegramadmin.util.SecurePrefs
import kotlinx.coroutines.launch

sealed class SettingsEvent {
    object Saved : SettingsEvent()
    object ResetDone : SettingsEvent()
    object ExportSuccess : SettingsEvent()
    object ImportSuccess : SettingsEvent()
    data class ImportError(val message: String) : SettingsEvent()
}

class SettingsViewModel(
    private val repository: TelegramRepository,
    private val configurationManager: ConfigurationManager
) : ViewModel() {

    val engineConfig: LiveData<EngineConfig> = configurationManager.configFlow.asLiveData()

    private val _events = MutableLiveData<SettingsEvent>()
    val events: LiveData<SettingsEvent> = _events

    var themeMode: String
        get() = repository.themeMode
        set(value) { repository.themeMode = value }

    fun saveEngineSettings(
        pollIntervalSeconds: Int,
        maxHistoryEntries: Int,
        firstMatchOnly: Boolean,
        maxRetries: Int,
        retryBackoffMs: Long,
        verboseLogging: Boolean
    ) {
        viewModelScope.launch {
            runCatching {
                configurationManager.setPollIntervalSeconds(pollIntervalSeconds)
                configurationManager.setMaxHistoryEntries(maxHistoryEntries)
                configurationManager.setFirstMatchOnly(firstMatchOnly)
                configurationManager.setMaxRetries(maxRetries)
                configurationManager.setRetryBackoffMs(retryBackoffMs)
                configurationManager.setVerboseLogging(verboseLogging)
            }.onSuccess {
                _events.value = SettingsEvent.Saved
            }
        }
    }

    fun resetToDefaults() {
        viewModelScope.launch {
            configurationManager.resetToDefaults()
            _events.value = SettingsEvent.ResetDone
        }
    }

    /** Genera el JSON de configuración completa (motor + tema + reglas), sin el token. */
    suspend fun exportFullConfig(): String {
        val rules = repository.getAllRulesOnce()
        val config = configurationManager.currentConfig()
        return ConfigExporter.toFullJson(rules, config, themeMode)
    }

    fun importFullConfig(json: String) {
        viewModelScope.launch {
            try {
                val full = ConfigExporter.fromFullJson(json)
                repository.replaceAllRules(full.rules)
                configurationManager.applyImportedConfig(full.engineConfig)
                if (full.themeMode in listOf(SecurePrefs.THEME_SYSTEM, SecurePrefs.THEME_LIGHT, SecurePrefs.THEME_DARK)) {
                    repository.themeMode = full.themeMode
                }
                _events.value = SettingsEvent.ImportSuccess
            } catch (e: Exception) {
                _events.value = SettingsEvent.ImportError(e.message ?: "Archivo inválido")
            }
        }
    }
}
