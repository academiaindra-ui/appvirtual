package com.example.telegramadmin.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Regla de respuesta automática definida por el usuario.
 *
 * @param trigger Texto (o patrón simple) que debe contener el mensaje entrante para disparar la regla.
 * @param response Texto que el bot enviará como respuesta automática.
 * @param matchType Cómo se compara [trigger] contra el mensaje: CONTAINS, EQUALS o STARTS_WITH.
 * @param allowedChatIds Lista de chat_id separados por coma en los que aplica la regla. Vacío = todos los chats autorizados.
 * @param isActive Si la regla está habilitada.
 */
@Entity(tableName = "rules")
data class RuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val trigger: String,
    val response: String,
    val matchType: String = MatchType.CONTAINS.name,
    val allowedChatIds: String = "",
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
) {
    enum class MatchType { CONTAINS, EQUALS, STARTS_WITH }
}
