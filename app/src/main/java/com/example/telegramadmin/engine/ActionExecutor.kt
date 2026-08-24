package com.example.telegramadmin.engine

/**
 * Función que sabe enviar un mensaje de verdad contra la Bot API de
 * Telegram. La implementa `TelegramRepository` (el único componente que
 * conoce Retrofit); así el motor puede ejecutar acciones sin depender de
 * la capa de red, lo que además facilita probarlo con un doble de prueba.
 */
fun interface MessageSender {
    suspend fun send(chatId: Long, text: String): Boolean
}

/**
 * Ejecuta la [EngineDecision] que tomó el [DecisionEngine]. Es el paso
 * "Ejecutar" del flujo Detectar → Analizar → Decidir → Ejecutar →
 * Verificar → Registrar → Actualizar Estado → Continuar.
 */
interface ActionExecutor {
    suspend fun execute(chatId: Long, decision: EngineDecision): ExecutionResult
}

/**
 * Implementación por defecto: delega el envío real en un [MessageSender]
 * y traduce el resultado a [ExecutionResult]. Las excepciones de red se
 * consideran reintentables; los rechazos explícitos del servidor
 * (`send` devuelve false) no, porque suelen deberse a un chat_id inválido
 * o a que el bot fue expulsado del chat.
 */
class TelegramActionExecutor(private val sender: MessageSender) : ActionExecutor {

    override suspend fun execute(chatId: Long, decision: EngineDecision): ExecutionResult {
        return when (decision) {
            is EngineDecision.Reply -> sendReply(chatId, decision)
            EngineDecision.Ignore ->
                ExecutionResult.Success(chatId, "Sin acción: ninguna regla coincidió")
            is EngineDecision.Blocked ->
                ExecutionResult.Success(chatId, "Sin acción: ${decision.reason}")
        }
    }

    private suspend fun sendReply(chatId: Long, decision: EngineDecision.Reply): ExecutionResult {
        return try {
            val sent = sender.send(chatId, decision.text)
            if (sent) {
                ExecutionResult.Success(chatId, "Respuesta de la regla '${decision.ruleName}' enviada")
            } else {
                ExecutionResult.Failure(
                    reason = "Telegram rechazó el envío del mensaje",
                    retryable = false
                )
            }
        } catch (e: Exception) {
            ExecutionResult.Failure(
                reason = e.message ?: "Error de red al enviar el mensaje",
                retryable = true,
                cause = e
            )
        }
    }
}
