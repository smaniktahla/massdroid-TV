package net.asksakis.massdroidv2.domain.player

import net.asksakis.massdroidv2.domain.model.PlaybackState
import net.asksakis.massdroidv2.domain.model.Player

/**
 * The players a "stop all playback" button should stop: anything that is playing or paused and can
 * be reached. An idle player has nothing to stop, and an unreachable one would only add an error.
 */
fun playersToStop(players: List<Player>): List<Player> =
    players.filter { it.available && it.state != PlaybackState.IDLE }
