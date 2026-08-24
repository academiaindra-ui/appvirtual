package com.example.telegramadmin.data.remote.model

import com.google.gson.annotations.SerializedName

/**
 * Modelos que reflejan el subconjunto de la API oficial de Bots de Telegram
 * (https://core.telegram.org/bots/api) que usa esta app: getMe, getUpdates
 * y sendMessage. Solo se modelan los campos que realmente se usan.
 */

data class TelegramResponse<T>(
    @SerializedName("ok") val ok: Boolean,
    @SerializedName("result") val result: T?,
    @SerializedName("description") val description: String? = null,
    @SerializedName("error_code") val errorCode: Int? = null
)

data class BotUser(
    @SerializedName("id") val id: Long,
    @SerializedName("is_bot") val isBot: Boolean,
    @SerializedName("first_name") val firstName: String,
    @SerializedName("username") val username: String? = null
)

data class Update(
    @SerializedName("update_id") val updateId: Long,
    @SerializedName("message") val message: TgMessage? = null,
    @SerializedName("channel_post") val channelPost: TgMessage? = null
)

data class TgMessage(
    @SerializedName("message_id") val messageId: Long,
    @SerializedName("date") val date: Long,
    @SerializedName("text") val text: String? = null,
    @SerializedName("chat") val chat: TgChat,
    @SerializedName("from") val from: TgUser? = null
)

data class TgChat(
    @SerializedName("id") val id: Long,
    @SerializedName("type") val type: String, // private, group, supergroup, channel
    @SerializedName("title") val title: String? = null,
    @SerializedName("username") val username: String? = null,
    @SerializedName("first_name") val firstName: String? = null
) {
    val displayName: String
        get() = title ?: username ?: firstName ?: id.toString()
}

data class TgUser(
    @SerializedName("id") val id: Long,
    @SerializedName("first_name") val firstName: String,
    @SerializedName("username") val username: String? = null
)

data class SendMessageResult(
    @SerializedName("message_id") val messageId: Long,
    @SerializedName("date") val date: Long,
    @SerializedName("chat") val chat: TgChat
)
