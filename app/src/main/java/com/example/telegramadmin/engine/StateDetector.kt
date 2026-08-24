package com.example.telegramadmin.engine

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Detecta y mantiene el estado actual del proceso del motor.
 *
 * No decide nada por sí mismo: simplemente registra las transiciones que
 * le informan los demás componentes (repositorio, WorkflowManager) y las
 * expone como [StateFlow] para que la UI o el resto del motor puedan
 * reaccionar a ellas.
 */
class StateDetector {

    private val _state = MutableStateFlow<ProcessState>(ProcessState.Idle)

    /** Estado observable, útil para pintar el Dashboard en tiempo real. */
    val state: StateFlow<ProcessState> = _state.asStateFlow()

    /** Devuelve el estado actual sin suscribirse al flujo. */
    fun detect(): ProcessState = _state.value

    fun onIdle() {
        _state.value = ProcessState.Idle
    }

    fun onConnecting() {
        _state.value = ProcessState.Connecting
    }

    fun onConnected(botUsername: String?) {
        _state.value = ProcessState.Connected(botUsername)
    }

    fun onPolling() {
        _state.value = ProcessState.Polling
    }

    fun onEvaluatingRules() {
        _state.value = ProcessState.EvaluatingRules
    }

    fun onError(reason: String) {
        _state.value = ProcessState.Error(reason)
    }

    /** Transición genérica, útil cuando el llamador ya construyó el [ProcessState]. */
    fun transitionTo(newState: ProcessState): ProcessState {
        val previous = _state.value
        _state.value = newState
        return previous
    }
}
