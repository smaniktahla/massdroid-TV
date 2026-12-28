package net.asksakis.massdroidv2.domain.player

/** How far into a track playback is, from 0 to 1; 0 when the length or the position is not known. */
fun playbackFraction(position: Double?, duration: Double?): Float {
    if (position == null || duration == null || duration <= 0.0 || position.isNaN() || duration.isNaN()) return 0f
    return (position / duration).coerceIn(0.0, 1.0).toFloat()
}

/** Whole seconds left in the track and its total length, as shown in the player bar. */
data class TrackTime(val remainingSeconds: Int, val totalSeconds: Int)

/** The time left and the length of the track, or null when its length is not known (radio, live streams). */
fun trackTime(position: Double?, duration: Double?): TrackTime? {
    if (duration == null || duration.isNaN() || duration <= 0.0) return null
    val total = Math.round(duration).toInt()
    val elapsed = (position?.takeUnless { it.isNaN() } ?: 0.0).coerceIn(0.0, duration).toInt()
    return TrackTime(remainingSeconds = (total - elapsed).coerceAtLeast(0), totalSeconds = total)
}

/** 3:52, or 1:02:03 from an hour up. */
fun formatClock(totalSeconds: Int): String {
    val s = totalSeconds.coerceAtLeast(0)
    val h = s / 3600
    val m = s % 3600 / 60
    val sec = s % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%d:%02d".format(m, sec)
}

/** "-2:14 / 3:52": the time left, then the length. */
fun formatTrackTime(time: TrackTime): String = "-${formatClock(time.remainingSeconds)} / ${formatClock(time.totalSeconds)}"
