package com.argos.files

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.argos.files.ui.ArgosApp
import com.argos.files.ui.theme.ArgosFilesTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val preferences = getSharedPreferences("argos_files", MODE_PRIVATE)
        var darkTheme by mutableStateOf(preferences.getBoolean("dark_theme", false))
        setContent {
            ArgosFilesTheme(darkTheme = darkTheme) {
                ArgosApp(
                    darkTheme = darkTheme,
                    onDarkThemeChange = { enabled ->
                        darkTheme = enabled
                        preferences.edit().putBoolean("dark_theme", enabled).apply()
                    }
                )
            }
        }
    }
}
