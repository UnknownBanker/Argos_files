package com.argos.files.ui

import android.content.Intent
import android.content.ClipData
import android.net.Uri
import android.os.Build
import android.provider.Settings
import java.io.File
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.lifecycle.viewmodel.compose.viewModel
import com.argos.files.data.SafFileOperations
import com.argos.files.data.StorageAccessManager
import com.argos.files.data.ZipArchiveOperations
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private fun formatBytes(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val units = listOf("KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var unit = -1
    while (value >= 1024.0 && unit < units.lastIndex) {
        value /= 1024.0
        unit++
    }
    return String.format(java.util.Locale.ROOT, "%.1f %s", value, units[unit])
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArgosApp(darkTheme: Boolean, onDarkThemeChange: (Boolean) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val browserViewModel: FileBrowserViewModel = viewModel()
    val browserState by browserViewModel.uiState.collectAsState()
    val folderStack = browserState.folderStack
    val currentFolder = browserState.currentFolder
    val children = browserState.children
    val isLoading = browserState.isLoading
    var isWorking by remember { mutableStateOf(false) }
    var transferJob by remember { mutableStateOf<Job?>(null) }
    var transferProgress by remember { mutableStateOf("") }
    var transferProgressFraction by remember { mutableStateOf(0f) }
    var transferIndeterminate by remember { mutableStateOf(true) }
    var menuFile by remember { mutableStateOf<DocumentFile?>(null) }
    var dialogFile by remember { mutableStateOf<DocumentFile?>(null) }
    var dialogAction by remember { mutableStateOf("") }
    var renameValue by remember { mutableStateOf("") }
    var transferFile by remember { mutableStateOf<DocumentFile?>(null) }
    var transferFiles by remember { mutableStateOf<List<DocumentFile>>(emptyList()) }
    var transferAction by remember { mutableStateOf("") }
    var showConflictDialog by remember { mutableStateOf(false) }
    var conflictDestination by remember { mutableStateOf<DocumentFile?>(null) }
    var conflictSources by remember { mutableStateOf<List<DocumentFile>>(emptyList()) }
    var conflictAction by remember { mutableStateOf("") }
    var conflictNames by remember { mutableStateOf<List<String>>(emptyList()) }
    var detailsFile by remember { mutableStateOf<DocumentFile?>(null) }
    var selectionMode by remember { mutableStateOf(false) }
    var showBatchDeleteDialog by remember { mutableStateOf(false) }
    var showArchiveDialog by remember { mutableStateOf(false) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var archiveSources by remember { mutableStateOf<List<DocumentFile>>(emptyList()) }
    var archiveName by remember { mutableStateOf("Archive") }
    var searchQuery by remember { mutableStateOf("") }
    var recursiveSearchResults by remember { mutableStateOf<List<DocumentFile>>(emptyList()) }
    var isSearchingRecursively by remember { mutableStateOf(false) }
    var recursiveSearchError by remember { mutableStateOf<String?>(null) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var sortOption by remember { mutableStateOf("Name") }
    var sortDescending by remember { mutableStateOf(false) }
    var gridView by remember { mutableStateOf(false) }
    var showShortcutsDialog by remember { mutableStateOf(false) }
    var showStorageLocationsDialog by remember { mutableStateOf(false) }
    var showStorageUsageDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var selectedNavigation by remember { mutableStateOf("Files") }
    var archiveViewerFile by remember { mutableStateOf<DocumentFile?>(null) }
    var previewFile by remember { mutableStateOf<DocumentFile?>(null) }
    var bookmarks by remember { mutableStateOf(FolderShortcutStore.load(context, "bookmarks")) }
    var recentFolders by remember { mutableStateOf(FolderShortcutStore.load(context, "recent")) }
    val selectedUris = remember { mutableStateListOf<String>() }
    LaunchedEffect(currentFolder?.uri, searchQuery) {
        val folder = currentFolder
        val query = searchQuery.trim()
        if (folder == null || query.isEmpty()) {
            recursiveSearchResults = emptyList()
            recursiveSearchError = null
            isSearchingRecursively = false
        } else {
            recursiveSearchResults = emptyList()
            recursiveSearchError = null
            delay(250)
            isSearchingRecursively = true
            try {
                recursiveSearchResults = searchFilesRecursively(folder, query)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                recursiveSearchError = error.message ?: "Unable to search this folder."
            } finally {
                isSearchingRecursively = false
            }
        }
    }

    val visibleChildren = (if (searchQuery.isBlank()) children else recursiveSearchResults).let { files ->
        val comparator: Comparator<DocumentFile> = when (sortOption) {
            "Date modified" -> compareBy { it.lastModified() }
            "Size" -> compareBy { it.length() }
            "Type" -> compareBy { if (it.isDirectory) "folder" else it.type.orEmpty().lowercase(java.util.Locale.ROOT) }
            else -> compareBy { it.name.orEmpty().lowercase(java.util.Locale.ROOT) }
        }
        files.sortedWith(
            compareBy<DocumentFile> { !it.isDirectory }
                .then(comparator.let { if (sortDescending) it.reversed() else it })
        )
    }

    fun recordRecent(stack: List<DocumentFile>) {
        if (stack.firstOrNull()?.uri?.scheme != "content") return
        val rootUri = context.getSharedPreferences("argos_files", android.content.Context.MODE_PRIVATE)
            .getString("last_opened_tree_uri", null) ?: return
        val shortcut = FolderShortcutStore.fromStack(rootUri, stack) ?: return
        recentFolders = FolderShortcutStore.add(context, "recent", shortcut, limit = 12)
    }

    fun showFolder(folder: DocumentFile) {
        val current = currentFolder
        val reversePath = mutableListOf<DocumentFile>()
        var ancestor: DocumentFile? = folder
        while (ancestor != null && ancestor.uri != current?.uri && reversePath.size < 64) {
            val currentAncestor = ancestor
            reversePath += currentAncestor
            ancestor = runCatching { currentAncestor.parentFile }.getOrNull()
        }
        val nextStack = if (current != null && ancestor?.uri == current.uri) {
            browserState.folderStack + reversePath.asReversed()
        } else {
            browserState.folderStack + folder
        }
        if (nextStack.size > browserState.folderStack.size + 1) {
            browserViewModel.openFolderStack(nextStack)
        } else {
            browserViewModel.openFolder(folder)
        }
        recordRecent(nextStack)
        selectedUris.clear()
        selectionMode = false
        searchQuery = ""
    }

    fun openShortcut(shortcut: FolderShortcut) {
        scope.launch {
            val resolvedStack = withContext(Dispatchers.IO) {
                FolderShortcutStore.resolveStack(context, shortcut)
            }
            if (resolvedStack == null) {
                bookmarks = FolderShortcutStore.remove(context, "bookmarks", shortcut)
                recentFolders = FolderShortcutStore.remove(context, "recent", shortcut)
                snackbarHostState.showSnackbar("This folder is no longer available.")
            } else {
                browserViewModel.openFolderStack(resolvedStack)
                selectedUris.clear()
                selectionMode = false
                searchQuery = ""
                showShortcutsDialog = false
            }
        }
    }

    fun toggleBookmark() {
        if (folderStack.firstOrNull()?.uri?.scheme != "content") return
        val stack = folderStack
        val rootUri = context.getSharedPreferences("argos_files", android.content.Context.MODE_PRIVATE)
            .getString("last_opened_tree_uri", null) ?: return
        val shortcut = FolderShortcutStore.fromStack(rootUri, stack) ?: return
        val exists = bookmarks.any { it.documentIds == shortcut.documentIds && it.rootUri == shortcut.rootUri }
        bookmarks = if (exists) {
            FolderShortcutStore.remove(context, "bookmarks", shortcut)
        } else {
            FolderShortcutStore.add(context, "bookmarks", shortcut, limit = 100)
        }
    }

    fun refreshFolder() {
        browserViewModel.refreshFolder()
    }

    LaunchedEffect(browserState.errorMessage) {
        browserState.errorMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            browserViewModel.clearError()
        }
    }

    LaunchedEffect(Unit) {
        val preferences = context.getSharedPreferences("argos_files", android.content.Context.MODE_PRIVATE)
        val savedUri = preferences.getString("last_opened_tree_uri", null)
        if (savedUri != null) {
            val treeUri = runCatching { Uri.parse(savedUri) }.getOrNull()
            val hasPersistedAccess = treeUri != null && context.contentResolver.persistedUriPermissions.any {
                it.uri == treeUri && it.isReadPermission && it.isWritePermission
            }
            val root = if (hasPersistedAccess) {
                runCatching { DocumentFile.fromTreeUri(context, treeUri!!) }.getOrNull()
            } else null
            if (root != null) {
                browserViewModel.openFolder(root, resetStack = true)
                recordRecent(listOf(root))
            } else {
                preferences.edit().remove("last_opened_tree_uri").apply()
            }
        }
    }

    fun shareFile(file: DocumentFile) {
        if (file.isDirectory) return
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = file.type ?: "*/*"
            putExtra(Intent.EXTRA_STREAM, StorageAccessManager.shareableUri(context, file.uri))
            clipData = ClipData.newUri(context.contentResolver, file.name, StorageAccessManager.shareableUri(context, file.uri))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(Intent.createChooser(intent, "Share file"))
        } catch (_: android.content.ActivityNotFoundException) {
            scope.launch { snackbarHostState.showSnackbar("No app is available to share this file.") }
        } catch (_: SecurityException) {
            scope.launch { snackbarHostState.showSnackbar("Share permission is unavailable for this file.") }
        }
    }

    fun shareSelectedFiles() {
        val selected = visibleChildren.filter { it.uri.toString() in selectedUris }
        val files = selected.filterNot { it.isDirectory }
        if (files.isEmpty()) {
            scope.launch { snackbarHostState.showSnackbar("Select at least one file to share.") }
            return
        }
        val shareUris = files.map { StorageAccessManager.shareableUri(context, it.uri) }
        val uris = ArrayList(shareUris)
        val clip = ClipData.newUri(context.contentResolver, files.first().name, shareUris.first()).apply {
            shareUris.drop(1).forEach { addItem(ClipData.Item(it)) }
        }
        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = files.map { it.type }.distinct().singleOrNull() ?: "*/*"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            clipData = clip
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(Intent.createChooser(intent, "Share selected files"))
            if (files.size != selected.size) {
                scope.launch { snackbarHostState.showSnackbar("Folders were excluded from sharing.") }
            }
        } catch (_: android.content.ActivityNotFoundException) {
            scope.launch { snackbarHostState.showSnackbar("No app is available to share these files.") }
        } catch (_: SecurityException) {
            scope.launch { snackbarHostState.showSnackbar("Share permission is unavailable for one or more files.") }
        }
    }

    fun openFile(file: DocumentFile) {
        val mime = (file.type ?: "").lowercase(java.util.Locale.ROOT)
        if (mime.startsWith("image/") || mime.startsWith("text/") ||
            mime == "application/json" || file.name.orEmpty().endsWith(".json", ignoreCase = true) ||
            mime == "application/pdf" || file.name.orEmpty().endsWith(".pdf", ignoreCase = true)
        ) {
            previewFile = file
            return
        }
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(StorageAccessManager.shareableUri(context, file.uri), file.type ?: "*/*")
            clipData = ClipData.newUri(context.contentResolver, file.name, StorageAccessManager.shareableUri(context, file.uri))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(Intent.createChooser(intent, "Open file"))
        } catch (_: android.content.ActivityNotFoundException) {
            scope.launch { snackbarHostState.showSnackbar("No compatible app is available to open this file.") }
        } catch (_: SecurityException) {
            scope.launch { snackbarHostState.showSnackbar("Access permission is unavailable for this file.") }
        }
    }

    fun executeTransfer(
        sources: List<DocumentFile>,
        action: String,
        destination: DocumentFile,
        replaceExisting: Boolean,
        skipExisting: Boolean = false
    ) {
        scope.launch {
            isWorking = true
            transferJob = currentCoroutineContext()[Job]
            transferProgressFraction = 0f
            transferIndeterminate = true
            var completed = 0
            var skipped = 0
            val failures = mutableListOf<String>()
            val result = runCatching {
                sources.forEachIndexed { index, source ->
                    currentCoroutineContext().ensureActive()
                    transferProgress = "${index + 1}/${sources.size} · ${source.name ?: "item"} · Preparing"
                    try {
                        val exists = withContext(Dispatchers.IO) {
                            destination.listFiles().any { it.name.equals(source.name, ignoreCase = true) }
                        }
                        if (skipExisting && exists) {
                            skipped++
                            return@forEachIndexed
                        }
                        withContext(Dispatchers.IO) {
                            val onProgress: (Long, Long) -> Unit = { copied, total ->
                                scope.launch {
                                    if (isWorking) {
                                        transferProgress = "${index + 1}/${sources.size} · ${source.name ?: "item"} · ${formatBytes(copied)} / ${formatBytes(total)}"
                                        transferIndeterminate = total <= 0L
                                        transferProgressFraction = if (total > 0L) {
                                            (copied.toDouble() / total.toDouble()).toFloat().coerceIn(0f, 1f)
                                        } else 0f
                                    }
                                }
                            }
                            if (action == "Copy") {
                                SafFileOperations.copy(context.contentResolver, source, destination, onProgress, replaceExisting, skipExisting)
                            } else {
                                SafFileOperations.move(context.contentResolver, source, destination, onProgress, replaceExisting, skipExisting)
                            }
                        }
                        completed++
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        failures += "${source.name ?: "item"}: ${error.message ?: "failed"}"
                    }
                }
                buildString {
                    append("$completed completed")
                    if (skipped > 0) append(" · $skipped skipped")
                    if (failures.isNotEmpty()) {
                        append(" · ${failures.size} failed")
                        append("\n")
                        append(failures.take(8).joinToString("\n"))
                        if (failures.size > 8) append("\n…and ${failures.size - 8} more")
                    }
                }
            }
            withContext(NonCancellable) {
                transferJob = null
                transferProgress = ""
                transferProgressFraction = 0f
                transferIndeterminate = true
                isWorking = false
                result.onSuccess { summary ->
                    snackbarHostState.showSnackbar(summary)
                    refreshFolder()
                }.onFailure {
                    snackbarHostState.showSnackbar(if (it is CancellationException) "Operation cancelled." else it.message ?: "Unable to complete this operation.")
                    refreshFolder()
                }
            }
        }
    }

    val destinationPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        val sources = transferFiles.ifEmpty { listOfNotNull(transferFile) }
        val action = transferAction
        transferFile = null
        transferFiles = emptyList()
        transferAction = ""
        if (uri != null && sources.isNotEmpty()) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            val destination = DocumentFile.fromTreeUri(context, uri)
            if (destination != null) {
                scope.launch {
                    val conflicts = withContext(Dispatchers.IO) {
                        val names = destination.listFiles().mapNotNull { it.name }.toSet()
                        sources.filter { source -> source.name?.let { name -> names.any { it.equals(name, true) } } == true }
                    }
                    if (conflicts.isEmpty()) {
                        executeTransfer(sources, action, destination, false)
                    } else {
                        conflictSources = sources
                        conflictAction = action
                        conflictDestination = destination
                        conflictNames = conflicts.map { it.name ?: "item" }
                        showConflictDialog = true
                    }
                }
            }
        }
    }

    fun startTransfer(file: DocumentFile, action: String) {
        transferFile = file
        transferFiles = emptyList()
        transferAction = action
        destinationPicker.launch(null)
    }

    fun startBatchTransfer(action: String) {
        transferFile = null
        transferFiles = visibleChildren.filter { it.uri.toString() in selectedUris }
        transferAction = action
        destinationPicker.launch(null)
    }


    fun executeArchive(sources: List<DocumentFile>, requestedName: String) {
        val destination = currentFolder ?: return
        scope.launch {
            isWorking = true
            transferJob = currentCoroutineContext()[Job]
            transferProgress = "Creating ZIP archive…"
            transferProgressFraction = 0f
            transferIndeterminate = true
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    ZipArchiveOperations.createArchive(
                        context.contentResolver,
                        sources,
                        destination,
                        requestedName
                    ) { copied, total ->
                        scope.launch {
                            if (isWorking) {
                                transferProgress = "Creating ZIP · ${formatBytes(copied)}"
                                transferIndeterminate = total <= 0L
                                transferProgressFraction = if (total > 0L) {
                                    (copied.toDouble() / total.toDouble()).toFloat().coerceIn(0f, 1f)
                                } else 0f
                            }
                        }
                    }
                }
            }
            withContext(NonCancellable) {
                transferJob = null
                transferProgress = ""
                transferProgressFraction = 0f
                transferIndeterminate = true
                isWorking = false
                result.onSuccess { created ->
                    snackbarHostState.showSnackbar("Created ${created.name ?: "ZIP archive"}.")
                    refreshFolder()
                }.onFailure { error ->
                    snackbarHostState.showSnackbar(
                        if (error is CancellationException) "Archive creation cancelled."
                        else error.message ?: "Unable to create ZIP archive."
                    )
                    refreshFolder()
                }
            }
        }
    }

    fun executeExtract(archive: DocumentFile) {
        val destination = currentFolder ?: return
        scope.launch {
            isWorking = true
            transferJob = currentCoroutineContext()[Job]
            transferProgress = "Extracting ${archive.name ?: "archive"}…"
            transferProgressFraction = 0f
            transferIndeterminate = true
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    ZipArchiveOperations.extractArchive(
                        context.contentResolver,
                        archive,
                        destination
                    ) { copied, _ ->
                        scope.launch {
                            if (isWorking) {
                                transferProgress = "Extracting · ${formatBytes(copied)}"
                                transferIndeterminate = true
                            }
                        }
                    }
                }
            }
            withContext(NonCancellable) {
                transferJob = null
                transferProgress = ""
                transferProgressFraction = 0f
                transferIndeterminate = true
                isWorking = false
                result.onSuccess { count ->
                    snackbarHostState.showSnackbar("Extracted $count archive entries.")
                    refreshFolder()
                }.onFailure { error ->
                    snackbarHostState.showSnackbar(
                        if (error is CancellationException) "Extraction cancelled."
                        else error.message ?: "Unable to extract ZIP archive."
                    )
                    refreshFolder()
                }
            }
        }
    }

    fun executeExtractSelected(archive: DocumentFile, selectedEntries: Set<Int>, openAfterExtractIndex: Int? = null) {
        val destination = currentFolder ?: return
        if (selectedEntries.isEmpty()) return
        archiveViewerFile = null
        scope.launch {
            isWorking = true
            transferJob = currentCoroutineContext()[Job]
            transferProgress = "Extracting selected entries…"
            transferProgressFraction = 0f
            transferIndeterminate = true
            var extractedFileToOpen: DocumentFile? = null
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    ZipArchiveOperations.extractArchive(
                        context.contentResolver,
                        archive,
                        destination,
                        selectedEntries = selectedEntries,
                        onFileExtracted = { entryIndex, _, file ->
                            if (entryIndex == openAfterExtractIndex) extractedFileToOpen = file
                        }
                    ) { copied, _ ->
                        scope.launch {
                            if (isWorking) transferProgress = "Extracting · ${formatBytes(copied)}"
                        }
                    }
                }
            }
            withContext(NonCancellable) {
                transferJob = null
                transferProgress = ""
                transferProgressFraction = 0f
                transferIndeterminate = true
                isWorking = false
                result.onSuccess { count ->
                    snackbarHostState.showSnackbar("Extracted $count selected entries.")
                    refreshFolder()
                    if (openAfterExtractIndex != null) {
                        extractedFileToOpen?.let { openFile(it) }
                            ?: snackbarHostState.showSnackbar("File extracted, but could not be located to open.")
                    }
                }.onFailure { error ->
                    snackbarHostState.showSnackbar(
                        if (error is CancellationException) "Extraction cancelled."
                        else error.message ?: "Unable to extract selected entries."
                    )
                    refreshFolder()
                }
            }
        }
    }

    fun startArchive(sources: List<DocumentFile>) {
        if (sources.isEmpty()) return
        archiveSources = sources
        archiveName = if (sources.size == 1) {
            val name = sources.first().name.orEmpty()
            val dot = name.lastIndexOf('.')
            if (dot > 0) name.substring(0, dot) else name
        } else {
            "Archive"
        }
        showArchiveDialog = true
    }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            val persisted = runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
                context.contentResolver.persistedUriPermissions.any {
                    it.uri == uri && it.isReadPermission && it.isWritePermission
                }
            }.getOrDefault(false)
            if (persisted) {
                context.getSharedPreferences("argos_files", android.content.Context.MODE_PRIVATE)
                    .edit()
                    .putString("last_opened_tree_uri", uri.toString())
                    .apply()
            } else {
                scope.launch {
                    snackbarHostState.showSnackbar("Folder access will not be restored after the app closes.")
                }
            }
            DocumentFile.fromTreeUri(context, uri)?.let { root ->
                browserViewModel.openFolder(root, resetStack = true)
                if (persisted) recordRecent(listOf(root))
                selectedUris.clear()
                selectionMode = false
                searchQuery = ""
            }
        }
    }

    fun openDirectStorageFolder(folder: File) {
        browserViewModel.openFolder(DocumentFile.fromFile(folder), resetStack = true)
        selectedUris.clear()
        selectionMode = false
        searchQuery = ""
        showStorageLocationsDialog = false
    }

    val allFilesAccessLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        if (StorageAccessManager.hasAllFilesAccess()) {
            openDirectStorageFolder(StorageAccessManager.primarySharedStorageRoot())
        } else {
            scope.launch { snackbarHostState.showSnackbar("All files access was not granted.") }
        }
    }

    fun requestAllFilesAccess() {
        val appSettings = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
            data = Uri.parse("package:" + context.packageName)
        }
        try {
            allFilesAccessLauncher.launch(appSettings)
        } catch (_: android.content.ActivityNotFoundException) {
            allFilesAccessLauncher.launch(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
        }
    }

    fun openInternalStorage() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            showStorageLocationsDialog = false
            folderPicker.launch(null)
        } else if (!StorageAccessManager.hasAllFilesAccess()) {
            requestAllFilesAccess()
        } else {
            openDirectStorageFolder(StorageAccessManager.primarySharedStorageRoot())
        }
    }

    fun openAppPrivateStorage() {
        openDirectStorageFolder(StorageAccessManager.appPrivateRoot(context))
    }


    if (showSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            title = { Text("Settings") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("APPEARANCE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Dark theme", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                            Text(
                                "Use a darker color palette throughout the app.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = darkTheme, onCheckedChange = onDarkThemeChange)
                    }
                    androidx.compose.material3.HorizontalDivider()
                    Text("STORAGE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    TextButton(
                        onClick = {
                            showSettingsDialog = false
                            showStorageLocationsDialog = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Storage locations", modifier = Modifier.fillMaxWidth()) }
                    TextButton(
                        onClick = {
                            showSettingsDialog = false
                            showStorageUsageDialog = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Storage usage", modifier = Modifier.fillMaxWidth()) }
                    androidx.compose.material3.HorizontalDivider()
                    Text("ABOUT", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text("Argos Files · Version 1.0.0", style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                TextButton(onClick = { showSettingsDialog = false }) { Text("Done") }
            }
        )
    }

    if (showStorageUsageDialog) {
        StorageUsageDialog(onDismiss = { showStorageUsageDialog = false })
    }

    archiveViewerFile?.let { archive ->
        ZipArchiveViewerDialog(
            resolver = context.contentResolver,
            archive = archive,
            onDismiss = { archiveViewerFile = null },
            onExtractSelected = { selected -> executeExtractSelected(archive, selected) },
            onExtractAndOpen = { entryIndex ->
                executeExtractSelected(archive, setOf(entryIndex), openAfterExtractIndex = entryIndex)
            }
        )
    }

    if (showStorageLocationsDialog) {
        val sharedVolumes = StorageAccessManager.availableSharedVolumes(context)
        AlertDialog(
            onDismissRequest = { showStorageLocationsDialog = false },
            title = { Text("Storage locations") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "To manage files across shared storage, Android requires special access. You can still choose an individual folder with the system folder picker.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = { openInternalStorage() }, modifier = Modifier.fillMaxWidth()) {
                        Text("Internal shared storage", modifier = Modifier.fillMaxWidth())
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && StorageAccessManager.hasAllFilesAccess()) {
                        sharedVolumes.filterNot { it.isPrimary }.forEach { location ->
                            TextButton(onClick = { openDirectStorageFolder(location.root) }, modifier = Modifier.fillMaxWidth()) {
                                Text((if (location.isRemovable) "Removable · " else "Storage · ") + location.name)
                            }
                        }
                        if (sharedVolumes.none { !it.isPrimary }) {
                            Text("No mounted SD card or USB storage found.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        Text("SD card and USB root access requires All files access.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        TextButton(onClick = { showStorageLocationsDialog = false; folderPicker.launch(null) }, modifier = Modifier.fillMaxWidth()) {
                            Text("Choose SD card or USB folder", modifier = Modifier.fillMaxWidth())
                        }
                    }
                    TextButton(onClick = { openAppPrivateStorage() }, modifier = Modifier.fillMaxWidth()) {
                        Text("Argos Files private storage", modifier = Modifier.fillMaxWidth())
                    }
                    TextButton(onClick = { showStorageLocationsDialog = false; folderPicker.launch(null) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Choose another folder", modifier = Modifier.fillMaxWidth())
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !StorageAccessManager.hasAllFilesAccess()) {
                        Button(onClick = { requestAllFilesAccess() }, modifier = Modifier.fillMaxWidth()) {
                            Text("Grant All files access")
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showStorageLocationsDialog = false }) { Text("Close") } }
        )
    }

    if (showShortcutsDialog) {
        AlertDialog(
            onDismissRequest = { showShortcutsDialog = false },
            title = { Text("Bookmarks and recent folders") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("BOOKMARKS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    if (bookmarks.isEmpty()) Text("No bookmarked folders.", style = MaterialTheme.typography.bodySmall)
                    bookmarks.forEach { shortcut ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { openShortcut(shortcut) }, modifier = Modifier.weight(1f)) {
                                Text(shortcut.name, maxLines = 1)
                            }
                            TextButton(onClick = {
                                bookmarks = FolderShortcutStore.remove(context, "bookmarks", shortcut)
                            }) { Text("Remove") }
                        }
                    }
                    Text("RECENT", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    if (recentFolders.isEmpty()) Text("No recent folders.", style = MaterialTheme.typography.bodySmall)
                    recentFolders.forEach { shortcut ->
                        TextButton(onClick = { openShortcut(shortcut) }, modifier = Modifier.fillMaxWidth()) {
                            Text(shortcut.name, maxLines = 1)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showShortcutsDialog = false }) { Text("Close") }
            }
        )
    }

    if (showConflictDialog) {
        FileConflictDialog(
            conflictNames = conflictNames,
            onReplace = {
                val destination = conflictDestination
                val sources = conflictSources
                val action = conflictAction
                showConflictDialog = false
                conflictDestination = null
                conflictSources = emptyList()
                conflictNames = emptyList()
                if (destination != null && sources.isNotEmpty()) {
                    executeTransfer(sources, action, destination, true)
                }
            },
            onKeepBoth = {
                val destination = conflictDestination
                val sources = conflictSources
                val action = conflictAction
                showConflictDialog = false
                conflictDestination = null
                conflictSources = emptyList()
                conflictNames = emptyList()
                if (destination != null && sources.isNotEmpty()) {
                    executeTransfer(sources, action, destination, false)
                }
            },
            onSkipExisting = {
                val destination = conflictDestination
                val sources = conflictSources
                val action = conflictAction
                showConflictDialog = false
                conflictDestination = null
                conflictSources = emptyList()
                conflictNames = emptyList()
                if (destination != null && sources.isNotEmpty()) {
                    executeTransfer(sources, action, destination, false, skipExisting = true)
                }
            },
            onCancel = {
                showConflictDialog = false
                conflictDestination = null
                conflictSources = emptyList()
                conflictNames = emptyList()
            }
        )
    }

    if (showBatchDeleteDialog) {
        FileBatchDeleteDialog(
            itemCount = selectedUris.size,
            isWorking = isWorking,
            onDelete = {
                val targets = visibleChildren.filter { it.uri.toString() in selectedUris }
                scope.launch {
                    isWorking = true
                    val results = withContext(Dispatchers.IO) {
                        targets.map { item -> runCatching { SafFileOperations.delete(item) }.getOrDefault(false) }
                    }
                    isWorking = false
                    showBatchDeleteDialog = false
                    val deleted = results.count { it }
                    val failed = results.size - deleted
                    selectedUris.clear()
                    selectionMode = false
                    snackbarHostState.showSnackbar(
                        if (failed == 0) "${deleted} item deleted."
                        else "${deleted} deleted; ${failed} could not be deleted."
                    )
                    refreshFolder()
                }
            },
            onCancel = { showBatchDeleteDialog = false }
        )
    }

    if (showCreateFolderDialog) {
        AlertDialog(
            onDismissRequest = { if (!isWorking) showCreateFolderDialog = false },
            title = { Text("Create folder") },
            text = {
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    singleLine = true,
                    label = { Text("Folder name") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    enabled = newFolderName.isNotBlank() && currentFolder != null && !isWorking,
                    onClick = {
                        val parent = currentFolder
                        val requestedName = newFolderName
                        scope.launch {
                            isWorking = true
                            val result = withContext(Dispatchers.IO) {
                                runCatching {
                                    val name = com.argos.files.data.validateFileName(requestedName)
                                    val writableParent = requireNotNull(parent) {
                                        "No destination folder is open."
                                    }
                                    require(writableParent.isDirectory && writableParent.canWrite()) {
                                        "This folder is not writable."
                                    }
                                    require(writableParent.listFiles().none { it.name.equals(name, ignoreCase = true) }) {
                                        "An item with this name already exists."
                                    }
                                    writableParent.createDirectory(name) ?: error("Unable to create folder.")
                                }
                            }
                            isWorking = false
                            result.onSuccess {
                                showCreateFolderDialog = false
                                newFolderName = ""
                                refreshFolder()
                                snackbarHostState.showSnackbar("Folder created.")
                            }.onFailure {
                                snackbarHostState.showSnackbar(it.message ?: "Unable to create folder.")
                            }
                        }
                    }
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(enabled = !isWorking, onClick = { showCreateFolderDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showArchiveDialog) {
        AlertDialog(
            onDismissRequest = { if (!isWorking) showArchiveDialog = false },
            title = { Text("Create ZIP archive") },
            text = {
                OutlinedTextField(
                    value = archiveName,
                    onValueChange = { archiveName = it },
                    singleLine = true,
                    label = { Text("Archive name") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    enabled = archiveName.isNotBlank() && !isWorking,
                    onClick = {
                        val sources = archiveSources
                        val name = archiveName
                        showArchiveDialog = false
                        archiveSources = emptyList()
                        executeArchive(sources, name)
                    }
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(enabled = !isWorking, onClick = { showArchiveDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    FileDetailsDialog(file = detailsFile, onDismiss = { detailsFile = null })
    previewFile?.let { file -> FilePreviewDialog(file = file, onDismiss = { previewFile = null }) }

    if (dialogFile != null) {
        val target = dialogFile!!
        when (dialogAction) {
            "rename" -> AlertDialog(
                onDismissRequest = { dialogFile = null },
                title = { Text("Rename") },
                text = {
                    OutlinedTextField(
                        value = renameValue,
                        onValueChange = { renameValue = it },
                        singleLine = true,
                        label = { Text("New name") }
                    )
                },
                confirmButton = {
                    TextButton(enabled = renameValue.isNotBlank() && !isWorking, onClick = {
                        scope.launch {
                            isWorking = true
                            val result = withContext(Dispatchers.IO) {
                                runCatching { SafFileOperations.rename(target, renameValue) }
                            }
                            isWorking = false
                            dialogFile = null
                            result.onSuccess { ok ->
                                snackbarHostState.showSnackbar(if (ok) "Name changed." else "Unable to rename item.")
                                refreshFolder()
                            }.onFailure {
                                snackbarHostState.showSnackbar(it.message ?: "Unable to rename item.")
                            }
                        }
                    }) { Text("Rename") }
                },
                dismissButton = { TextButton(onClick = { dialogFile = null }) { Text("Cancel") } }
            )
            "delete" -> AlertDialog(
                onDismissRequest = { dialogFile = null },
                title = { Text("Delete item?") },
                text = { Text("${target.name ?: "Selected item"} will be permanently deleted.") },
                confirmButton = {
                    TextButton(enabled = !isWorking, onClick = {
                        scope.launch {
                            isWorking = true
                            val result = withContext(Dispatchers.IO) {
                                runCatching { SafFileOperations.delete(target) }
                            }
                            isWorking = false
                            dialogFile = null
                            result.onSuccess { ok ->
                                snackbarHostState.showSnackbar(if (ok) "Item deleted." else "Unable to delete item.")
                                refreshFolder()
                            }.onFailure {
                                snackbarHostState.showSnackbar(it.message ?: "Unable to delete item.")
                            }
                        }
                    }) { Text("Delete") }
                },
                dismissButton = { TextButton(onClick = { dialogFile = null }) { Text("Cancel") } }
            )
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Argos Files", fontWeight = FontWeight.SemiBold)
                        Text(
                            currentFolder?.name ?: "Your files, under your control",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    if (folderStack.size > 1) {
                        IconButton(onClick = {
                            browserViewModel.navigateBack()
                        }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                actions = {
                    if (currentFolder != null && folderStack.firstOrNull()?.uri?.scheme == "content") {
                        IconButton(onClick = { toggleBookmark() }, enabled = !isWorking) {
                            Icon(
                                Icons.Default.Star,
                                contentDescription = if (bookmarks.any { it.rootUri == context.getSharedPreferences("argos_files", android.content.Context.MODE_PRIVATE).getString("last_opened_tree_uri", null) && it.documentIds == FolderShortcutStore.idsFromStack(folderStack) }) "Remove bookmark" else "Bookmark folder",
                                tint = if (bookmarks.any { it.rootUri == context.getSharedPreferences("argos_files", android.content.Context.MODE_PRIVATE).getString("last_opened_tree_uri", null) && it.documentIds == FolderShortcutStore.idsFromStack(folderStack) }) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { showShortcutsDialog = true }, enabled = !isWorking) {
                            Icon(Icons.Default.History, contentDescription = "Bookmarks and recent folders")
                        }
                        IconButton(onClick = { gridView = !gridView }, enabled = !isWorking) {
                            Icon(
                                if (gridView) Icons.Default.ViewList else Icons.Default.GridView,
                                contentDescription = if (gridView) "Switch to list view" else "Switch to grid view"
                            )
                        }
                        androidx.compose.foundation.layout.Box {
                            IconButton(onClick = { sortMenuExpanded = true }, enabled = !isWorking) {
                                Icon(Icons.Default.Sort, contentDescription = "Sort files")
                            }
                            DropdownMenu(
                                expanded = sortMenuExpanded,
                                onDismissRequest = { sortMenuExpanded = false }
                            ) {
                                listOf("Name", "Date modified", "Size", "Type").forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(if (sortOption == option) "✓ $option ${if (sortDescending) "↓" else "↑"}" else option) },
                                        onClick = {
                                            if (sortOption == option) sortDescending = !sortDescending
                                            else {
                                                sortOption = option
                                                sortDescending = false
                                            }
                                            sortMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                    IconButton(onClick = { showStorageUsageDialog = true }, enabled = !isWorking) {
                        Icon(Icons.Default.Storage, contentDescription = "Storage usage")
                    }
                    IconButton(onClick = { showSettingsDialog = true }) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                    if (currentFolder != null && selectionMode && selectedUris.isNotEmpty()) {
                        IconButton(onClick = { shareSelectedFiles() }, enabled = !isWorking) {
                            Icon(Icons.Default.Share, contentDescription = "Share selected files")
                        }
                        IconButton(onClick = { startBatchTransfer("Copy") }, enabled = !isWorking) {
                            Icon(Icons.Default.Folder, contentDescription = "Copy selected items")
                        }
                        IconButton(onClick = { startBatchTransfer("Move") }, enabled = !isWorking) {
                            Icon(Icons.Default.FolderOpen, contentDescription = "Move selected items")
                        }
                        IconButton(onClick = { startArchive(visibleChildren.filter { it.uri.toString() in selectedUris }) }, enabled = !isWorking) {
                            Icon(Icons.Default.Folder, contentDescription = "Create ZIP archive")
                        }
                        IconButton(onClick = { showBatchDeleteDialog = true }, enabled = !isWorking) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete selected items")
                        }
                    }
                    if (currentFolder != null && !selectionMode) {
                        IconButton(onClick = {
                            newFolderName = ""
                            showCreateFolderDialog = true
                        }, enabled = !isWorking) {
                            Icon(Icons.Default.CreateNewFolder, contentDescription = "Create folder")
                        }
                    }
                    if (currentFolder != null) {
                        IconButton(onClick = {
                            selectionMode = !selectionMode
                            selectedUris.clear()
                        }) {
                            Icon(Icons.Default.CheckBox, contentDescription = if (selectionMode) "Clear selection" else "Select multiple items")
                        }
                    }
                    IconButton(onClick = { folderPicker.launch(null) }, enabled = !isWorking) {
                        Icon(Icons.Default.FolderOpen, contentDescription = "Choose folder")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                    actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                NavigationBarItem(
                    selected = selectedNavigation == "Home",
                    onClick = {
                        selectedNavigation = "Home"
                        folderStack.firstOrNull()?.let { browserViewModel.openFolderStack(listOf(it)) }
                        searchQuery = ""
                        selectedUris.clear()
                        selectionMode = false
                    },
                    icon = { Icon(Icons.Default.Home, contentDescription = null) },
                    label = { Text("Home") }
                )
                NavigationBarItem(
                    selected = selectedNavigation == "Files",
                    onClick = {
                        selectedNavigation = "Files"
                        if (currentFolder == null) folderPicker.launch(null)
                    },
                    icon = { Icon(Icons.Default.Folder, contentDescription = null) },
                    label = { Text("Files") }
                )
                NavigationBarItem(
                    selected = selectedNavigation == "Recent",
                    onClick = {
                        selectedNavigation = "Recent"
                        showShortcutsDialog = true
                    },
                    icon = { Icon(Icons.Default.History, contentDescription = null) },
                    label = { Text("Recent") }
                )
                NavigationBarItem(
                    selected = selectedNavigation == "Settings",
                    onClick = {
                        selectedNavigation = "Settings"
                        showSettingsDialog = true
                    },
                    icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                    label = { Text("Settings") }
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        currentFolder?.name ?: "Your files",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        if (currentFolder == null) "Choose a storage location to get started"
                        else "${children.size} items · ${if (gridView) "Grid view" else "List view"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    onClick = { showStorageLocationsDialog = true },
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Storage, contentDescription = null)
                        Text("Storage", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            if (currentFolder != null && folderStack.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    folderStack.forEachIndexed { index, folder ->
                        if (index > 0) {
                            Text("›", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(
                            onClick = {
                                browserViewModel.navigateTo(folder)
                                recordRecent(folderStack.take(index + 1))
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                folder.name ?: "Storage",
                                maxLines = 1,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (index == folderStack.lastIndex) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (selectionMode) "${selectedUris.size} selected" else "Files and folders",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.weight(1f))
                if (selectionMode) {
                    TextButton(onClick = {
                        val visibleKeys = visibleChildren.map { it.uri.toString() }
                        if (visibleKeys.all { it in selectedUris }) selectedUris.removeAll(visibleKeys.toSet())
                        else visibleKeys.filterNot { it in selectedUris }.forEach { selectedUris.add(it) }
                    }, enabled = visibleChildren.isNotEmpty()) {
                        Text(if (visibleChildren.all { it.uri.toString() in selectedUris }) "Deselect all" else "Select all")
                    }
                } else {
                    val itemCountLabel = if (searchQuery.isBlank()) {
                        "${children.size} ${if (children.size == 1) "item" else "items"}"
                    } else {
                        "${visibleChildren.size} results"
                    }
                    Text(itemCountLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (currentFolder != null) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    label = { Text("Search this folder and subfolders") },
                    shape = RoundedCornerShape(16.dp),
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search")
                            }
                        }
                    }
                )
            }
            if (isSearchingRecursively) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.height(18.dp), strokeWidth = 2.dp)
                    Text("Searching subfolders…", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            recursiveSearchError?.let { message ->
                Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            if (isWorking) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator()
                    Column(Modifier.weight(1f)) {
                        Text("File operation in progress…")
                        if (transferProgress.isNotBlank()) Text(transferProgress, style = MaterialTheme.typography.labelSmall)
                        if (transferIndeterminate) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        } else {
                            LinearProgressIndicator(
                                progress = { transferProgressFraction },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    TextButton(onClick = { transferJob?.cancel() }) { Text("Cancel") }
                }
            }
            if (currentFolder == null) {
                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Icon(
                            Icons.Default.FolderOpen,
                            contentDescription = null,
                            modifier = Modifier.padding(24.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.height(22.dp))
                    Text(
                        "Your storage, organized.",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Choose a folder to browse, organize, preview and manage your files.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(22.dp))
                    Button(onClick = { folderPicker.launch(null) }, enabled = !isWorking) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null)
                        Spacer(Modifier.height(0.dp))
                        Text("Choose storage folder")
                    }
                }
            } else if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.padding(24.dp))
            } else if (children.isEmpty() && searchQuery.isBlank()) {
                Text("This folder is empty.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else if (visibleChildren.isEmpty()) {
                Text("No matching items found.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                if (gridView) {
                    FileItemsGrid(
                        files = visibleChildren,
                        selectedUris = selectedUris.toSet(),
                        selectionMode = selectionMode,
                        onOpen = { file ->
                            if (selectionMode) {
                                val key = file.uri.toString()
                                if (key in selectedUris) selectedUris.remove(key) else selectedUris.add(key)
                            } else if (file.isDirectory) showFolder(file) else openFile(file)
                        },
                        onSelectionChange = { file, checked ->
                            val key = file.uri.toString()
                            if (checked && key !in selectedUris) selectedUris.add(key)
                            else if (!checked) selectedUris.remove(key)
                        },
                        actions = { file ->
                            FileItemActionButton(
                                file = file,
                                expanded = menuFile?.uri == file.uri,
                                onExpand = { menuFile = file },
                                onDismiss = { menuFile = null },
                                onDetails = { menuFile = null; detailsFile = file },
                                onShare = { menuFile = null; shareFile(file) },
                                onRename = {
                                    menuFile = null
                                    dialogFile = file
                                    dialogAction = "rename"
                                    renameValue = file.name.orEmpty()
                                },
                                onCopy = { menuFile = null; startTransfer(file, "Copy") },
                                onMove = { menuFile = null; startTransfer(file, "Move") },
                                onDelete = {
                                    menuFile = null
                                    dialogFile = file
                                    dialogAction = "delete"
                                },
                                onArchive = { menuFile = null; startArchive(listOf(file)) },
                                onBrowseArchive = { menuFile = null; archiveViewerFile = file },
                                onExtract = { menuFile = null; executeExtract(file) }
                            )
                        }
                    )
                } else {
                    FileItemsList(
                        files = visibleChildren,
                        selectedUris = selectedUris.toSet(),
                        selectionMode = selectionMode,
                        onOpen = { file ->
                            if (selectionMode) {
                                val key = file.uri.toString()
                                if (key in selectedUris) selectedUris.remove(key) else selectedUris.add(key)
                            } else if (file.isDirectory) showFolder(file) else openFile(file)
                        },
                        onSelectionChange = { file, checked ->
                            val key = file.uri.toString()
                            if (checked && key !in selectedUris) selectedUris.add(key)
                            else if (!checked) selectedUris.remove(key)
                        },
                        actions = { file ->
                            FileItemActionButton(
                                file = file,
                                expanded = menuFile?.uri == file.uri,
                                onExpand = { menuFile = file },
                                onDismiss = { menuFile = null },
                                onDetails = { menuFile = null; detailsFile = file },
                                onShare = { menuFile = null; shareFile(file) },
                                onRename = {
                                    menuFile = null
                                    dialogFile = file
                                    dialogAction = "rename"
                                    renameValue = file.name.orEmpty()
                                },
                                onCopy = { menuFile = null; startTransfer(file, "Copy") },
                                onMove = { menuFile = null; startTransfer(file, "Move") },
                                onDelete = {
                                    menuFile = null
                                    dialogFile = file
                                    dialogAction = "delete"
                                },
                                onArchive = { menuFile = null; startArchive(listOf(file)) },
                                onBrowseArchive = { menuFile = null; archiveViewerFile = file },
                                onExtract = { menuFile = null; executeExtract(file) }
                            )
                        }
                    )
                }
        }
    }
}
}
