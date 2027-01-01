package com.argos.files.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/** Optional disclosure screen; folder selection remains available without broad storage access. */
@Composable
fun AllFilesAccessScreen(
    onAccessGranted: () -> Unit,
    onContinueWithSaf: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var unavailable by remember { mutableStateOf(false) }
    val settingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || Environment.isExternalStorageManager()) {
            onAccessGranted()
        }
    }
    val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.R || Environment.isExternalStorageManager()

    Column(
        modifier = modifier.padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Full storage access")
        Text(
            "This optional access lets you manage files in shared storage on your device. " +
                "Android requires special permission for this. If you do not grant it, Argos Files will continue to work with folders you choose."
        )
        if (unavailable) Text("Permission settings could not be opened on this device. You can continue by choosing a folder.")
        Button(
            onClick = {
                if (granted) {
                    onAccessGranted()
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                        Uri.parse("package:${context.packageName}")
                    )
                    try {
                        settingsLauncher.launch(intent)
                    } catch (_: ActivityNotFoundException) {
                        unavailable = true
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (granted) "Permission granted" else "Open system settings") }
        Button(onClick = onContinueWithSaf, modifier = Modifier.fillMaxWidth()) {
            Text("Choose a folder instead")
        }
    }
}
