package com.argos.files.ui

import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

internal data class FileBrowserUiState(
    val folderStack: List<DocumentFile> = emptyList(),
    val children: List<DocumentFile> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
) {
    val currentFolder: DocumentFile?
        get() = folderStack.lastOrNull()
}

internal class FileBrowserRepository {
    suspend fun listChildren(folder: DocumentFile): List<DocumentFile> =
        withContext(Dispatchers.IO) {
            check(folder.exists() && folder.isDirectory) {
                "The selected folder is no longer available."
            }
            check(folder.canRead()) {
                "Permission to read this folder is unavailable. Select the folder again."
            }
            folder.listFiles().sortedWith(
                compareBy<DocumentFile> { !it.isDirectory }
                    .thenBy { it.name?.lowercase(Locale.ROOT).orEmpty() }
            )
        }
}

internal class FileBrowserViewModel(
    private val repository: FileBrowserRepository = FileBrowserRepository()
) : ViewModel() {
    private val _uiState = MutableStateFlow(FileBrowserUiState())
    private var loadJob: Job? = null
    val uiState: StateFlow<FileBrowserUiState> = _uiState.asStateFlow()

    fun openFolder(folder: DocumentFile, resetStack: Boolean = false) {
        val nextStack = if (resetStack) {
            listOf(folder)
        } else {
            _uiState.value.folderStack + folder
        }
        loadFolder(folder, nextStack)
    }

    fun openFolderStack(stack: List<DocumentFile>) {
        val folder = stack.lastOrNull() ?: return
        loadFolder(folder, stack)
    }

    fun refreshFolder() {
        val state = _uiState.value
        val folder = state.currentFolder ?: return
        loadFolder(folder, state.folderStack)
    }

    fun navigateBack() {
        val stack = _uiState.value.folderStack
        if (stack.size <= 1) return
        val nextStack = stack.dropLast(1)
        loadFolder(nextStack.last(), nextStack)
    }

    fun navigateTo(folder: DocumentFile) {
        val stack = _uiState.value.folderStack
        val index = stack.indexOfFirst { it.uri == folder.uri }
        if (index >= 0) {
            loadFolder(folder, stack.take(index + 1))
        } else {
            openFolder(folder, resetStack = true)
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun loadFolder(folder: DocumentFile, nextStack: List<DocumentFile>) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val files = repository.listChildren(folder)
                _uiState.update {
                    it.copy(
                        folderStack = nextStack,
                        children = files,
                        isLoading = false,
                        errorMessage = null
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = failure.message?.takeIf { message -> message.isNotBlank() }
                            ?: "Unable to read files in this folder."
                    )
                }
            }
        }
    }
}
