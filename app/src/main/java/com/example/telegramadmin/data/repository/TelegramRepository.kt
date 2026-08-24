package com.example.telegramadmin.data.repository

import android.content.Context
import com.example.telegramadmin.data.local.dao.ActivityLogDao
import com.example.telegramadmin.data.local.dao.RuleDao
import com.example.telegramadmin.data.local.entity.RuleEntity
import com.example.telegramadmin.data.remote.TelegramApiClient
import com.example.telegramadmin.data.remote.model.BotUser
import com.example.telegramadmin.data.remote.model.TgMessage
import com.example.telegramadmin.engine.EngineEvent
import com.example.telegramadmin.engine.EngineEventBus
import com.example.telegramadmin.engine.ProcessState
import com.example.telegramadmin.engine.StateDetector
import com.example.telegramadmin.engine.WorkflowManager
import com.example.telegramadmin.util.AppLogger
import com.example.telegramadmin.util.SecurePrefs
import kotlinx.coroutines.flow.Flow

sealed class ConnectResult {
    data class Success(val bot: BotUser) : ConnectResult()
    data class Failure(val reason: String) : ConnectResult()
}

/**
 * Punto único de acceso a los datos de la app: combina la Bot API oficial
 * de Telegram con el almacenamiento local (Room) y el motor inteligente
 * (StateDetector + DecisionEngine + ActionExecutor + ResultValidator,
 * orquestados por WorkflowManager).
 * Los ViewModel nunca hablan directamente con Retrofit, con Room ni con
 * el motor.
 */
class TelegramRepository(
    context: Context,
    private val ruleDao: RuleDao,
    private val activityLogDao: ActivityLogDao,
    private val logger: AppLogger,
    private val stateDetector: StateDetector,
    private val workflowManager: WorkflowManager,
    private val eventBus: EngineEventBus
) {
    private val api = TelegramApiClient.service
    private val securePrefs = SecurePrefs(context)

    val rules: Flow<List<RuleEntity>> = ruleDao.observeAll()
    val activityLog = activityLogDao.observeRecent()

    /** Estado del motor en tiempo real, para que el Dashboard lo observe. */
    val engineState = stateDetector.state

    /** Eventos en vivo de cada paso del motor, para la pantalla de monitoreo. */
    val engineEvents: Flow<EngineEvent> = eventBus.events

    var isConnected: Boolean = false
        private set

    // ---------- Conexión ----------

    suspend fun connect(token: String): ConnectResult {
        stateDetector.onConnecting()
        return try {
            val response = api.getMe(token)
            val body = response.body()
            if (response.isSuccessful && body?.ok == true && body.result != null) {
                securePrefs.botToken = token
                isConnected = true
                val username = body.result.username ?: body.result.firstName
                stateDetector.onConnected(username)
                logger.info("Bot conectado como @$username")
                ConnectResult.Success(body.result)
            } else {
                val reason = body?.description ?: "Token inválido o sin respuesta del servidor"
                stateDetector.onError(reason)
                logger.error("Fallo al conectar: $reason")
                ConnectResult.Failure(reason)
            }
        } catch (e: Exception) {
            val reason = e.message ?: "Error de red"
            stateDetector.onError(reason)
            logger.error("Excepción al conectar con Telegram", e)
            ConnectResult.Failure(reason)
        }
    }

    fun disconnect() {
        securePrefs.clear()
        isConnected = false
        stateDetector.onIdle()
        logger.info("Bot desconectado")
    }

    fun getStoredToken(): String? = securePrefs.botToken
    fun hasStoredToken(): Boolean = !securePrefs.botToken.isNullOrBlank()
    fun isAutoReplyEnabled(): Boolean = securePrefs.autoReplyEnabled
    fun setAutoReplyEnabled(enabled: Boolean) { securePrefs.autoReplyEnabled = enabled }

    /** Preferencia de tema (system/light/dark), aplicada de forma síncrona al arrancar la app. */
    var themeMode: String
        get() = securePrefs.themeMode
        set(value) { securePrefs.themeMode = value }

    // ---------- Long polling (getUpdates) ----------

    /**
     * Pide el siguiente lote de actualizaciones a Telegram usando long
     * polling. Cada mensaje entrante se pasa por el motor inteligente
     * (WorkflowManager: detecta el estado, analiza las reglas, decide,
     * ejecuta la respuesta con recuperación ante errores y verifica el
     * resultado). Devuelve la lista de mensajes entrantes para que la capa
     * de UI/servicio pueda, por ejemplo, mostrar una notificación.
     */
    suspend fun pollUpdatesOnce(): List<TgMessage> {
        val token = securePrefs.botToken ?: return emptyList()
        val offset = securePrefs.lastUpdateId.takeIf { it > 0 }?.plus(1)

        stateDetector.onPolling()
        val response = api.getUpdates(token = token, offset = offset)
        val body = response.body() ?: return emptyList()
        if (!body.ok) {
            val reason = body.description ?: "getUpdates falló"
            stateDetector.onError(reason)
            logger.error("getUpdates falló: ${body.description}")
            return emptyList()
        }

        val updates = body.result.orEmpty()
        val incoming = mutableListOf<TgMessage>()

        for (update in updates) {
            securePrefs.lastUpdateId = update.updateId
            val msg = update.message ?: update.channelPost ?: continue
            val text = msg.text ?: continue

            logger.incoming(text, msg.chat.id, msg.chat.displayName)
            incoming.add(msg)

            // El WorkflowManager se encarga de ejecutar la acción (enviar la
            // respuesta si corresponde) y de verificar el resultado; el
            // repositorio ya no envía el mensaje directamente aquí.
            workflowManager.evaluateIncomingMessage(msg, text)
        }

        if (stateDetector.detect() !is ProcessState.Error) {
            stateDetector.onPolling()
        }
        return incoming
    }

    // ---------- Envío ----------

    /**
     * Envía un mensaje a un chat. La usa tanto el envío manual desde la UI
     * como el [com.example.telegramadmin.engine.ActionExecutor] del motor
     * (a través del [com.example.telegramadmin.engine.MessageSender] que
     * construye `TelegramAdminApp`).
     */
    suspend fun sendMessage(chatId: Long, text: String, tokenOverride: String? = null): Boolean {
        val token = tokenOverride ?: securePrefs.botToken ?: return false
        return try {
            val response = api.sendMessage(token, chatId, text)
            val body = response.body()
            if (response.isSuccessful && body?.ok == true) {
                logger.outgoing(text, chatId, body.result?.chat?.displayName)
                true
            } else {
                logger.error("No se pudo enviar el mensaje: ${body?.description}")
                false
            }
        } catch (e: Exception) {
            logger.error("Excepción al enviar mensaje", e)
            false
        }
    }

    // ---------- Reglas ----------

    suspend fun saveRule(rule: RuleEntity) = ruleDao.upsert(rule)
    suspend fun deleteRule(rule: RuleEntity) = ruleDao.delete(rule)
    suspend fun getAllRulesOnce(): List<RuleEntity> = ruleDao.getAllOnce()
    suspend fun replaceAllRules(rules: List<RuleEntity>) {
        ruleDao.clearAll()
        ruleDao.upsertAll(rules)
    }
}
