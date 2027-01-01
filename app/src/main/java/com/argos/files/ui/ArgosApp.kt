package com.argos.files.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private val Page = Color(0xFFF8F9FA)
private val Ink = Color(0xFF202124)
private val Muted = Color(0xFF5F6368)
private val Blue = Color(0xFF1A73E8)
private val PaleBlue = Color(0xFFE8F0FE)
private val Border = Color(0xFFE8EAED)

@Composable
fun ArgosApp() {
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        containerColor = Page,
        bottomBar = {
            NavigationBar(
                containerColor = Color.White,
                contentColor = Blue,
                tonalElevation = 2.dp
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Folder, contentDescription = null) },
                    label = { Text("Browse") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.CleaningServices, contentDescription = null) },
                    label = { Text("Clean") }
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
            0 -> BrowseHome(Modifier.padding(insets))
            1 -> PlaceholderPage("Clean", "Free up space and remove unwanted files.", Icons.Default.CleaningServices, Modifier.padding(insets))
            else -> PlaceholderPage("Share", "Send and receive files nearby.", Icons.Default.Share, Modifier.padding(insets))
        }
    }
}

@Composable
private fun BrowseHome(modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Argos Files", color = Ink, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("Manage your files", color = Muted, style = MaterialTheme.typography.bodySmall)
                }
                Surface(shape = CircleShape, color = PaleBlue, modifier = Modifier.size(42.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("A", color = Blue, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(30.dp))
                    .background(Color(0xFFF0F3F4))
                    .clickable { },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Search, contentDescription = null, tint = Muted, modifier = Modifier.padding(start = 18.dp).size(22.dp))
                Text("Search files", color = Muted, modifier = Modifier.weight(1f).padding(horizontal = 14.dp, vertical = 17.dp), style = MaterialTheme.typography.bodyLarge)
                IconButton(onClick = { }) { Icon(Icons.Default.MoreVert, contentDescription = "More options", tint = Muted) }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeading("Storage", "See details")
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(20.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Border)
                ) {
                    Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(color = PaleBlue, shape = RoundedCornerShape(12.dp), modifier = Modifier.size(44.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Storage, contentDescription = null, tint = Blue)
                                }
                            }
                            Column(Modifier.weight(1f).padding(start = 13.dp)) {
                                Text("Internal storage", color = Ink, fontWeight = FontWeight.SemiBold)
                                Text("Device storage", color = Muted, style = MaterialTheme.typography.bodySmall)
                            }
                            Text("64%", color = Ink, fontWeight = FontWeight.SemiBold)
                        }
                        Row(
                            Modifier.fillMaxWidth().height(9.dp).clip(CircleShape).background(Color(0xFFE8EAED))
                        ) {
                            Box(Modifier.fillMaxWidth(0.64f).height(9.dp).clip(CircleShape).background(Blue))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("41.2 GB used", color = Ink, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            Text("64 GB total", color = Muted, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
                SectionHeading("Collections", "View all")
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CollectionTile("Images", "Photos and pictures", Icons.Default.Image, Color(0xFFE8F0FE), Blue, Modifier.weight(1f))
                    CollectionTile("Videos", "Video files", Icons.Default.VideoFile, Color(0xFFFCE8E6), Color(0xFFD93025), Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CollectionTile("Audio", "Music and sounds", Icons.Default.AudioFile, Color(0xFFF3E8FD), Color(0xFF9334E6), Modifier.weight(1f))
                    CollectionTile("Documents", "PDFs and more", Icons.Default.Description, Color(0xFFE6F4EA), Color(0xFF188038), Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CollectionTile("Downloads", "Downloaded files", Icons.Default.Download, Color(0xFFFFF7E0), Color(0xFFB06000), Modifier.weight(1f))
                    CollectionTile("Apps", "Installed apps", Icons.Default.Apps, Color(0xFFF1F3F4), Muted, Modifier.weight(1f))
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeading("Recent files", "See all")
                Surface(color = Color.White, shape = RoundedCornerShape(18.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Border)) {
                    Column {
                        RecentFileRow("Project brief.pdf", "PDF · 2.4 MB · Today", Icons.Default.Description, Color(0xFFD93025))
                        ThinDivider()
                        RecentFileRow("Summer photos", "Folder · Yesterday", Icons.Default.Image, Blue)
                        ThinDivider()
                        RecentFileRow("Meeting recording.mp3", "Audio · 18.6 MB · Yesterday", Icons.Default.AudioFile, Color(0xFF9334E6))
                        ThinDivider()
                        RecentFileRow("Download package.zip", "ZIP · 84 MB · 2 days ago", Icons.Default.Folder, Color(0xFFB06000))
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeading(title: String, action: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = Ink, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Text(action, color = Blue, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun CollectionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    iconTint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = Color.White,
        shape = RoundedCornerShape(18.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Border)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(color = tint, shape = RoundedCornerShape(12.dp), modifier = Modifier.size(42.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
                }
            }
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(title, color = Ink, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, color = Muted, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun RecentFileRow(name: String, detail: String, icon: ImageVector, tint: Color) {
    Row(
        Modifier.fillMaxWidth().clickable { }.padding(horizontal = 15.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(color = Color(0xFFF1F3F4), shape = RoundedCornerShape(10.dp), modifier = Modifier.size(42.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            }
        }
        Column(Modifier.weight(1f).padding(start = 13.dp)) {
            Text(name, color = Ink, fontWeight = FontWeight.Medium, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(detail, color = Muted, style = MaterialTheme.typography.bodySmall)
        }
        Icon(Icons.Default.MoreVert, contentDescription = "File options", tint = Muted, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun ThinDivider() {
    Spacer(Modifier.fillMaxWidth().padding(start = 70.dp).height(1.dp).background(Border))
}

@Composable
private fun PlaceholderPage(title: String, description: String, icon: ImageVector, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(color = PaleBlue, shape = CircleShape, modifier = Modifier.size(76.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = Blue, modifier = Modifier.size(34.dp))
            }
        }
        Spacer(Modifier.height(18.dp))
        Text(title, color = Ink, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(description, color = Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
    }
}
