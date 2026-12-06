package com.yuramusic.app.ui.screens.profile

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.yuramusic.app.BuildConfig
import com.yuramusic.app.YuraApp
import com.yuramusic.app.data.model.StreamQuality
import com.yuramusic.app.data.model.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Local, on-device profile: username, avatar, theme, streaming quality,
 * cache management and app/version info. No cloud account involved.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(app: YuraApp) {
    val profile by app.preferences.profile
        .collectAsStateWithLifecycle(
            initialValue = com.yuramusic.app.data.model.UserProfile.DEFAULT,
        )
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var editingName by remember { mutableStateOf(false) }
    var nameDraft by remember { mutableStateOf(profile.username) }
    var cacheSizeText by remember { mutableStateOf("Calculating…") }

    fun refreshCacheSize() {
        scope.launch {
            cacheSizeText = withContext(Dispatchers.IO) {
                val size = context.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
                formatSize(size)
            }
        }
    }

    androidx.compose.runtime.LaunchedEffect(Unit) { refreshCacheSize() }

    val avatarPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                withContext(Dispatchers.IO) {
                    runCatching {
                        val inputStream = context.contentResolver.openInputStream(uri)
                            ?: return@runCatching
                        val file = File(context.filesDir, "profile_avatar.jpg")
                        inputStream.use { input ->
                            file.outputStream().use { output -> input.copyTo(output) }
                        }
                        app.preferences.setAvatarPath(file.absolutePath)
                    }
                }
            }
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Profile") }) },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            // ---- Avatar + username ----
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box {
                        if (profile.avatarPath != null && File(profile.avatarPath).exists()) {
                            AsyncImage(
                                model = File(profile.avatarPath),
                                contentDescription = "Profile picture",
                                modifier = Modifier
                                    .size(96.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(96.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(48.dp),
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .clickable {
                                    avatarPicker.launch(
                                        PickVisualMediaRequest(
                                            ActivityResultContracts.PickVisualMedia.ImageOnly,
                                        ),
                                    )
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CameraAlt,
                                contentDescription = "Change profile picture",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    if (editingName) {
                        androidx.compose.material3.OutlinedTextField(
                            value = nameDraft,
                            onValueChange = { nameDraft = it },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "Save name",
                                    modifier = Modifier
                                        .clickable {
                                            scope.launch {
                                                app.preferences.setUsername(nameDraft)
                                            }
                                            editingName = false
                                        }
                                        .padding(8.dp),
                                )
                            },
                        )
                    } else {
                        Text(
                            text = profile.username,
                            style = MaterialTheme.typography.headlineSmall,
                            modifier = Modifier.clickable {
                                nameDraft = profile.username
                                editingName = true
                            },
                        )
                        Text(
                            text = "Tap to edit your name",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Local profile — stored only on this device",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            // ---- Appearance ----
            item { SettingsHeader("Appearance") }
            items(ThemeMode.entries.size) { index ->
                val mode = ThemeMode.entries[index]
                SelectableRow(
                    icon = when (mode) {
                        ThemeMode.SYSTEM -> Icons.Filled.SettingsBrightness
                        ThemeMode.LIGHT -> Icons.Filled.LightMode
                        ThemeMode.DARK -> Icons.Filled.DarkMode
                    },
                    title = when (mode) {
                        ThemeMode.SYSTEM -> "Follow system"
                        ThemeMode.LIGHT -> "Light"
                        ThemeMode.DARK -> "Dark"
                    },
                    selected = profile.themeMode == mode,
                    onClick = { scope.launch { app.preferences.setThemeMode(mode) } },
                )
            }

            // ---- Streaming quality ----
            item { SettingsHeader("Streaming quality") }
            items(StreamQuality.entries.size) { index ->
                val quality = StreamQuality.entries[index]
                SelectableRow(
                    icon = Icons.Filled.Speed,
                    title = when (quality) {
                        StreamQuality.AUTO -> "Auto"
                        StreamQuality.HIGH -> "High (Wi-Fi only detail)"
                        StreamQuality.DATA_SAVER -> "Data saver"
                    },
                    subtitle = when (quality) {
                        StreamQuality.AUTO -> "Best balance for your network"
                        StreamQuality.HIGH -> "Prefer higher-bitrate previews"
                        StreamQuality.DATA_SAVER -> "Lower bandwidth when off Wi-Fi"
                    },
                    selected = profile.streamQuality == quality,
                    onClick = { scope.launch { app.preferences.setStreamQuality(quality) } },
                )
            }

            // ---- Storage ----
            item { SettingsHeader("Storage") }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            scope.launch {
                                withContext(Dispatchers.IO) {
                                    context.cacheDir.deleteRecursively()
                                    context.cacheDir.mkdirs()
                                }
                                refreshCacheSize()
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteSweep,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Clear cache", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = "Cached artwork: $cacheSizeText",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // ---- About ----
            item { SettingsHeader("About") }
            item {
                InfoRow(
                    icon = Icons.Filled.Info,
                    title = "App information",
                    subtitle = "YuraMusic — ad-free, account-free music streaming",
                )
            }
            item {
                InfoRow(
                    icon = Icons.Filled.SystemUpdate,
                    title = "Version",
                    subtitle = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                )
            }
            item {
                InfoRow(
                    icon = Icons.Filled.Speed,
                    title = "Package",
                    subtitle = BuildConfig.APPLICATION_ID,
                )
            }
            item {
                Text(
                    text = "All data — playlists, likes, history, profile — stays on this " +
                        "device. YuraMusic never asks for an account.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp, vertical = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun SelectableRow(
    icon: ImageVector,
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    subtitle: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (selected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = "Selected",
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun SettingsHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp),
    )
    HorizontalDivider()
}

@Composable
private fun InfoRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(16.dp))
        Column {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun formatSize(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return "%.1f KB".format(kb)
    val mb = kb / 1024.0
    if (mb < 1024) return "%.1f MB".format(mb)
    return "%.2f GB".format(mb / 1024.0)
}
