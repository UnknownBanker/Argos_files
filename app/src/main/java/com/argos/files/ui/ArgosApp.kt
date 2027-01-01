package com.argos.files.ui

import android.os.Environment
import android.os.StatFs
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private val Page = Color(0xFFFFFFFF)
private val Ink = Color(0xFF202124)
private val Muted = Color(0xFF5F6368)
private val Blue = Color(0xFF1A73E8)
private val PaleBlue = Color(0xFFE8F0FE)
private val Border = Color(0xFFE8EAED)
private val Soft = Color(0xFFF1F3F4)

@Composable
fun ArgosApp() {
    var selectedTab by remember { mutableIntStateOf(1) }
    var browseDestination by remember { mutableStateOf("Recent") }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = Color.White,
                drawerContentColor = Ink
            ) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 26.dp)) {
                    Text("Argos Files", style = MaterialTheme.typography.titleLarge, color = Ink, fontWeight = FontWeight.Bold)
                    Text("File manager", style = MaterialTheme.typography.bodySmall, color = Muted, modifier = Modifier.padding(top = 3.dp))
                }
                DividerLine()
                listOf(
                    "Recent", "Images", "Videos", "Audio", "Documents",
                    "Downloads", "Apps", "Internal storage", "Settings"
                ).forEach { destination ->
                    NavigationDrawerItem(
                        label = { Text(destination) },
                        selected = destination == browseDestination,
                        onClick = {
                            browseDestination = destination
                            selectedTab = 1
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }
        }
    ) {
        Scaffold(
            containerColor = Page,
            bottomBar = {
                NavigationBar(containerColor = Color.White, contentColor = Blue, tonalElevation = 3.dp) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Default.CleaningServices, contentDescription = null) },
                        label = { Text("Clean") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Default.Folder, contentDescription = null) },
                        label = { Text("Browse") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Default.Share, contentDescription = null) },
                        label = { Text("Share") }
                    )
                }
            }
        ) { insets ->
            when (selectedTab) {
                0 -> CleanScreen(Modifier.padding(insets)) { destination -> browseDestination = destination; selectedTab = 1 }
                1 -> BrowseScreen(
                    modifier = Modifier.padding(insets),
                    destination = browseDestination,
                    onDestinationChange = { browseDestination = it },
                    onMenuClick = { scope.launch { drawerState.open() } }
                )
                else -> ShareScreen(Modifier.padding(insets))
            }
        }
    }
}

@Composable
private fun DividerLine() {
    androidx.compose.material3.HorizontalDivider(
        modifier = Modifier.padding(vertical = 8.dp),
        color = Border
    )
}

