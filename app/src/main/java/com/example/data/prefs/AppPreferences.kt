package com.example.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ComicFormat
import com.example.data.model.ReaderScrollMode
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "comic_world_prefs")

data class UserPreferences(
    val languageCode: String = "en",
    val themeMode: ThemeMode = ThemeMode.DARK,
    val readerScrollMode: ReaderScrollMode = ReaderScrollMode.VERTICAL,
    val preferredDownloadFormat: ComicFormat = ComicFormat.WEBP
)

class AppPreferences(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val READER_SCROLL = stringPreferencesKey("reader_scroll_mode")
        val DOWNLOAD_FORMAT = stringPreferencesKey("preferred_download_format")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            languageCode = prefs[Keys.LANGUAGE] ?: "en",
            themeMode = prefs[Keys.THEME_MODE]?.let {
                runCatching { ThemeMode.valueOf(it) }.getOrNull()
            } ?: ThemeMode.DARK,
            readerScrollMode = prefs[Keys.READER_SCROLL]?.let {
                runCatching { ReaderScrollMode.valueOf(it) }.getOrNull()
            } ?: ReaderScrollMode.VERTICAL,
            preferredDownloadFormat = prefs[Keys.DOWNLOAD_FORMAT]?.let {
                runCatching { ComicFormat.valueOf(it) }.getOrNull()
            } ?: ComicFormat.WEBP
        )
    }

    suspend fun setLanguage(code: String) {
        context.dataStore.edit { it[Keys.LANGUAGE] = code }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setReaderScrollMode(mode: ReaderScrollMode) {
        context.dataStore.edit { it[Keys.READER_SCROLL] = mode.name }
    }

    suspend fun setPreferredDownloadFormat(format: ComicFormat) {
        context.dataStore.edit { it[Keys.DOWNLOAD_FORMAT] = format.name }
    }
}
