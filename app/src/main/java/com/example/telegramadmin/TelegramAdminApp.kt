package com.example.telegramadmin

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import com.example.telegramadmin.data.local.AppDatabase
import com.example.telegramadmin.data.remote.TelegramApiClient
import com.example.telegramadmin.data.repository.TelegramRepository
import com.example.telegramadmin.engine.ActionExecutor
import com.example.telegramadmin.engine.ActivityLogger
import com.example.telegramadmin.engine.ConfigurationManager
import com.example.telegramadmin.engine.DecisionEngine
import com.example.telegramadmin.engine.DefaultResultValidator
import com.example.telegramadmin.engine.EngineActivityLogger
import com.example.telegramadmin.engine.EngineEventBus
import com.example.telegramadmin.engine.MessageSender
import com.example.telegramadmin.engine.ResultValidator
import com.example.telegramadmin.engine.StateDetector
import com.example.telegramadmin.engine.TelegramActionExecutor
import com.example.telegramadmin.engine.WorkflowManager
import com.example.telegramadmin.util.AppLogger
import com.example.telegramadmin.util.SecurePrefs

/**
 * Application class: punto único de creación de la base de datos local,
 * el repositorio, el logger y el motor inteligente (StateDetector,
 * ConfigurationManager, DecisionEngine, ActionExecutor, ResultValidator,
 * EngineEventBus, WorkflowManager, ActivityLogger), para que toda la app
 * comparta las mismas instancias (patrón de inyección de dependencias
 * manual, sin frameworks externos para mantener el proyecto simple).
 */
class TelegramAdminApp : Application() {

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }

    val logger: AppLogger by lazy { AppLogger(database.activityLogDao()) }

    // ---------- Motor inteligente ----------

    private val securePrefs: SecurePrefs by lazy { SecurePrefs(this) }

    val stateDetector: StateDetector by lazy { StateDetector() }

    val configurationManager: ConfigurationManager by lazy {
        ConfigurationManager(context = this, securePrefs = securePrefs)
    }

    val decisionEngine: DecisionEngine by lazy { DecisionEngine() }

    val engineActivityLogger: ActivityLogger by lazy { EngineActivityLogger(logger) }

    val eventBus: EngineEventBus by lazy { EngineEventBus() }

    /**
     * El ActionExecutor necesita poder enviar mensajes reales, pero eso
     * solo lo sabe hacer `TelegramRepository` (que habla con Retrofit). Se
     * resuelve con un `MessageSender` perezoso: para cuando de verdad se
     * invoque (al procesar el primer mensaje), `repository` ya estará
     * inicializado.
     */
    val actionExecutor: ActionExecutor by lazy {
        TelegramActionExecutor(MessageSender { chatId, text -> repository.sendMessage(chatId, text) })
    }

    val resultValidator: ResultValidator by lazy { DefaultResultValidator() }

    val workflowManager: WorkflowManager by lazy {
        WorkflowManager(
            stateDetector = stateDetector,
            configurationManager = configurationManager,
            decisionEngine = decisionEngine,
            ruleDao = database.ruleDao(),
            activityLogger = engineActivityLogger,
            actionExecutor = actionExecutor,
            resultValidator = resultValidator,
            eventBus = eventBus,
            activityLogDao = database.activityLogDao()
        )
    }

    val repository: TelegramRepository by lazy {
        TelegramRepository(
            context = this,
            ruleDao = database.ruleDao(),
            activityLogDao = database.activityLogDao(),
            logger = logger,
            stateDetector = stateDetector,
            workflowManager = workflowManager,
            eventBus = eventBus
        )
    }

    override fun onCreate() {
        super.onCreate()
        applyStoredTheme()
        createNotificationChannel()
    }

    /**
     * Aplica el tema claro/oscuro/sistema guardado ANTES de que se infle
     * cualquier pantalla, para evitar parpadeos. Se lee de forma síncrona
     * de `SecurePrefs` (no del DataStore del motor, que es asíncrono).
     */
    private fun applyStoredTheme() {
        val mode = when (securePrefs.themeMode) {
            SecurePrefs.THEME_LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
            SecurePrefs.THEME_DARK -> AppCompatDelegate.MODE_NIGHT_YES
            else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        }
        AppCompatDelegate.setDefaultNightMode(mode)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Telegram Admin - Servicio",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Notificación persistente del servicio de administración de Telegram"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_ID = "telegram_admin_service"
    }
}
