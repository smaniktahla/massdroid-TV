package net.asksakis.massdroidv2.domain.player

import com.google.common.truth.Truth.assertThat
import net.asksakis.massdroidv2.domain.model.Player
import net.asksakis.massdroidv2.domain.model.PlayerType
import org.junit.Test

class GroupRemovalTest {
    private fun speaker(id: String, available: Boolean = true) = Player(playerId = id, displayName = id, available = available)
    private fun group(id: String, vararg members: String) =
        Player(playerId = id, displayName = id, type = PlayerType.GROUP, staticGroupMembers = members.toList(), groupChilds = members.toList())

    private val earc = speaker("earc")
    private val living = speaker("living")
    private val kitchen = speaker("kitchen")

    @Test fun removingOneOfTwoLeavesTheOther() {
        val players = listOf(earc, living, group("g", "earc", "living"))
        assertThat(groupMembersAfterRemoval(players, "g", "living")).containsExactly("earc")
        assertThat(groupMembersAfterRemoval(players, "g", "earc")).containsExactly("living")
    }

    @Test fun removingOneOfThreeLeavesTwo() {
        val players = listOf(earc, living, kitchen, group("g", "earc", "living", "kitchen"))
        assertThat(groupMembersAfterRemoval(players, "g", "kitchen")).containsExactly("earc", "living")
    }

    @Test fun aPresetMadeOfSeveralSpeakersRemovesAllOfThem() {
        val players = listOf(earc, living, kitchen, group("g", "earc", "living", "kitchen"), group("pair", "living", "kitchen"))
        assertThat(groupMembersAfterRemoval(players, "g", "pair")).containsExactly("earc")
    }

    @Test fun aSpeakerThatIsNotInTheGroupCannotBeRemoved() {
        val players = listOf(earc, living, kitchen, group("g", "earc", "living"))
        assertThat(groupMembersAfterRemoval(players, "g", "kitchen")).isNull()
    }

    @Test fun theLastSpeakerCannotBeRemoved() {
        val players = listOf(earc, group("g", "earc"))
        assertThat(groupMembersAfterRemoval(players, "g", "earc")).isNull()
    }

    @Test fun onlyGroupsHavePermanentMembersToLeave() {
        val players = listOf(earc, living)
        assertThat(groupMembersAfterRemoval(players, "earc", "living")).isNull()
    }

    @Test fun anOfflineOrGroupRemainderMeansNoRemoval() {
        val offline = listOf(earc, speaker("living", available = false), kitchen, group("g", "earc", "living", "kitchen"))
        assertThat(groupMembersAfterRemoval(offline, "g", "kitchen")).isNull()
        val nested = listOf(earc, living, group("inner", "living"), group("g", "earc", "inner", "kitchen"))
        assertThat(groupMembersAfterRemoval(nested, "g", "kitchen")).isNull()
    }

    @Test fun outputMembersOfASpeakerIsItself() {
        assertThat(outputMembers(earc)).containsExactly("earc")
        assertThat(outputMembers(group("g", "earc", "living"))).containsExactly("earc", "living")
    }
}
