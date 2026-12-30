package com.argos.files

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.argos.files.ui.ArgosApp
import com.argos.files.ui.theme.ArgosFilesTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ArgosFilesTheme { ArgosApp() } }
    }
}
