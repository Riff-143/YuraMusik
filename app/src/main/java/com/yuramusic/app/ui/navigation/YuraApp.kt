package com.yuramusic.app.ui.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.NavType
import com.yuramusic.app.YuraApp
import com.yuramusic.app.ui.player.NowPlayingScreen
import com.yuramusic.app.ui.player.MiniPlayer
import com.yuramusic.app.ui.screens.album.AlbumScreen
import com.yuramusic.app.ui.screens.artist.ArtistScreen
import com.yuramusic.app.ui.screens.home.HomeScreen
import com.yuramusic.app.ui.screens.library.LibraryScreen
import com.yuramusic.app.ui.screens.library.LikedSongsScreen
import com.yuramusic.app.ui.screens.library.PlaylistScreen
import com.yuramusic.app.ui.screens.library.RecentPlayedScreen
import com.yuramusic.app.ui.screens.library.SavedAlbumsScreen
import com.yuramusic.app.ui.screens.profile.ProfileScreen
import com.yuramusic.app.ui.screens.search.SearchScreen

object Routes {
    const val HOME = "home"
    const val SEARCH = "search"
    const val LIBRARY = "library"
    const val PROFILE = "profile"
    const val PLAYER = "player"
    const val LIKED = "liked"
    const val RECENT = "recent"
    const val SAVED_ALBUMS = "saved_albums"
    const val ALBUM = "album/{albumId}"
    const val ARTIST = "artist/{artistId}"
    const val PLAYLIST = "playlist/{playlistId}"

    fun album(id: String) = "album/$id"
    fun artist(id: String) = "artist/$id"
    fun playlist(id: Long) = "playlist/$id"
}

private data class BottomTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

private val bottomTabs = listOf(
    BottomTab(Routes.HOME, "Home", Icons.Filled.Home),
    BottomTab(Routes.SEARCH, "Search", Icons.Filled.Search),
    BottomTab(Routes.LIBRARY, "Library", Icons.Filled.LibraryMusic),
    BottomTab(Routes.PROFILE, "Profile", Icons.Filled.Person),
)

private val topLevelRoutes = bottomTabs.map { it.route }.toSet()

@Composable
fun YuraMusicApp(app: YuraApp) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val playerState by app.player.state.collectAsStateWithLifecycle()

    val showBottomBar = currentRoute in topLevelRoutes || currentRoute in setOf(
        Routes.LIKED, Routes.RECENT, Routes.SAVED_ALBUMS,
    ) || currentRoute?.startsWith("album/") == true ||
        currentRoute?.startsWith("artist/") == true ||
        currentRoute?.startsWith("playlist/") == true
    val showMiniPlayer = playerState.currentTrack != null && currentRoute != Routes.PLAYER

    Scaffold(
        bottomBar = {
            Column {
                if (showMiniPlayer) {
                    MiniPlayer(
                        app = app,
                        state = playerState,
                        onClick = { navController.navigate(Routes.PLAYER) },
                    )
                }
                if (showBottomBar) {
                    NavigationBar {
                        val currentDestination = backStackEntry?.destination
                        bottomTabs.forEach { tab ->
                            val selected = currentDestination?.hierarchy
                                ?.any { it.route == tab.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    app = app,
                    onOpenAlbum = { navController.navigate(Routes.album(it)) },
                    onOpenArtist = { navController.navigate(Routes.artist(it)) },
                    onOpenPlayer = { navController.navigate(Routes.PLAYER) },
                    onOpenPlaylist = { navController.navigate(Routes.playlist(it)) },
                )
            }
            composable(Routes.SEARCH) {
                SearchScreen(
                    app = app,
                    onOpenAlbum = { navController.navigate(Routes.album(it)) },
                    onOpenArtist = { navController.navigate(Routes.artist(it)) },
                    onOpenPlayer = { navController.navigate(Routes.PLAYER) },
                )
            }
            composable(Routes.LIBRARY) {
                LibraryScreen(
                    app = app,
                    onOpenLiked = { navController.navigate(Routes.LIKED) },
                    onOpenRecent = { navController.navigate(Routes.RECENT) },
                    onOpenSavedAlbums = { navController.navigate(Routes.SAVED_ALBUMS) },
                    onOpenPlaylist = { navController.navigate(Routes.playlist(it)) },
                    onOpenAlbum = { navController.navigate(Routes.album(it)) },
                )
            }
            composable(Routes.PROFILE) {
                ProfileScreen(app = app)
            }
            composable(Routes.PLAYER) {
                NowPlayingScreen(
                    app = app,
                    onBack = { navController.popBackStack() },
                    onOpenAlbum = {
                        navController.navigate(Routes.album(it)) {
                            popUpTo(Routes.PLAYER) { inclusive = true }
                        }
                    },
                    onOpenArtist = {
                        navController.navigate(Routes.artist(it)) {
                            popUpTo(Routes.PLAYER) { inclusive = true }
                        }
                    },
                )
            }
            composable(Routes.LIKED) {
                LikedSongsScreen(
                    app = app,
                    onBack = { navController.popBackStack() },
                    onOpenAlbum = { navController.navigate(Routes.album(it)) },
                    onOpenArtist = { navController.navigate(Routes.artist(it)) },
                )
            }
            composable(Routes.RECENT) {
                RecentPlayedScreen(
                    app = app,
                    onBack = { navController.popBackStack() },
                    onOpenAlbum = { navController.navigate(Routes.album(it)) },
                    onOpenArtist = { navController.navigate(Routes.artist(it)) },
                )
            }
            composable(Routes.SAVED_ALBUMS) {
                SavedAlbumsScreen(
                    app = app,
                    onBack = { navController.popBackStack() },
                    onOpenAlbum = { navController.navigate(Routes.album(it)) },
                )
            }
            composable(
                route = Routes.ALBUM,
                arguments = listOf(navArgument("albumId") { type = NavType.StringType }),
            ) { entry ->
                val albumId = entry.arguments?.getString("albumId") ?: return@composable
                AlbumScreen(
                    app = app,
                    albumId = albumId,
                    onBack = { navController.popBackStack() },
                    onOpenArtist = { navController.navigate(Routes.artist(it)) },
                )
            }
            composable(
                route = Routes.ARTIST,
                arguments = listOf(navArgument("artistId") { type = NavType.StringType }),
            ) { entry ->
                val artistId = entry.arguments?.getString("artistId") ?: return@composable
                ArtistScreen(
                    app = app,
                    artistId = artistId,
                    onBack = { navController.popBackStack() },
                    onOpenAlbum = { navController.navigate(Routes.album(it)) },
                )
            }
            composable(
                route = Routes.PLAYLIST,
                arguments = listOf(navArgument("playlistId") { type = NavType.LongType }),
            ) { entry ->
                val playlistId = entry.arguments?.getLong("playlistId") ?: return@composable
                PlaylistScreen(
                    app = app,
                    playlistId = playlistId,
                    onBack = { navController.popBackStack() },
                    onOpenAlbum = { navController.navigate(Routes.album(it)) },
                    onOpenArtist = { navController.navigate(Routes.artist(it)) },
                )
            }
        }
    }
}
