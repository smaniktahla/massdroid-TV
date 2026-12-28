package net.asksakis.massdroidv2.tv.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import net.asksakis.massdroidv2.data.provider.ProviderManifestCache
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

    /** Add a streaming result to the library of the service it came from. */
    fun addToLibrary(uri: String, name: String) {
        viewModelScope.launch {
            runCatching { musicRepository.addToLibrary(uri) }
                .onSuccess {
                    _added.update { it + uri }
                    _notice.value = "Added “$name” to your library"
                }
                .onFailure { _notice.value = "Couldn't add “$name”: ${it.message ?: "the server refused"}" }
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
