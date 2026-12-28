package net.asksakis.massdroidv2.tv.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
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
) : ViewModel() {

    private val search = SearchSessionController(musicRepository, settingsRepository, viewModelScope)
    val session: StateFlow<SearchSession> = search.session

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
