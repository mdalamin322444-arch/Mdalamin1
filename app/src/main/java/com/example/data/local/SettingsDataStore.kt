package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.model.SupportedModel
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "ai_master_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val APP_NAME = stringPreferencesKey("app_name")
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DEFAULT_MODEL = stringPreferencesKey("default_model")
        val FALLBACK_MODEL = stringPreferencesKey("fallback_model")
        val IMAGE_MODEL = stringPreferencesKey("image_model")
        val IMAGE_ASPECT_RATIO = stringPreferencesKey("image_aspect_ratio")
        val AUTO_ROUTING = booleanPreferencesKey("auto_routing")
        val TEAM_COORDINATION = booleanPreferencesKey("team_coordination")
        val AUTO_ERROR_CORRECTION = booleanPreferencesKey("auto_error_correction")
        val CODING_STRICT_REVIEW = booleanPreferencesKey("coding_strict_review")
        val SHOW_PLAN_BEFORE_RUN = booleanPreferencesKey("show_plan_before_run")
        val MAX_RETRIES = intPreferencesKey("max_retries")
        val MEMORY_ENABLED = booleanPreferencesKey("memory_enabled")
        val VOICE_AUTO_SPEAK = booleanPreferencesKey("voice_auto_speak")
        val VOICE_SPEECH_RATE = floatPreferencesKey("voice_speech_rate")
        val DAILY_TOKEN_LIMIT = intPreferencesKey("daily_token_limit")
        val BACKUP_INCLUDE_MEMORY = booleanPreferencesKey("backup_include_memory")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(
            appName = prefs[Keys.APP_NAME]?.takeIf { it.isNotBlank() } ?: "AI Master 100",
            language = AppLanguage.entries.find { it.code == prefs[Keys.LANGUAGE] } ?: AppLanguage.BENGALI,
            themeMode = ThemeMode.entries.find { it.code == prefs[Keys.THEME_MODE] } ?: ThemeMode.DARK,
            defaultModel = prefs[Keys.DEFAULT_MODEL] ?: SupportedModel.HYDROGEN.id,
            fallbackModel = prefs[Keys.FALLBACK_MODEL] ?: SupportedModel.FLASH_LITE.id,
            imageModel = prefs[Keys.IMAGE_MODEL] ?: SupportedModel.IMAGE_NANO.id,
            imageAspectRatio = prefs[Keys.IMAGE_ASPECT_RATIO] ?: "1:1",
            autoRouting = prefs[Keys.AUTO_ROUTING] ?: true,
            teamCoordination = prefs[Keys.TEAM_COORDINATION] ?: true,
            autoErrorCorrection = prefs[Keys.AUTO_ERROR_CORRECTION] ?: true,
            codingStrictReview = prefs[Keys.CODING_STRICT_REVIEW] ?: true,
            showPlanBeforeRun = prefs[Keys.SHOW_PLAN_BEFORE_RUN] ?: true,
            maxRetries = (prefs[Keys.MAX_RETRIES] ?: 2).coerceIn(0, 5),
            memoryEnabled = prefs[Keys.MEMORY_ENABLED] ?: true,
            voiceAutoSpeak = prefs[Keys.VOICE_AUTO_SPEAK] ?: false,
            voiceSpeechRate = (prefs[Keys.VOICE_SPEECH_RATE] ?: 1.0f).coerceIn(0.6f, 1.8f),
            dailyTokenLimit = (prefs[Keys.DAILY_TOKEN_LIMIT] ?: 150000).coerceIn(10000, 2000000),
            backupIncludeMemory = prefs[Keys.BACKUP_INCLUDE_MEMORY] ?: true
        )
    }

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        context.settingsDataStore.edit { prefs ->
            val current = AppSettings(
                appName = prefs[Keys.APP_NAME]?.takeIf { it.isNotBlank() } ?: "AI Master 100",
                language = AppLanguage.entries.find { it.code == prefs[Keys.LANGUAGE] } ?: AppLanguage.BENGALI,
                themeMode = ThemeMode.entries.find { it.code == prefs[Keys.THEME_MODE] } ?: ThemeMode.DARK,
                defaultModel = prefs[Keys.DEFAULT_MODEL] ?: SupportedModel.HYDROGEN.id,
                fallbackModel = prefs[Keys.FALLBACK_MODEL] ?: SupportedModel.FLASH_LITE.id,
                imageModel = prefs[Keys.IMAGE_MODEL] ?: SupportedModel.IMAGE_NANO.id,
                imageAspectRatio = prefs[Keys.IMAGE_ASPECT_RATIO] ?: "1:1",
                autoRouting = prefs[Keys.AUTO_ROUTING] ?: true,
                teamCoordination = prefs[Keys.TEAM_COORDINATION] ?: true,
                autoErrorCorrection = prefs[Keys.AUTO_ERROR_CORRECTION] ?: true,
                codingStrictReview = prefs[Keys.CODING_STRICT_REVIEW] ?: true,
                showPlanBeforeRun = prefs[Keys.SHOW_PLAN_BEFORE_RUN] ?: true,
                maxRetries = prefs[Keys.MAX_RETRIES] ?: 2,
                memoryEnabled = prefs[Keys.MEMORY_ENABLED] ?: true,
                voiceAutoSpeak = prefs[Keys.VOICE_AUTO_SPEAK] ?: false,
                voiceSpeechRate = prefs[Keys.VOICE_SPEECH_RATE] ?: 1.0f,
                dailyTokenLimit = prefs[Keys.DAILY_TOKEN_LIMIT] ?: 150000,
                backupIncludeMemory = prefs[Keys.BACKUP_INCLUDE_MEMORY] ?: true
            )
            val next = transform(current)
            prefs[Keys.APP_NAME] = next.appName.trim().ifEmpty { "AI Master 100" }
            prefs[Keys.LANGUAGE] = next.language.code
            prefs[Keys.THEME_MODE] = next.themeMode.code
            prefs[Keys.DEFAULT_MODEL] = next.defaultModel
            prefs[Keys.FALLBACK_MODEL] = next.fallbackModel
            prefs[Keys.IMAGE_MODEL] = next.imageModel
            prefs[Keys.IMAGE_ASPECT_RATIO] = next.imageAspectRatio
            prefs[Keys.AUTO_ROUTING] = next.autoRouting
            prefs[Keys.TEAM_COORDINATION] = next.teamCoordination
            prefs[Keys.AUTO_ERROR_CORRECTION] = next.autoErrorCorrection
            prefs[Keys.CODING_STRICT_REVIEW] = next.codingStrictReview
            prefs[Keys.SHOW_PLAN_BEFORE_RUN] = next.showPlanBeforeRun
            prefs[Keys.MAX_RETRIES] = next.maxRetries.coerceIn(0, 5)
            prefs[Keys.MEMORY_ENABLED] = next.memoryEnabled
            prefs[Keys.VOICE_AUTO_SPEAK] = next.voiceAutoSpeak
            prefs[Keys.VOICE_SPEECH_RATE] = next.voiceSpeechRate.coerceIn(0.6f, 1.8f)
            prefs[Keys.DAILY_TOKEN_LIMIT] = next.dailyTokenLimit.coerceIn(10000, 2000000)
            prefs[Keys.BACKUP_INCLUDE_MEMORY] = next.backupIncludeMemory
        }
    }
}
