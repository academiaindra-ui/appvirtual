package com.example.telegramadmin.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.telegramadmin.TelegramAdminApp

/**
 * Tarea periódica de respaldo que consulta getUpdates cuando el
 * BotForegroundService no está corriendo (por ejemplo, si el usuario lo
 * detuvo manualmente). WorkManager decide el intervalo real según las
 * restricciones del sistema (Doze, batería, etc.).
 */
class PollUpdatesWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as TelegramAdminApp
        if (!app.repository.hasStoredToken()) return Result.success()

        return try {
            app.repository.pollUpdatesOnce()
            Result.success()
        } catch (e: Exception) {
            app.logger.error("Error en PollUpdatesWorker", e)
            Result.retry()
        }
    }

    companion object {
        const val WORK_NAME = "poll_updates_periodic"
    }
}
