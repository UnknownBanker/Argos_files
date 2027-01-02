package com.argos.files.ui

import android.Manifest
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.window.Dialog
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.argos.files.data.ArchiveRepository
import com.argos.files.data.BookmarksRepository
import com.argos.files.data.FileCategory
import com.argos.files.data.FileEntry
import com.argos.files.data.LocalFileRepository
import com.argos.files.data.MediaEntry
import com.argos.files.data.MediaKind
import com.argos.files.data.MediaStoreRepository
import com.argos.files.data.RecentFilesRepository
import com.argos.files.data.StorageLocationRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.DateFormat
import java.util.Date
import java.util.Locale

private val Ink = Color(0xFF202124)
private val Muted = Color(0xFF5F6368)
private val Blue = Color(0xFF1A73E8)
private val SurfaceTone = Color(0xFFF8F9FA)
private val Line = Color(0xFFE8EAED)

private enum class FileSort { NAME, MODIFIED, SIZE }

private fun fileSortFromPreference(value: String): FileSort =
    runCatching { FileSort.valueOf(value) }.getOrDefault(FileSort.NAME)
private enum class MainTab { CLEAN, BROWSE, SHARE }

@Composable
fun ArgosApp() {
    val context = LocalContext.current
    val repository = remember { LocalFileRepository() }
    val mediaRepository = remember(context) { MediaStoreRepository(context) }
    var hasAccess by remember { mutableStateOf(hasStorageAccess(context)) }
    var permissionCheck by remember { mutableStateOf(0) }
    var mediaPermissionCheck by remember { mutableStateOf(0) }

    val mediaPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { mediaPermissionCheck++ }

    val settingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        hasAccess = hasStorageAccess(context)
        permissionCheck++
    }
    val legacyPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasAccess = hasStorageAccess(context)
        permissionCheck++
    }

    fun requestStorageAccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val intent = Intent(
                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                Uri.parse("package:${context.packageName}")
            )
            runCatching { settingsLauncher.launch(intent) }.onFailure {
                settingsLauncher.launch(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
            }
        } else {
            legacyPermissionLauncher.launch(
                arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE)
            )
        }
    }

    if (!hasAccess) {
        MediaOnlyScreen(
            repository = mediaRepository,
            permissionCheck = mediaPermissionCheck,
            onRequestMedia = { kind ->
                val permissions = com.argos.files.data.MediaPermissionPolicy.requiredPermissions(kind, Build.VERSION.SDK_INT).toTypedArray()
                mediaPermissionLauncher.launch(permissions)
            },
            onRequestStorageAccess = ::requestStorageAccess
        )
        return
    }

    FileBrowser(repository = repository, permissionCheck = permissionCheck)
}

private fun hasStorageAccess(context: android.content.Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Environment.isExternalStorageManager()
    } else {
        context.checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED &&
            context.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
    }
}

@Composable
private fun PermissionScreen(onRequest: () -> Unit) {
    Surface(color = Color.White, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(color = Color(0xFFE8F0FE), shape = CircleShape, modifier = Modifier.size(84.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Storage, contentDescription = null, tint = Blue, modifier = Modifier.size(38.dp))
                }
            }
            Text("Allow storage access", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.padding(top = 24.dp))
            Text(
                "Argos Files needs access to shared storage to browse and manage your files.",
                style = MaterialTheme.typography.bodyMedium,
                color = Muted,
                modifier = Modifier.padding(top = 10.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Surface(
                color = SurfaceTone,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().padding(top = 22.dp)
            ) {
                Text(
                    "Your files stay on your device. Android will show the required permission prompt or settings page.",
                    color = Muted,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(16.dp)
                )
            }
            androidx.compose.material3.Button(
                onClick = onRequest,
                modifier = Modifier.fillMaxWidth().padding(top = 24.dp).height(52.dp)
            ) {
                Text("Grant access")
            }
        }
    }
}

