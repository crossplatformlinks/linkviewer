package com.linkecosystem.linkviewer.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.linkecosystem.linkviewer.data.datastore.AppSettings
import com.linkecosystem.linkviewer.data.model.LibraryView
import com.linkecosystem.linkviewer.data.model.PdfDocument
import com.linkecosystem.linkviewer.data.repo.LibraryRepository
import com.linkecosystem.linkviewer.utils.AppLogger
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class SortKey { NAME, DATE_MODIFIED, DATE_ADDED, SIZE, LAST_OPENED }

data class LibraryUiState(
    val documents: List<PdfDocument> = emptyList(),
    val isLoading: Boolean = false
)

class LibraryViewModel(
    private val repository: LibraryRepository,
    private val settings: AppSettings
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    val libraryView = settings.settings.map { it.libraryView }.stateIn(viewModelScope, SharingStarted.Eagerly, LibraryView.LIST)
    val showThumbnails = settings.settings.map { it.showThumbnails }.stateIn(viewModelScope, SharingStarted.Eagerly, true)

    // Sort state is ViewModel-local (not persisted)
    val sortKey = MutableStateFlow(SortKey.DATE_MODIFIED)

    // Recent files (for RecentFragment)
    val rawRecentFiles = repository.observeRecent()
    val recentFiles = combine(rawRecentFiles, _searchQuery) { docs, query ->
        if (query.isBlank()) docs else docs.filter { it.filename.contains(query, ignoreCase = true) }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // All library documents with search+sort applied (for LibraryFragment)
    val uiState: StateFlow<LibraryUiState> = combine(
        repository.observeAllDocuments(), _searchQuery, sortKey
    ) { docs, query, sort ->
        val filtered = if (query.isBlank()) docs else docs.filter { it.filename.contains(query, ignoreCase = true) }
        LibraryUiState(documents = filtered.sortedWith(comparator(sort)))
    }.stateIn(viewModelScope, SharingStarted.Lazily, LibraryUiState())

    private fun comparator(key: SortKey) = compareBy<PdfDocument> {
        when (key) {
            SortKey.NAME          -> it.filename.lowercase()
            SortKey.DATE_MODIFIED -> -it.dateModified
            SortKey.DATE_ADDED    -> -it.dateAdded
            SortKey.SIZE          -> -it.fileSize
            SortKey.LAST_OPENED   -> -it.lastOpened
        }
    }

    fun setSearchQuery(query: String) { _searchQuery.value = query }

    fun setSortKey(key: SortKey) { sortKey.value = key }

    fun toggleViewMode() = viewModelScope.launch {
        settings.setLibraryView(if (libraryView.value == LibraryView.GRID) LibraryView.LIST else LibraryView.GRID)
    }

    // Recent-management (used by RecentFragment)
    fun removeRecentFiles(ids: Set<Long>) {
        viewModelScope.launch { repository.clearLastOpenedForIds(ids) }
    }

    fun restoreRecentFiles(snapshot: List<Pair<Long, Long>>) {
        viewModelScope.launch { repository.restoreLastOpened(snapshot) }
    }

    fun refresh() {
        viewModelScope.launch {
            AppLogger.i("LibraryViewModel: refreshLibrary")
            repository.refreshLibrary()
        }
    }

    fun openDocument(id: Long) {
        viewModelScope.launch { repository.markOpened(id) }
    }

    companion object {
        fun factoryFor(app: com.linkecosystem.linkviewer.LinkViewerApp): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    LibraryViewModel(app.repository, app.appSettings) as T
            }
    }
}
