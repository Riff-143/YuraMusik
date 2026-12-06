package com.yuramusic.app.ui.screens.search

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.yuramusic.app.data.model.Album
import com.yuramusic.app.data.model.Artist
import com.yuramusic.app.data.model.Track
import com.yuramusic.app.ui.components.AlbumListItem
import com.yuramusic.app.ui.components.EmptyState
import com.yuramusic.app.ui.components.TrackActionsMenu
import com.yuramusic.app.ui.components.TrackListItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class SearchTab(val label: String) {
    SONGS("Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
}

/**
 * Search across songs, albums and artists with a debounced query.
 */
@Composable
fun SearchScreen(
    app: YuraApp,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenPlayer: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var tab by remember { mutableIntStateOf(0) }
    var songs by remember { mutableStateOf<List<Track>>(emptyList()) }
    var albums by remember { mutableStateOf<List<Album>>(emptyList()) }
    var artists by remember { mutableStateOf<List<Artist>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var searchJob by remember { mutableStateOf<Job?>(null) }

    val likedIds by app.repository.likedIds.collectAsStateWithLifecycle(emptySet())

    fun runSearch(q: String, tabIndex: Int) {
        searchJob?.cancel()
        if (q.isBlank()) {
            songs = emptyList()
            albums = emptyList()
            artists = emptyList()
            error = null
            loading = false
            return
        }
        searchJob = scope.launch {
            delay(350) // debounce
            loading = true
            error = null
            try {
                when (SearchTab.entries[tabIndex]) {
                    SearchTab.SONGS -> songs = app.repository.searchSongs(q)
                    SearchTab.ALBUMS -> albums = app.repository.searchAlbums(q)
                    SearchTab.ARTISTS -> artists = app.repository.searchArtists(q)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: "Search failed"
            }
            loading = false
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = {
                query = it
                runSearch(it, tab)
            },
            placeholder = { Text("Songs, albums, artists") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = {
                        query = ""
                        runSearch("", tab)
                    }) {
                        Icon(Icons.Filled.Clear, contentDescription = "Clear")
                    }
                }
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        )

        TabRow(selectedTabIndex = tab) {
            SearchTab.entries.forEachIndexed { index, entry ->
                Tab(
                    selected = tab == index,
                    onClick = {
                        tab = index
                        runSearch(query, index)
                    },
                    text = { Text(entry.label) },
                )
            }
        }

        when {
            loading -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }

            error != null -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = error ?: "",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            query.isBlank() -> EmptyState(
                title = "Search YuraMusic",
                subtitle = "Find songs, albums and artists from around the world.",
            )

            else -> SearchResults(
                app = app,
                tab = SearchTab.entries[tab],
                songs = songs,
                albums = albums,
                artists = artists,
                likedIds = likedIds,
                onOpenAlbum = onOpenAlbum,
                onOpenArtist = onOpenArtist,
                onOpenPlayer = onOpenPlayer,
            )
        }
    }
}

@Composable
private fun SearchResults(
    app: YuraApp,
    tab: SearchTab,
    songs: List<Track>,
    albums: List<Album>,
    artists: List<Artist>,
    likedIds: Set<String>,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenPlayer: () -> Unit,
) {
    when (tab) {
        SearchTab.SONGS -> {
            if (songs.isEmpty()) {
                EmptyState(title = "No songs found", subtitle = "Try a different search term.")
                return
            }
            LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
                itemsIndexed(songs, key = { _, it -> it.id }) { index, track ->
                    var menuExpanded by remember { mutableStateOf(false) }
                    Box {
                        TrackListItem(
                            track = track,
                            onClick = {
                                app.player.playTracks(songs, index)
                                onOpenPlayer()
                            },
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
                            onOpenArtist = onOpenArtist,
                        )
                    }
                }
            }
        }

        SearchTab.ALBUMS -> {
            if (albums.isEmpty()) {
                EmptyState(title = "No albums found", subtitle = "Try a different search term.")
                return
            }
            LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
                items(albums, key = { it.id }) { album ->
                    AlbumListItem(album = album, onClick = { onOpenAlbum(album.id) })
                }
            }
        }

        SearchTab.ARTISTS -> {
            if (artists.isEmpty()) {
                EmptyState(title = "No artists found", subtitle = "Try a different search term.")
                return
            }
            LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
                items(artists, key = { it.id }) { artist ->
                    ArtistListItem(artist = artist, onClick = { onOpenArtist(artist.id) })
                }
            }
        }
    }
}

@Composable
private fun ArtistListItem(
    artist: Artist,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Person,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(artist.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (artist.genre != null) {
                Text(
                    artist.genre ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
