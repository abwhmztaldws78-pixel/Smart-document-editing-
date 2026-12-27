package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(name = "smart_doc_prefs")

enum class AppLanguage(val code: String, val isRtl: Boolean) {
    ARABIC("ar", true),
    ENGLISH("en", false);

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: ARABIC
    }
}

enum class ThemeMode {
    SYSTEM, LIGHT, DARK;

    companion object {
        fun fromName(name: String?): ThemeMode =
            entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}

enum class AppColorPalette(val key: String) {
    EMERALD("emerald"),
    ROYAL_BLUE("royal_blue"),
    BURGUNDY("burgundy"),
    PURPLE("purple"),
    FOREST("forest"),
    OBSIDIAN("obsidian");

    companion object {
        fun fromKey(key: String?): AppColorPalette =
            entries.firstOrNull { it.key == key } ?: EMERALD
    }
}

enum class AiProviderType {
    FIREBASE_GEMINI,
    CUSTOM_OPENAI_COMPATIBLE;

    companion object {
        fun fromName(name: String?): AiProviderType =
            entries.firstOrNull { it.name == name } ?: FIREBASE_GEMINI
    }
}

enum class OcrLanguage(val code: String) {
    ARABIC("ar"),
    ENGLISH("en"),
    BILINGUAL("ar+en");

    companion object {
        fun fromCode(code: String?): OcrLanguage =
            entries.firstOrNull { it.code == code } ?: BILINGUAL
    }
}

data class UserPreferences(
    val language: AppLanguage = AppLanguage.ARABIC,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val colorPalette: AppColorPalette = AppColorPalette.EMERALD,
    val aiProvider: AiProviderType = AiProviderType.FIREBASE_GEMINI,
    val customEndpointUrl: String = "https://api.openai.com/v1/chat/completions",
    val customModelName: String = "gpt-4o-mini",
    val autoSaveEnabled: Boolean = true,
    val defaultOcrLanguage: OcrLanguage = OcrLanguage.BILINGUAL,
    val defaultFontKey: String = "ibm_plex_sans_arabic"
)

class AppPreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("app_language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val COLOR_PALETTE = stringPreferencesKey("app_color_palette")
        val AI_PROVIDER = stringPreferencesKey("ai_provider")
        val CUSTOM_ENDPOINT = stringPreferencesKey("custom_ai_endpoint")
        val CUSTOM_MODEL = stringPreferencesKey("custom_ai_model")
        val AUTO_SAVE = booleanPreferencesKey("auto_save_enabled")
        val OCR_LANG = stringPreferencesKey("default_ocr_language")
        val DEFAULT_FONT = stringPreferencesKey("default_font_key")
    }

    val preferencesFlow: Flow<UserPreferences> = context.appDataStore.data.map { prefs ->
        UserPreferences(
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
            themeMode = ThemeMode.fromName(prefs[Keys.THEME_MODE]),
            colorPalette = AppColorPalette.fromKey(prefs[Keys.COLOR_PALETTE]),
            aiProvider = AiProviderType.fromName(prefs[Keys.AI_PROVIDER]),
            customEndpointUrl = prefs[Keys.CUSTOM_ENDPOINT]
                ?: "https://api.openai.com/v1/chat/completions",
            customModelName = prefs[Keys.CUSTOM_MODEL] ?: "gpt-4o-mini",
            autoSaveEnabled = prefs[Keys.AUTO_SAVE] ?: true,
            defaultOcrLanguage = OcrLanguage.fromCode(prefs[Keys.OCR_LANG]),
            defaultFontKey = prefs[Keys.DEFAULT_FONT] ?: "ibm_plex_sans_arabic"
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.appDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.appDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setColorPalette(palette: AppColorPalette) {
        context.appDataStore.edit { it[Keys.COLOR_PALETTE] = palette.key }
    }

    suspend fun setAiProvider(provider: AiProviderType) {
        context.appDataStore.edit { it[Keys.AI_PROVIDER] = provider.name }
    }

    suspend fun setCustomAiConfig(endpointUrl: String, modelName: String) {
        context.appDataStore.edit {
            it[Keys.CUSTOM_ENDPOINT] = endpointUrl.trim()
            it[Keys.CUSTOM_MODEL] = modelName.trim()
        }
    }

    suspend fun setAutoSaveEnabled(enabled: Boolean) {
        context.appDataStore.edit { it[Keys.AUTO_SAVE] = enabled }
    }

    suspend fun setDefaultOcrLanguage(lang: OcrLanguage) {
        context.appDataStore.edit { it[Keys.OCR_LANG] = lang.code }
    }

    suspend fun setDefaultFontKey(fontKey: String) {
        context.appDataStore.edit { it[Keys.DEFAULT_FONT] = fontKey }
    }
}
