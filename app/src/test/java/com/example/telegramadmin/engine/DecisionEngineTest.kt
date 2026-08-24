package com.example.telegramadmin.engine

import com.example.telegramadmin.data.local.entity.RuleEntity
import com.example.telegramadmin.data.remote.model.TgChat
import com.example.telegramadmin.data.remote.model.TgMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DecisionEngineTest {

    private val engine = DecisionEngine()

    private fun message(chatId: Long = 1L) = TgMessage(
        messageId = 1L,
        date = 0L,
        text = "hola",
        chat = TgChat(id = chatId, type = "private")
    )

    private fun config(autoReply: Boolean = true) = EngineConfig(autoReplyEnabled = autoReply)

    @Test
    fun `bloquea cuando la respuesta automatica esta desactivada`() {
        val decision = engine.decide(
            message = message(),
            text = "hola",
            activeRules = emptyList(),
            config = config(autoReply = false)
        )
        assertTrue(decision is EngineDecision.Blocked)
    }

    @Test
    fun `ignora cuando ninguna regla coincide`() {
        val rule = RuleEntity(
            id = 1,
            name = "Despedida",
            trigger = "adios",
            response = "Hasta luego",
            matchType = RuleEntity.MatchType.CONTAINS.name
        )
        val decision = engine.decide(message(), "hola equipo", listOf(rule), config())
        assertEquals(EngineDecision.Ignore, decision)
    }

    @Test
    fun `responde cuando una regla coincide por contains`() {
        val rule = RuleEntity(
            id = 5,
            name = "Bienvenida",
            trigger = "hola",
            response = "¡Hola! ¿En qué puedo ayudarte?",
            matchType = RuleEntity.MatchType.CONTAINS.name
        )
        val decision = engine.decide(message(), "hola equipo", listOf(rule), config())
        val reply = decision as EngineDecision.Reply
        assertEquals(5L, reply.ruleId)
        assertEquals("¡Hola! ¿En qué puedo ayudarte?", reply.text)
    }

    @Test
    fun `respeta la restriccion de chats permitidos`() {
        val rule = RuleEntity(
            id = 2,
            name = "Solo VIP",
            trigger = "hola",
            response = "Bienvenido VIP",
            matchType = RuleEntity.MatchType.CONTAINS.name,
            allowedChatIds = "999"
        )
        val decision = engine.decide(message(chatId = 1L), "hola", listOf(rule), config())
        assertEquals(EngineDecision.Ignore, decision)

        val allowedDecision = engine.decide(message(chatId = 999L), "hola", listOf(rule), config())
        assertTrue(allowedDecision is EngineDecision.Reply)
    }

    @Test
    fun `usa la primera regla que coincide`() {
        val first = RuleEntity(
            id = 1, name = "A", trigger = "hola", response = "primero",
            matchType = RuleEntity.MatchType.CONTAINS.name
        )
        val second = RuleEntity(
            id = 2, name = "B", trigger = "hola", response = "segundo",
            matchType = RuleEntity.MatchType.CONTAINS.name
        )
        val decision = engine.decide(message(), "hola", listOf(first, second), config())
        val reply = decision as EngineDecision.Reply
        assertEquals("primero", reply.text)
    }
}
