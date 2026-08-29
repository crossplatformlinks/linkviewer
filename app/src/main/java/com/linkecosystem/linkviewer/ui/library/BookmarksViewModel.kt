package com.linkecosystem.linkviewer.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.linkecosystem.linkviewer.LinkViewerApp
import com.linkecosystem.linkviewer.data.model.BookmarkWithDocument
import com.linkecosystem.linkviewer.data.repo.LibraryRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/** Aggregated bookmarks across every file (drawer "Bookmarks" screen). */
class BookmarksViewModel(repository: LibraryRepository) : ViewModel() {

    val bookmarks: StateFlow<List<BookmarkWithDocument>> = repository.observeAllBookmarks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as LinkViewerApp
                BookmarksViewModel(app.repository)
            }
        }
    }
}
