package com.yuramusic.app.data.remote

import com.yuramusic.app.data.model.Album
import com.yuramusic.app.data.model.AlbumDetail
import com.yuramusic.app.data.model.Artist
import com.yuramusic.app.data.model.ArtistDetail
import com.yuramusic.app.data.model.Track
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

/**
 * Music catalog backed by the public iTunes Search API.
 *
 * The API requires no API key, no user account and no cloud login, which keeps
 * YuraMusic fully account-free. Tracks stream from Apple's preview CDN.
 */
class MusicApi {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    suspend fun searchSongs(query: String): List<Track> = withContext(Dispatchers.IO) {
        val url = "$BASE/search?term=${enc(query)}&media=music&entity=song&limit=25"
        parseTracks(JSONObject(getJson(url)))
    }

    suspend fun searchAlbums(query: String): List<Album> = withContext(Dispatchers.IO) {
        val url = "$BASE/search?term=${enc(query)}&media=music&entity=album&limit=25"
        parseAlbums(JSONObject(getJson(url)))
    }

    suspend fun searchArtists(query: String): List<Artist> = withContext(Dispatchers.IO) {
        val url = "$BASE/search?term=${enc(query)}&media=music&entity=musicArtist&limit=25"
        parseArtists(getJson(url))
    }

    suspend fun trending(limit: Int = 25): List<Track> = withContext(Dispatchers.IO) {
        val url = "https://itunes.apple.com/us/rss/topsongs/limit=$limit/json"
        val root = JSONObject(getJson(url))
        val feed = root.optJSONObject("feed") ?: return@withContext emptyList()
        val entries = feed.optJSONArray("entry") ?: return@withContext emptyList()
        val ids = buildList {
            for (i in 0 until entries.length()) {
                val entry = entries.getJSONObject(i)
                val id = entry.optJSONObject("id")
                    ?.optJSONObject("attributes")
                    ?.optString("im:id")
                if (!id.isNullOrBlank()) add(id)
            }
        }
        if (ids.isEmpty()) return@withContext emptyList()
        val lookupUrl = "$BASE/lookup?id=${ids.joinToString(",")}&entity=song&limit=$limit"
        parseTracks(JSONObject(getJson(lookupUrl)))
    }

    suspend fun albumDetail(collectionId: String): AlbumDetail = withContext(Dispatchers.IO) {
        val url = "$BASE/lookup?id=$collectionId&entity=song&limit=200"
        val root = JSONObject(getJson(url))
        val results = root.optJSONArray("results") ?: return@withContext AlbumDetail(
            album = Album(id = collectionId, title = "Unknown album", artist = ""),
            tracks = emptyList(),
        )
        var album: Album? = null
        val tracks = mutableListOf<Track>()
        for (i in 0 until results.length()) {
            val obj = results.getJSONObject(i)
            when (obj.optString("wrapperType")) {
                "collection" -> if (album == null) album = parseAlbum(obj)
                "track" -> parseTrack(obj)?.let { tracks.add(it) }
            }
        }
        val resolved = album ?: Album(
            id = collectionId,
            title = tracks.firstOrNull()?.album ?: "Unknown album",
            artist = tracks.firstOrNull()?.artist ?: "",
            artworkUrl = tracks.firstOrNull()?.artworkUrl,
            trackCount = tracks.size,
        )
        AlbumDetail(
            album = resolved.copy(trackCount = resolved.trackCount ?: tracks.size),
            tracks = tracks.sortedBy { it.trackNumber ?: Int.MAX_VALUE },
        )
    }

    suspend fun artistDetail(artistId: String): ArtistDetail = withContext(Dispatchers.IO) {
        val artistJson = JSONObject(getJson("$BASE/lookup?id=$artistId&entity=musicArtist"))
        val artist = artistJson.optJSONArray("results")?.let { results ->
            (0 until results.length())
                .mapNotNull { i -> results.getJSONObject(i) }
                .firstOrNull { it.optString("wrapperType") == "artist" }
                ?.let { parseArtist(it) }
        } ?: Artist(id = artistId, name = "Unknown artist")

        val tracksJson = JSONObject(getJson("$BASE/lookup?id=$artistId&entity=song&limit=25"))
        val topTracks = parseTracks(tracksJson)

        val albumsJson = JSONObject(getJson("$BASE/lookup?id=$artistId&entity=album&limit=25"))
        val albums = parseAlbums(albumsJson).filter { it.artistId == artistId || it.artist == artist.name }

        ArtistDetail(artist = artist, topTracks = topTracks, albums = albums)
    }

