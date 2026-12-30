package com.argos.files.ui

import android.content.Intent
import android.content.ClipData
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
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
import com.argos.files.data.SafFileOperations
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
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
fun ArgosApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val folderStack = remember { mutableStateListOf<DocumentFile>() }
    val currentFolder = folderStack.lastOrNull()
    val children = remember { mutableStateListOf<DocumentFile>() }
    var isLoading by remember { mutableStateOf(false) }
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
    var searchQuery by remember { mutableStateOf("") }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var sortOption by remember { mutableStateOf("Name") }
    var sortDescending by remember { mutableStateOf(false) }
    var gridView by remember { mutableStateOf(false) }
    val selectedUris = remember { mutableStateListOf<String>() }
    val visibleChildren = children.filter { file ->
        val query = searchQuery.trim()
        query.isEmpty() || file.name.orEmpty().contains(query, ignoreCase = true) ||
            (file.type ?: "").contains(query, ignoreCase = true)
    }.let { files ->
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

    fun showFolder(folder: DocumentFile, addToStack: Boolean = true) {
        scope.launch {
            isLoading = true
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    folder.listFiles().sortedWith(
                        compareBy<DocumentFile> { !it.isDirectory }
                            .thenBy { it.name?.lowercase().orEmpty() }
                    )
                }
            }
            if (result.isSuccess) {
                if (addToStack) {
                    folderStack.add(folder)
                    selectedUris.clear()
                    selectionMode = false
                    searchQuery = ""
                }
                children.clear()
                children.addAll(result.getOrDefault(emptyList()))
            } else {
                snackbarHostState.showSnackbar("Unable to read files in this folder.")
            }
            isLoading = false
        }
    }

    fun refreshFolder() {
        currentFolder?.let { showFolder(it, addToStack = false) }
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
                showFolder(root)
            } else {
                preferences.edit().remove("last_opened_tree_uri").apply()
            }
        }
    }

    fun shareFile(file: DocumentFile) {
        if (file.isDirectory) return
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = file.type ?: "*/*"
            putExtra(Intent.EXTRA_STREAM, file.uri)
            clipData = ClipData.newUri(context.contentResolver, file.name, file.uri)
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
        val selected = children.filter { it.uri.toString() in selectedUris }
        val files = selected.filterNot { it.isDirectory }
        if (files.isEmpty()) {
            scope.launch { snackbarHostState.showSnackbar("Select at least one file to share.") }
            return
        }
        val uris = ArrayList(files.map { it.uri })
        val clip = ClipData.newUri(context.contentResolver, files.first().name, files.first().uri).apply {
            files.drop(1).forEach { addItem(ClipData.Item(it.uri)) }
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
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(file.uri, file.type ?: "*/*")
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
                                SafFileOperations.copy(context.contentResolver, source, destination, onProgress, replaceExisting)
                            } else {
                                SafFileOperations.move(context.contentResolver, source, destination, onProgress, replaceExisting)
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
        transferFiles = children.filter { it.uri.toString() in selectedUris }
        transferAction = action
        destinationPicker.launch(null)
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
                folderStack.clear()
                children.clear()
                showFolder(root)
            }
        }
    }

    if (showConflictDialog) {
        AlertDialog(
            onDismissRequest = {
                showConflictDialog = false
                conflictDestination = null
                conflictSources = emptyList()
                conflictNames = emptyList()
            },
            title = { Text("Matching names found") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${conflictNames.size} item(s) already exist in the selected destination.")
                    conflictNames.take(5).forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                    if (conflictNames.size > 5) Text("and ${conflictNames.size - 5} more…")
                    Text("Choose whether to replace existing items, keep both copies, or skip items whose names already exist.")
                }
            },
            confirmButton = {
                TextButton(onClick = {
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
                }) { Text("Replace") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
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
                    }) { Text("Keep both") }
                    TextButton(onClick = {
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
                    }) { Text("Skip existing") }
                    TextButton(onClick = {
                        showConflictDialog = false
                        conflictDestination = null
                        conflictSources = emptyList()
                        conflictNames = emptyList()
                    }) { Text("Cancel") }
                }
            }
        )
    }

    if (showBatchDeleteDialog) {
        AlertDialog(
            onDismissRequest = { if (!isWorking) showBatchDeleteDialog = false },
            title = { Text("Delete selected items?") },
            text = { Text("${selectedUris.size} item will be permanently deleted.") },
            confirmButton = {
                TextButton(enabled = !isWorking, onClick = {
                    val targets = children.filter { it.uri.toString() in selectedUris }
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
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(enabled = !isWorking, onClick = { showBatchDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (detailsFile != null) {
        val file = detailsFile!!
        val size = if (file.isDirectory) "Folder" else formatFileSize(file.length())
        val modified = file.lastModified().takeIf { it > 0L }?.let {
            android.text.format.DateFormat.format("dd MMM yyyy, HH:mm", it).toString()
        } ?: "Unavailable"
        AlertDialog(
            onDismissRequest = { detailsFile = null },
            title = { Text(file.name ?: "Item details") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Type: ${if (file.isDirectory) "Folder" else file.type ?: "Unknown"}")
                    Text("Size: $size")
                    Text("Modified: $modified")
                    Text("Readable: ${if (file.canRead()) "Yes" else "No"}")
                    Text("Writable: ${if (file.canWrite()) "Yes" else "No"}")
                }
            },
            confirmButton = { TextButton(onClick = { detailsFile = null }) { Text("Close") } }
        )
    }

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
                            folderStack.removeAt(folderStack.lastIndex)
                            folderStack.lastOrNull()?.let { showFolder(it, addToStack = false) }
                        }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                actions = {
                    if (currentFolder != null) {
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
                        IconButton(onClick = { showBatchDeleteDialog = true }, enabled = !isWorking) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete selected items")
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
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(Modifier.height(4.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(Icons.Default.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                    Column(Modifier.weight(1f)) {
                        Text("Storage browser", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Choose a folder to browse your files.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Button(onClick = { folderPicker.launch(null) }) { Text("Choose") }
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
                                while (folderStack.lastIndex > index) {
                                    folderStack.removeAt(folderStack.lastIndex)
                                }
                                showFolder(folder, addToStack = false)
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
                    fontWeight = FontWeight.SemiBold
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
                    Text("${children.size} item", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (currentFolder != null) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    label = { Text("Search this folder") }
                )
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
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(modifier = Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(12.dp))
                        Text("No folder selected", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Grant access using Android's secure folder picker.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.padding(24.dp))
            } else if (children.isEmpty()) {
                Text("This folder is empty.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else if (visibleChildren.isEmpty()) {
                Text("No matching items found.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                if (gridView) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 152.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(visibleChildren, key = { it.uri.toString() }) { file ->
                            val selected = file.uri.toString() in selectedUris
                            Card(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    if (selectionMode) {
                                        val key = file.uri.toString()
                                        if (key in selectedUris) selectedUris.remove(key) else selectedUris.add(key)
                                    } else if (file.isDirectory) showFolder(file) else openFile(file)
                                },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (selected) MaterialTheme.colorScheme.secondaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerLow
                                )
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Icon(
                                            if (file.isDirectory) Icons.Default.Folder else Icons.Default.Storage,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(4.dp)
                                        )
                                        if (selectionMode) {
                                            Checkbox(
                                                checked = selected,
                                                onCheckedChange = { checked ->
                                                    val key = file.uri.toString()
                                                    if (checked && key !in selectedUris) selectedUris.add(key)
                                                    else if (!checked) selectedUris.remove(key)
                                                }
                                            )
                                        } else {
                                            androidx.compose.foundation.layout.Box {
                                                IconButton(onClick = { menuFile = file }) {
                                                    Icon(Icons.Default.MoreVert, contentDescription = "More options")
                                                }
                                                FileItemActionsMenu(
                                    file = file,
                                    expanded = menuFile?.uri == file.uri,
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
                                    }
                                ) {
                                                    DropdownMenuItem(text = { Text("Details") }, onClick = {
                                                        menuFile = null
                                                        detailsFile = file
                                                    })
                                                    if (!file.isDirectory) {
                                                        DropdownMenuItem(text = { Text("Share") }, onClick = {
                                                            menuFile = null
                                                            shareFile(file)
                                                        })
                                                    }
                                                    DropdownMenuItem(text = { Text("Rename") }, onClick = {
                                                        menuFile = null
                                                        dialogFile = file
                                                        dialogAction = "rename"
                                                        renameValue = file.name.orEmpty()
                                                    })
                                                    DropdownMenuItem(text = { Text("Copy") }, onClick = {
                                                        menuFile = null
                                                        startTransfer(file, "Copy")
                                                    })
                                                    DropdownMenuItem(text = { Text("Move") }, onClick = {
                                                        menuFile = null
                                                        startTransfer(file, "Move")
                                                    })
                                                    DropdownMenuItem(text = { Text("Delete") }, onClick = {
                                                        menuFile = null
                                                        dialogFile = file
                                                        dialogAction = "delete"
                                                    })
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        file.name ?: "Unnamed file",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 2
                                    )
                                    Text(
                                        if (file.isDirectory) "Folder" else file.type ?: "File",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(visibleChildren, key = { it.uri.toString() }) { file ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f).clickable {
                                        if (selectionMode) {
                                            val key = file.uri.toString()
                                            if (key in selectedUris) selectedUris.remove(key) else selectedUris.add(key)
                                        } else if (file.isDirectory) showFolder(file) else openFile(file)
                                    }.padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Icon(
                                        if (file.isDirectory) Icons.Default.Folder else Icons.Default.Storage,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Column(Modifier.weight(1f)) {
                                        Text(file.name ?: "Unnamed file", style = MaterialTheme.typography.bodyLarge)
                                        Text(
                                            if (file.isDirectory) "Folder" else file.type ?: "File",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (selectionMode) {
                                    Checkbox(
                                        checked = file.uri.toString() in selectedUris,
                                        onCheckedChange = { checked ->
                                            val key = file.uri.toString()
                                            if (checked && key !in selectedUris) selectedUris.add(key)
                                            else if (!checked) selectedUris.remove(key)
                                        }
                                    )
                                } else androidx.compose.foundation.layout.Box {
                                    IconButton(onClick = { menuFile = file }) {
                                        Icon(Icons.Default.MoreVert, contentDescription = "More options")
                                    }
                                    FileItemActionsMenu(
                                    file = file,
                                    expanded = menuFile?.uri == file.uri,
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
                                    }
                                ) {
                                        DropdownMenuItem(text = { Text("Details") }, onClick = {
                                            menuFile = null
                                            detailsFile = file
                                        })
                                        if (!file.isDirectory) {
                                            DropdownMenuItem(text = { Text("Share") }, onClick = {
                                                menuFile = null
                                                shareFile(file)
                                            })
                                        }
                                        DropdownMenuItem(text = { Text("Rename") }, onClick = {
                                            menuFile = null
                                            dialogFile = file
                                            dialogAction = "rename"
                                            renameValue = file.name.orEmpty()
                                        })
                                        DropdownMenuItem(text = { Text("Copy") }, onClick = {
                                            menuFile = null
                                            startTransfer(file, "Copy")
                                        })
                                        DropdownMenuItem(text = { Text("Move") }, onClick = {
                                            menuFile = null
                                            startTransfer(file, "Move")
                                        })
                                        DropdownMenuItem(text = { Text("Delete") }, onClick = {
                                            menuFile = null
                                            dialogFile = file
                                            dialogAction = "delete"
                                        })
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatFileSize(bytes: Long): String {
    if (bytes < 0L) return "Unavailable"
    if (bytes < 1024L) return "$bytes B"
    val units = listOf("KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var unit = -1
    do {
        value /= 1024.0
        unit++
    } while (value >= 1024.0 && unit < units.lastIndex)
    return String.format(java.util.Locale.getDefault(), "%.1f %s", value, units[unit])
}
