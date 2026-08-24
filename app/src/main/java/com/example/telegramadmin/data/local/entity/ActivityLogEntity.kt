package com.example.telegramadmin.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Registro de un evento del sistema: mensaje recibido, mensaje enviado,
 * regla disparada, error de conexión, etc. Sirve como historial de
 * actividad para el panel de administración.
 */
@Entity(tableName = "activity_log")
data class ActivityLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val type: String,      // INCOMING, OUTGOING, RULE_TRIGGERED, ERROR, INFO
    val chatId: Long? = null,
    val chatTitle: String? = null,
    val message: String,
    val isError: Boolean = false
)
