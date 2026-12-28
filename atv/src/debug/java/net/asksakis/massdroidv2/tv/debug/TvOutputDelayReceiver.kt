package net.asksakis.massdroidv2.tv.debug

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import net.asksakis.massdroidv2.data.sendspin.AcousticCalibrationCoordinator
import net.asksakis.massdroidv2.domain.repository.AcousticRouteCalibration
import net.asksakis.massdroidv2.domain.repository.SettingsRepository
import javax.inject.Inject

/**
 * Debug-only entry point for setting the TV's Output delay from adb — the same value the
 * Settings screen's slider sets via `TvSettingsViewModel.setOutputDelay`: a manual acoustic
 * route calibration, 0 to [SettingsRepository.MANUAL_OUTPUT_DELAY_MAX_MS] ms. It is reported
 * to Music Assistant as the Sendspin `static_delay_ms` on the next `client/state`
 * (SendspinManager.sendCurrentState skips reporting only for the built-in speaker route,
 * which the TV's eARC/HDMI output never is — a TV box has no built-in speaker).
 *
 * Driving the Settings screen's slider with a TV remote to script a sync measurement loop
 * is not practical; this runs the exact same [SettingsRepository] calls the UI uses, so
 * what gets applied is the real thing, not a parallel path that could drift from it.
 *
 * This file lives in `src/debug`, so it is absent from release builds entirely.
 *
 * ```
 * adb shell am broadcast -a net.asksakis.massdroidv2.debug.SET_OUTPUT_DELAY --ei ms 185 \
 *   -n net.asksakis.massdroidv2.tv.debug/net.asksakis.massdroidv2.tv.debug.TvOutputDelayReceiver
 * ```
 * `ms 0` removes the calibration (same as clearing the slider in Settings).
 */
@AndroidEntryPoint
class TvOutputDelayReceiver : BroadcastReceiver() {

    @Inject lateinit var settingsRepository: SettingsRepository
    @Inject lateinit var calibrationCoordinator: AcousticCalibrationCoordinator

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_SET_OUTPUT_DELAY) {
            Log.w(TAG, "unknown action ${intent.action}")
            return
        }
        if (!intent.hasExtra("ms")) {
            Log.w(TAG, "SET_OUTPUT_DELAY needs --ei ms <0..${SettingsRepository.MANUAL_OUTPUT_DELAY_MAX_MS}>")
            return
        }
        val requestedMs = intent.getIntExtra("ms", 0)
        val clamped = requestedMs.coerceIn(0, SettingsRepository.MANUAL_OUTPUT_DELAY_MAX_MS)
        // Deliberately NOT goAsync(): the process is already alive (this app runs as a
        // long-lived media player), so the work just continues on our own scope after
        // delivery returns — same reasoning as DebugMixReceiver.
        scope.launch {
            val routeKey = calibrationCoordinator.currentOutput.first().routeKey
            if (routeKey == null) {
                Log.w(TAG, "no routeKey for the current output — nothing to set")
                return@launch
            }
            if (clamped == 0) {
                settingsRepository.removeAcousticRouteCalibration(routeKey)
                Log.i(TAG, "cleared output delay for route '$routeKey'")
            } else {
                settingsRepository.setAcousticRouteCalibration(routeKey, AcousticRouteCalibration.manual(clamped))
                Log.i(TAG, "set output delay for route '$routeKey' to ${clamped}ms")
            }
        }
    }

    companion object {
        private const val TAG = "TvOutputDelay"
        const val ACTION_SET_OUTPUT_DELAY = "net.asksakis.massdroidv2.debug.SET_OUTPUT_DELAY"
    }
}
