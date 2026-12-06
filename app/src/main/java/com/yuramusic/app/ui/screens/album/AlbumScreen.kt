package com.yuramusic.app.ui.screens.album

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.CircularProgressIndicator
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
import com.yuramusic.app.data.model.AlbumDetail
import com.yuramusic.app.ui.components.Artwork
import com.yuramusic.app.ui.components.EmptyState
import com.yuramusic.app.ui.components.TrackActionsMenu
import com.yuramusic.app.ui.components.TrackListItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * Album detail: artwork, metadata, save toggle, play/shuffle and track list.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumScreen(
    app: YuraApp,
    albumId: String,
    onBack: () -> Unit,
    onOpenArtist: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var detail by remember { mutableStateOf<AlbumDetail?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    val savedIds by app.repository.savedAlbumIds.collectAsStateWithLifecycle(emptySet())
    val likedIds by app.repository.likedIds.collectAsStateWithLifecycle(emptySet())

    androidx.compose.runtime.LaunchedEffect(albumId) {
        loading = true
        error = null
        try {
            detail = app.repository.albumDetail(albumId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = e.message ?: "Couldn't load this album"
        }
        loading = false
    }

    val album = detail?.album
    val tracks = detail?.tracks ?: emptyList()
    val isSaved = albumId in savedIds

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        album?.title ?: "Album",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (album != null) {
                        IconButton(onClick = {
                            scope.launch { app.repository.toggleSaveAlbum(album) }
                        }) {
                            Icon(
                                imageVector = if (isSaved) Icons.Filled.Bookmark
                                else Icons.Filled.BookmarkBorder,
                                contentDescription = if (isSaved) "Unsave album" else "Save album",
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        when {
            loading -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }

            error != null -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = error ?: "",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(onClick = {
                        scope.launch {
                            loading = true
                            error = null
                            try {
                                detail = app.repository.albumDetail(albumId)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                error = e.message ?: "Couldn't load this album"
                            }
                            loading = false
                        }
                    }) { Text("Retry") }
                }
            }

            album == null -> EmptyState(
                title = "Album not found",
                subtitle = "It may no longer be available.",
            )

            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Artwork(
                            url = album.artworkUrl,
                            contentDescription = album.title,
                            cornerRadius = 12,
                            modifier = Modifier.size(200.dp),
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = album.title,
                            style = MaterialTheme.typography.headlineSmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                        if (album.artist.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = album.artist,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.clickable {
                                    album.artistId?.let(onOpenArtist)
                                },
                            )
                        }
                        val meta = listOfNotNull(
                            album.trackCount?.let { "$it songs" },
                            album.releaseDate?.take(4),
                            album.genre,
                        ).joinToString(" • ")
                        if (meta.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            FilledTonalButton(onClick = { app.player.playTracks(tracks) }) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Play")
                            }
                            OutlinedButton(
                                onClick = { app.player.playTracks(tracks, shuffle = true) },
                            ) {
                                Icon(Icons.Filled.Shuffle, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Shuffle")
                            }
                        }
                    }
                }
                itemsIndexed(tracks, key = { _, t -> t.id }) { index, track ->
                    var menuExpanded by remember { mutableStateOf(false) }
                    Box {
                        TrackListItem(
                            track = track,
                            onClick = { app.player.playTracks(tracks, index) },
                            trailing = {
                                IconButton(onClick = { menuExpanded = true }) {
                                    Icon(
                                        imageVector = Icons.Filled.MoreVert,
                                        contentDescription = "More options",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            },
                        )
                        TrackActionsMenu(
                            app = app,
                            track = track,
                            isLiked = track.id in likedIds,
                            expanded = menuExpanded,
                            onExpandedChange = { menuExpanded = it },
                            onOpenArtist = onOpenArtist,
                        )
                    }
                }
            }
        }
    }
}
