package com.yuramusic.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LibraryAdd
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yuramusic.app.YuraApp
import com.yuramusic.app.data.model.Playlist
import com.yuramusic.app.data.model.Track
import kotlinx.coroutines.launch

/**
 * Bottom-sheet-style dialog listing the user's playlists so a track can be
 * added to one, or a brand-new playlist created on the spot.
 */
@Composable
fun AddToPlaylistDialog(
    app: YuraApp,
    track: Track,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val playlists by app.repository.playlists
        .collectAsStateWithLifecycle(initialValue = emptyList())
    var showCreate by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to playlist") },
        text = {
            if (showCreate) {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Playlist name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else if (playlists.isEmpty()) {
                Text("No playlists yet. Create your first one.")
            } else {
                LazyColumn(modifier = Modifier.height(280.dp)) {
                    items(playlists, key = { it.id }) { playlist ->
                        PlaylistRow(
                            playlist = playlist,
                            onClick = {
                                scope.launch {
                                    app.repository.addToPlaylist(playlist.id, track)
                                    onDismiss()
                                }
                            },
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (showCreate) {
                TextButton(
                    onClick = {
                        scope.launch {
                            val id = app.repository.createPlaylist(newName)
                            app.repository.addToPlaylist(id, track)
                            onDismiss()
                        }
                    },
                    enabled = newName.isNotBlank(),
                ) { Text("Create") }
            } else {
                TextButton(onClick = { showCreate = true }) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("New playlist")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun PlaylistRow(
    playlist: Playlist,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Filled.PlaylistAdd,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.width(12.dp))
        Column {
            Text(playlist.name, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = "${playlist.trackCount} songs",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Popup menu with the standard track actions: like, queue and playlist.
 */
@Composable
fun TrackActionsMenu(
    app: YuraApp,
    track: Track,
    isLiked: Boolean,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onOpenAlbum: ((String) -> Unit)? = null,
    onOpenArtist: ((String) -> Unit)? = null,
) {
    val scope = rememberCoroutineScope()
    var showAddToPlaylist by remember { mutableStateOf(false) }

    androidx.compose.material3.DropdownMenu(
        expanded = expanded,
        onDismissRequest = { onExpandedChange(false) },
    ) {
        androidx.compose.material3.DropdownMenuItem(
            text = { Text(if (isLiked) "Remove from liked" else "Like") },
            leadingIcon = {
                Icon(
                    imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = null,
                )
            },
            onClick = {
                onExpandedChange(false)
                scope.launch { app.repository.toggleLike(track) }
            },
        )
        androidx.compose.material3.DropdownMenuItem(
            text = { Text("Play next") },
            leadingIcon = { Icon(Icons.Filled.QueueMusic, contentDescription = null) },
            onClick = {
                onExpandedChange(false)
                app.player.playNext(track)
            },
        )
        androidx.compose.material3.DropdownMenuItem(
            text = { Text("Add to queue") },
            leadingIcon = { Icon(Icons.Filled.LibraryAdd, contentDescription = null) },
            onClick = {
                onExpandedChange(false)
                app.player.addToQueue(track)
            },
        )
        androidx.compose.material3.DropdownMenuItem(
            text = { Text("Add to playlist") },
            leadingIcon = { Icon(Icons.Filled.PlaylistAdd, contentDescription = null) },
            onClick = {
                onExpandedChange(false)
                showAddToPlaylist = true
            },
        )
        if (onOpenAlbum != null && track.albumId != null) {
            androidx.compose.material3.DropdownMenuItem(
                text = { Text("Go to album") },
                onClick = {
                    onExpandedChange(false)
                    onOpenAlbum(track.albumId!!)
                },
            )
        }
        if (onOpenArtist != null && track.artistId != null) {
            androidx.compose.material3.DropdownMenuItem(
                text = { Text("Go to artist") },
                onClick = {
                    onExpandedChange(false)
                    onOpenArtist(track.artistId!!)
                },
            )
        }
    }

    if (showAddToPlaylist) {
        AddToPlaylistDialog(
            app = app,
            track = track,
            onDismiss = { showAddToPlaylist = false },
        )
    }
}
