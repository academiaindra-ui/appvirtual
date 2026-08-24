package com.example.telegramadmin.engine

/** Resultado de que el [DecisionEngine] analice un mensaje entrante contra las reglas activas. */
sealed class EngineDecision {

    /** Una regla coincidió: hay que enviar [text] como respuesta. */
    data class Reply(
        val ruleId: Long,
        val ruleName: String,
        val text: String
    ) : EngineDecision()

    /** Ninguna regla activa coincidió con el mensaje. */
    object Ignore : EngineDecision()

    /** El motor no evaluó reglas por una condición previa (p. ej. respuesta automática desactivada). */
    data class Blocked(val reason: String) : EngineDecision()
}
