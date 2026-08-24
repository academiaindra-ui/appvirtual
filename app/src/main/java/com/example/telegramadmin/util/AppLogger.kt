package com.example.telegramadmin.util

import android.util.Log
import com.example.telegramadmin.data.local.dao.ActivityLogDao
import com.example.telegramadmin.data.local.entity.ActivityLogEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Sistema de logs de la app: escribe tanto en Logcat (para depuración
 * durante el desarrollo) como en la tabla activity_log de Room (para que
 * el panel de administración pueda mostrar el historial).
 *
 * Nunca recibe ni registra el token del bot; solo eventos de negocio
 * (mensajes entrantes/salientes, reglas disparadas, errores).
 */
class AppLogger(private val dao: ActivityLogDao) {

    private val scope = CoroutineScope(Dispatchers.IO)

    fun info(message: String, chatId: Long? = null, chatTitle: String? = null) =
        write(type = "INFO", message = message, chatId = chatId, chatTitle = chatTitle)

    fun incoming(message: String, chatId: Long, chatTitle: String?) =
        write(type = "INCOMING", message = message, chatId = chatId, chatTitle = chatTitle)

    fun outgoing(message: String, chatId: Long, chatTitle: String?) =
        write(type = "OUTGOING", message = message, chatId = chatId, chatTitle = chatTitle)

    fun ruleTriggered(ruleName: String, chatId: Long, chatTitle: String?) =
        write(
            type = "RULE_TRIGGERED",
            message = "Se disparó la regla '$ruleName'",
            chatId = chatId,
            chatTitle = chatTitle
        )

    fun error(message: String, throwable: Throwable? = null) {
        Log.e(TAG, message, throwable)
        write(type = "ERROR", message = message, isError = true)
    }

    private fun write(
        type: String,
        message: String,
        chatId: Long? = null,
        chatTitle: String? = null,
        isError: Boolean = false
    ) {
        Log.d(TAG, "[$type] $message")
        scope.launch {
            dao.insert(
                ActivityLogEntity(
                    type = type,
                    chatId = chatId,
                    chatTitle = chatTitle,
                    message = message,
                    isError = isError
                )
            )
        }
    }

    companion object {
        private const val TAG = "TelegramAdmin"
    }
}
