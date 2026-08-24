package com.example.telegramadmin.util

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Guarda el token del bot (y otros ajustes sensibles) usando
 * EncryptedSharedPreferences, para no dejar el token en texto plano
 * en el almacenamiento del dispositivo.
 */
class SecurePrefs(context: Context) {

    private val prefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        EncryptedSharedPreferences.create(
            context,
            "secure_prefs",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    var botToken: String?
        get() = prefs.getString(KEY_BOT_TOKEN, null)
        set(value) = prefs.edit().putString(KEY_BOT_TOKEN, value).apply()

    var lastUpdateId: Long
        get() = prefs.getLong(KEY_LAST_UPDATE_ID, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_UPDATE_ID, value).apply()

    var autoReplyEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUTO_REPLY_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_REPLY_ENABLED, value).apply()

    /**
     * Preferencia de tema: "system", "light" u "oscuro" ("dark"). Vive aquí
     * (y no en el DataStore del motor) porque debe leerse de forma
     * síncrona en `TelegramAdminApp.onCreate()`, antes de inflar cualquier
     * pantalla, para evitar parpadeos entre temas.
     */
    var themeMode: String
        get() = prefs.getString(KEY_THEME_MODE, THEME_SYSTEM) ?: THEME_SYSTEM
        set(value) = prefs.edit().putString(KEY_THEME_MODE, value).apply()

    /** Borra el token y los datos de sesión, pero conserva preferencias de UI como el tema. */
    fun clear() {
        val savedTheme = themeMode
        prefs.edit().clear().putString(KEY_THEME_MODE, savedTheme).apply()
    }

    companion object {
        private const val KEY_BOT_TOKEN = "bot_token"
        private const val KEY_LAST_UPDATE_ID = "last_update_id"
        private const val KEY_AUTO_REPLY_ENABLED = "auto_reply_enabled"
        private const val KEY_THEME_MODE = "theme_mode"

        const val THEME_SYSTEM = "system"
        const val THEME_LIGHT = "light"
        const val THEME_DARK = "dark"
    }
}
