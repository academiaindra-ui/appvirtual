package com.example.telegramadmin.engine

/**
 * Configuración dinámica que gobierna el comportamiento del motor.
 *
 * Se carga y persiste a través de [ConfigurationManager]: una parte vive en
 * `EncryptedSharedPreferences` (lo que ya gestiona `SecurePrefs`, como el
 * interruptor de respuesta automática) y el resto en DataStore.
 */
data class EngineConfig(
    /** Si está desactivado, el DecisionEngine nunca genera una respuesta automática. */
    val autoReplyEnabled: Boolean,

    /** Intervalo, en segundos, entre ciclos de long polling contra getUpdates. */
    val pollIntervalSeconds: Int = DEFAULT_POLL_INTERVAL_SECONDS,

    /** Cuántas entradas de historial se conservan antes de podar las más antiguas. */
    val maxHistoryEntries: Int = DEFAULT_MAX_HISTORY_ENTRIES,

    /** Si es true, el motor se detiene en la primera regla que coincide. */
    val firstMatchOnly: Boolean = true,

    /** Cuántas veces reintenta el [ErrorRecoveryManager] una acción fallida y reintentable. */
    val maxRetries: Int = DEFAULT_MAX_RETRIES,

    /** Espera base (ms) entre reintentos; crece linealmente con el número de intento. */
    val retryBackoffMs: Long = DEFAULT_RETRY_BACKOFF_MS,

    /**
     * Si es true, el motor registra también los mensajes ignorados y cada
     * paso interno del flujo (ejecución, validación, recuperación) en el
     * historial de actividad, además de en Logcat.
     */
    val verboseLogging: Boolean = false
) {
    companion object {
        const val DEFAULT_POLL_INTERVAL_SECONDS = 2
        const val DEFAULT_MAX_HISTORY_ENTRIES = 500
        const val DEFAULT_MAX_RETRIES = 2
        const val DEFAULT_RETRY_BACKOFF_MS = 1_500L
    }
}
