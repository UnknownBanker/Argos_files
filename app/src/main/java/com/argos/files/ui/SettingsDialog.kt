package com.argos.files.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun SettingsDialog(
    showHiddenFiles: Boolean,
    gridView: Boolean,
    sortOrder: String,
    ascending: Boolean,
    onShowHiddenChange: (Boolean) -> Unit,
    onGridViewChange: (Boolean) -> Unit,
    onSortOrderChange: (String) -> Unit,
    onAscendingChange: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Settings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PreferenceSwitchRow("Show hidden files", showHiddenFiles, onShowHiddenChange)
                PreferenceSwitchRow("Use grid view", gridView, onGridViewChange)
                Text("Default sort order")
                listOf("NAME" to "Name", "MODIFIED" to "Modified", "SIZE" to "Size").forEach { (value, label) ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        RadioButton(selected = sortOrder == value, onClick = { onSortOrderChange(value) })
                        Text(label, modifier = Modifier.padding(start = 8.dp))
                    }
                }
                PreferenceSwitchRow("Ascending order", ascending, onAscendingChange)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}

@Composable
private fun PreferenceSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, modifier = Modifier.weight(1f).padding(end = 12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
