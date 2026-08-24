package com.example.telegramadmin.engine

import com.example.telegramadmin.data.local.dao.ActivityLogDao
import com.example.telegramadmin.data.local.dao.RuleDao
import com.example.telegramadmin.data.remote.model.TgMessage
import java.util.concurrent.atomic.AtomicInteger

/**
 * Orquesta el ciclo completo del motor inteligente para cada mensaje
 * entrante, siguiendo el flujo:
 *
 * Detectar Estado → Analizar → Decidir → Ejecutar → Verificar → Registrar
 * → Actualizar Estado → Continuar.
 *
 * 1. **Detectar**: [StateDetector] expone el estado actual del proceso.
 * 2. **Analizar/Decidir**: [ConfigurationManager] + [DecisionEngine] deciden
 *    qué hacer con el mensaje, sin efectos secundarios.
 * 3. **Ejecutar**: [ActionExecutor] lleva a cabo la decisión (por ejemplo,
 *    envía la respuesta); si falla de forma reintentable, [ErrorRecoveryManager]
 *    reintenta con backoff antes de darla por perdida.
 * 4. **Verificar**: [ResultValidator] confirma que el resultado sea coherente.
 * 5. **Registrar**: [ActivityLogger] deja constancia de cada paso; además se
 *    podan las entradas más antiguas del historial cada cierto número de
 *    mensajes procesados (optimización de rendimiento).
 * 6. **Actualizar Estado / Continuar**: [StateDetector] vuelve a `Polling`
 *    para seguir escuchando, salvo que haya quedado en `Error`.
 *
 * Cada paso también publica un [EngineEvent] en [EngineEventBus] para que
 * la pantalla de monitoreo lo refleje en tiempo real.
 */
class WorkflowManager(
    private val stateDetector: StateDetector,
    private val configurationManager: ConfigurationManager,
    private val decisionEngine: DecisionEngine,
    private val ruleDao: RuleDao,
    private val activityLogger: ActivityLogger,
    private val actionExecutor: ActionExecutor,
    private val resultValidator: ResultValidator,
    private val eventBus: EngineEventBus,
    private val activityLogDao: ActivityLogDao? = null
) {
    private val errorRecoveryManager = ErrorRecoveryManager(actionExecutor, resultValidator)

    /** Cuenta los mensajes procesados para podar el historial cada [PRUNE_EVERY] mensajes. */
    private val processedCount = AtomicInteger(0)

    suspend fun evaluateIncomingMessage(message: TgMessage, text: String): EngineDecision {
        val chatId = message.chat.id
        val chatTitle = message.chat.displayName

        // 1. Detectar estado + 2. Analizar/Decidir
        val previousState = stateDetector.transitionTo(ProcessState.EvaluatingRules)
        activityLogger.logStateChange(previousState, ProcessState.EvaluatingRules)
        eventBus.publish(EngineEvent.StateChanged(previousState, ProcessState.EvaluatingRules))
        eventBus.publish(EngineEvent.MessageDetected(chatId, chatTitle))
        activityLogger.logWorkflowStep("Analizando mensaje entrante", "chat=$chatId")

        val config = configurationManager.currentConfig()
        val activeRules = ruleDao.getActiveRules()

        val decision = decisionEngine.decide(
            message = message,
            text = text,
            activeRules = activeRules,
            config = config
        )
        activityLogger.logDecision(chatId, chatTitle, decision, verbose = config.verboseLogging)
        eventBus.publish(EngineEvent.DecisionMade(chatId, decision))

        // 3. Ejecutar (con recuperación ante errores) + 4. Verificar
        val (result, validation) = errorRecoveryManager.executeWithRecovery(
            chatId = chatId,
            decision = decision,
            maxRetries = config.maxRetries,
            baseBackoffMs = config.retryBackoffMs
        ) { attempt, maxAttempts, reason ->
            activityLogger.logRecovery(chatId, chatTitle, attempt, maxAttempts, reason)
            eventBus.publish(EngineEvent.RecoveryAttempted(chatId, attempt, maxAttempts, reason))
        }

        // 5. Registrar
        activityLogger.logExecution(chatId, chatTitle, result)
        eventBus.publish(EngineEvent.ActionExecuted(chatId, result))
        activityLogger.logValidation(chatId, chatTitle, validation, verbose = config.verboseLogging)
        eventBus.publish(EngineEvent.ResultValidated(chatId, validation))

        val succeeded = validation is ValidationResult.Valid
        eventBus.publish(EngineEvent.WorkflowCompleted(chatId, succeeded))
        maybePruneHistory(config)

        // 6. Actualizar estado / continuar
        val nextState = if (!succeeded && validation is ValidationResult.Invalid && !validation.retryable) {
            ProcessState.Error(validation.reason)
        } else {
            ProcessState.Polling
        }
        val stateBeforeUpdate = stateDetector.transitionTo(nextState)
        activityLogger.logStateChange(stateBeforeUpdate, nextState)
        eventBus.publish(EngineEvent.StateChanged(stateBeforeUpdate, nextState))

        return decision
    }

    /** Poda el historial cada [PRUNE_EVERY] mensajes en vez de en cada uno, para no penalizar el rendimiento. */
    private suspend fun maybePruneHistory(config: EngineConfig) {
        val dao = activityLogDao ?: return
        if (processedCount.incrementAndGet() % PRUNE_EVERY == 0) {
            dao.pruneKeepingLatest(config.maxHistoryEntries)
        }
    }

    private companion object {
        const val PRUNE_EVERY = 20
    }
}
