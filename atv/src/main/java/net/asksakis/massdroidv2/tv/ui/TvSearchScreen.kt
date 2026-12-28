package net.asksakis.massdroidv2.tv.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Button
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text

/** A result the user long-pressed: what to call it and where it came from. */
private data class Hit(val uri: String, val name: String, val kind: String, val source: String?, val type: net.asksakis.massdroidv2.domain.model.MediaType)

/** Search across the whole library: type a name, get artists, albums, tracks and playlists. */
@Composable
fun TvSearchScreen(
    onOpenArtist: (itemId: String, provider: String) -> Unit,
    viewModel: TvSearchViewModel = hiltViewModel()
) {
    val session by viewModel.session.collectAsStateWithLifecycle()
    val results = session.results
    val answered = session.resultsQuery.isNotEmpty() && session.resultsQuery == session.query
    val searchFocus = remember { FocusRequester() }
    val added by viewModel.added.collectAsStateWithLifecycle()
    val adding by viewModel.adding.collectAsStateWithLifecycle()
    @Suppress("UNUSED_VARIABLE") val namesLoaded by viewModel.namesLoaded.collectAsStateWithLifecycle()
    val notice by viewModel.notice.collectAsStateWithLifecycle()
    var hit by remember { mutableStateOf<Hit?>(null) }
    val context = LocalContext.current
    LaunchedEffect(notice) {
        notice?.let {
            android.widget.Toast.makeText(context, it, android.widget.Toast.LENGTH_LONG).show()
            viewModel.noticeShown()
        }
    }
    // Where a result that is not in the library comes from.
    fun src(uri: String, domains: List<String>): String? =
        if (viewModel.inLibrary(uri)) null else viewModel.sourceOf(uri, domains)
    fun open(uri: String, name: String, kind: String, domains: List<String>) {
        hit = Hit(uri, name, kind, viewModel.sourceOf(uri, domains), net.asksakis.massdroidv2.domain.model.MediaType.fromApi(kind) ?: net.asksakis.massdroidv2.domain.model.MediaType.TRACK)
    }
    LaunchedEffect(Unit) { runCatching { searchFocus.requestFocus() } }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                "Search",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(start = TV_GRID_EDGE, top = 24.dp, bottom = 8.dp)
            )
            Row(
                modifier = Modifier.padding(horizontal = TV_GRID_EDGE),
                verticalAlignment = Alignment.Bottom,
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    TvTextField(
                        label = "Artist, album, track or playlist",
                        value = session.query,
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Search,
                        onImeAction = viewModel::submit,
                        focusRequester = searchFocus,
                        onValueChange = viewModel::updateQuery
                    )
                }
                Spacer(Modifier.width(16.dp))
                Button(
                    onClick = {
                        viewModel.clear()
                        runCatching { searchFocus.requestFocus() }
                    },
                    enabled = session.query.isNotEmpty(),
                ) { Text("Clear") }
            }
            when {
                session.query.trim().length < 2 ->
                    TvContentMessage("Type at least two letters, then press Search or wait a moment.", TV_GRID_EDGE)
                session.isSearching && !answered -> TvContentMessage("Searching…", TV_GRID_EDGE)
                answered && results.isEmpty -> TvContentMessage("Nothing matched “${session.query}”.", TV_GRID_EDGE)
                else -> Column(modifier = Modifier.fillMaxSize()) {
                Text(
                    "Hold OK on a result to see where it comes from and add it to your library.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(start = TV_GRID_EDGE, top = 8.dp)
                )
                LazyVerticalGrid(
                    columns = GridCells.Fixed(GRID_COLUMNS),
                    contentPadding = PaddingValues(horizontal = TV_GRID_EDGE, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(GRID_SPACING),
                    verticalArrangement = Arrangement.spacedBy(GRID_SPACING),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    section("Artists", results.artists.isNotEmpty())
                    items(results.artists, key = { "artist:" + it.uri }) { a ->
                        TvMediaCard(
                            a.name, a.imageUrl, circular = true, placeholder = Icons.Filled.Person,
                            source = src(a.uri, a.providerDomains),
                            onLongClick = { open(a.uri, a.name, "artist", a.providerDomains) },
                        ) { onOpenArtist(a.itemId, a.provider) }
                    }
                    section("Albums", results.albums.isNotEmpty())
                    items(results.albums, key = { "album:" + it.uri }) { a ->
                        TvMediaCard(
                            a.name, a.imageUrl, subtitle = a.artistNames, source = src(a.uri, a.providerDomains),
                            onLongClick = { open(a.uri, a.name, "album", a.providerDomains) },
                        ) { viewModel.play(a.uri) }
                    }
                    section("Tracks", results.tracks.isNotEmpty())
                    items(results.tracks, key = { "track:" + it.uri }) { t ->
                        TvMediaCard(
                            t.name, t.imageUrl, subtitle = t.artistNames, source = src(t.uri, t.providerDomains),
                            onLongClick = { open(t.uri, t.name, "track", t.providerDomains) },
                        ) { viewModel.play(t.uri) }
                    }
                    section("Playlists", results.playlists.isNotEmpty())
                    items(results.playlists, key = { "playlist:" + it.uri }) { p ->
                        TvMediaCard(
                            p.name, p.imageUrl, subtitle = p.owner, source = src(p.uri, p.providerDomains),
                            onLongClick = { open(p.uri, p.name, "playlist", p.providerDomains) },
                        ) { viewModel.play(p.uri) }
                    }
                }
                }
            }
        }
    }
    hit?.let { h ->
        val owned = viewModel.inLibrary(h.uri) || h.uri in added
        val busy = adding == h.uri
        val addFocus = remember { FocusRequester() }
        LaunchedEffect(h.uri) { runCatching { addFocus.requestFocus() } }
        Dialog(onDismissRequest = { hit = null }) {
            Surface(shape = RoundedCornerShape(16.dp)) {
                Column(
                    modifier = Modifier.width(420.dp).padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(h.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        when {
                            busy -> "Adding to your library… an album or artist can take a minute or two. You can close this and keep browsing; a message appears when it's done."
                            owned -> "This ${h.kind} is in your library."
                            h.source != null -> "This ${h.kind} is on ${h.source}, not in your library yet."
                            else -> "This ${h.kind} is not in your library yet."
                        }
                    )
                    if (!owned) {
                        Button(
                            onClick = { viewModel.addToLibrary(h.uri, h.name, h.type) },
                            enabled = !busy,
                            modifier = Modifier.focusRequester(addFocus),
                        ) {
                            Text(
                                if (busy) "Adding…"
                                else if (h.source != null) "Add to my ${h.source} library" else "Add to library"
                            )
                        }
                    }
                    Button(
                        onClick = { hit = null },
                        modifier = if (owned) Modifier.focusRequester(addFocus) else Modifier,
                    ) { Text("Close") }
                }
            }
        }
    }
}

/** A full-width heading inside the results grid, drawn only when its category has results. */
private fun androidx.compose.foundation.lazy.grid.LazyGridScope.section(title: String, visible: Boolean) {
    if (!visible) return
    item(span = { GridItemSpan(maxLineSpan) }, key = "header:$title") {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
    }
}
