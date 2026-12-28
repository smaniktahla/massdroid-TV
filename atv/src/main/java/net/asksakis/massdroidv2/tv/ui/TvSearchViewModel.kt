package net.asksakis.massdroidv2.tv.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import net.asksakis.massdroidv2.data.provider.ProviderManifestCache
import net.asksakis.massdroidv2.domain.model.MediaType
import net.asksakis.massdroidv2.domain.search.isInLibrary
import net.asksakis.massdroidv2.domain.search.sourceLabel
import kotlinx.coroutines.launch
import net.asksakis.massdroidv2.domain.repository.MusicRepository
import net.asksakis.massdroidv2.domain.repository.PlayerRepository
import net.asksakis.massdroidv2.domain.repository.SettingsRepository
import net.asksakis.massdroidv2.domain.search.SearchSession
import net.asksakis.massdroidv2.domain.search.SearchSessionController
import javax.inject.Inject

/**
 * The TV search screen's logic. The search itself (debounce, minimum length, stale-result handling)
 * is the same tested [SearchSessionController] the phone uses; this class only adds playing a result.
 */
@HiltViewModel
class TvSearchViewModel @Inject constructor(
    private val musicRepository: MusicRepository,
    private val playerRepository: PlayerRepository,
    settingsRepository: SettingsRepository,
    private val providers: ProviderManifestCache,
    private val wsClient: net.asksakis.massdroidv2.data.websocket.MaWebSocketClient,
    private val json: kotlinx.serialization.json.Json,
) : ViewModel() {

    private val search = SearchSessionController(musicRepository, settingsRepository, viewModelScope)
    val session: StateFlow<SearchSession> = search.session

    /** Uris added to the library during this search; the result list itself keeps its streaming uri. */
    /** Bumped when the provider names arrive, so the screen redraws the source lines. */
    private val _namesLoaded = MutableStateFlow(false)
    val namesLoaded: StateFlow<Boolean> = _namesLoaded.asStateFlow()

    init {
        // Only the phone app loads the provider names at start-up; the TV app needs them here.
        viewModelScope.launch {
            runCatching { providers.fetchManifests(wsClient, json) }
            _namesLoaded.value = true
        }
    }

    private val _added = MutableStateFlow<Set<String>>(emptySet())
    val added: StateFlow<Set<String>> = _added.asStateFlow()

    private val _notice = MutableStateFlow<String?>(null)
    val notice: StateFlow<String?> = _notice.asStateFlow()
    fun noticeShown() { _notice.value = null }

    fun inLibrary(uri: String): Boolean = isInLibrary(uri) || uri in _added.value

    /** "YouTube Music" for a streaming result, null for something already in the library. */
    fun sourceOf(uri: String, providerDomains: List<String>): String? =
        sourceLabel(uri, providerDomains) { providers.getName(it) }

    /** Which result is being added right now, if any. The dialog shows it and disables its button. */
    private val _adding = MutableStateFlow<String?>(null)
    val adding: StateFlow<String?> = _adding.asStateFlow()

    /**
     * Add a streaming result to the library of the service it came from.
     *
     * The server can take a minute or more for an album or artist and sometimes answers with an
     * error or not at all after it has in fact done the work, so a failure is checked against the
     * library before it is reported.
     */
    fun addToLibrary(uri: String, name: String, mediaType: MediaType) {
        if (_adding.value != null) return
        _adding.value = uri
        viewModelScope.launch {
            val started = System.currentTimeMillis()
            var failure: Throwable? = null
            try {
                musicRepository.addToLibrary(uri)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                failure = e
            }
            val done = failure == null || runCatching { musicRepository.isInLibrary(mediaType, name, uri) }.getOrDefault(false)
            android.util.Log.i("TvSearch", "add $uri: ${if (done) "ok" else "failed"} after ${System.currentTimeMillis() - started} ms (${failure?.message})")
            if (done) _added.update { it + uri }
            _notice.value = if (done) "Added “$name” to your library"
            else "Couldn't add “$name”: ${failure?.message ?: "the server refused"}"
            _adding.value = null
        }
    }

    fun updateQuery(query: String) = search.updateQuery(query)
    fun submit() = search.submitQuery()

    /** Erase the whole search: the text and the results. */
    fun clear() = search.reset()

    /** Same rule as the Browse screen: replace the queue of the selected speaker with this item. */
    fun play(uri: String) {
        viewModelScope.launch {
            val target = playerRepository.selectedPlayer.value?.playerId
                ?: playerRepository.players.value.firstOrNull()?.playerId
                ?: return@launch
            playerRepository.selectPlayer(target)
            runCatching { musicRepository.playMedia(target, uri, option = "replace") }
        }
    }
}
