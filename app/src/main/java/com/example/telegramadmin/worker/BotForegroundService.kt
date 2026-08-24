package com.example.telegramadmin.worker

import android.app.Notification
import android.app.Service
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.telegramadmin.R
import com.example.telegramadmin.TelegramAdminApp
import com.example.telegramadmin.ui.main.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import android.os.IBinder

/**
 * Servicio en primer plano que mantiene un ciclo de long polling contra
 * getUpdates mientras el usuario quiera que el bot esté "escuchando"
 * activamente (ver botón Conectar/Desconectar del panel).
 *
 * Usa exclusivamente la API oficial de Bots de Telegram vía [TelegramAdminApp.repository];
 * no interactúa con la app oficial de Telegram ni con cuentas de usuario.
 */
class BotForegroundService : Service() {

    private var job: Job? = null
    private val scope = CoroutineScope(Dispatchers.IO)

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIFICATION_ID, buildNotification())
        startPollingLoop()
        return START_STICKY
    }

    private fun startPollingLoop() {
        if (job?.isActive == true) return
        val app = application as TelegramAdminApp
        job = scope.launch {
            while (true) {
                try {
                    app.repository.pollUpdatesOnce()
                } catch (e: Exception) {
                    app.logger.error("Error en el bucle de polling del servicio", e)
                    delay(5_000)
                }
            }
        }
    }

    private fun buildNotification(): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = android.app.PendingIntent.getActivity(
            this, 0, openAppIntent,
            android.app.PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, TelegramAdminApp.CHANNEL_ID)
            .setContentTitle(getString(R.string.app_name))
            .setContentText("Escuchando mensajes de Telegram…")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        job?.cancel()
        scope.cancel()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val NOTIFICATION_ID = 42
    }
}
