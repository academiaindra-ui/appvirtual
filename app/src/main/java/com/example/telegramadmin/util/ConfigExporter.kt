package com.example.telegramadmin.util

import com.example.telegramadmin.data.local.entity.RuleEntity
import com.example.telegramadmin.engine.EngineConfig
import com.google.gson.GsonBuilder
import com.google.gson.annotations.SerializedName

/**
 * Formato de archivo para exportar/importar la configuración desde el
 * panel de administración. Deliberadamente NO incluye el token del bot,
 * para que un archivo de configuración se pueda compartir sin exponer
 * credenciales.
 */
data class ConfigFile(
    @SerializedName("version") val version: Int = 1,
    @SerializedName("exported_at") val exportedAt: Long = System.currentTimeMillis(),
    @SerializedName("rules") val rules: List<ExportedRule>
)

data class ExportedRule(
    @SerializedName("name") val name: String,
    @SerializedName("trigger") val trigger: String,
    @SerializedName("response") val response: String,
    @SerializedName("match_type") val matchType: String,
    @SerializedName("allowed_chat_ids") val allowedChatIds: String,
    @SerializedName("is_active") val isActive: Boolean
)

/**
 * Formato ampliado usado por la pantalla de Configuración: incluye tanto
 * las reglas como los parámetros del motor y la preferencia de tema.
 * Sigue sin incluir el token del bot ni ningún dato de conexión.
 */
data class FullConfigFile(
    @SerializedName("version") val version: Int = 2,
    @SerializedName("exported_at") val exportedAt: Long = System.currentTimeMillis(),
    @SerializedName("theme_mode") val themeMode: String,
    @SerializedName("engine") val engine: ExportedEngineConfig,
    @SerializedName("rules") val rules: List<ExportedRule>
)

data class ExportedEngineConfig(
    @SerializedName("poll_interval_seconds") val pollIntervalSeconds: Int,
    @SerializedName("max_history_entries") val maxHistoryEntries: Int,
    @SerializedName("first_match_only") val firstMatchOnly: Boolean,
    @SerializedName("max_retries") val maxRetries: Int,
    @SerializedName("retry_backoff_ms") val retryBackoffMs: Long,
    @SerializedName("verbose_logging") val verboseLogging: Boolean
)

/** Resultado de importar un archivo de configuración completo. */
data class FullConfig(
    val themeMode: String,
    val engineConfig: EngineConfig,
    val rules: List<RuleEntity>
)

object ConfigExporter {

    private val gson = GsonBuilder().setPrettyPrinting().create()

    // ---------- Solo reglas (usado por la pantalla de Reglas) ----------

    fun toJson(rules: List<RuleEntity>): String {
        val exported = rules.map(::toExported)
        return gson.toJson(ConfigFile(rules = exported))
    }

    /** @throws Exception si el JSON no tiene el formato esperado. */
    fun fromJson(json: String): List<RuleEntity> {
        val config = gson.fromJson(json, ConfigFile::class.java)
            ?: throw IllegalArgumentException("Archivo vacío o inválido")
        return config.rules.map(::toEntity)
    }

    // ---------- Configuración completa (usado por la pantalla de Configuración) ----------

    fun toFullJson(rules: List<RuleEntity>, engineConfig: EngineConfig, themeMode: String): String {
        val full = FullConfigFile(
            themeMode = themeMode,
            engine = ExportedEngineConfig(
                pollIntervalSeconds = engineConfig.pollIntervalSeconds,
                maxHistoryEntries = engineConfig.maxHistoryEntries,
                firstMatchOnly = engineConfig.firstMatchOnly,
                maxRetries = engineConfig.maxRetries,
                retryBackoffMs = engineConfig.retryBackoffMs,
                verboseLogging = engineConfig.verboseLogging
            ),
            rules = rules.map(::toExported)
        )
        return gson.toJson(full)
    }

    /** @throws Exception si el JSON no tiene el formato esperado. */
    fun fromFullJson(json: String): FullConfig {
        val full = gson.fromJson(json, FullConfigFile::class.java)
            ?: throw IllegalArgumentException("Archivo vacío o inválido")
        return FullConfig(
            themeMode = full.themeMode,
            engineConfig = EngineConfig(
                autoReplyEnabled = true, // el interruptor de auto-respuesta no se exporta: es de sesión
                pollIntervalSeconds = full.engine.pollIntervalSeconds,
                maxHistoryEntries = full.engine.maxHistoryEntries,
                firstMatchOnly = full.engine.firstMatchOnly,
                maxRetries = full.engine.maxRetries,
                retryBackoffMs = full.engine.retryBackoffMs,
                verboseLogging = full.engine.verboseLogging
            ),
            rules = full.rules.map(::toEntity)
        )
    }

    private fun toExported(rule: RuleEntity) = ExportedRule(
        name = rule.name,
        trigger = rule.trigger,
        response = rule.response,
        matchType = rule.matchType,
        allowedChatIds = rule.allowedChatIds,
        isActive = rule.isActive
    )

    private fun toEntity(rule: ExportedRule) = RuleEntity(
        name = rule.name,
        trigger = rule.trigger,
        response = rule.response,
        matchType = rule.matchType,
        allowedChatIds = rule.allowedChatIds,
        isActive = rule.isActive
    )
}
