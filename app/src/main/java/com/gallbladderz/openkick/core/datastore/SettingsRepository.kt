/*
 * SPDX-FileCopyrightText: 2026 Gallbladderz
 * SPDX-License-Identifier: GPL-3.0-or-later
 */



package com.gallbladderz.openkick.core.datastore

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.datastore.core.CorruptionException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.util.Locale

val Context.dataStore by preferencesDataStore(name = "kick_settings")

/**
 * 容错读取：偏好文件损坏或 IO 异常时返回空偏好（各 flow 自动落到默认值），
 * 避免坏数据导致应用启动即崩溃（曾有 release 包因旧数据损坏闪退）。
 */
private fun Context.safeData(): Flow<androidx.datastore.preferences.core.Preferences> =
    dataStore.data.catch { e ->
        if (e is CorruptionException || e is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
        else throw e
    }

class SettingsRepository(private val context: Context) {

    companion object {
        private val HIDE_SLOTS_KEY = booleanPreferencesKey("hide_slots")
        private val HIDE_POOLS_KEY = booleanPreferencesKey("hide_pools")
        private val HIDE_CRYPTO_KEY = booleanPreferencesKey("hide_crypto")
        private val SELECTED_LANGUAGES = stringSetPreferencesKey("selected_languages")
        private val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        private val APP_THEME = stringPreferencesKey("app_theme")
        private val APP_ACCENT = stringPreferencesKey("app_accent")
        private val USE_DYNAMIC_COLORS = booleanPreferencesKey("use_dynamic_colors")
        private val HOME_GRID_MODE = booleanPreferencesKey("home_grid_mode")
        private val HOME_STREAM_SORT = stringPreferencesKey("home_stream_sort")
        private val CHAT_TEXT_SCALE = intPreferencesKey("chat_text_scale_percent")
        private val CHAT_GLOBAL_BADGES = booleanPreferencesKey("chat_global_badges")
        private val CHAT_CHANNEL_BADGES = booleanPreferencesKey("chat_channel_badges")
        private val CHAT_OFFICIAL_NAME_COLOR = booleanPreferencesKey("chat_official_name_color")
        private val CHAT_ANIMATED_EMOTES = booleanPreferencesKey("chat_animated_emotes")
        private val CHAT_DANMAKU_ENABLED = booleanPreferencesKey("chat_danmaku_enabled")
        private val CHAT_DANMAKU_SPEED = intPreferencesKey("chat_danmaku_speed")
        private val CHAT_DANMAKU_SIZE = intPreferencesKey("chat_danmaku_size")
        private val CHAT_DANMAKU_OPACITY = intPreferencesKey("chat_danmaku_opacity_percent")
        private val CHAT_DANMAKU_AREA = intPreferencesKey("chat_danmaku_area_percent")
        private val CHAT_DANMAKU_DENSITY = stringPreferencesKey("chat_danmaku_density")
        private val DEFAULT_FOLLOWS_SEEDED = booleanPreferencesKey("default_follows_seeded")
    }

    val chatSettingsFlow: Flow<ChatSettings> = context.safeData().map { preferences ->
        ChatSettings(
            textScale = ((preferences[CHAT_TEXT_SCALE] ?: 100) / 100f).coerceIn(0.85f, 1.3f),
            showGlobalBadges = preferences[CHAT_GLOBAL_BADGES] ?: true,
            showChannelBadges = preferences[CHAT_CHANNEL_BADGES] ?: true,
            useOfficialNameColor = preferences[CHAT_OFFICIAL_NAME_COLOR] ?: true,
            animatedEmotes = preferences[CHAT_ANIMATED_EMOTES] ?: true,
            danmakuEnabled = preferences[CHAT_DANMAKU_ENABLED] ?: false,
            danmakuSpeed = preferences[CHAT_DANMAKU_SPEED] ?: 10,
            danmakuSize = preferences[CHAT_DANMAKU_SIZE] ?: 18,
            danmakuOpacity = ((preferences[CHAT_DANMAKU_OPACITY] ?: 85) / 100f),
            danmakuArea = preferences[CHAT_DANMAKU_AREA] ?: 100,
            danmakuDensity = preferences[CHAT_DANMAKU_DENSITY] ?: "normal"
        )
    }

    suspend fun setChatSettings(settings: ChatSettings) {
        context.dataStore.edit {
            it[CHAT_TEXT_SCALE] = (settings.textScale * 100).toInt().coerceIn(85, 130)
            it[CHAT_GLOBAL_BADGES] = settings.showGlobalBadges
            it[CHAT_CHANNEL_BADGES] = settings.showChannelBadges
            it[CHAT_OFFICIAL_NAME_COLOR] = settings.useOfficialNameColor
            it[CHAT_ANIMATED_EMOTES] = settings.animatedEmotes
            it[CHAT_DANMAKU_ENABLED] = settings.danmakuEnabled
            it[CHAT_DANMAKU_SPEED] = settings.danmakuSpeed.coerceIn(4, 20)
            it[CHAT_DANMAKU_SIZE] = settings.danmakuSize.coerceIn(14, 38)
            it[CHAT_DANMAKU_OPACITY] = (settings.danmakuOpacity * 100).toInt().coerceIn(20, 100)
            it[CHAT_DANMAKU_AREA] = settings.danmakuArea.coerceIn(25, 100)
            it[CHAT_DANMAKU_DENSITY] = settings.danmakuDensity
        }
    }

    val defaultFollowsSeededFlow: Flow<Boolean> = context.safeData().map { it[DEFAULT_FOLLOWS_SEEDED] ?: false }

    suspend fun setDefaultFollowsSeeded(value: Boolean) {
        context.dataStore.edit { it[DEFAULT_FOLLOWS_SEEDED] = value }
    }

    val homeGridModeFlow: Flow<Boolean> = context.safeData().map { preferences ->
        preferences[HOME_GRID_MODE] ?: false
    }

    suspend fun setHomeGridMode(isGridMode: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[HOME_GRID_MODE] = isGridMode
        }
    }

    val homeStreamSortFlow: Flow<String> = context.safeData().map { preferences ->
        preferences[HOME_STREAM_SORT] ?: "viewer_count_desc"
    }

    suspend fun setHomeStreamSort(sort: String) {
        context.dataStore.edit { preferences ->
            preferences[HOME_STREAM_SORT] = sort
        }
    }

    val appThemeFlow: Flow<AppTheme> = context.safeData().map { preferences ->
        // 旧版本残留的主题名（枚举改名/删除）不能让应用启动崩溃
        preferences[APP_THEME]?.let { name ->
            AppTheme.entries.firstOrNull { it.name == name }
        } ?: AppTheme.DARK
    }

    suspend fun setAppTheme(theme: AppTheme) {
        context.dataStore.edit { preferences ->
            preferences[APP_THEME] = theme.name
        }
    }

    val appAccentFlow: Flow<AppAccent> = context.safeData().map { preferences ->
        val accentName = preferences[APP_ACCENT] ?: AppAccent.MAUVE.name
        try {
            AppAccent.valueOf(accentName)
        } catch (e: IllegalArgumentException) {
            AppAccent.MAUVE
        }
    }

    suspend fun setAppAccent(accent: AppAccent) {
        context.dataStore.edit { preferences ->
            preferences[APP_ACCENT] = accent.name
        }
    }

    val useDynamicColorsFlow: Flow<Boolean> = context.safeData().map { preferences ->
        preferences[USE_DYNAMIC_COLORS] ?: false
    }

    suspend fun setUseDynamicColors(use: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[USE_DYNAMIC_COLORS] = use
        }
    }

    val notificationsEnabledFlow: Flow<Boolean> = context.safeData().map { preferences ->
        preferences[NOTIFICATIONS_ENABLED] ?: true
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[NOTIFICATIONS_ENABLED] = enabled
        }
    }

    val hideSlotsFlow: Flow<Boolean> = context.safeData().map { preferences ->
        preferences[HIDE_SLOTS_KEY] ?: false
    }

    suspend fun setHideSlots(hide: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[HIDE_SLOTS_KEY] = hide
        }
    }

    val hidePoolsFlow: Flow<Boolean> = context.safeData().map { preferences ->
        preferences[HIDE_POOLS_KEY] ?: false
    }

    suspend fun setHidePools(hide: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[HIDE_POOLS_KEY] = hide
        }
    }

    val hideCryptoFlow: Flow<Boolean> = context.safeData().map { preferences ->
        preferences[HIDE_CRYPTO_KEY] ?: false
    }

    suspend fun setHideCrypto(hide: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[HIDE_CRYPTO_KEY] = hide
        }
    }

    val selectedLanguagesFlow: Flow<Set<String>> =
        context.safeData().map { preferences ->
            preferences[SELECTED_LANGUAGES]
                ?: setOf(Locale.getDefault().language)
        }

    suspend fun updateSelectedLanguages(languages: Set<String>) {
        context.dataStore.edit { preferences ->
            preferences[SELECTED_LANGUAGES] = languages
        }
    }
}
