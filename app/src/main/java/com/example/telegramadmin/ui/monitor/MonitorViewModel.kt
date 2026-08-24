package com.example.telegramadmin.ui.monitor

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.example.telegramadmin.data.repository.TelegramRepository
import com.example.telegramadmin.engine.EngineEvent
import com.example.telegramadmin.engine.ExecutionResult
import com.example.telegramadmin.engine.ProcessState
import kotlinx.coroutines.launch

data class MonitorStats(
    val processed: Int = 0,
    val replies: Int = 0,
    val errors: Int = 0,
    val retries: Int = 0
)

class MonitorViewModel(repository: TelegramRepository) : ViewModel() {

    val engineState: LiveData<ProcessState> = repository.engineState.asLiveData()

    private val _recentEvents = MutableLiveData<List<EngineEvent>>(emptyList())
    val recentEvents: LiveData<List<EngineEvent>> = _recentEvents

    private val _stats = MutableLiveData(MonitorStats())
    val stats: LiveData<MonitorStats> = _stats

    init {
        viewModelScope.launch {
            repository.engineEvents.collect { event ->
                appendEvent(event)
                updateStats(event)
            }
        }
    }

    /**
     * Conserva solo los últimos [MAX_EVENTS] eventos en memoria (optimización
     * de rendimiento): la pantalla de monitoreo es para seguir la actividad
     * en vivo, no un historial completo — eso ya lo cubre la pestaña
     * Historial, respaldada por Room.
     */
    private fun appendEvent(event: EngineEvent) {
        val updated = (_recentEvents.value.orEmpty() + event).takeLast(MAX_EVENTS)
        _recentEvents.value = updated
    }

    private fun updateStats(event: EngineEvent) {
        val current = _stats.value ?: MonitorStats()
        _stats.value = when (event) {
            is EngineEvent.MessageDetected -> current.copy(processed = current.processed + 1)
            is EngineEvent.DecisionMade ->
                if (event.decision is com.example.telegramadmin.engine.EngineDecision.Reply) {
                    current.copy(replies = current.replies + 1)
                } else current
            is EngineEvent.ActionExecuted -> when (event.result) {
                is ExecutionResult.Success -> current
                is ExecutionResult.Failure -> current.copy(errors = current.errors + 1)
            }
            is EngineEvent.RecoveryAttempted -> current.copy(retries = current.retries + 1)
            else -> current
        }
    }

    private companion object {
        const val MAX_EVENTS = 200
    }
}