@Composable
private fun MediaOnlyScreen(
    repository: MediaStoreRepository,
    permissionCheck: Int,
    onRequestMedia: (MediaKind) -> Unit,
    onRequestStorageAccess: () -> Unit
) {
    var selectedKind by remember { mutableStateOf(MediaKind.IMAGE) }
    var previewEntry by remember { mutableStateOf<MediaEntry?>(null) }
    var playbackEntry by remember { mutableStateOf<MediaEntry?>(null) }
    var entries by remember { mutableStateOf<List<MediaEntry>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val hasPermission = repository.hasAccess(selectedKind)

    LaunchedEffect(selectedKind, permissionCheck) {
        loading = true
        error = null
        val result = withContext(Dispatchers.IO) {
            runCatching { if (repository.hasAccess(selectedKind)) repository.query(selectedKind) else emptyList() }
        }
        entries = result.getOrDefault(emptyList())
        error = result.exceptionOrNull()?.message
        loading = false
    }

    Scaffold(
        containerColor = Color.White,
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                NavigationBarItem(selected = selectedKind == MediaKind.IMAGE, onClick = { selectedKind = MediaKind.IMAGE }, icon = { Icon(Icons.Default.Image, null) }, label = { Text("Images") })
                NavigationBarItem(selected = selectedKind == MediaKind.VIDEO, onClick = { selectedKind = MediaKind.VIDEO }, icon = { Icon(Icons.Default.VideoFile, null) }, label = { Text("Videos") })
                NavigationBarItem(selected = selectedKind == MediaKind.AUDIO, onClick = { selectedKind = MediaKind.AUDIO }, icon = { Icon(Icons.Default.AudioFile, null) }, label = { Text("Audio") })
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp, vertical = 16.dp)) {
            Text("Argos Files", color = Ink, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Media library", color = Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
            Surface(color = SurfaceTone, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 14.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Browse shared media without enabling All files access.", color = Ink, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Text("Only the selected media category is requested. Full folder management remains optional.", color = Muted, style = MaterialTheme.typography.bodySmall)
                    androidx.compose.material3.Button(onClick = onRequestStorageAccess, modifier = Modifier.fillMaxWidth()) {
                        Text("Enable full file management")
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    when (selectedKind) { MediaKind.IMAGE -> "Images"; MediaKind.VIDEO -> "Videos"; MediaKind.AUDIO -> "Audio" },
                    color = Ink, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Text("${entries.size}", color = Muted, style = MaterialTheme.typography.labelLarge)
            }
            when {
                !hasPermission -> {
                    Spacer(Modifier.height(18.dp))
                    Text("Allow access to ${selectedKind.name.lowercase()} to see media on this device.", color = Muted, style = MaterialTheme.typography.bodyMedium)
                    androidx.compose.material3.Button(onClick = { onRequestMedia(selectedKind) }, modifier = Modifier.fillMaxWidth().padding(top = 14.dp)) {
                        Text("Allow ${selectedKind.name.lowercase()} access")
                    }
                }
                loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { androidx.compose.material3.CircularProgressIndicator() }
                error != null -> Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 16.dp))
                entries.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("No media found in this category.", color = Muted) }
                else -> LazyColumn(modifier = Modifier.fillMaxSize().padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(entries, key = { "${it.kind.name}:${it.id}" }) { entry ->
                        Surface(
                            color = SurfaceTone, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().clickable {
                                when (entry.kind) {
                                    MediaKind.IMAGE -> previewEntry = entry
                                    MediaKind.VIDEO, MediaKind.AUDIO -> playbackEntry = entry
                                }
                            }
                        ) {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                MediaEntryThumbnail(entry)
                                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                    Text(entry.displayName, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${formatBytes(entry.sizeBytes)} · ${formatDate(entry.modifiedAtMillis)}", color = Muted, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    previewEntry?.let { entry ->
        MediaImagePreviewDialog(entry = entry, onDismiss = { previewEntry = null })
    }
    playbackEntry?.let { entry ->
        MediaPlayerDialog(
            uri = entry.uri,
            title = entry.displayName,
            isVideo = entry.kind == MediaKind.VIDEO,
            onDismiss = { playbackEntry = null }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileBrowser(repository: LocalFileRepository, permissionCheck: Int) {
    val context = LocalContext.current
    var storageLocations by remember(context) { mutableStateOf(StorageLocationRepository(context).listLocations()) }
    var currentRoot by remember { mutableStateOf(repository.storageRoot) }
    val root = currentRoot
    val currentStorageLabel = storageLocations.firstOrNull { it.root == root }?.label ?: "Storage"
    val activeRepository = remember(root, storageLocations) {
        LocalFileRepository(rootProvider = { root }, allowedRoots = (storageLocations.map { it.root } + root).distinct())
    }
    val viewModel: FileBrowserViewModel = viewModel(
        key = root.absolutePath + storageLocations.joinToString(separator = "|") { it.root.absolutePath },
        factory = remember(activeRepository) { FileBrowserViewModelFactory(activeRepository) }
    )
    val browserState by viewModel.state.collectAsStateWithLifecycle()
    val entries = browserState.entries
    val loading = browserState.isLoading
    val error = browserState.error
    val operationError = browserState.operationError
    val archiveRepository = remember(root, storageLocations) {
        ArchiveRepository({ root }, (storageLocations.map { it.root } + root).distinct())
    }
    val recentRepository = remember(context, root, storageLocations) {
        RecentFilesRepository(context, rootProvider = { root }, allowedRoots = (storageLocations.map { it.root } + root).distinct())
    }
    val bookmarksRepository = remember(context, root, storageLocations) {
        BookmarksRepository(context, rootProvider = { root }, allowedRoots = (storageLocations.map { it.root } + root).distinct())
    }
    var currentDirectory by remember(root) { mutableStateOf(root) }
    var recentFiles by remember(recentRepository) { mutableStateOf(recentRepository.list()) }
    var historyRecords by remember(recentRepository) { mutableStateOf(recentRepository.history()) }
    var historyDialogOpen by remember { mutableStateOf(false) }
    var starredItems by remember(bookmarksRepository) { mutableStateOf(bookmarksRepository.list()) }
    val preferences = remember(context) { context.getSharedPreferences("argos_file_preferences", Context.MODE_PRIVATE) }
    var showHidden by remember(preferences) { mutableStateOf(preferences.getBoolean("show_hidden", false)) }
    var isGridView by remember(preferences) { mutableStateOf(preferences.getBoolean("grid_view", false)) }
    var sort by remember(preferences) { mutableStateOf(fileSortFromPreference(preferences.getString("sort_order", "NAME").orEmpty())) }
    var sortAscending by remember(preferences) { mutableStateOf(preferences.getBoolean("sort_ascending", true)) }
    var settingsDialogOpen by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var activeCategory by remember { mutableStateOf<FileCategory?>(null) }
    var searchOpen by remember { mutableStateOf(false) }
    var refreshVersion by remember { mutableStateOf(0) }
    var menuOpen by remember { mutableStateOf(false) }
    var storageDialogOpen by remember { mutableStateOf(false) }
    var createDialog by remember { mutableStateOf(false) }
    var createMenuOpen by remember { mutableStateOf(false) }
    var createAsFile by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<File?>(null) }
    var detailsTarget by remember { mutableStateOf<File?>(null) }
    var deleteTargets by remember { mutableStateOf<List<File>>(emptyList()) }
    var nameInput by remember { mutableStateOf("") }
    var selectedPaths by remember { mutableStateOf<Set<String>>(emptySet()) }
    var transferFiles by remember { mutableStateOf<List<File>>(emptyList()) }
    var transferMode by remember { mutableStateOf("Copy") }
    var previewImage by remember { mutableStateOf<File?>(null) }
    var mediaPlayerFile by remember { mutableStateOf<File?>(null) }
    var textEditorFile by remember { mutableStateOf<File?>(null) }
    var previewArchive by remember { mutableStateOf<File?>(null) }
    var selectedTab by remember { mutableStateOf(MainTab.BROWSE) }

    LaunchedEffect(showHidden) { preferences.edit().putBoolean("show_hidden", showHidden).apply() }
    LaunchedEffect(isGridView) { preferences.edit().putBoolean("grid_view", isGridView).apply() }
    LaunchedEffect(sort) { preferences.edit().putString("sort_order", sort.name).apply() }
    LaunchedEffect(sortAscending) { preferences.edit().putBoolean("sort_ascending", sortAscending).apply() }

    LaunchedEffect(viewModel, currentDirectory, refreshVersion, permissionCheck, query, showHidden, activeCategory) {
        viewModel.load(currentDirectory, query.trim(), showHidden, activeCategory)
        selectedPaths = emptySet()
    }
    val starredPaths = remember(starredItems) { starredItems.map { it.path }.toSet() }

    val visibleEntries = remember(entries, query, showHidden, sort, sortAscending) {
        entries.asSequence()
            .filter { showHidden || !it.name.startsWith(".") }
            .filter { query.isBlank() || it.name.contains(query.trim(), ignoreCase = true) }
            .let { sequence ->
                when (sort) {
                    FileSort.NAME -> sequence.sortedWith(
                        if (sortAscending) compareBy<FileEntry> { !it.isDirectory }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
                        else compareBy<FileEntry> { !it.isDirectory }.thenByDescending(String.CASE_INSENSITIVE_ORDER) { it.name }
                    )
                    FileSort.MODIFIED -> sequence.sortedWith(
                        if (sortAscending) compareBy<FileEntry> { !it.isDirectory }.thenBy { it.modifiedAt }
                        else compareBy<FileEntry> { !it.isDirectory }.thenByDescending { it.modifiedAt }
                    )
                    FileSort.SIZE -> sequence.sortedWith(
                        if (sortAscending) compareBy<FileEntry> { !it.isDirectory }.thenBy { it.sizeBytes }
                        else compareBy<FileEntry> { !it.isDirectory }.thenByDescending { it.sizeBytes }
                    )
                }
            }.toList()
    }

    fun reload() { refreshVersion++ }
    fun runOperation(block: suspend () -> Unit, onSuccess: () -> Unit = {}) {
        viewModel.performOperation(block) {
            reload()
            recentFiles = recentRepository.list()
            historyRecords = recentRepository.history()
            starredItems = bookmarksRepository.list()
            onSuccess()
        }
    }

    Scaffold(
        containerColor = Color.White,
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                NavigationBarItem(
                    selected = selectedTab == MainTab.CLEAN,
                    onClick = { selectedPaths = emptySet(); selectedTab = MainTab.CLEAN },
                    icon = { Icon(Icons.Default.CleaningServices, contentDescription = null) },
                    label = { Text("Clean") }
                )
                NavigationBarItem(
                    selected = selectedTab == MainTab.BROWSE,
                    onClick = { selectedPaths = emptySet(); selectedTab = MainTab.BROWSE },
                    icon = { Icon(Icons.Default.Folder, contentDescription = null) },
                    label = { Text("Browse") }
                )
                NavigationBarItem(
                    selected = selectedTab == MainTab.SHARE,
                    onClick = { selectedPaths = emptySet(); selectedTab = MainTab.SHARE },
                    icon = { Icon(Icons.Default.Share, contentDescription = null) },
                    label = { Text("Share") }
                )
            }
        },
        floatingActionButton = {
            if (selectedTab == MainTab.BROWSE && selectedPaths.isEmpty()) {
                Column(horizontalAlignment = Alignment.End) {
                    DropdownMenu(expanded = createMenuOpen, onDismissRequest = { createMenuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("New folder") },
                            onClick = { createMenuOpen = false; createAsFile = false; nameInput = ""; createDialog = true },
                            leadingIcon = { Icon(Icons.Default.CreateNewFolder, null) }
                        )
                        DropdownMenuItem(
                            text = { Text("New file") },
                            onClick = { createMenuOpen = false; createAsFile = true; nameInput = ""; createDialog = true },
                            leadingIcon = { Icon(Icons.Default.InsertDriveFile, null) }
                        )
                    }
                    FloatingActionButton(onClick = { createMenuOpen = true }, containerColor = Blue, contentColor = Color.White) {
                        Icon(Icons.Default.CreateNewFolder, contentDescription = "Create")
                    }
                }
            }
        }
    ) { padding ->
        if (selectedTab == MainTab.BROWSE) {
        Column(Modifier.fillMaxSize().background(Color.White).padding(padding)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 8.dp, top = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (currentDirectory != root || selectedPaths.isNotEmpty() || activeCategory != null) {
                    IconButton(onClick = {
                        if (selectedPaths.isNotEmpty()) selectedPaths = emptySet()
                        else if (activeCategory != null) activeCategory = null
                        else currentDirectory.parentFile?.let { parent ->
                            if (parent.canonicalFile.toPath().startsWith(root.toPath())) currentDirectory = parent
                        }
                    }) {
                        Icon(if (selectedPaths.isNotEmpty()) Icons.Default.Close else Icons.Default.ArrowBack, contentDescription = "Back", tint = Ink)
                    }
                } else {
                    Icon(Icons.Default.Folder, contentDescription = null, tint = Blue, modifier = Modifier.padding(horizontal = 16.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        if (selectedPaths.isEmpty()) {
                            activeCategory?.label ?: if (currentDirectory == root) "Files" else currentDirectory.name
                        } else "${selectedPaths.size} selected",
                        color = Ink, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    if (selectedPaths.isEmpty()) {
                        Text(
                            currentDirectory.absolutePath.removePrefix(root.absolutePath).ifBlank { "Device storage" },
                            color = Muted, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (selectedPaths.isNotEmpty()) {
                    IconButton(onClick = {
                        shareFiles(context, entries.filter { it.path in selectedPaths }.map { it.file })
                    }) { Icon(Icons.Default.Share, contentDescription = "Share selected", tint = Ink) }
                    IconButton(onClick = {
                        val sources = entries.filter { it.path in selectedPaths }.map { it.file }
                        selectedPaths = emptySet()
                        runOperation(block = { archiveRepository.createZip(sources, currentDirectory, "Archive") { done, total -> viewModel.updateOperationProgress("Creating ZIP", done, total) } })
                    }) { Icon(Icons.Default.Archive, contentDescription = "Compress selected", tint = Ink) }
                    IconButton(onClick = {
                        transferFiles = entries.filter { it.path in selectedPaths }.map { it.file }
                        transferMode = "Copy"
                        selectedPaths = emptySet()
                        query = ""
                        activeCategory = null
                        searchOpen = false
                        currentDirectory = root
                    }) { Icon(Icons.Default.ContentCopy, contentDescription = "Copy selected", tint = Ink) }
                    IconButton(onClick = {
                        transferFiles = entries.filter { it.path in selectedPaths }.map { it.file }
                        transferMode = "Move"
                        selectedPaths = emptySet()
                        query = ""
                        searchOpen = false
                        currentDirectory = root
                    }) { Icon(Icons.Default.DriveFileMove, contentDescription = "Move selected", tint = Ink) }
                    IconButton(onClick = { deleteTargets = entries.filter { it.path in selectedPaths }.map { it.file } }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete selected", tint = Ink)
                    }
                } else {
                    IconButton(onClick = { searchOpen = !searchOpen; if (!searchOpen) query = "" }) {
                        Icon(Icons.Default.Search, contentDescription = "Search", tint = Ink)
                    }
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "More options", tint = Ink)
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(text = { Text("Sort by name") }, onClick = { sort = FileSort.NAME; sortAscending = true; menuOpen = false }, leadingIcon = { Icon(Icons.Default.Sort, null) })
                        DropdownMenuItem(text = { Text("Sort by modified") }, onClick = { sort = FileSort.MODIFIED; sortAscending = false; menuOpen = false })
                        DropdownMenuItem(text = { Text("Sort by size") }, onClick = { sort = FileSort.SIZE; sortAscending = false; menuOpen = false })
                        DropdownMenuItem(text = { Text(if (sortAscending) "Descending order" else "Ascending order") }, onClick = { sortAscending = !sortAscending; menuOpen = false })
                        DropdownMenuItem(
                            text = { Text(if (isGridView) "List view" else "Grid view") },
                            onClick = { isGridView = !isGridView; menuOpen = false },
                            leadingIcon = { Icon(if (isGridView) Icons.Default.ViewList else Icons.Default.GridView, null) }
                        )
                        DropdownMenuItem(text = { Text(if (showHidden) "Hide hidden files" else "Show hidden files") }, onClick = { showHidden = !showHidden; menuOpen = false })
                        if (storageLocations.size > 1) {
                            DropdownMenuItem(
                                text = { Text("Storage locations") },
                                onClick = { storageDialogOpen = true; menuOpen = false },
                                leadingIcon = { Icon(Icons.Default.Storage, null) }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("History") },
                            onClick = { historyDialogOpen = true; menuOpen = false },
                            leadingIcon = { Icon(Icons.Default.History, null) }
                        )
                        DropdownMenuItem(
                            text = { Text("Settings") },
                            onClick = { settingsDialogOpen = true; menuOpen = false },
                            leadingIcon = { Icon(Icons.Default.Settings, null) }
                        )
                        DropdownMenuItem(text = { Text("Refresh") }, onClick = { storageLocations = StorageLocationRepository(context).listLocations(); reload(); menuOpen = false }, leadingIcon = { Icon(Icons.Default.Refresh, null) })
                    }
                }
            }

            if (currentDirectory == root && query.isBlank() && selectedPaths.isEmpty() && activeCategory == null) {
                val storage = remember(root, refreshVersion) {
                    runCatching {
                        StatFs(root.absolutePath).let { it.totalBytes to it.availableBytes }
                    }.getOrNull()
                }
                storage?.let { (total, free) ->
                    val used = (total - free).coerceAtLeast(0L)
                    val fraction = if (total > 0L) (used.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Storage", color = Ink, style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.weight(1f))
                            Text("${formatBytes(used)} used", color = Muted, style = MaterialTheme.typography.labelSmall)
                        }
                        Box(Modifier.fillMaxWidth().height(6.dp).background(Line, CircleShape)) {
                            Box(Modifier.fillMaxWidth(fraction).fillMaxSize().background(Blue, CircleShape))
                        }
                        Text("${formatBytes(free)} free of ${formatBytes(total)}", color = Muted, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            if (transferFiles.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Choose destination for ${transferFiles.size} item(s)", color = Muted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = {
                        val filesToTransfer = transferFiles
                        val destination = currentDirectory
                        val moving = transferMode == "Move"
                        var movedFiles: List<File> = emptyList()
                        runOperation(
                            block = {
                                if (moving) {
                                    movedFiles = activeRepository.moveAll(filesToTransfer, destination) { done, total -> viewModel.updateOperationProgress("Moving files", done, total) }
                                } else {
                                    activeRepository.copyAll(filesToTransfer, destination) { done, total -> viewModel.updateOperationProgress("Copying files", done, total) }
                                }
                            },
                            onSuccess = {
                                if (moving) filesToTransfer.zip(movedFiles).forEach { (oldFile, newFile) ->
                                    bookmarksRepository.replace(oldFile, newFile)
                                    recentRepository.replace(oldFile, newFile)
                                }
                                transferFiles = emptyList()
                                starredItems = bookmarksRepository.list()
                                recentFiles = recentRepository.list()
                                historyRecords = recentRepository.history()
                            }
                        )
                    }) { Text("${transferMode} here") }
                    TextButton(onClick = { transferFiles = emptyList() }) { Text("Cancel") }
                }
            }

            val breadcrumbSegments = currentDirectory.relativeTo(root).path
                .split(File.separatorChar).filter { it.isNotBlank() }
            if (selectedPaths.isEmpty() && activeCategory == null) {
                var breadcrumbPath = root
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        currentStorageLabel,
                        color = if (breadcrumbSegments.isEmpty()) Blue else Muted,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.clickable { currentDirectory = root }
                    )
                    breadcrumbSegments.forEach { segment ->
                        Text("  /  ", color = Muted, style = MaterialTheme.typography.labelSmall)
                        breadcrumbPath = File(breadcrumbPath, segment)
                        val destination = breadcrumbPath
                        Text(
                            segment,
                            color = if (destination == currentDirectory) Blue else Muted,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.clickable { currentDirectory = destination }
                        )
                    }
                }
            }

            if (searchOpen && selectedPaths.isEmpty()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    singleLine = true,
                    placeholder = { Text("Search this folder and subfolders") },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Default.Close, "Clear search") }
                    }
                )
            }

            if (operationError != null) {
                Text(operationError!!, color = Color(0xFFB3261E), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
            }
            if (browserState.isOperating) {
                val progress = browserState.operationProgress
                if (progress != null) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(progress.label, color = Muted, style = MaterialTheme.typography.labelSmall)
                            Text("${(progress.fraction * 100).toInt()}%", color = Muted, style = MaterialTheme.typography.labelSmall)
                        }
                        androidx.compose.material3.LinearProgressIndicator(progress = { progress.fraction }, modifier = Modifier.fillMaxWidth())
                        Text("${formatBytes(progress.completedBytes)} of ${formatBytes(progress.totalBytes)}", color = Muted, style = MaterialTheme.typography.labelSmall)
                    }
                } else androidx.compose.material3.LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            Divider(color = Line)
            when {
                loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { androidx.compose.material3.CircularProgressIndicator() }
                error != null -> EmptyState("Unable to open folder", error!!, onRetry = ::reload)
                visibleEntries.isEmpty() && !(currentDirectory == root && query.isBlank() && activeCategory == null) -> EmptyState(
                    if (query.isEmpty()) "This folder is empty" else "No matching files",
                    if (query.isEmpty()) "Create a folder or copy files here to get started." else "Try a different search.",
                    onRetry = null
                )
                else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                    if (currentDirectory == root && query.isBlank() && activeCategory == null && recentFiles.isNotEmpty()) {
                        item(key = "recent-files") {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Recently opened", color = Ink, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 20.dp))
                                LazyRow(
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(recentFiles, key = { it.path }) { recent ->
                                        Surface(
                                            color = SurfaceTone,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.width(112.dp).clickable {
                                                runCatching { recentRepository.record(recent.file) }
                                                recentFiles = recentRepository.list()
                                                historyRecords = recentRepository.history()
                                                when {
                                                    isImageFile(recent.extension) -> previewImage = recent.file
                                                    isTextFile(recent.extension) -> textEditorFile = recent.file
                                                    recent.extension == "zip" -> previewArchive = recent.file
                                                    isPlayableMediaFile(recent.file) -> mediaPlayerFile = recent.file
                                                    else -> openFile(context, recent.file)
                                                }
                                            }
                                        ) {
                                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                                Icon(fileIcon(recent.extension), contentDescription = null, tint = Blue)
                                                Text(recent.name, color = Ink, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(recent.file.parent.orEmpty(), color = Muted, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (currentDirectory == root && query.isBlank() && activeCategory == null && selectedPaths.isEmpty()) {
                item(key = "file-categories") {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Categories", color = Ink, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 20.dp))
                        LazyRow(
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(FileCategory.values().toList(), key = { it.name }) { category ->
                                Surface(
                                    color = SurfaceTone,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.width(76.dp).clickable {
                                        query = ""
                                        if (category == FileCategory.DOWNLOADS) {
                                            val downloads = File(root, "Download")
                                            if (downloads.isDirectory) {
                                                currentDirectory = downloads
                                                activeCategory = null
                                            } else {
                                                currentDirectory = root
                                                activeCategory = category
                                            }
                                        } else {
                                            currentDirectory = root
                                            activeCategory = category
                                        }
                                    }
                                ) {
                                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(categoryIcon(category), contentDescription = null, tint = Blue, modifier = Modifier.size(24.dp))
                                        Text(category.label, color = Ink, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (currentDirectory == root && query.isBlank() && activeCategory == null && starredItems.isNotEmpty()) {
                        item(key = "starred-files") {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Starred", color = Ink, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 20.dp))
                                LazyRow(
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(starredItems, key = { "star-${it.path}" }) { starred ->
                                        Surface(
                                            color = Color(0xFFFFF7E0),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.width(160.dp).clickable {
                                                if (starred.isDirectory) currentDirectory = starred.file
                                                else {
                                                    runCatching { recentRepository.record(starred.file) }
                                                    recentFiles = recentRepository.list()
                                                    historyRecords = recentRepository.history()
                                                    when {
                                                        isImageFile(starred.extension) -> previewImage = starred.file
                                                        isTextFile(starred.extension) -> textEditorFile = starred.file
                                                        starred.extension == "zip" -> previewArchive = starred.file
                                                        isPlayableMediaFile(starred.file) -> mediaPlayerFile = starred.file
                                                        else -> openFile(context, starred.file)
                                                    }
                                                }
                                            }
                                        ) {
                                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                                Icon(fileIcon(starred.extension), contentDescription = null, tint = Blue)
                                                Text(starred.name, color = Ink, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(starred.file.parent.orEmpty(), color = Muted, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (isGridView) {
                        items(visibleEntries.chunked(2), key = { row -> row.first().path }) { rowEntries ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowEntries.forEach { entry ->

                        val selected = entry.path in selectedPaths
                        FileGridItem(
                            entry = entry,
                                    modifier = Modifier.weight(1f),
                            selected = selected,
                            showParentPath = query.isNotBlank() || activeCategory != null,
                            onClick = {
                                if (selectedPaths.isNotEmpty()) {
                                    selectedPaths = if (selected) selectedPaths - entry.path else selectedPaths + entry.path
                                } else if (entry.isDirectory) {
                                    currentDirectory = entry.file
                                    query = ""
                                    activeCategory = null
                                } else {
                                    runCatching { recentRepository.record(entry.file) }
                                    recentFiles = recentRepository.list()
                                    historyRecords = recentRepository.history()
                                    when {
                                        isImageFile(entry.extension) -> previewImage = entry.file
                                        isTextFile(entry.extension) -> textEditorFile = entry.file
                                        entry.extension == "zip" -> previewArchive = entry.file
                                        isPlayableMediaFile(entry.file) -> mediaPlayerFile = entry.file
                                        else -> openFile(context, entry.file)
                                    }
                                }
                            },
                            onLongClick = {
                                selectedPaths = if (selected) selectedPaths - entry.path else selectedPaths + entry.path
                            },
                            isStarred = entry.path in starredPaths,
                            onToggleStar = {
                                runCatching { bookmarksRepository.toggle(entry.file) }
                                    .onFailure { Toast.makeText(context, it.message ?: "Unable to update Starred", Toast.LENGTH_SHORT).show() }
                                starredItems = bookmarksRepository.list()
                            },
                            onRename = { nameInput = entry.name; renameTarget = entry.file },
                            onDetails = { detailsTarget = entry.file },
                            onDelete = { deleteTargets = listOf(entry.file) },
                            onShare = { shareFiles(context, listOf(entry.file)) },
                            onCompress = {
                                runOperation(block = {
                                    archiveRepository.createZip(listOf(entry.file), currentDirectory, entry.file.nameWithoutExtension) { done, total -> viewModel.updateOperationProgress("Creating ZIP", done, total) }
                                })
                            },
                            onExtract = {
                                runOperation(block = { archiveRepository.extractToNewFolder(entry.file) { done, total -> viewModel.updateOperationProgress("Extracting ZIP", done, total) } })
                            },
                            onBrowseArchive = { previewArchive = entry.file }
                        )
                    
                                }
                                if (rowEntries.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    } else {
                        items(visibleEntries, key = { it.path }) { entry ->
                        val selected = entry.path in selectedPaths
                        FileRow(
                            entry = entry,
                            selected = selected,
                            showParentPath = query.isNotBlank() || activeCategory != null,
                            onClick = {
                                if (selectedPaths.isNotEmpty()) {
                                    selectedPaths = if (selected) selectedPaths - entry.path else selectedPaths + entry.path
                                } else if (entry.isDirectory) {
                                    currentDirectory = entry.file
                                    query = ""
                                    activeCategory = null
                                } else {
                                    runCatching { recentRepository.record(entry.file) }
                                    recentFiles = recentRepository.list()
                                    historyRecords = recentRepository.history()
                                    when {
                                        isImageFile(entry.extension) -> previewImage = entry.file
                                        isTextFile(entry.extension) -> textEditorFile = entry.file
                                        entry.extension == "zip" -> previewArchive = entry.file
                                        isPlayableMediaFile(entry.file) -> mediaPlayerFile = entry.file
                                        else -> openFile(context, entry.file)
                                    }
                                }
                            },
                            onLongClick = {
                                selectedPaths = if (selected) selectedPaths - entry.path else selectedPaths + entry.path
                            },
                            isStarred = entry.path in starredPaths,
                            onToggleStar = {
                                runCatching { bookmarksRepository.toggle(entry.file) }
                                    .onFailure { Toast.makeText(context, it.message ?: "Unable to update Starred", Toast.LENGTH_SHORT).show() }
                                starredItems = bookmarksRepository.list()
                            },
                            onRename = { nameInput = entry.name; renameTarget = entry.file },
                            onDetails = { detailsTarget = entry.file },
                            onDelete = { deleteTargets = listOf(entry.file) },
                            onShare = { shareFiles(context, listOf(entry.file)) },
                            onCompress = {
                                runOperation(block = {
                                    archiveRepository.createZip(listOf(entry.file), currentDirectory, entry.file.nameWithoutExtension) { done, total -> viewModel.updateOperationProgress("Creating ZIP", done, total) }
                                })
                            },
                            onExtract = {
                                runOperation(block = { archiveRepository.extractToNewFolder(entry.file) { done, total -> viewModel.updateOperationProgress("Extracting ZIP", done, total) } })
                            },
                            onBrowseArchive = { previewArchive = entry.file }
                        )
                    }
                    }
                }
            }
        }
        } else {
            Box(Modifier.fillMaxSize().padding(padding)) {
                if (selectedTab == MainTab.CLEAN) {
                    CleanDashboard(
                        root = root,
                        storageRoots = (storageLocations.map { it.root } + root).distinct(),
                        largeFiles = browserState.largeFiles,
                        isLoading = browserState.isScanningLargeFiles,
                        error = browserState.largeFilesError,
                        onBrowse = { selectedTab = MainTab.BROWSE },
                        onOpenFolder = { folder ->
                            currentDirectory = folder
                            activeCategory = null
                            query = ""
                            selectedTab = MainTab.BROWSE
                        }
                    )
                } else {
                    ShareDashboard(recentFiles = recentFiles, onShare = { shareFiles(context, listOf(it)) })
                }
            }
        }
    }

    if (storageDialogOpen) {
        AlertDialog(
            onDismissRequest = { storageDialogOpen = false },
            title = { Text("Storage locations") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    storageLocations.forEach { location ->
                        TextButton(
                            onClick = {
                                currentRoot = location.root
                                currentDirectory = location.root
                                query = ""
                                activeCategory = null
                                searchOpen = false
                                selectedPaths = emptySet()
                                previewImage = null
                                textEditorFile = null
                                previewArchive = null
                                storageDialogOpen = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Storage, contentDescription = null, tint = Blue)
                                Text(
                                    location.label,
                                    color = Ink,
                                    modifier = Modifier.weight(1f).padding(start = 12.dp)
                                )
                                if (location.root == root) Icon(Icons.Default.Check, contentDescription = "Current storage", tint = Blue)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { storageDialogOpen = false }) { Text("Close") } }
        )
    }

    if (createDialog) {
        NameDialog(
            title = if (createAsFile) "New file" else "New folder",
            label = if (createAsFile) "File name" else "Folder name",
            value = nameInput,
            onValueChange = { nameInput = it },
            onDismiss = { createDialog = false },
            onConfirm = {
                val name = nameInput
                createDialog = false
                runOperation(block = {
                    if (createAsFile) activeRepository.createFile(currentDirectory, name)
                    else activeRepository.createFolder(currentDirectory, name)
                })
            }
        )
    }
    detailsTarget?.let { target ->
        FileDetailsDialog(file = target, onDismiss = { detailsTarget = null })
    }
    renameTarget?.let { target ->
        NameDialog(
            title = "Rename",
            label = "New name",
            value = nameInput,
            onValueChange = { nameInput = it },
            onDismiss = { renameTarget = null },
            onConfirm = {
                val name = nameInput
                renameTarget = null
                var renamedFile: File? = null
                runOperation(
                    block = { renamedFile = activeRepository.rename(target, name) },
                    onSuccess = {
                        renamedFile?.let {
                            bookmarksRepository.replace(target, it)
                            recentRepository.replace(target, it)
                        }
                        starredItems = bookmarksRepository.list()
                        recentFiles = recentRepository.list()
                        historyRecords = recentRepository.history()
                    }
                )
            }
        )
    }
    if (historyDialogOpen) {
        HistoryDialog(
            entries = historyRecords,
            onDismiss = { historyDialogOpen = false },
            onOpen = { item ->
                historyDialogOpen = false
                val file = item.file.file
                runCatching { recentRepository.record(file) }
                recentFiles = recentRepository.list()
                historyRecords = recentRepository.history()
                when {
                    isImageFile(file.extension) -> previewImage = file
                    isTextFile(file.extension) -> textEditorFile = file
                    file.extension.equals("zip", ignoreCase = true) -> previewArchive = file
                    isPlayableMediaFile(file) -> mediaPlayerFile = file
                    else -> openFile(context, file)
                }
            },
            onClear = {
                recentRepository.clear()
                recentFiles = recentRepository.list()
                historyRecords = recentRepository.history()
            }
        )
    }
    if (settingsDialogOpen) {
        SettingsDialog(
            showHiddenFiles = showHidden,
            gridView = isGridView,
            sortOrder = sort.name,
            ascending = sortAscending,
            onShowHiddenChange = { showHidden = it },
            onGridViewChange = { isGridView = it },
            onSortOrderChange = { sort = fileSortFromPreference(it) },
            onAscendingChange = { sortAscending = it },
            onDismiss = { settingsDialogOpen = false }
        )
    }
    previewImage?.let { imageFile ->
        ImagePreviewDialog(file = imageFile, onDismiss = { previewImage = null })
    }
    mediaPlayerFile?.let { mediaFile ->
        MediaPlayerDialog(file = mediaFile, onDismiss = { mediaPlayerFile = null })
    }
    previewArchive?.let { archiveFile ->
        ArchiveBrowserDialog(
            archive = archiveFile,
            repository = archiveRepository,
            onDismiss = { previewArchive = null },
            onExtractEntry = { entryName ->
                runOperation(block = { archiveRepository.extractEntry(archiveFile, entryName, currentDirectory) { done, total -> viewModel.updateOperationProgress("Extracting file", done, total) } })
            }
        )
    }
    textEditorFile?.let { textFile ->
        TextEditorDialog(
            file = textFile,
            allowedRoots = (storageLocations.map { it.root } + root).distinct(),
            onDismiss = { textEditorFile = null },
            onSaved = {
                reload()
                recentFiles = recentRepository.list()
                historyRecords = recentRepository.history()
            }
        )
    }

    if (deleteTargets.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { deleteTargets = emptyList() },
            title = { Text(if (deleteTargets.size == 1) "Delete item?" else "Delete ${deleteTargets.size} items?") },
            text = { Text("This permanently deletes the selected files and folders from your device.") },
            confirmButton = {
                TextButton(onClick = {
                    val targets = deleteTargets
                    deleteTargets = emptyList()
                    selectedPaths = emptySet()
                    runOperation(
                        block = { activeRepository.delete(targets) },
                        onSuccess = {
                            bookmarksRepository.remove(targets)
                            recentRepository.remove(targets)
                            starredItems = bookmarksRepository.list()
                            recentFiles = recentRepository.list()
                            historyRecords = recentRepository.history()
                        }
                    )
                }) { Text("Delete", color = Color(0xFFB3261E)) }
            },
            dismissButton = { TextButton(onClick = { deleteTargets = emptyList() }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileRow(
    entry: FileEntry,
    selected: Boolean,
    showParentPath: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    isStarred: Boolean,
    onToggleStar: () -> Unit,
    onRename: () -> Unit,
    onDetails: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit,
    onCompress: () -> Unit,
    onExtract: () -> Unit,
    onBrowseArchive: () -> Unit
) {
    var menuOpen by remember(entry.path) { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth()
            .background(if (selected) Color(0xFFE8F0FE) else Color.White)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(start = 18.dp, end = 8.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = if (entry.isDirectory) Color(0xFFE8F0FE) else SurfaceTone,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.size(46.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    if (entry.isDirectory) Icons.Default.Folder else fileIcon(entry.extension),
                    contentDescription = null,
                    tint = if (entry.isDirectory) Blue else Color(0xFF5F6368),
                    modifier = Modifier.size(25.dp)
                )
            }
        }
        Column(Modifier.weight(1f).padding(start = 14.dp, end = 8.dp)) {
            Text(entry.name, color = Ink, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                if (showParentPath) entry.file.parent.orEmpty()
                else if (entry.isDirectory) "Folder · ${formatDate(entry.modifiedAt)}" else "${formatBytes(entry.sizeBytes)} · ${formatDate(entry.modifiedAt)}",
                color = Muted, style = MaterialTheme.typography.labelSmall, maxLines = 1
            )
        }
        if (selected) {
            Icon(Icons.Default.Check, contentDescription = "Selected", tint = Blue, modifier = Modifier.padding(12.dp))
        } else {
            Box {
                IconButton(onClick = { menuOpen = true }) { Icon(Icons.Default.MoreVert, contentDescription = "Item options", tint = Muted) }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    if (!entry.isDirectory) {
                        DropdownMenuItem(text = { Text("Share") }, onClick = { menuOpen = false; onShare() })
                    }
                    if (!entry.isDirectory && entry.extension.equals("zip", ignoreCase = true)) {
                        DropdownMenuItem(text = { Text("Browse archive") }, onClick = { menuOpen = false; onBrowseArchive() })
                        DropdownMenuItem(text = { Text("Extract to folder") }, onClick = { menuOpen = false; onExtract() })
                    } else {
                        DropdownMenuItem(text = { Text("Compress to ZIP") }, onClick = { menuOpen = false; onCompress() })
                    }
                    DropdownMenuItem(text = { Text(if (isStarred) "Remove from Starred" else "Add to Starred") }, onClick = { menuOpen = false; onToggleStar() })
                    DropdownMenuItem(text = { Text("Details") }, onClick = { menuOpen = false; onDetails() })
                    DropdownMenuItem(text = { Text("Rename") }, onClick = { menuOpen = false; onRename() })
                    DropdownMenuItem(text = { Text("Delete") }, onClick = { menuOpen = false; onDelete() })
                }
            }
        }
    }
    Divider(color = Line.copy(alpha = 0.65f), modifier = Modifier.padding(start = 78.dp))
}

@Composable
private fun FileGridItem(
    entry: FileEntry,
    modifier: Modifier,
    selected: Boolean,
    showParentPath: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    isStarred: Boolean,
    onToggleStar: () -> Unit,
    onRename: () -> Unit,
    onDetails: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit,
    onCompress: () -> Unit,
    onExtract: () -> Unit,
    onBrowseArchive: () -> Unit
) {
    var menuOpen by remember(entry.path) { mutableStateOf(false) }
    Surface(
        color = if (selected) Color(0xFFE8F0FE) else Color.White,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = if (entry.isDirectory) Color(0xFFE8F0FE) else SurfaceTone,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            if (entry.isDirectory) Icons.Default.Folder else fileIcon(entry.extension),
                            contentDescription = null,
                            tint = if (entry.isDirectory) Blue else Muted,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                if (selected) {
                    Icon(Icons.Default.Check, contentDescription = "Selected", tint = Blue)
                } else {
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Item options", tint = Muted)
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            if (!entry.isDirectory) {
                                DropdownMenuItem(text = { Text("Share") }, onClick = { menuOpen = false; onShare() })
                            }
                            if (!entry.isDirectory && entry.extension.equals("zip", ignoreCase = true)) {
                                DropdownMenuItem(text = { Text("Browse archive") }, onClick = { menuOpen = false; onBrowseArchive() })
                                DropdownMenuItem(text = { Text("Extract to folder") }, onClick = { menuOpen = false; onExtract() })
                            } else {
                                DropdownMenuItem(text = { Text("Compress to ZIP") }, onClick = { menuOpen = false; onCompress() })
                            }
                            DropdownMenuItem(text = { Text(if (isStarred) "Remove from Starred" else "Add to Starred") }, onClick = { menuOpen = false; onToggleStar() })
                            DropdownMenuItem(text = { Text("Details") }, onClick = { menuOpen = false; onDetails() })
                            DropdownMenuItem(text = { Text("Rename") }, onClick = { menuOpen = false; onRename() })
                            DropdownMenuItem(text = { Text("Delete") }, onClick = { menuOpen = false; onDelete() })
                        }
                    }
                }
            }
            Text(entry.name, color = Ink, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                if (showParentPath) entry.file.parent.orEmpty()
                else if (entry.isDirectory) "Folder · ${formatDate(entry.modifiedAt)}" else formatBytes(entry.sizeBytes),
                color = Muted,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EmptyState(title: String, message: String, onRetry: (() -> Unit)?) {
    Column(
        modifier = Modifier.fillMaxSize().padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(color = SurfaceTone, shape = CircleShape, modifier = Modifier.size(76.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Folder, contentDescription = null, tint = Muted, modifier = Modifier.size(34.dp))
            }
        }
        Text(title, color = Ink, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 18.dp))
        Text(message, color = Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        if (onRetry != null) TextButton(onClick = onRetry, modifier = Modifier.padding(top = 8.dp)) { Text("Try again") }
    }
}

@Composable
private fun NameDialog(
    title: String,
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { OutlinedTextField(value = value, onValueChange = onValueChange, label = { Text(label) }, singleLine = true) },
        confirmButton = { TextButton(onClick = onConfirm, enabled = value.isNotBlank()) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

private fun categoryIcon(category: FileCategory) = when (category) {
    FileCategory.DOWNLOADS -> Icons.Default.Download
    FileCategory.IMAGES -> Icons.Default.Image
    FileCategory.VIDEOS -> Icons.Default.VideoFile
    FileCategory.AUDIO -> Icons.Default.AudioFile
    FileCategory.DOCUMENTS -> Icons.Default.Description
    FileCategory.APKS -> Icons.Default.Android
}

private fun fileIcon(extension: String) = when (extension) {
    "jpg", "jpeg", "png", "gif", "webp", "heic", "bmp", "svg" -> Icons.Default.Image
    "mp4", "mkv", "mov", "webm", "avi", "3gp", "m4v", "ts" -> Icons.Default.VideoFile
    "mp3", "m4a", "wav", "ogg", "flac", "aac", "opus", "amr", "mid", "midi" -> Icons.Default.AudioFile
    "zip", "rar", "7z", "tar", "gz" -> Icons.Default.Archive
    "pdf", "doc", "docx", "txt", "rtf", "xls", "xlsx", "ppt", "pptx", "csv", "md", "markdown", "log", "json", "xml", "yaml", "yml", "ini", "conf", "properties", "html", "css", "js", "kt", "java", "sh" -> Icons.Default.Description
    else -> Icons.Default.InsertDriveFile
}

private fun openFile(context: android.content.Context, file: File) {
    runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val mime = android.webkit.MimeTypeMap.getSingleton()
            .getMimeTypeFromExtension(file.extension.lowercase(Locale.ROOT)) ?: "*/*"
        val intent = Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(Intent.createChooser(intent, "Open with"))
    }.onFailure {
        Toast.makeText(context, "Unable to open this file", Toast.LENGTH_SHORT).show()
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val units = arrayOf("KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var index = -1
    do { value /= 1024.0; index++ } while (value >= 1024 && index < units.lastIndex)
    return String.format(Locale.getDefault(), "%.1f %s", value, units[index])
}

private fun formatDate(timestamp: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(timestamp))


@Composable
private fun ImagePreviewDialog(file: File, onDismiss: () -> Unit) {
    val imageResult by produceState<Result<Bitmap?>?>(initialValue = null, file) {
        value = withContext(Dispatchers.IO) { runCatching { decodePreviewBitmap(file) } }
    }
    val bitmap = imageResult?.getOrNull()
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = Color(0xFF171717),
            contentColor = Color.White,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().heightIn(max = 680.dp)
        ) {
            Column(Modifier.fillMaxWidth().padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(file.name, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close image")
                    }
                }
                if (imageResult == null) {
                    Box(Modifier.fillMaxWidth().height(360.dp), contentAlignment = Alignment.Center) {
                        androidx.compose.material3.CircularProgressIndicator(color = Color.White)
                    }
                } else if (bitmap == null) {
                    Box(Modifier.fillMaxWidth().height(360.dp), contentAlignment = Alignment.Center) {
                        Text("Unable to preview this image", color = Color.White)
                    }
                } else {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = file.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp, max = 600.dp)
                    )
                }
            }
        }
    }
}

private fun isImageFile(extension: String): Boolean =
    extension in setOf("jpg", "jpeg", "png", "gif", "webp", "heic", "bmp")

private fun isTextFile(extension: String): Boolean =
    extension in setOf("txt", "md", "markdown", "log", "json", "xml", "csv", "yaml", "yml", "ini", "conf", "properties", "html", "css", "js", "kt", "java", "sh")

private fun decodePreviewBitmap(file: File): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sampleSize = 1
    while (bounds.outWidth / sampleSize > 2048 || bounds.outHeight / sampleSize > 2048) {
        sampleSize *= 2
    }
    return BitmapFactory.decodeFile(
        file.absolutePath,
        BitmapFactory.Options().apply { inSampleSize = sampleSize }
    )
}


private fun shareFiles(context: android.content.Context, files: List<File>) {
    val shareableFiles = files.filter { it.isFile }
    if (shareableFiles.isEmpty()) {
        Toast.makeText(context, "Select one or more files to share", Toast.LENGTH_SHORT).show()
        return
    }
    runCatching {
        val uris = ArrayList<Uri>(shareableFiles.size)
        shareableFiles.forEach { file ->
            uris += FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
        val intent = (if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = android.webkit.MimeTypeMap.getSingleton()
                    .getMimeTypeFromExtension(shareableFiles.first().extension.lowercase(Locale.ROOT)) ?: "*/*"
                putExtra(Intent.EXTRA_STREAM, uris.first())
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "*/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            }
        }).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        val clip = ClipData.newUri(context.contentResolver, "Argos Files", uris.first())
        uris.drop(1).forEach { clip.addItem(ClipData.Item(it)) }
        intent.clipData = clip
        context.startActivity(Intent.createChooser(intent, "Share files"))
    }.onFailure {
        Toast.makeText(context, "Unable to share the selected files", Toast.LENGTH_SHORT).show()
    }
}


private data class DirectoryDetails(
    val bytes: Long,
    val files: Int,
    val folders: Int
)

private fun calculateDirectoryDetails(directory: File): DirectoryDetails {
    val pending = ArrayDeque<File>()
    val visited = HashSet<String>()
    pending.add(directory)
    var bytes = 0L
    var files = 0
    var folders = 0
    while (pending.isNotEmpty()) {
        val current = pending.removeLast()
        val canonical = runCatching { current.canonicalFile }.getOrNull() ?: continue
        if (!visited.add(canonical.path)) continue
        val children = current.listFiles() ?: continue
        children.forEach { child ->
            if (java.nio.file.Files.isSymbolicLink(child.toPath())) return@forEach
            if (child.isDirectory) {
                folders++
                pending.add(child)
            } else if (child.isFile) {
                files++
                bytes = (bytes + child.length()).coerceAtLeast(bytes)
            }
        }
    }
    return DirectoryDetails(bytes, files, folders)
}

@Composable
private fun FileDetailsDialog(file: File, onDismiss: () -> Unit) {
    val mimeType = android.webkit.MimeTypeMap.getSingleton()
        .getMimeTypeFromExtension(file.extension.lowercase(Locale.ROOT)) ?: "Unknown"
    val directoryDetails by produceState<Result<DirectoryDetails>?>(initialValue = null, file) {
        value = if (file.isDirectory) {
            withContext(Dispatchers.IO) { runCatching { calculateDirectoryDetails(file) } }
        } else null
    }
    val stats = directoryDetails?.getOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(file.name, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DetailLine("Type", if (file.isDirectory) "Folder" else mimeType)
                if (file.isDirectory) {
                    when {
                        directoryDetails == null -> DetailLine("Contents", "Calculating…")
                        stats != null -> {
                            DetailLine("Total size", formatBytes(stats.bytes))
                            DetailLine("Files", stats.files.toString())
                            DetailLine("Folders", stats.folders.toString())
                        }
                        else -> DetailLine("Contents", "Unable to calculate folder size")
                    }
                } else {
                    DetailLine("Size", formatBytes(file.length()))
                }
                DetailLine("Modified", formatDate(file.lastModified()))
                DetailLine("Access", listOfNotNull(
                    if (file.canRead()) "Readable" else null,
                    if (file.canWrite()) "Writable" else null
                ).ifEmpty { listOf("No access") }.joinToString(" · "))
                DetailLine("Location", file.parent.orEmpty())
                DetailLine("Path", file.absolutePath)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
private fun DetailLine(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, color = Muted, style = MaterialTheme.typography.labelSmall)
        Text(value, color = Ink, style = MaterialTheme.typography.bodyMedium)
    }
}
