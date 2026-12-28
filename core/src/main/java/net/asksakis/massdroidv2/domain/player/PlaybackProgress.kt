package net.asksakis.massdroidv2.domain.player

/** How far into a track playback is, from 0 to 1; 0 when the length or the position is not known. */
fun playbackFraction(position: Double?, duration: Double?): Float {
    if (position == null || duration == null || duration <= 0.0 || position.isNaN() || duration.isNaN()) return 0f
    return (position / duration).coerceIn(0.0, 1.0).toFloat()
}
