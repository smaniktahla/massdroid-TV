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

    @Test fun trackTimeCountsDownFromTheLength() {
        assertThat(trackTime(0.0, 232.0)).isEqualTo(TrackTime(232, 232))
        assertThat(trackTime(98.7, 232.0)).isEqualTo(TrackTime(134, 232))
        assertThat(trackTime(999.0, 232.0)).isEqualTo(TrackTime(0, 232))      // never negative
        assertThat(trackTime(null, 232.0)).isEqualTo(TrackTime(232, 232))
    }

    @Test fun noLengthMeansNoTime() {
        assertThat(trackTime(10.0, null)).isNull()
        assertThat(trackTime(10.0, 0.0)).isNull()
        assertThat(trackTime(10.0, Double.NaN)).isNull()
    }

    @Test fun clocksReadNaturally() {
        assertThat(formatClock(0)).isEqualTo("0:00")
        assertThat(formatClock(65)).isEqualTo("1:05")
        assertThat(formatClock(232)).isEqualTo("3:52")
        assertThat(formatClock(3723)).isEqualTo("1:02:03")
        assertThat(formatTrackTime(TrackTime(134, 232))).isEqualTo("-2:14 / 3:52")
    }
}
