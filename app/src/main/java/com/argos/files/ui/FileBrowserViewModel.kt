package com.argos.files.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.argos.files.data.FileCategory
import com.argos.files.data.FileEntry
import com.argos.files.data.LocalFileRepository
import java.io.File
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

data class OperationProgress(
    val label: String,
    val completedBytes: Long,
    val totalBytes: Long
) {
    val fraction: Float get() = if (totalBytes > 0L) (completedBytes.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f
}

data class FileBrowserUiState(
    val entries: List<FileEntry> = emptyList(),
    val isLoading: Boolean = true,
    val isOperating: Boolean = false,
    val operationProgress: OperationProgress? = null,
    val isScanningLargeFiles: Boolean = false,
    val largeFiles: List<FileEntry> = emptyList(),
    val largeFilesError: String? = null,
    val error: String? = null,
    val operationError: String? = null
)

class FileBrowserViewModel(
    private val repository: LocalFileRepository
) : ViewModel() {
    private val mutableState = MutableStateFlow(FileBrowserUiState())
    val state: StateFlow<FileBrowserUiState> = mutableState.asStateFlow()
    private var loadJob: Job? = null

    fun load(directory: File, query: String, showHidden: Boolean, category: FileCategory? = null) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            if (query.isNotBlank()) delay(300)
            mutableState.update { it.copy(isLoading = true, error = null, operationError = null) }
            try {
                val results = withContext(Dispatchers.IO) {
                    when {
                        query.isNotBlank() -> repository.search(directory, query, includeHidden = showHidden)
                        category == FileCategory.DOWNLOADS -> {
                            val downloads = File(directory, "Download")
                            if (downloads.isDirectory) repository.list(downloads) else emptyList()
                        }
                        category != null -> repository.searchByExtensions(directory, category.extensions, includeHidden = showHidden)
                        else -> repository.list(directory)
                    }
                }
                mutableState.update { it.copy(entries = results, isLoading = false, error = null) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutableState.update {
                    it.copy(entries = emptyList(), isLoading = false, error = failure.message ?: "Unable to read this folder.")
                }
            }
        }
    }

    fun loadLargestFiles(directory: File, maxResults: Int = 20) {
        viewModelScope.launch {
            mutableState.update { it.copy(isScanningLargeFiles = true, largeFilesError = null) }
            try {
                val files = withContext(Dispatchers.IO) { repository.largestFiles(directory, maxResults) }
                mutableState.update { it.copy(largeFiles = files, isScanningLargeFiles = false) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutableState.update {
                    it.copy(largeFiles = emptyList(), isScanningLargeFiles = false, largeFilesError = failure.message ?: "Unable to scan storage.")
                }
            }
        }
    }

    fun updateOperationProgress(label: String, completedBytes: Long, totalBytes: Long) {
        mutableState.update { it.copy(operationProgress = OperationProgress(label, completedBytes, totalBytes)) }
    }

    fun performOperation(block: suspend () -> Unit, onSuccess: () -> Unit = {}) {
        if (mutableState.value.isOperating) return
        viewModelScope.launch {
            mutableState.update { it.copy(isOperating = true, operationError = null, operationProgress = null) }
            try {
                withContext(Dispatchers.IO) { block() }
                mutableState.update { it.copy(isOperating = false, operationError = null, operationProgress = null) }
                onSuccess()
            } catch (cancelled: CancellationException) {
                mutableState.update { it.copy(isOperating = false, operationProgress = null) }
                throw cancelled
            } catch (failure: Exception) {
                mutableState.update {
                    it.copy(isOperating = false, operationProgress = null, operationError = failure.message ?: "The operation failed.")
                }
            }
        }
    }
}

class FileBrowserViewModelFactory(
    private val repository: LocalFileRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(FileBrowserViewModel::class.java)) {
            "Unsupported ViewModel type: ${modelClass.name}"
        }
        return FileBrowserViewModel(repository) as T
    }
}
