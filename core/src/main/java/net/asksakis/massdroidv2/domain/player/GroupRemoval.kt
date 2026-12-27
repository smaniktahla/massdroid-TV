package net.asksakis.massdroidv2.domain.player

import net.asksakis.massdroidv2.domain.model.Player
import net.asksakis.massdroidv2.domain.model.PlayerType

/**
 * The individual outputs a player stands for: a group is the speakers it is made of (permanent and synced
 * members), anything else is itself.
 */
fun outputMembers(player: Player): Set<String> {
    val children = (player.staticGroupMembers + player.groupChilds).toSet()
    return if (player.type == PlayerType.GROUP) children else children + player.playerId
}

/**
 * The outputs that remain in the playback group [groupId] once [targetId] (a speaker, or a preset made of
 * several) leaves it, or null when that is not possible: the source is not a group, the target is not in
 * it, nobody would be left, or a remaining speaker is offline or is itself a group.
 *
 * A group player's members are permanent in Music Assistant, so leaving means playing on a different set of
 * speakers (an existing group, a new one, or the single speaker left), not editing the group in place.
 */
fun groupMembersAfterRemoval(players: List<Player>, groupId: String, targetId: String): Set<String>? {
    val byId = players.associateBy { it.playerId }
    val group = byId[groupId]?.takeIf { it.available && it.type == PlayerType.GROUP } ?: return null
    val target = byId[targetId] ?: return null
    val members = outputMembers(group)
    val leaving = outputMembers(target).filter { it in members && it != groupId }.toSet()
    if (leaving.isEmpty()) return null
    val remaining = members - leaving
    if (remaining.isEmpty()) return null
    val playable = remaining.all { id ->
        val member = byId[id]
        member != null && member.available && member.type != PlayerType.GROUP
    }
    return remaining.takeIf { playable }
}
