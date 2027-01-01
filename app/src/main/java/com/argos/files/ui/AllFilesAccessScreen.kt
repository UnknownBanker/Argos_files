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

/** Optional disclosure screen; SAF remains the default when broad access is not granted. */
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
        Text("संपूर्ण स्टोरेज प्रवेश")
        Text(
            "हा पर्यायी प्रवेश डिव्हाइसवरील शेअर्ड स्टोरेजमधील फाइल्स व्यवस्थापित करण्यासाठी आहे. " +
                "यासाठी Android ची विशेष परवानगी आवश्यक आहे. परवानगी न दिल्यास Argos Files SAF फोल्डर निवड वापरून काम करत राहील."
        )
        if (unavailable) Text("या डिव्हाइसवर परवानगी सेटिंग उघडता आली नाही. SAF वापरून पुढे जा.")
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
        ) { Text(if (granted) "परवानगी उपलब्ध" else "सिस्टम सेटिंग्ज उघडा") }
        Button(onClick = onContinueWithSaf, modifier = Modifier.fillMaxWidth()) {
            Text("SAF वापरून पुढे जा")
        }
    }
}
