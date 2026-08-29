package com.linkecosystem.linkviewer.data.datastore

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.linkecosystem.linkviewer.data.model.ColorMode
import com.linkecosystem.linkviewer.data.model.LibraryView
import com.linkecosystem.linkviewer.data.model.ReadingMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.appSettingsDataStore by preferencesDataStore(name = "app_settings")

/**
 * Global, app-wide preferences backed by Jetpack DataStore (Preferences).
 * Simple key-value pairs — anything more structured lives in Room.
 */
class AppSettings(private val context: Context) {

    data class Settings(
        val theme: ColorMode = ColorMode.DARK,
        val defaultZoom: Float = 1.0f,
        val scrollMode: ReadingMode = ReadingMode.CONTINUOUS,
        val keepScreenOn: Boolean = false,
        val toolbarDelaySeconds: Int = 5,
        // Default to LIST per the spec: "default to a clean organized list layout, not a card grid"
        val libraryView: LibraryView = LibraryView.LIST,
        val showThumbnails: Boolean = true,
        val fullFileAccessRequested: Boolean = false
    )

    private object Keys {
        val THEME = stringPreferencesKey("theme")
        val DEFAULT_ZOOM = floatPreferencesKey("default_zoom")
        val SCROLL_MODE = intPreferencesKey("scroll_mode")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val TOOLBAR_DELAY = intPreferencesKey("toolbar_delay_seconds")
        val LIBRARY_VIEW = intPreferencesKey("library_view")
        val SHOW_THUMBNAILS = booleanPreferencesKey("show_thumbnails")
        val FULL_FILE_ACCESS = booleanPreferencesKey("full_file_access_requested")
    }

    val settings: Flow<Settings> = context.appSettingsDataStore.data.map { prefs ->
        Settings(
            theme = ColorMode.fromName(prefs[Keys.THEME]),
            defaultZoom = prefs[Keys.DEFAULT_ZOOM] ?: 1.0f,
            scrollMode = ReadingMode.from(prefs[Keys.SCROLL_MODE]),
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: false,
            toolbarDelaySeconds = prefs[Keys.TOOLBAR_DELAY] ?: 5,
            libraryView = LibraryView.from(prefs[Keys.LIBRARY_VIEW]),
            showThumbnails = prefs[Keys.SHOW_THUMBNAILS] ?: true,
            fullFileAccessRequested = prefs[Keys.FULL_FILE_ACCESS] ?: false
        )
    }

    suspend fun setTheme(theme: ColorMode) =
        context.appSettingsDataStore.edit { it[Keys.THEME] = theme.name }

    suspend fun setDefaultZoom(zoom: Float) =
        context.appSettingsDataStore.edit { it[Keys.DEFAULT_ZOOM] = zoom }

    suspend fun setScrollMode(mode: ReadingMode) =
        context.appSettingsDataStore.edit { it[Keys.SCROLL_MODE] = mode.value }

    suspend fun setKeepScreenOn(enabled: Boolean) =
        context.appSettingsDataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }

    suspend fun setToolbarDelay(seconds: Int) =
        context.appSettingsDataStore.edit { it[Keys.TOOLBAR_DELAY] = seconds }

    suspend fun setLibraryView(view: LibraryView) =
        context.appSettingsDataStore.edit { it[Keys.LIBRARY_VIEW] = view.value }

    suspend fun setShowThumbnails(enabled: Boolean) =
        context.appSettingsDataStore.edit { it[Keys.SHOW_THUMBNAILS] = enabled }

    suspend fun setFullFileAccessRequested(value: Boolean) =
        context.appSettingsDataStore.edit { it[Keys.FULL_FILE_ACCESS] = value }

    private fun ColorMode.Companion.fromName(name: String?): ColorMode = when (name) {
        ColorMode.SEPIA.name -> ColorMode.SEPIA
        ColorMode.NIGHT.name -> ColorMode.NIGHT
        else -> ColorMode.DARK
    }
}
