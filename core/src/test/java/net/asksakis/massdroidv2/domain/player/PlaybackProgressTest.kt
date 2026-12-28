package net.asksakis.massdroidv2.domain.player

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class PlaybackProgressTest {
    @Test fun halfwayIsHalf() = assertThat(playbackFraction(90.0, 180.0)).isWithin(0.0001f).of(0.5f)

    @Test fun clampedToTheTrack() {
        assertThat(playbackFraction(-5.0, 100.0)).isEqualTo(0f)
        assertThat(playbackFraction(150.0, 100.0)).isEqualTo(1f)
    }

    @Test fun unknownLengthOrPositionIsZero() {
        assertThat(playbackFraction(30.0, null)).isEqualTo(0f)
        assertThat(playbackFraction(30.0, 0.0)).isEqualTo(0f)     // radio and live streams
        assertThat(playbackFraction(null, 100.0)).isEqualTo(0f)
        assertThat(playbackFraction(Double.NaN, 100.0)).isEqualTo(0f)
    }
}