@Composable
private fun DestinationScreen(
    modifier: Modifier,
    title: String,
    onBack: () -> Unit
) {
    Column(modifier = modifier.fillMaxSize().background(Page)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 4.dp, end = 20.dp, top = 8.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Ink)
            }
            Text(title, color = Ink, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        }
        if (title == "Recent files") {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(recentItems) { recent ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { }.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(color = recent.tint.copy(alpha = 0.12f), shape = RoundedCornerShape(10.dp), modifier = Modifier.size(44.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(recent.icon, contentDescription = null, tint = recent.tint, modifier = Modifier.size(24.dp))
                            }
                        }
                        Column(Modifier.weight(1f).padding(start = 14.dp)) {
                            Text(recent.title, color = Ink, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(recent.type, color = Muted, style = MaterialTheme.typography.labelSmall)
                        }
                        Icon(Icons.Default.MoreVert, contentDescription = "More options", tint = Muted)
                    }
                }
            }
        } else {
            Box(Modifier.fillMaxSize().padding(horizontal = 28.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(color = Soft, shape = CircleShape, modifier = Modifier.size(88.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Folder, contentDescription = null, tint = Muted, modifier = Modifier.size(40.dp))
                        }
                    }
                    Text("No files to show", color = Ink, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 18.dp))
                    Text("Files in this location will appear here.", color = Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun BrowseScreen(
    modifier: Modifier = Modifier,
    destination: String = "Recent",
    onDestinationChange: (String) -> Unit = {},
    onMenuClick: () -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }
    val searchFocusRequester = remember { FocusRequester() }
    if (destination != "Recent") {
        DestinationScreen(modifier, destination) { onDestinationChange("Recent") }
        return
    }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 26.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onMenuClick) { Icon(Icons.Default.Menu, contentDescription = "Open menu", tint = Ink) }
                Text("Files", color = Ink, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                IconButton(onClick = { searchFocusRequester.requestFocus() }) { Icon(Icons.Default.Search, contentDescription = "Search", tint = Ink) }
                IconButton(onClick = { }) { Icon(Icons.Default.MoreVert, contentDescription = "More options", tint = Ink) }
            }
        }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(52.dp),
                color = Soft,
                shape = RoundedCornerShape(28.dp)
            ) {
                Row(
                    Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Search, contentDescription = "Search files", tint = Muted)
                    Box(Modifier.weight(1f).padding(start = 12.dp), contentAlignment = Alignment.CenterStart) {
                        if (searchQuery.isEmpty()) {
                            Text("Search in Files", color = Muted, style = MaterialTheme.typography.bodyMedium)
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = Ink),
                            modifier = Modifier.fillMaxWidth().focusRequester(searchFocusRequester)
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Clear search", tint = Muted)
                        }
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeading("Recents", "See all") { onDestinationChange("Recent files") }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(recentItems.filter { it.title.contains(searchQuery, ignoreCase = true) || it.type.contains(searchQuery, ignoreCase = true) }) { item ->
                        RecentPreview(item)
                    }
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                SectionHeading("Categories", "")
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CategoryTile("Downloads", Icons.Default.Download, Color(0xFFE8F0FE), Blue, Modifier.weight(1f)) { onDestinationChange("Downloads") }
                    CategoryTile("Images", Icons.Default.Image, Color(0xFFFCE8E6), Color(0xFFD93025), Modifier.weight(1f)) { onDestinationChange("Images") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CategoryTile("Videos", Icons.Default.VideoFile, Color(0xFFF3E8FD), Color(0xFF9334E6), Modifier.weight(1f)) { onDestinationChange("Videos") }
                    CategoryTile("Audio", Icons.Default.AudioFile, Color(0xFFE6F4EA), Color(0xFF188038), Modifier.weight(1f)) { onDestinationChange("Audio") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CategoryTile("Documents", Icons.Default.Description, Color(0xFFFFF7E0), Color(0xFFB06000), Modifier.weight(1f)) { onDestinationChange("Documents") }
                    CategoryTile("Apps", Icons.Default.Apps, Soft, Muted, Modifier.weight(1f)) { onDestinationChange("Apps") }
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeading("Collections", " ")
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CollectionTile("Starred", "Your favourites", Icons.Default.Star, Color(0xFFFFF7E0), Color(0xFFB06000), Modifier.weight(1f)) { onDestinationChange("Starred") }
                    CollectionTile("Safe folder", "Private files", Icons.Default.Lock, Color(0xFFE8F0FE), Blue, Modifier.weight(1f)) { onDestinationChange("Safe folder") }
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeading("Storage devices", " ")
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StorageTile("Internal storage", "Browse files", Icons.Default.PhoneAndroid, Modifier.weight(1f)) { onDestinationChange("Internal storage") }
                    StorageTile("Other storage", "USB and SD card", Icons.Default.SdStorage, Modifier.weight(1f)) { onDestinationChange("Other storage") }
                }
            }
        }
    }
}

private data class RecentItem(val title: String, val type: String, val icon: ImageVector, val tint: Color)

private val recentItems = listOf(
    RecentItem("Camera", "Images", Icons.Default.Image, Color(0xFFD93025)),
    RecentItem("Screenshots", "Images", Icons.Default.Image, Blue),
    RecentItem("Meeting audio", "Audio", Icons.Default.AudioFile, Color(0xFF9334E6)),
    RecentItem("Project brief", "Documents", Icons.Default.Description, Color(0xFF188038))
)

