package net.asksakis.massdroidv2.domain.player

import net.asksakis.massdroidv2.domain.model.PlaybackState
import net.asksakis.massdroidv2.domain.model.Player
import org.junit.Assert.assertEquals
import org.junit.Test

class StopAllTest {
    private fun player(id: String, state: PlaybackState, available: Boolean = true) =
        Player(playerId = id, displayName = id, available = available, state = state)

    @Test fun stopsPlayingAndPausedPlayersOnEverySpeaker() {
        val all = listOf(
            player("tv", PlaybackState.PLAYING),
            player("kitchen", PlaybackState.PAUSED),
            player("group", PlaybackState.PLAYING),
        )
        assertEquals(listOf("tv", "kitchen", "group"), playersToStop(all).map { it.playerId })
    }

    @Test fun leavesIdleAndUnreachablePlayersAlone() {
        val all = listOf(
            player("idle", PlaybackState.IDLE),
            player("gone", PlaybackState.PLAYING, available = false),
            player("live", PlaybackState.PLAYING),
        )
        assertEquals(listOf("live"), playersToStop(all).map { it.playerId })
    }

    @Test fun nothingPlayingMeansNothingToStop() {
        assertEquals(emptyList<Player>(), playersToStop(listOf(player("a", PlaybackState.IDLE))))
    }
}
