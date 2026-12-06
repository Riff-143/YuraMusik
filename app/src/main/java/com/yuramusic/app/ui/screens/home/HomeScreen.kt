package com.yuramusic.app.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.yuramusic.app.data.model.Track
import com.yuramusic.app.ui.components.EmptyState
import com.yuramusic.app.ui.components.MediaCard
import com.yuramusic.app.ui.components.SectionHeader
import com.yuramusic.app.ui.components.TrackListItem
import com.yuramusic.app.ui.components.TrackActionsMenu
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * Home: greeting, trending charts, recently played, liked shortcuts and
 * playlists. All personal data comes from the local Room database.
 */
@Composable
fun HomeScreen(
    app: YuraApp,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenPlayer: () -> Unit,
    onOpenPlaylist: (Long) -> Unit = {},
) {
    val profile by app.preferences.profile
        .collectAsStateWithLifecycle(
            initialValue = com.yuramusic.app.data.model.UserProfile.DEFAULT,
        )
    val recent by app.repository.recentTracks.collectAsStateWithLifecycle(emptyList())
    val liked by app.repository.likedTracks.collectAsStateWithLifecycle(emptyList())
    val playlists by app.repository.playlists.collectAsStateWithLifecycle(emptyList())

    val scope = rememberCoroutineScope()
    var trending by remember { mutableStateOf<List<Track>?>(null) }
    var trendingError by remember { mutableStateOf<String?>(null) }
    var loadingTrending by remember { mutableStateOf(false) }

    fun loadTrending() {
        scope.launch {
            loadingTrending = true
            trendingError = null
            try {
                trending = app.repository.trending()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                trendingError = e.message ?: "Couldn't load trending songs"
            }
            loadingTrending = false
        }
    }

    androidx.compose.runtime.LaunchedEffect(Unit) { loadTrending() }

    val likedIds by app.repository.likedIds.collectAsStateWithLifecycle(emptySet())

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(
                    text = greeting(),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = profile.username,
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Trending
        item {
            SectionHeader(
                title = "Trending now",
                actionLabel = if (trending != null) "Refresh" else null,
                onAction = { loadTrending() },
            )
        }
        when {
            loadingTrending && trending == null -> item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator()
                }
            }
            trendingError != null && trending == null -> item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = trendingError ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                    IconButton(onClick = { loadTrending() }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Retry")
                    }
                }
            }
            trending.isNullOrEmpty() -> item {
                Text(
                    text = "No trending songs right now.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            else -> item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    itemsIndexed(trending ?: emptyList()) { index, track ->
                        MediaCard(
                            title = track.title,
                            subtitle = track.artist,
                            artworkUrl = track.artworkUrl,
                            onClick = {
                                app.player.playTracks(trending ?: emptyList(), index)
                                onOpenPlayer()
                            },
                        )
                    }
                }
            }
        }

        // Recently played
        if (recent.isNotEmpty()) {
            item {
                SectionHeader(title = "Recently played")
            }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    itemsIndexed(recent) { index, track ->
                        MediaCard(
                            title = track.title,
                            subtitle = track.artist,
                            artworkUrl = track.artworkUrl,
                            onClick = {
                                app.player.playTracks(recent, index)
                                onOpenPlayer()
                            },
                        )
                    }
                }
            }
        }

        // Liked songs
        if (liked.isNotEmpty()) {
            item { SectionHeader(title = "Your liked songs") }
            items(liked.take(5), key = { "liked-${it.id}" }) { track ->
                HomeTrackRow(
                    app = app,
                    track = track,
                    queue = liked,
                    isLiked = track.id in likedIds,
                    onOpenAlbum = onOpenAlbum,
                    onOpenArtist = onOpenArtist,
                )
            }
        }

        // Playlists
        if (playlists.isNotEmpty()) {
            item { SectionHeader(title = "Your playlists") }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(playlists, key = { it.id }) { playlist ->
                        MediaCard(
                            title = playlist.name,
                            subtitle = "${playlist.trackCount} songs",
                            artworkUrl = playlist.artworkUrl,
                            onClick = { onOpenPlaylist(playlist.id) },
                        )
                    }
                }
            }
        }

        if (recent.isEmpty() && liked.isEmpty() && trending.isNullOrEmpty()) {
            item {
                EmptyState(
                    title = "Welcome to YuraMusic",
                    subtitle = "Search for songs, albums and artists — everything you play shows up here.",
                )
            }
        }
    }
}

@Composable
private fun HomeTrackRow(
    app: YuraApp,
    track: Track,
    queue: List<Track>,
    isLiked: Boolean,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    androidx.compose.foundation.layout.Box {
        TrackListItem(
            track = track,
            onClick = {
                val index = queue.indexOfFirst { it.id == track.id }
                app.player.playTracks(queue, index.coerceAtLeast(0))
            },
            trailing = {
                androidx.compose.material3.IconButton(onClick = { menuExpanded = true }) {
                    androidx.compose.material3.Icon(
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
            isLiked = isLiked,
            expanded = menuExpanded,
            onExpandedChange = { menuExpanded = it },
            onOpenAlbum = onOpenAlbum,
            onOpenArtist = onOpenArtist,
        )
    }
}

private fun greeting(): String = when (java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)) {
    in 5..11 -> "Good morning"
    in 12..17 -> "Good afternoon"
    else -> "Good evening"
}