@Composable
private fun RecentPreview(item: RecentItem) {
    Surface(
        modifier = Modifier.width(142.dp).clickable { },
        shape = RoundedCornerShape(16.dp),
        color = Soft,
        border = BorderStroke(1.dp, Border)
    ) {
        Column {
            Box(
                Modifier.fillMaxWidth().height(92.dp).background(item.tint.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(item.icon, contentDescription = null, tint = item.tint, modifier = Modifier.size(38.dp))
            }
            Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Text(item.title, color = Ink, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(item.type, color = Muted, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun SectionHeading(title: String, action: String, onActionClick: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = Ink, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        if (action.isNotBlank()) Text(action, color = Blue, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium, modifier = Modifier.clickable(onClick = onActionClick).padding(4.dp))
    }
}

@Composable
private fun CategoryTile(
    title: String,
    icon: ImageVector,
    tint: Color,
    iconTint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    Surface(
        modifier = modifier.height(68.dp).clickable(onClick = onClick),
        color = Color.White,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Border)
    ) {
        Row(Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(color = tint, shape = CircleShape, modifier = Modifier.size(38.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
                }
            }
            Text(title, color = Ink, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 12.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun CollectionTile(
    title: String, subtitle: String, icon: ImageVector, tint: Color,
    iconTint: Color, modifier: Modifier = Modifier, onClick: () -> Unit = {}
) {
    Surface(
        modifier = modifier.height(76.dp).clickable(onClick = onClick),
        color = Color.White,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Border)
    ) {
        Row(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(color = tint, shape = RoundedCornerShape(11.dp), modifier = Modifier.size(40.dp)) {
                Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription = null, tint = iconTint) }
            }
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(title, color = Ink, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text(subtitle, color = Muted, style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
        }
    }
}

@Composable
private fun StorageTile(
    title: String, subtitle: String, icon: ImageVector,
    modifier: Modifier = Modifier, onClick: () -> Unit = {}
) {
    Surface(
        modifier = modifier.height(92.dp).clickable(onClick = onClick),
        color = Color.White,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Border)
    ) {
        Row(Modifier.fillMaxSize().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = Blue, modifier = Modifier.size(28.dp))
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(title, color = Ink, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, color = Muted, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

private fun formatStorage(bytes: Long): String {
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var unit = 0
    while (value >= 1024.0 && unit < units.lastIndex) {
        value /= 1024.0
        unit++
    }
    return if (unit == 0) "${value.toLong()} ${units[unit]}" else String.format(java.util.Locale.getDefault(), "%.1f %s", value, units[unit])
}

@Composable
private fun CleanScreen(modifier: Modifier = Modifier, onOpenDestination: (String) -> Unit = {}) {
    val storage = remember {
        runCatching {
            val stats = StatFs(Environment.getExternalStorageDirectory().absolutePath)
            stats.totalBytes to stats.availableBytes
        }.getOrNull()
    }
    val usedFraction = storage?.let { (total, free) ->
        if (total > 0L) ((total - free).toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
    } ?: 0f
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Text("Clean", color = Ink, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Free up space on your device", color = Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
        }
        item {
            Surface(color = Soft, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Storage, contentDescription = null, tint = Blue, modifier = Modifier.size(26.dp))
                        Text("Internal storage", color = Ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 10.dp))
                    }
                    Text(
                        storage?.let { "${formatStorage(it.second)} free of ${formatStorage(it.first)}" }
                            ?: "Storage information unavailable",
                        color = Muted,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Box(
                        Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(Color(0xFFDADCE0))
                    ) {
                        Box(
                            Modifier.fillMaxWidth(usedFraction).height(8.dp).clip(CircleShape).background(Blue)
                        )
                    }
                }
            }
        }
        item {
            CleanupCard("Junk files", "Temporary files that can be safely removed.", "Review files", Icons.Default.DeleteOutline) { onOpenDestination("Junk files") }
        }
        item {
            CleanupCard("Large files", "Find files that are taking up more space.", "Find files", Icons.Default.Folder) { onOpenDestination("Large files") }
        }
        item {
            CleanupCard("Duplicate files", "Review duplicate copies before removing them.", "Review duplicates", Icons.Default.Apps) { onOpenDestination("Duplicate files") }
        }
    }
}

@Composable
private fun CleanupCard(title: String, description: String, action: String, icon: ImageVector, onClick: () -> Unit = {}) {
    Surface(color = Color.White, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, Border)) {
        Column(Modifier.fillMaxWidth().padding(17.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = PaleBlue, shape = RoundedCornerShape(12.dp), modifier = Modifier.size(42.dp)) {
                    Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription = null, tint = Blue) }
                }
                Text(title, color = Ink, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 12.dp))
            }
            Text(description, color = Muted, style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = onClick, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 7.dp)) {
                Text(action, color = Blue)
            }
        }
    }
}

@Composable
private fun ShareScreen(modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Share", color = Ink, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.Start))
        Text("Transfer files quickly between nearby devices.", color = Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.align(Alignment.Start).padding(top = 5.dp, bottom = 34.dp))
        Surface(color = PaleBlue, shape = CircleShape, modifier = Modifier.size(112.dp)) {
            Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Share, contentDescription = null, tint = Blue, modifier = Modifier.size(48.dp)) }
        }
        Text("Share files offline", color = Ink, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 22.dp))
        Text("Send or receive photos, videos, apps and documents with nearby devices.", color = Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Spacer(Modifier.height(28.dp))
        Button(onClick = { }, modifier = Modifier.fillMaxWidth().height(52.dp), colors = ButtonDefaults.buttonColors(containerColor = Blue)) {
            Icon(Icons.Default.Share, contentDescription = null)
            Text("  Send", fontWeight = FontWeight.SemiBold)
        }
        OutlinedButton(onClick = { }, modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(52.dp)) {
            Icon(Icons.Default.Cloud, contentDescription = null)
            Text("  Receive", fontWeight = FontWeight.SemiBold)
        }
    }
}
