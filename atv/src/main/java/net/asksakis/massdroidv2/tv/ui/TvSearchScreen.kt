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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Button
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text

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
                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(GRID_COLUMNS),
                    contentPadding = PaddingValues(horizontal = TV_GRID_EDGE, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(GRID_SPACING),
                    verticalArrangement = Arrangement.spacedBy(GRID_SPACING),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    section("Artists", results.artists.isNotEmpty())
                    items(results.artists, key = { "artist:" + it.uri }) { a ->
                        TvMediaCard(a.name, a.imageUrl, circular = true, placeholder = Icons.Filled.Person) {
                            onOpenArtist(a.itemId, a.provider)
                        }
                    }
                    section("Albums", results.albums.isNotEmpty())
                    items(results.albums, key = { "album:" + it.uri }) { a ->
                        TvMediaCard(a.name, a.imageUrl, subtitle = a.artistNames) { viewModel.play(a.uri) }
                    }
                    section("Tracks", results.tracks.isNotEmpty())
                    items(results.tracks, key = { "track:" + it.uri }) { t ->
                        TvMediaCard(t.name, t.imageUrl, subtitle = t.artistNames) { viewModel.play(t.uri) }
                    }
                    section("Playlists", results.playlists.isNotEmpty())
                    items(results.playlists, key = { "playlist:" + it.uri }) { p ->
                        TvMediaCard(p.name, p.imageUrl, subtitle = p.owner) { viewModel.play(p.uri) }
                    }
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
