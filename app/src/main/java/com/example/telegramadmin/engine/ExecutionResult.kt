package com.example.telegramadmin.engine

/**
 * Resultado de que el [ActionExecutor] ejecute una [EngineDecision].
 *
 * Es deliberadamente independiente de Retrofit: no expone códigos HTTP ni
 * excepciones de red directamente, para que [ResultValidator] y el resto
 * del motor puedan razonar sobre él sin acoplarse a la capa de transporte.
 */
sealed class ExecutionResult {

    /** La acción se ejecutó correctamente (o no había ninguna acción que ejecutar). */
    data class Success(
        val chatId: Long?,
        val detail: String
    ) : ExecutionResult()

    /**
     * La acción falló.
     *
     * @param retryable si es true, [ErrorRecoveryManager] puede reintentarla;
     *   si es false (por ejemplo, token inválido) reintentar no serviría de nada.
     */
    data class Failure(
        val reason: String,
        val retryable: Boolean,
        val cause: Throwable? = null
    ) : ExecutionResult()
}
