package com.argos.files.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.content.ContextCompat
import java.io.File
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArgosApp(
    darkTheme: Boolean,
    onDarkThemeChange: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val folderStack = remember { mutableStateListOf<File>() }
    var currentFolder by remember { mutableStateOf<File?>(null) }
    var entries by remember { mutableStateOf<List<File>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var accessGranted by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Environment.isExternalStorageManager()
            else ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionAttempted by remember { mutableStateOf(false) }
    var newFolderDialog by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun refresh(folder: File? = currentFolder) {
        if (folder == null) return
        currentFolder = folder
        entries = folder.listFiles()?.filter { it.exists() }?.sortedWith(
            compareBy<File> { !it.isDirectory }.thenBy { it.name.lowercase() }
        ).orEmpty()
        errorMessage = if (!folder.canRead()) "या फोल्डरला वाचण्याची परवानगी नाही." else null
    }

    fun openRoot() {
        val root = Environment.getExternalStorageDirectory()
        folderStack.clear()
        folderStack.add(root)
        refresh(root)
    }

    val accessSettingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        accessGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.R || Environment.isExternalStorageManager()
        if (accessGranted) openRoot()
    }

    val legacyPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        accessGranted = results.values.all { it }
        if (accessGranted) openRoot()
        else errorMessage = "फाइल्स पाहण्यासाठी स्टोरेज परवानगी आवश्यक आहे."
    }

    fun requestAccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val appSettings = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                data = Uri.parse("package:${context.packageName}")
            }
            try {
                accessSettingsLauncher.launch(appSettings)
            } catch (_: ActivityNotFoundException) {
                accessSettingsLauncher.launch(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
            }
        } else {
            legacyPermissionLauncher.launch(
                arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE)
            )
        }
        permissionAttempted = true
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (Environment.isExternalStorageManager()) {
                accessGranted = true
                openRoot()
            } else {
                requestAccess()
            }
        } else {
            requestAccess()
        }
    }

    BackHandler(enabled = accessGranted && folderStack.size > 1) {
        folderStack.removeAt(folderStack.lastIndex)
        refresh(folderStack.last())
    }

    if (!accessGranted) {
        Column(
            modifier = Modifier.fillMaxSize().padding(28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Argos Files", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(
                "फाइल्स पाहण्यासाठी All files access परवानगी आवश्यक आहे.",
                modifier = Modifier.padding(top = 12.dp, bottom = 20.dp),
                style = MaterialTheme.typography.bodyMedium
            )
            Button(onClick = { requestAccess() }) { Text("परवानगी द्या") }
            if (permissionAttempted) {
                Text("परवानगी दिल्यानंतर ॲपमध्ये परत या.", modifier = Modifier.padding(top = 12.dp))
            }
        }
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Argos Files", fontWeight = FontWeight.SemiBold)
                        Text(
                            currentFolder?.absolutePath.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }
                },
                navigationIcon = {
                    if (folderStack.size > 1) {
                        IconButton(onClick = {
                            folderStack.removeAt(folderStack.lastIndex)
                            refresh(folderStack.last())
                        }) { Icon(Icons.Default.ArrowBack, contentDescription = "मागे") }
                    }
                },
                actions = {
                    IconButton(onClick = { refresh() }) { Icon(Icons.Default.Refresh, contentDescription = "रिफ्रेश") }
                    IconButton(onClick = { newFolderName = ""; newFolderDialog = true }) {
                        Icon(Icons.Default.CreateNewFolder, contentDescription = "नवीन फोल्डर")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("फाइल किंवा फोल्डर शोधा") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) }
            )
            errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Text(
                "${entries.size} घटक",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val visibleEntries = entries.filter { it.name.contains(query, ignoreCase = true) }
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(visibleEntries, key = { it.absolutePath }) { file ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            if (file.isDirectory) {
                                folderStack.add(file)
                                refresh(file)
                                query = ""
                            } else {
                                runCatching {
                                    val uri = FileProvider.getUriForFile(
                                        context,
                                        context.packageName + ".fileprovider",
                                        file
                                    )
                                    val mime = context.contentResolver.getType(uri) ?: "*/*"
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime)
                                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    )
                                }.onFailure { errorMessage = it.message ?: "फाइल उघडता आली नाही." }
                            }
                        }.padding(vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (file.isDirectory) Icons.Default.Folder else Icons.Default.InsertDriveFile,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f).padding(start = 14.dp)) {
                            Text(file.name, fontWeight = FontWeight.Medium, maxLines = 1)
                            Text(
                                if (file.isDirectory) "फोल्डर" else "${file.length()} bytes · ${DateFormat.getDateInstance().format(Date(file.lastModified()))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (newFolderDialog) {
        AlertDialog(
            onDismissRequest = { newFolderDialog = false },
            title = { Text("नवीन फोल्डर") },
            text = {
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    singleLine = true,
                    label = { Text("फोल्डरचे नाव") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val name = newFolderName.trim()
                    if (name.isNotEmpty() && !name.contains('/') && !name.contains('\\')) {
                        val created = File(currentFolder, name).mkdir()
                        if (created) refresh()
                        else errorMessage = "फोल्डर तयार करता आला नाही."
                    }
                    newFolderDialog = false
                }) { Text("तयार करा") }
            },
            dismissButton = { TextButton(onClick = { newFolderDialog = false }) { Text("रद्द करा") } }
        )
    }
}
