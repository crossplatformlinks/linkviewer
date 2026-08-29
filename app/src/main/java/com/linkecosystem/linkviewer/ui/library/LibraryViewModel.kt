package com.linkecosystem.linkviewer.ui.library

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.linkecosystem.linkviewer.LinkViewerApp
import com.linkecosystem.linkviewer.data.datastore.AppSettings
import com.linkecosystem.linkviewer.data.model.LibraryView
import com.linkecosystem.linkviewer.data.model.PdfDocument
import com.linkecosystem.linkviewer.data.repo.LibraryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class SortKey { NAME, DATE_MODIFIED, DATE_ADDED, SIZE, LAST_OPENED }

data class LibraryUiState(
    val documents: List<PdfDocument> = emptyList(),
    val recent: List<PdfDocument> = emptyList(),
    val loading: Boolean = false,
    val hasPermission: Boolean = true
)

class LibraryViewModel(
    private val repository: LibraryRepository,
    private val appSettings: AppSettings
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortKey = MutableStateFlow(SortKey.NAME)
    val sortKey: StateFlow<SortKey> = _sortKey.asStateFlow()

    private val _sortDescending = MutableStateFlow(false)
    val sortDescending: StateFlow<Boolean> = _sortDescending.asStateFlow()

    val libraryView: StateFlow<LibraryView> = appSettings.settings
        .map { it.libraryView }
        .stateIn(viewModelScope, SharingStarted.Eagerly, LibraryView.GRID)

    val showThumbnails: StateFlow<Boolean> = appSettings.settings
        .map { it.showThumbnails }
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    private val allDocuments = repository.observeAllDocuments()

    val recentFiles = repository.observeRecent()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val uiState: StateFlow<LibraryUiState> = combine(
        allDocuments,
        searchQuery,
        sortKey,
        sortDescending,
        recentFiles
    ) { docs, query, sort, desc, recent ->
        val filtered = docs.filter {
            query.isBlank() || it.filename.contains(query, ignoreCase = true)
        }.sortedWith(comparator(sort))
        LibraryUiState(
            documents = if (desc) filtered.asReversed() else filtered,
            recent = recent
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LibraryUiState())

    private fun comparator(key: SortKey) = compareBy<PdfDocument> {
        when (key) {
            SortKey.NAME -> it.filename.lowercase()
            SortKey.DATE_MODIFIED -> it.dateModified
            SortKey.DATE_ADDED -> it.dateAdded
            SortKey.SIZE -> it.fileSize
            SortKey.LAST_OPENED -> it.lastOpened
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSortKey(key: SortKey) {
        if (_sortKey.value == key) _sortDescending.value = !_sortDescending.value
        else {
            _sortKey.value = key
            _sortDescending.value = false
        }
    }

    fun toggleViewMode() {
        viewModelScope.launch {
            appSettings.setLibraryView(
                if (libraryView.value == LibraryView.GRID) LibraryView.LIST else LibraryView.GRID
            )
        }
    }

    fun refresh() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.refreshLibrary()
        }
    }

    fun openDocument(id: Long) {
        viewModelScope.launch {
            repository.markOpened(id)
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as LinkViewerApp
                LibraryViewModel(app.repository, app.appSettings)
            }
        }
    }
}
