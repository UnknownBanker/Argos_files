package com.argos.files.ui

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.argos.files.data.SafFileRepository
import com.argos.files.domain.model.FileItem
import com.argos.files.domain.model.FileSort
import com.argos.files.domain.repository.FileRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/** Immutable UI state for the provider-backed browser. */
data class FileUiState(
    val folderStack: List<Uri> = emptyList(),
    val folderLabels: List<String> = emptyList(),
    val items: List<FileItem> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val searchQuery: String = "",
    val recursiveSearch: Boolean = false,
    val sort: FileSort = FileSort.NAME,
    val grid: Boolean = false,
    val selectedUris: Set<Uri> = emptySet(),
    val progress: Float? = null,
    val progressLabel: String? = null,
    val pendingDelete: Set<Uri> = emptySet()
)

/** StateFlow-based file browser and operation coordinator. */
class FileViewModel(
    private val appContext: Context,
    private val repository: FileRepository = SafFileRepository(appContext.contentResolver)
) : ViewModel() {
    private val _state = MutableStateFlow(FileUiState())
    /** Observable browser and operation state. */
    val state: StateFlow<FileUiState> = _state.asStateFlow()
    private var loadJob: Job? = null
    private var searchJob: Job? = null

    /** Opens a SAF folder and appends it to the breadcrumb stack. */
    fun openFolder(folder: DocumentFile, label: String = folder.name.orEmpty(), reset: Boolean = false) {
        val stack = if (reset || _state.value.folderStack.isEmpty()) listOf(folder.uri) else _state.value.folderStack + folder.uri
        val labels = if (reset || _state.value.folderLabels.isEmpty()) listOf(label) else _state.value.folderLabels + label
        load(folder, stack, labels)
    }

    /** Navigates to a previously visited breadcrumb. */
    fun navigateTo(index: Int) {
        val current = _state.value
        if (index !in current.folderStack.indices) return
        val uri = current.folderStack[index]
        val folder = DocumentFile.fromTreeUri(appContext, uri)
            ?: DocumentFile.fromSingleUri(appContext, uri)
            ?: return
        load(folder, current.folderStack.take(index + 1), current.folderLabels.take(index + 1))
    }

    /** Reloads the current folder after a file operation. */
    fun refresh() {
        val current = _state.value
        val uri = current.folderStack.lastOrNull() ?: return
        val folder = DocumentFile.fromTreeUri(appContext, uri) ?: DocumentFile.fromSingleUri(appContext, uri) ?: return
        load(folder, current.folderStack, current.folderLabels)
    }

    /** Changes the list/grid presentation mode. */
    fun setGrid(enabled: Boolean) = _state.update { it.copy(grid = enabled) }

    /** Updates search text; execution is debounced to avoid repeated directory traversal. */
    fun setSearch(query: String, recursive: Boolean = _state.value.recursiveSearch) {
        _state.update { it.copy(searchQuery = query, recursiveSearch = recursive) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(300)
            refreshSearch()
        }
    }

    /** Changes sorting and reorders the currently displayed results. */
    fun setSort(sort: FileSort) {
        _state.update { it.copy(sort = sort, items = sortItems(it.items, sort)) }
    }

    /** Toggles selection for a file or directory. */
    fun toggleSelection(uri: Uri) = _state.update {
        val next = it.selectedUris.toMutableSet().apply { if (!add(uri)) remove(uri) }
        it.copy(selectedUris = next)
    }

    /** Clears the current multi-selection. */
    fun clearSelection() = _state.update { it.copy(selectedUris = emptySet()) }

    /** Creates a folder in the current directory. */
    fun createFolder(name: String) = runOperation {
        repository.createFolder(currentFolder(), name)
        refresh()
    }

    /** Renames the selected item. */
    fun rename(uri: Uri, name: String) = runOperation {
        repository.rename(document(uri), name)
        refresh()
    }

    /** Copies an item into the supplied destination directory. */
    fun copy(uri: Uri, destination: DocumentFile) = runOperation {
        repository.copy(document(uri), destination, ::updateProgress)
        refresh()
    }

    /** Moves an item into the supplied destination directory. */
    fun move(uri: Uri, destination: DocumentFile) = runOperation {
        repository.move(document(uri), destination, ::updateProgress)
        refresh()
    }

    /** Requests delete confirmation; no storage mutation occurs yet. */
    fun requestDelete(uris: Set<Uri>) = _state.update { it.copy(pendingDelete = uris) }

    /** Deletes only the items confirmed by the user. */
    fun confirmDelete() {
        val targets = _state.value.pendingDelete
        if (targets.isEmpty()) return
        runOperation {
            targets.forEach { repository.delete(document(it)) }
            _state.update { it.copy(pendingDelete = emptySet(), selectedUris = emptySet()) }
            refresh()
        }
    }

    /** Cancels a pending delete confirmation. */
    fun cancelDelete() = _state.update { it.copy(pendingDelete = emptySet()) }

    /** Copies all selected items into the destination directory. */
    fun copySelected(destination: DocumentFile) = batchTransfer(destination, move = false)

    /** Moves all selected items into the destination directory. */
    fun moveSelected(destination: DocumentFile) = batchTransfer(destination, move = true)

    private fun batchTransfer(destination: DocumentFile, move: Boolean) {
        val targets = _state.value.selectedUris.toList()
        if (targets.isEmpty()) return
        runOperation {
            targets.forEach { uri ->
                if (move) repository.move(document(uri), destination, ::updateProgress)
                else repository.copy(document(uri), destination, ::updateProgress)
            }
            clearSelection()
            refresh()
        }
    }

    private fun load(folder: DocumentFile, stack: List<Uri>, labels: List<String>) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null, searchQuery = "", selectedUris = emptySet()) }
            try {
                val items = repository.list(folder)
                _state.update { it.copy(folderStack = stack, folderLabels = labels, items = sortItems(items, it.sort), isLoading = false) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: SecurityException) {
                _state.update { it.copy(isLoading = false, error = "स्टोरेजची परवानगी रद्द झाली आहे. फोल्डर पुन्हा निवडा.") }
            } catch (error: Exception) {
                _state.update { it.copy(isLoading = false, error = error.message ?: "फोल्डर वाचता आला नाही.") }
            }
        }
    }

    private suspend fun refreshSearch() {
        val current = _state.value
        val uri = current.folderStack.lastOrNull() ?: return
        val query = current.searchQuery.trim()
        if (query.isEmpty()) { refresh(); return }
        val folder = DocumentFile.fromTreeUri(appContext, uri) ?: DocumentFile.fromSingleUri(appContext, uri) ?: return
        _state.update { it.copy(isLoading = true, error = null) }
        try {
            val results = repository.search(folder, query, current.recursiveSearch)
            _state.update { it.copy(items = sortItems(results, it.sort), isLoading = false) }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            _state.update { it.copy(isLoading = false, error = error.message ?: "शोध पूर्ण करता आला नाही.") }
        }
    }

    private fun currentFolder(): DocumentFile {
        val uri = _state.value.folderStack.lastOrNull() ?: error("आधी फोल्डर उघडा.")
        return DocumentFile.fromTreeUri(appContext, uri) ?: DocumentFile.fromSingleUri(appContext, uri)
        ?: error("फोल्डरची परवानगी उपलब्ध नाही.")
    }

    private fun document(uri: Uri): DocumentFile =
        DocumentFile.fromSingleUri(appContext, uri) ?: error("फाइल उपलब्ध नाही किंवा परवानगी रद्द झाली आहे.")

    private fun runOperation(block: suspend () -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(error = null, progress = 0f, progressLabel = "काम सुरू आहे…") }
            try {
                withContext(Dispatchers.IO) { block() }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: SecurityException) {
                _state.update { it.copy(error = "स्टोरेजची परवानगी रद्द झाली आहे. फोल्डर पुन्हा निवडा.") }
            } catch (error: Exception) {
                _state.update { it.copy(error = error.message ?: "काम पूर्ण करता आले नाही.") }
            } finally {
                _state.update { it.copy(progress = null, progressLabel = null) }
            }
        }
    }

    private fun updateProgress(done: Long, total: Long) {
        _state.update { it.copy(progress = if (total > 0) (done.toFloat() / total).coerceIn(0f, 1f) else null) }
    }

    private fun sortItems(items: List<FileItem>, sort: FileSort): List<FileItem> {
        val folders = items.filter { it.isDirectory }
        val files = items.filterNot { it.isDirectory }
        val comparator = when (sort) {
            FileSort.NAME -> compareBy<FileItem> { it.name.lowercase(Locale.ROOT) }
            FileSort.DATE -> compareByDescending<FileItem> { it.lastModified }
            FileSort.SIZE -> compareByDescending<FileItem> { it.sizeBytes }
            FileSort.TYPE -> compareBy<FileItem> { it.mimeType.orEmpty() }.thenBy { it.name.lowercase(Locale.ROOT) }
        }
        return folders.sortedWith(comparator) + files.sortedWith(comparator)
    }
}
