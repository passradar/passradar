package io.github.passradar

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import kotlinx.coroutines.launch

/**
 * Debug builds only. Shows a notification without waiting for a background check:
 *
 *   adb shell am broadcast -n io.github.passradar.debug/io.github.passradar.DebugReceiver
 *
 * While free appointments are closed, that is the notice that the alerts have stopped, as if
 * it hadn't been shown before. Otherwise it pretends the earliest free date at every followed
 * office just opened up and runs a check. Both need at least one followed office.
 */
class DebugReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val container = (context.applicationContext as PassradarApp).container
        val pending = goAsync()
        container.appScope.launch {
            try {
                if (BuildConfig.APPOINTMENTS_OPEN) {
                    container.repository.forgetEarliestKnownDates()
                    Log.i("Passradar", "Simulated check: ${container.repository.checkWatches()}")
                } else {
                    container.repository.updateSettings { it.copy(stopNoticeShown = false) }
                    container.repository.stopChecks(seenInApp = false)
                }
            } finally {
                pending.finish()
            }
        }
    }
}
