package com.example.telegramadmin.engine

/**
 * Representa el estado actual del proceso del motor inteligente.
 *
 * El [StateDetector] es la única fuente de verdad para este valor;
 * el resto de componentes del motor (DecisionEngine, WorkflowManager)
 * lo consultan pero nunca lo modifican directamente.
 */
sealed class ProcessState {

    /** El motor está inactivo: no hay token configurado o el usuario se desconectó. */
    object Idle : ProcessState()

    /** Se está validando el token del bot contra la Bot API (getMe). */
    object Connecting : ProcessState()

    /** El bot quedó autenticado correctamente. */
    data class Connected(val botUsername: String?) : ProcessState()

    /** El motor está esperando actualizaciones (long polling contra getUpdates). */
    object Polling : ProcessState()

    /** Llegó un mensaje y el motor está analizando las reglas configuradas. */
    object EvaluatingRules : ProcessState()

    /** Ocurrió un error recuperable (de red, de configuración, etc.). */
    data class Error(val reason: String) : ProcessState()

    /** Etiqueta legible pensada para el registro de actividad. */
    val label: String
        get() = when (this) {
            is Idle -> "INACTIVO"
            is Connecting -> "CONECTANDO"
            is Connected -> "CONECTADO" + (botUsername?.let { " (@$it)" } ?: "")
            is Polling -> "ESCUCHANDO"
            is EvaluatingRules -> "EVALUANDO_REGLAS"
            is Error -> "ERROR: $reason"
        }
}
