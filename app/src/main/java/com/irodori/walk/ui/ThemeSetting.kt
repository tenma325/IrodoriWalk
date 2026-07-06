package com.irodori.walk.ui

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** 彩りのテーマ。CLASSIC=白黒マップ+鮮やかな軌跡、PASTEL=パステルマップ+水彩風の軌跡 */
enum class MapColorTheme { CLASSIC, PASTEL }

private val Context.dataStore by preferencesDataStore(name = "settings")
private val THEME_KEY = stringPreferencesKey("map_color_theme")

object ThemeSetting {
    fun flow(context: Context): Flow<MapColorTheme> =
        context.dataStore.data.map { prefs ->
            prefs[THEME_KEY]?.let { runCatching { MapColorTheme.valueOf(it) }.getOrNull() }
                ?: MapColorTheme.CLASSIC
        }

    suspend fun set(context: Context, theme: MapColorTheme) {
        context.dataStore.edit { it[THEME_KEY] = theme.name }
    }
}
