package com.example.telegramadmin.engine

/** Resultado de validar un [ExecutionResult] contra la [EngineDecision] que lo originó. */
sealed class ValidationResult {
    data class Valid(val detail: String) : ValidationResult()
    data class Invalid(val reason: String, val retryable: Boolean) : ValidationResult()
}

/**
 * Verifica el resultado de haber ejecutado una acción. Es el paso
 * "Verificar" del flujo del motor: existe como componente separado del
 * [ActionExecutor] para que la comprobación de éxito/fallo no dependa de
 * cómo se ejecutó la acción, sino únicamente de su resultado observable.
 */
interface ResultValidator {
    fun validate(decision: EngineDecision, result: ExecutionResult): ValidationResult
}

class DefaultResultValidator : ResultValidator {

    override fun validate(decision: EngineDecision, result: ExecutionResult): ValidationResult {
        return when (result) {
            is ExecutionResult.Success -> validateSuccess(decision, result)
            is ExecutionResult.Failure -> ValidationResult.Invalid(result.reason, result.retryable)
        }
    }

    private fun validateSuccess(decision: EngineDecision, result: ExecutionResult.Success): ValidationResult {
        // Una decisión Reply que "tuvo éxito" pero sin chat de destino es
        // inconsistente: se marca inválida para que quede registrada y no
        // se dé por buena silenciosamente.
        if (decision is EngineDecision.Reply && result.chatId == null) {
            return ValidationResult.Invalid(
                reason = "Se reportó éxito pero no hay chat de destino asociado",
                retryable = false
            )
        }
        return ValidationResult.Valid(result.detail)
    }
}
