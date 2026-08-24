package com.example.telegramadmin.ui.rules

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.example.telegramadmin.data.local.entity.RuleEntity
import com.example.telegramadmin.data.repository.TelegramRepository
import com.example.telegramadmin.util.ConfigExporter
import kotlinx.coroutines.launch

class RulesViewModel(private val repository: TelegramRepository) : ViewModel() {

    val rules: LiveData<List<RuleEntity>> = repository.rules.asLiveData()

    private val _events = MutableLiveData<String>()
    val events: LiveData<String> = _events

    fun saveRule(
        id: Long,
        name: String,
        trigger: String,
        response: String,
        matchType: RuleEntity.MatchType,
        allowedChatIds: String,
        isActive: Boolean
    ) {
        viewModelScope.launch {
            repository.saveRule(
                RuleEntity(
                    id = id,
                    name = name,
                    trigger = trigger,
                    response = response,
                    matchType = matchType.name,
                    allowedChatIds = allowedChatIds,
                    isActive = isActive
                )
            )
        }
    }

    fun deleteRule(rule: RuleEntity) {
        viewModelScope.launch { repository.deleteRule(rule) }
    }

    fun exportConfig(): String {
        // Se apoya en el último valor emitido por el Flow para no bloquear la UI.
        val current = rules.value.orEmpty()
        return ConfigExporter.toJson(current)
    }

    fun importConfig(json: String) {
        viewModelScope.launch {
            try {
                val imported = ConfigExporter.fromJson(json)
                repository.replaceAllRules(imported)
                _events.value = "IMPORT_SUCCESS"
            } catch (e: Exception) {
                _events.value = "IMPORT_ERROR"
            }
        }
    }
}