    private fun getJson(url: String): String {
        val request = Request.Builder().url(url).build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code} for $url")
            val body = response.body?.string()
                ?: throw IOException("Empty response for $url")
            return body
        }
    }

    private fun enc(value: String): String =
        URLEncoder.encode(value.trim(), Charsets.UTF_8.name())

    private fun parseTracks(json: JSONObject): List<Track> {
        val results = json.optJSONArray("results") ?: return emptyList()
        return buildList {
            for (i in 0 until results.length()) {
                val obj = results.getJSONObject(i)
                if (obj.optString("wrapperType") == "collection") continue
                parseTrack(obj)?.let { add(it) }
            }
        }
    }

    private fun parseTrack(obj: JSONObject): Track? {
        val id = obj.optLong("trackId", 0L).takeIf { it != 0L }?.toString() ?: return null
        val preview = obj.optString("previewUrl").ifBlank { null }
        return Track(
            id = id,
            title = obj.optString("trackName").ifBlank { "Unknown title" },
            artist = obj.optString("artistName").ifBlank { "Unknown artist" },
            artistId = obj.optLong("artistId", 0L).takeIf { it != 0L }?.toString(),
            album = obj.optString("collectionName").ifBlank { null },
            albumId = obj.optLong("collectionId", 0L).takeIf { it != 0L }?.toString(),
            artworkUrl = obj.optString("artworkUrl100").ifBlank { null },
            previewUrl = preview,
            durationMs = obj.optLong("trackTimeMillis", 0L).takeIf { it > 0L },
            trackNumber = obj.optInt("trackNumber", 0).takeIf { it > 0 },
            genre = obj.optString("primaryGenreName").ifBlank { null },
        )
    }

    private fun parseAlbums(json: JSONObject): List<Album> {
        val results = json.optJSONArray("results") ?: return emptyList()
        return buildList {
            for (i in 0 until results.length()) {
                val obj = results.getJSONObject(i)
                if (obj.optString("wrapperType") != "collection") continue
                parseAlbum(obj)?.let { add(it) }
            }
        }
    }

    private fun parseAlbum(obj: JSONObject): Album? {
        val id = obj.optLong("collectionId", 0L).takeIf { it != 0L }?.toString() ?: return null
        return Album(
            id = id,
            title = obj.optString("collectionName").ifBlank { "Unknown album" },
            artist = obj.optString("artistName").ifBlank { "Unknown artist" },
            artistId = obj.optLong("artistId", 0L).takeIf { it != 0L }?.toString(),
            artworkUrl = obj.optString("artworkUrl100").ifBlank { null },
            trackCount = obj.optInt("trackCount", 0).takeIf { it > 0 },
            releaseDate = obj.optString("releaseDate").ifBlank { null },
            genre = obj.optString("primaryGenreName").ifBlank { null },
        )
    }

    private fun parseArtists(json: String): List<Artist> {
        val results = JSONObject(json).optJSONArray("results") ?: return emptyList()
        return buildList {
            for (i in 0 until results.length()) {
                val obj = results.getJSONObject(i)
                if (obj.optString("wrapperType") != "artist") continue
                parseArtist(obj)?.let { add(it) }
            }
        }
    }

    private fun parseArtist(obj: JSONObject): Artist? {
        val id = obj.optLong("artistId", 0L).takeIf { it != 0L }?.toString() ?: return null
        return Artist(
            id = id,
            name = obj.optString("artistName").ifBlank { "Unknown artist" },
            genre = obj.optString("primaryGenreName").ifBlank { null },
        )
    }

    companion object {
        private const val BASE = "https://itunes.apple.com"
    }
}
