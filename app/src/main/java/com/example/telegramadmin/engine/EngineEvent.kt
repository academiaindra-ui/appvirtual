package com.example.telegramadmin.engine

/**
 * Evento emitido por el motor en cada paso del flujo
 * Detectar → Analizar → Decidir → Ejecutar → Verificar → Registrar → Actualizar Estado.
 *
 * Pensado para alimentar la pantalla de monitoreo en tiempo real, sin que
 * la UI tenga que consultar Room ni suscribirse a cada componente por
 * separado.
 */
sealed class EngineEvent {
    abstract val timestamp: Long

    data class StateChanged(
        val from: ProcessState,
        val to: ProcessState,
        override val timestamp: Long = System.currentTimeMillis()
    ) : EngineEvent()

    data class MessageDetected(
        val chatId: Long,
        val chatTitle: String?,
        override val timestamp: Long = System.currentTimeMillis()
    ) : EngineEvent()

    data class DecisionMade(
        val chatId: Long,
        val decision: EngineDecision,
        override val timestamp: Long = System.currentTimeMillis()
    ) : EngineEvent()

    data class ActionExecuted(
        val chatId: Long,
        val result: ExecutionResult,
        override val timestamp: Long = System.currentTimeMillis()
    ) : EngineEvent()

    data class ResultValidated(
        val chatId: Long,
        val validation: ValidationResult,
        override val timestamp: Long = System.currentTimeMillis()
    ) : EngineEvent()

    data class RecoveryAttempted(
        val chatId: Long,
        val attempt: Int,
        val maxAttempts: Int,
        val reason: String,
        override val timestamp: Long = System.currentTimeMillis()
    ) : EngineEvent()

    data class WorkflowCompleted(
        val chatId: Long,
        val succeeded: Boolean,
        override val timestamp: Long = System.currentTimeMillis()
    ) : EngineEvent()
}
