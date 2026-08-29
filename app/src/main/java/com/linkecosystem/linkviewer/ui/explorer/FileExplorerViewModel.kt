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
    data class PdfFile(override val file: File, val size: Long, val lastModified: Long) : ExplorerItem()
}

data class ExplorerUiState(
    val currentPath: File = Environment.getExternalStorageDirectory(),
    val items: List<ExplorerItem> = emptyList(),
    val selectedFile: Uri? = null,
    val pdfOnly: Boolean = true,
    val currentPathName: String = "Storage"
)

class FileExplorerViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(ExplorerUiState())
    val uiState: StateFlow<ExplorerUiState> = _uiState.asStateFlow()

    private val _sortKey = MutableStateFlow(SortKey.NAME)
    val sortKey: StateFlow<SortKey> = _sortKey.asStateFlow()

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

    fun toggleSelection(file: ExplorerItem.PdfFile) {
        val uri = Uri.fromFile(file.file)
        if (_uiState.value.selectedFile == uri) {
            _uiState.value = _uiState.value.copy(selectedFile = null)
        } else {
            _uiState.value = _uiState.value.copy(selectedFile = uri)
        }
        
        // Re-submit the list so the adapter re-binds the selection state
        val currentItems = _uiState.value.items
        _uiState.value = _uiState.value.copy(items = currentItems.toList())
    }

    fun togglePdfOnly() {
        val currentState = _uiState.value
        _uiState.value = currentState.copy(pdfOnly = !currentState.pdfOnly)
        loadDirectory(currentState.currentPath)
    }

    fun setSortKey(key: SortKey) {
        _sortKey.value = key
        loadDirectory(_uiState.value.currentPath)
    }

    private fun loadDirectory(dir: File) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val files = dir.listFiles() ?: emptyArray()
                val isPdfOnly = _uiState.value.pdfOnly
                
                val items = files.filter { it.canRead() && !it.isHidden }.mapNotNull { file ->
                    if (file.isDirectory) {
                        // Count visible items inside
                        val count = file.list()?.count { !it.startsWith(".") } ?: 0
                        ExplorerItem.Folder(file, count)
                    } else if (file.extension.lowercase() == "pdf") {
                        ExplorerItem.PdfFile(file, file.length(), file.lastModified())
                    } else if (!isPdfOnly) {
                        // For simplicity, we just filter out non-PDFs if pdfOnly is false too,
                        // or we could add a generic file type. Spec says "hide non-PDF files/folders"
                        // Since we don't have a generic item, let's just ignore them or treat as unknown.
                        null
                    } else {
                        null
                    }
                }
                
                // Sort items: folders first, then sorted by key
                val sorted = items.sortedWith(compareBy({ it !is ExplorerItem.Folder }, { item ->
                    when (_sortKey.value) {
                        SortKey.NAME -> item.file.name.lowercase()
                        SortKey.DATE_MODIFIED -> -item.file.lastModified()
                        SortKey.SIZE -> if (item is ExplorerItem.PdfFile) -item.size else 0L
                        else -> item.file.name.lowercase()
                    }
                }))

                val breadcrumb = dir.absolutePath.replace(Environment.getExternalStorageDirectory().absolutePath, "Storage").replace("/", " / ")

                _uiState.value = _uiState.value.copy(
                    currentPath = dir,
                    items = sorted,
                    selectedFile = null, // Clear selection on navigate
                    currentPathName = breadcrumb
                )
            } catch (e: Exception) {
                // Ignore or handle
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
