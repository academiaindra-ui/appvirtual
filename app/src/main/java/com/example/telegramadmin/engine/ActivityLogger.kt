package com.example.telegramadmin.engine

import com.example.telegramadmin.util.AppLogger

/**
 * Registra todas las acciones y eventos del motor (cambios de estado,
 * decisiones tomadas, ejecución y validación de acciones, recuperación
 * ante errores y pasos del flujo de trabajo) para que queden disponibles
 * en el historial de actividad del panel de administración.
 */
interface ActivityLogger {
    fun logStateChange(from: ProcessState, to: ProcessState)
    fun logWorkflowStep(step: String, detail: String? = null)
    fun logDecision(chatId: Long?, chatTitle: String?, decision: EngineDecision, verbose: Boolean = false)
    fun logExecution(chatId: Long?, chatTitle: String?, result: ExecutionResult)
    fun logValidation(chatId: Long?, chatTitle: String?, validation: ValidationResult, verbose: Boolean = false)
    fun logRecovery(chatId: Long?, chatTitle: String?, attempt: Int, maxAttempts: Int, reason: String)
    fun logError(message: String, throwable: Throwable? = null)
}

/**
 * Implementación por defecto: delega en [AppLogger], que ya sabe escribir
 * tanto en Logcat como en la tabla `activity_log` de Room. Así el motor no
 * duplica infraestructura de persistencia, solo aporta el vocabulario de
 * eventos que le son propios.
 */
class EngineActivityLogger(private val appLogger: AppLogger) : ActivityLogger {

    override fun logStateChange(from: ProcessState, to: ProcessState) {
        if (from == to) return
        appLogger.info("Estado del motor: ${from.label} → ${to.label}")
    }

    override fun logWorkflowStep(step: String, detail: String?) {
        appLogger.info(if (detail != null) "$step: $detail" else step)
    }

    override fun logDecision(chatId: Long?, chatTitle: String?, decision: EngineDecision, verbose: Boolean) {
        when (decision) {
            is EngineDecision.Reply ->
                appLogger.ruleTriggered(decision.ruleName, chatId ?: 0L, chatTitle)
            is EngineDecision.Blocked ->
                appLogger.info("Decisión: sin acción (${decision.reason})", chatId, chatTitle)
            EngineDecision.Ignore -> {
                // Mensajes que no disparan ninguna regla son el caso más común;
                // solo se registran uno por uno si el usuario activó los logs
                // detallados, para no inundar el historial por defecto.
                if (verbose) {
                    appLogger.info("Decisión: ignorado (ninguna regla coincidió)", chatId, chatTitle)
                }
            }
        }
    }

    override fun logExecution(chatId: Long?, chatTitle: String?, result: ExecutionResult) {
        when (result) {
            is ExecutionResult.Success ->
                appLogger.info("Ejecutado: ${result.detail}", chatId, chatTitle)
            is ExecutionResult.Failure ->
                appLogger.error("Fallo al ejecutar la acción: ${result.reason}", result.cause)
        }
    }

    override fun logValidation(chatId: Long?, chatTitle: String?, validation: ValidationResult, verbose: Boolean) {
        when (validation) {
            is ValidationResult.Valid -> {
                if (verbose) appLogger.info("Verificado: ${validation.detail}", chatId, chatTitle)
            }
            is ValidationResult.Invalid ->
                appLogger.error("Verificación fallida: ${validation.reason}")
        }
    }

    override fun logRecovery(chatId: Long?, chatTitle: String?, attempt: Int, maxAttempts: Int, reason: String) {
        appLogger.info(
            "Reintentando ($attempt/$maxAttempts) tras: $reason",
            chatId,
            chatTitle
        )
    }

    override fun logError(message: String, throwable: Throwable?) {
        appLogger.error(message, throwable)
    }
}
