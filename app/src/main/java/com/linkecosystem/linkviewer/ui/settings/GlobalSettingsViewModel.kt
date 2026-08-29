package com.linkecosystem.linkviewer.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.linkecosystem.linkviewer.LinkViewerApp
import com.linkecosystem.linkviewer.data.datastore.AppSettings
import com.linkecosystem.linkviewer.data.model.ColorMode
import com.linkecosystem.linkviewer.data.model.LibraryView
import com.linkecosystem.linkviewer.data.model.ReadingMode
import com.linkecosystem.linkviewer.data.repo.LibraryRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GlobalSettingsViewModel(
    private val appSettings: AppSettings,
    private val repository: LibraryRepository
) : ViewModel() {

    val settings: StateFlow<AppSettings.Settings> = appSettings.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings.Settings())

    fun setTheme(theme: ColorMode) = launch { appSettings.setTheme(theme) }

    fun setDefaultZoom(zoom: Float) = launch { appSettings.setDefaultZoom(zoom) }

    fun setScrollMode(mode: ReadingMode) = launch { appSettings.setScrollMode(mode) }

    fun setKeepScreenOn(enabled: Boolean) = launch { appSettings.setKeepScreenOn(enabled) }

    fun setToolbarDelay(seconds: Int) = launch { appSettings.setToolbarDelay(seconds) }

    fun setLibraryView(view: LibraryView) = launch { appSettings.setLibraryView(view) }

    fun setShowThumbnails(enabled: Boolean) = launch { appSettings.setShowThumbnails(enabled) }

    fun setFullFileAccessRequested(value: Boolean) = launch { appSettings.setFullFileAccessRequested(value) }

    fun clearRecent() = launch { repository.clearRecentFiles() }

    fun resetAppData() = launch { repository.resetAppData() }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as LinkViewerApp
                GlobalSettingsViewModel(app.appSettings, app.repository)
            }
        }
    }
}
