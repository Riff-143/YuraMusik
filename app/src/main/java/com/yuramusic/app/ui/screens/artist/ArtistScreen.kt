package com.yuramusic.app.ui.screens.artist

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yuramusic.app.YuraApp
import com.yuramusic.app.data.model.ArtistDetail
import com.yuramusic.app.ui.components.EmptyState
import com.yuramusic.app.ui.components.MediaCard
import com.yuramusic.app.ui.components.SectionHeader
import com.yuramusic.app.ui.components.TrackActionsMenu
import com.yuramusic.app.ui.components.TrackListItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * Artist detail: header, top tracks and albums.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArtistScreen(
    app: YuraApp,
    artistId: String,
    onBack: () -> Unit,
    onOpenAlbum: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var detail by remember { mutableStateOf<ArtistDetail?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    val likedIds by app.repository.likedIds.collectAsStateWithLifecycle(emptySet())

    fun load() {
        scope.launch {
            loading = true
            error = null
            try {
                detail = app.repository.artistDetail(artistId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: "Couldn't load this artist"
            }
            loading = false
        }
    }

    androidx.compose.runtime.LaunchedEffect(artistId) { load() }

    val artist = detail?.artist
    val topTracks = detail?.topTracks ?: emptyList()
    val albums = detail?.albums ?: emptyList()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        artist?.name ?: "Artist",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
                    OutlinedButton(onClick = { load() }) { Text("Retry") }
                }
            }

            artist == null -> EmptyState(
                title = "Artist not found",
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
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(120.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(96.dp),
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = artist.name,
                            style = MaterialTheme.typography.headlineSmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                        if (artist.genre != null) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = artist.genre ?: "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (topTracks.isNotEmpty()) {
                            Spacer(Modifier.height(16.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                FilledTonalButton(onClick = {
                                    app.player.playTracks(topTracks)
                                }) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Play")
                                }
                                OutlinedButton(onClick = {
                                    app.player.playTracks(topTracks, shuffle = true)
                                }) {
                                    Icon(Icons.Filled.Shuffle, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Shuffle")
                                }
                            }
                        }
                    }
                }

                if (topTracks.isNotEmpty()) {
                    item { SectionHeader(title = "Popular") }
                    itemsIndexed(topTracks, key = { _, t -> "top-${t.id}" }) { index, track ->
                        var menuExpanded by remember { mutableStateOf(false) }
                        Box {
                            TrackListItem(
                                track = track,
                                onClick = { app.player.playTracks(topTracks, index) },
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
                                onOpenAlbum = onOpenAlbum,
                            )
                        }
                    }
                }

                if (albums.isNotEmpty()) {
                    item { SectionHeader(title = "Albums") }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            items(albums, key = { it.id }) { album ->
                                MediaCard(
                                    title = album.title,
                                    subtitle = album.releaseDate?.take(4) ?: album.artist,
                                    artworkUrl = album.artworkUrl,
                                    onClick = { onOpenAlbum(album.id) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
