package com.example.telegramadmin.engine

import kotlinx.coroutines.delay

/**
 * Se encarga de la recuperación ante errores: cuando una acción falla de
 * forma reintentable (por ejemplo, un error de red transitorio), reintenta
 * su ejecución con un backoff exponencial acotado antes de darla por
 * perdida definitivamente.
 *
 * No decide *qué* ejecutar (eso es del [ActionExecutor]) ni valida el
 * resultado (eso es del [ResultValidator]): solo orquesta cuántas veces y
 * con qué espera se reintenta una acción que ya falló una vez.
 */
class ErrorRecoveryManager(
    private val executor: ActionExecutor,
    private val validator: ResultValidator
) {

    /**
     * Ejecuta [decision] contra [chatId]; si falla de forma reintentable,
     * reintenta hasta [maxRetries] veces con espera creciente
     * ([baseBackoffMs] * intento). Devuelve el último resultado y su
     * validación, junto con los intentos de recuperación realizados.
     *
     * @param onRetry se invoca antes de cada reintento (para registrar el evento).
     */
    suspend fun executeWithRecovery(
        chatId: Long,
        decision: EngineDecision,
        maxRetries: Int,
        baseBackoffMs: Long,
        onRetry: suspend (attempt: Int, maxAttempts: Int, reason: String) -> Unit = { _, _, _ -> }
    ): Pair<ExecutionResult, ValidationResult> {
        var attempt = 0
        var result = executor.execute(chatId, decision)
        var validation = validator.validate(decision, result)

        while (validation is ValidationResult.Invalid &&
            validation.retryable &&
            attempt < maxRetries
        ) {
            attempt++
            onRetry(attempt, maxRetries, validation.reason)
            delay(baseBackoffMs * attempt)
            result = executor.execute(chatId, decision)
            validation = validator.validate(decision, result)
        }

        return result to validation
    }
}
