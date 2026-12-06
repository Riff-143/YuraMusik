package com.yuramusic.app.ui.screens.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yuramusic.app.YuraApp
import com.yuramusic.app.data.model.Playlist
import com.yuramusic.app.data.model.Track
import com.yuramusic.app.ui.components.AlbumListItem
import com.yuramusic.app.ui.components.Artwork
import com.yuramusic.app.ui.components.EmptyState
import com.yuramusic.app.ui.components.SectionHeader
import com.yuramusic.app.ui.components.TrackActionsMenu
import com.yuramusic.app.ui.components.TrackListItem
import com.yuramusic.app.ui.components.TwoLineText
import kotlinx.coroutines.launch

/**
 * Shared scaffold for local collections: header with play/shuffle and a
 * scrollable track list with per-row menus.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CollectionScaffold(
    title: String,
    onBack: () -> Unit,
    trackCount: Int,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
    extraActions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {},
    content: @Composable () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = { extraActions() },
            )
        },
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            if (trackCount > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilledTonalButton(onClick = onPlayAll) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Play all")
                    }
                    OutlinedButton(onClick = onShuffle) {
                        Icon(Icons.Filled.Shuffle, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Shuffle")
                    }
                }
            }
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LikedSongsScreen(
    app: YuraApp,
    onBack: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
) {
    val tracks by app.repository.likedTracks.collectAsStateWithLifecycle(emptyList())
    val likedIds by app.repository.likedIds.collectAsStateWithLifecycle(emptySet())
    val scope = rememberCoroutineScope()

    CollectionScaffold(
        title = "Liked songs",
        onBack = onBack,
        trackCount = tracks.size,
        onPlayAll = { app.player.playTracks(tracks) },
        onShuffle = { app.player.playTracks(tracks, shuffle = true) },
    ) {
        if (tracks.isEmpty()) {
            EmptyState(
                title = "No liked songs yet",
                subtitle = "Tap the heart on any track to save it here.",
            )
        } else {
            TrackList(
                app = app,
                tracks = tracks,
                likedIds = likedIds,
                onOpenAlbum = onOpenAlbum,
                onOpenArtist = onOpenArtist,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecentPlayedScreen(
    app: YuraApp,
    onBack: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
) {
    val tracks by app.repository.recentTracks.collectAsStateWithLifecycle(emptyList())
    val likedIds by app.repository.likedIds.collectAsStateWithLifecycle(emptySet())
    val scope = rememberCoroutineScope()

    CollectionScaffold(
        title = "Recently played",
        onBack = onBack,
        trackCount = tracks.size,
        onPlayAll = { app.player.playTracks(tracks) },
        onShuffle = { app.player.playTracks(tracks, shuffle = true) },
        extraActions = {
            if (tracks.isNotEmpty()) {
                IconButton(onClick = { scope.launch { app.repository.clearRecent() } }) {
                    Icon(Icons.Filled.Delete, contentDescription = "Clear history")
                }
            }
        },
    ) {
        if (tracks.isEmpty()) {
            EmptyState(
                title = "Nothing played yet",
                subtitle = "Songs you play will appear here automatically.",
            )
        } else {
            TrackList(
                app = app,
                tracks = tracks,
                likedIds = likedIds,
                onOpenAlbum = onOpenAlbum,
                onOpenArtist = onOpenArtist,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedAlbumsScreen(
    app: YuraApp,
    onBack: () -> Unit,
    onOpenAlbum: (String) -> Unit,
) {
    val albums by app.repository.savedAlbums.collectAsStateWithLifecycle(emptyList())

    CollectionScaffold(
        title = "Saved albums",
        onBack = onBack,
        trackCount = 0,
        onPlayAll = { },
        onShuffle = { },
    ) {
        if (albums.isEmpty()) {
            EmptyState(
                title = "No saved albums",
                subtitle = "Open an album and tap the bookmark to save it.",
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 8.dp),
            ) {
                items(albums, key = { it.id }) { album ->
                    AlbumListItem(album = album, onClick = { onOpenAlbum(album.id) })
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistScreen(
    app: YuraApp,
    playlistId: Long,
    onBack: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
) {
    val playlist by app.repository.playlist(playlistId)
        .collectAsStateWithLifecycle(initialValue = null)
    val tracks by app.repository.playlistTracks(playlistId)
        .collectAsStateWithLifecycle(emptyList())
    val likedIds by app.repository.likedIds.collectAsStateWithLifecycle(emptySet())
    val scope = rememberCoroutineScope()

    CollectionScaffold(
        title = playlist?.name ?: "Playlist",
        onBack = onBack,
        trackCount = tracks.size,
        onPlayAll = { app.player.playTracks(tracks) },
        onShuffle = { app.player.playTracks(tracks, shuffle = true) },
        extraActions = {
            var menuExpanded by remember { mutableStateOf(false) }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "Playlist options")
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("Clear playlist") },
                        onClick = {
                            menuExpanded = false
                            scope.launch { app.repository.clearPlaylist(playlistId) }
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Delete playlist") },
                        onClick = {
                            menuExpanded = false
                            scope.launch {
                                app.repository.deletePlaylist(playlistId)
                                onBack()
                            }
                        },
                    )
                }
            }
        },
    ) {
        if (tracks.isEmpty()) {
            EmptyState(
                title = "Empty playlist",
                subtitle = "Use “Add to playlist” on any track to fill it up.",
            )
        } else {
            TrackList(
                app = app,
                tracks = tracks,
                likedIds = likedIds,
                onOpenAlbum = onOpenAlbum,
                onOpenArtist = onOpenArtist,
                onRemove = { track ->
                    scope.launch { app.repository.removeFromPlaylist(playlistId, track.id) }
                },
            )
        }
    }
}

@Composable
private fun TrackList(
    app: YuraApp,
    tracks: List<Track>,
    likedIds: Set<String>,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onRemove: ((Track) -> Unit)? = null,
) {
    val playerState by app.player.state.collectAsStateWithLifecycle()
    val playingId = playerState.currentTrack?.id

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 8.dp),
    ) {
        itemsIndexed(tracks, key = { _, t -> t.id }) { index, track ->
            var menuExpanded by remember { mutableStateOf(false) }
            Box {
                TrackListItem(
                    track = track,
                    highlighted = track.id == playingId,
                    onClick = { app.player.playTracks(tracks, index) },
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (onRemove != null) {
                                IconButton(onClick = { onRemove(track) }) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "Remove from playlist",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            IconButton(onClick = { menuExpanded = true }) {
                                Icon(
                                    imageVector = Icons.Filled.MoreVert,
                                    contentDescription = "More options",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    },
                )
                TrackActionsMenu(
                    app = app,
                    track = track,
                    isLiked = track.id in likedIds,
                    expanded = menuExpanded,
                    onExpandedChange = { menuExpanded = it },
                    onOpenAlbum = onOpenAlbum,
                    onOpenArtist = onOpenArtist,
                )
            }
        }
    }
}
