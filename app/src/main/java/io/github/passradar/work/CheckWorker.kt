package io.github.passradar.work

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import io.github.passradar.BuildConfig
import io.github.passradar.PassradarApp
import kotlinx.coroutines.CancellationException

/**
 * Periodic job: checks the watched offices and notifies about new free dates.
 *
 * Don't rename or move it: phones have it planned under this name (see proguard-rules.pro).
 */
class CheckWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val repository = (applicationContext as PassradarApp).container.repository
        try {
            if (BuildConfig.APPOINTMENTS_OPEN) {
                val result = repository.checkWatches()
                Log.i("Passradar", "Background check: $result")
            } else {
                // Planned by a version from before the police closed the data. This is its last run.
                Log.i("Passradar", "Stopping the background check")
                repository.stopChecks(seenInApp = false)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // The next periodic run tries again; failing here would only add a backoff.
            Log.w("Passradar", "Background check failed", e)
        }
        return Result.success()
    }
}
