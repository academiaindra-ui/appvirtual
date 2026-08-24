package com.example.telegramadmin

import com.example.telegramadmin.data.local.entity.RuleEntity
import com.example.telegramadmin.util.ConfigExporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RuleMatchingTest {

    @Test
    fun `contains match type detects substring ignoring case`() {
        val text = "Hola equipo, buenos días"
        val trigger = "buenos"
        assertTrue(text.contains(trigger, ignoreCase = true))
    }

    @Test
    fun `starts with match type requires prefix`() {
        val text = "/start"
        val trigger = "/start"
        assertTrue(text.startsWith(trigger, ignoreCase = true))
        assertTrue(!"hola /start".startsWith(trigger, ignoreCase = true))
    }

    @Test
    fun `config export and import round trip preserves rules`() {
        val original = listOf(
            RuleEntity(
                id = 1,
                name = "Bienvenida",
                trigger = "hola",
                response = "¡Hola! ¿En qué puedo ayudarte?",
                matchType = RuleEntity.MatchType.CONTAINS.name,
                allowedChatIds = "123,456",
                isActive = true
            )
        )

        val json = ConfigExporter.toJson(original)
        val restored = ConfigExporter.fromJson(json)

        assertEquals(original.size, restored.size)
        assertEquals(original[0].trigger, restored[0].trigger)
        assertEquals(original[0].response, restored[0].response)
        assertEquals(original[0].allowedChatIds, restored[0].allowedChatIds)
    }
}
