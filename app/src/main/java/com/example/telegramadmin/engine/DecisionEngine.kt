package com.example.telegramadmin.engine

import com.example.telegramadmin.data.local.entity.RuleEntity
import com.example.telegramadmin.data.remote.model.TgMessage

/**
 * Analiza las reglas configuradas por el usuario contra un mensaje entrante
 * y decide qué acción corresponde tomar. No tiene efectos secundarios: no
 * envía mensajes ni escribe en la base de datos, solo devuelve una
 * [EngineDecision] para que el [WorkflowManager] la ejecute.
 */
class DecisionEngine {

    /**
     * @param message mensaje entrante completo (para conocer el chat de origen).
     * @param text texto del mensaje ya extraído (puede diferir si en el futuro se
     *   normaliza, por ejemplo quitando espacios o pasando a minúsculas).
     * @param activeRules reglas actualmente activas, en el orden en que deben evaluarse.
     * @param config configuración vigente del motor.
     */
    fun decide(
        message: TgMessage,
        text: String,
        activeRules: List<RuleEntity>,
        config: EngineConfig
    ): EngineDecision {
        if (!config.autoReplyEnabled) {
            return EngineDecision.Blocked("Respuesta automática desactivada")
        }

        val matchingRules = activeRules.filter { rule ->
            chatAllowed(rule, message.chat.id) && matchesTrigger(rule, text)
        }

        if (matchingRules.isEmpty()) {
            return EngineDecision.Ignore
        }

        val chosen = matchingRules.first()
        return EngineDecision.Reply(
            ruleId = chosen.id,
            ruleName = chosen.name,
            text = chosen.response
        )
    }

    private fun matchesTrigger(rule: RuleEntity, text: String): Boolean =
        when (RuleEntity.MatchType.valueOf(rule.matchType)) {
            RuleEntity.MatchType.CONTAINS -> text.contains(rule.trigger, ignoreCase = true)
            RuleEntity.MatchType.EQUALS -> text.equals(rule.trigger, ignoreCase = true)
            RuleEntity.MatchType.STARTS_WITH -> text.startsWith(rule.trigger, ignoreCase = true)
        }

    private fun chatAllowed(rule: RuleEntity, chatId: Long): Boolean {
        if (rule.allowedChatIds.isBlank()) return true
        return rule.allowedChatIds.split(",")
            .mapNotNull { it.trim().toLongOrNull() }
            .contains(chatId)
    }
}
