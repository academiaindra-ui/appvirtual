package com.example.telegramadmin.data.remote

import com.example.telegramadmin.data.remote.model.BotUser
import com.example.telegramadmin.data.remote.model.SendMessageResult
import com.example.telegramadmin.data.remote.model.TelegramResponse
import com.example.telegramadmin.data.remote.model.Update
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Endpoints oficiales de la Bot API de Telegram que consume la app.
 * El {token} se inserta por ruta y nunca se registra en logs (ver AppLogger).
 *
 * Documentación oficial: https://core.telegram.org/bots/api
 */
interface TelegramApiService {

    @GET("bot{token}/getMe")
    suspend fun getMe(@Path("token") token: String): Response<TelegramResponse<BotUser>>

    @GET("bot{token}/getUpdates")
    suspend fun getUpdates(
        @Path("token") token: String,
        @Query("offset") offset: Long?,
        @Query("timeout") timeoutSeconds: Int = 25,
        @Query("allowed_updates") allowedUpdates: String = "[\"message\",\"channel_post\"]"
    ): Response<TelegramResponse<List<Update>>>

    @GET("bot{token}/sendMessage")
    suspend fun sendMessage(
        @Path("token") token: String,
        @Query("chat_id") chatId: Long,
        @Query("text") text: String,
        @Query("reply_to_message_id") replyToMessageId: Long? = null
    ): Response<TelegramResponse<SendMessageResult>>
}
