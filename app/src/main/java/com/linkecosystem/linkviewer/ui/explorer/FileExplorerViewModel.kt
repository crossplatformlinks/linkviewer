package com.linkecosystem.linkviewer.ui.explorer

import android.app.Application
import android.net.Uri
import android.os.Environment
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.linkecosystem.linkviewer.LinkViewerApp
import com.linkecosystem.linkviewer.ui.library.SortKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

sealed class ExplorerItem {
    abstract val file: File
    
    data class Folder(override val file: File, val itemCount: Int) : ExplorerItem()
    data class RegularFile(override val file: File, val size: Long, val lastModified: Long) : ExplorerItem()
}

data class ExplorerUiState(
    val currentPath: File = Environment.getExternalStorageDirectory(),
    val items: List<ExplorerItem> = emptyList(),
    val selectedFile: Uri? = null,
    val currentPathName: String = "Storage"
)

class FileExplorerViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(ExplorerUiState())
    val uiState: StateFlow<ExplorerUiState> = _uiState.asStateFlow()

    private val _sortKey = MutableStateFlow(SortKey.NAME)
    val sortKey: StateFlow<SortKey> = _sortKey.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()
    
    init {
        loadDirectory(Environment.getExternalStorageDirectory())
    }
    
    fun refreshCurrentDirectory() {
        loadDirectory(_uiState.value.currentPath)
    }

    fun navigateTo(folder: ExplorerItem.Folder) {
        loadDirectory(folder.file)
    }

    fun navigateUp(): Boolean {
        val current = _uiState.value.currentPath
        val parent = current.parentFile
        val root = Environment.getExternalStorageDirectory()
        
        if (current.absolutePath == root.absolutePath || parent == null) {
            return false
        }
        
        loadDirectory(parent)
        return true
    }

    fun toggleSelection(file: ExplorerItem.RegularFile) {
        val uri = Uri.fromFile(file.file)
        if (_uiState.value.selectedFile == uri) {
            _uiState.value = _uiState.value.copy(selectedFile = null)
        } else {
            _uiState.value = _uiState.value.copy(selectedFile = uri)
        }
    }

    fun setSortKey(key: SortKey) {
        _sortKey.value = key
        loadDirectory(_uiState.value.currentPath)
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
        loadDirectory(_uiState.value.currentPath)
    }

    private fun loadDirectory(dir: File) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val files = dir.listFiles() ?: emptyArray()
                val query = _searchQuery.value
                
                val items = files.filter { it.canRead() && !it.isHidden }.filter {
                    query.isBlank() || it.name.contains(query, ignoreCase = true)
                }.mapNotNull { file ->
                    if (file.isDirectory) {
                        val count = file.list()?.count { !it.startsWith(".") } ?: 0
                        ExplorerItem.Folder(file, count)
                    } else {
                        ExplorerItem.RegularFile(file, file.length(), file.lastModified())
                    }
                }
                
                val sorted = items.sortedWith(compareBy({ it !is ExplorerItem.Folder }, { item ->
                    when (_sortKey.value) {
                        SortKey.NAME -> item.file.name.lowercase()
                        SortKey.DATE_MODIFIED -> -item.file.lastModified()
                        SortKey.SIZE -> if (item is ExplorerItem.RegularFile) -item.size else 0L
                        else -> item.file.name.lowercase()
                    }
                }))

                val breadcrumb = dir.absolutePath.replace(Environment.getExternalStorageDirectory().absolutePath, "Storage").replace("/", " / ")

                _uiState.value = _uiState.value.copy(
                    currentPath = dir,
                    items = sorted,
                    selectedFile = if (dir != _uiState.value.currentPath) null else _uiState.value.selectedFile,
                    currentPathName = breadcrumb
                )
            } catch (e: Exception) {
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as LinkViewerApp
                FileExplorerViewModel(app)
            }
        }
    }
}
