package kekmech.ru.feature_bars_impl.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequest
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.ZonedDateTime
import java.util.UUID

/**
 * The twice-daily refresh is a periodic work whose every run is moved to a random moment of [BarsSyncWindow].
 * A periodic work never ends by itself, so the refresh keeps going for users who don't open the app at all.
 * If moving a run fails, WorkManager runs the work 12 hours after the previous one, which is still twice a day.
 */
internal class BarsSyncScheduler(
    private val context: Context,
) {

    private val workManager: WorkManager get() = WorkManager.getInstance(context)

    /** Schedules the refresh unless it's scheduled already: an app start must not move the planned moment. */
    fun ensureScheduled() {
        workManager.enqueueUniquePeriodicWork(WorkName, ExistingPeriodicWorkPolicy.KEEP, syncRequest().build())
    }

    fun cancel() {
        workManager.cancelUniqueWork(WorkName)
    }

    /**
     * Picks a new moment for the next run of the running [workId]. Called from the run itself, the run isn't
     * interrupted. A cancelled work stays cancelled.
     */
    suspend fun moveNextRun(workId: UUID) {
        val request = syncRequest().setId(workId).build()
        withContext(Dispatchers.IO) { workManager.updateWork(request).get() }
    }

    private fun syncRequest(): PeriodicWorkRequest.Builder =
        PeriodicWorkRequestBuilder<BarsSyncWorker>(FallbackInterval)
            .setNextScheduleTimeOverride(BarsSyncWindow.nextRun(ZonedDateTime.now()).toEpochMilli())
            .setConstraints(
                Constraints.Builder()
                    // not UNMETERED: many students only have mobile data, and it's two pages
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .setRequiresBatteryNotLow(true)
                    .build()
            )
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, Duration.ofMinutes(15))

    private companion object {

        // Kept from the original once-a-day schedule so existing WorkManager entries are updated in place
        const val WorkName = "bars_sync_daily"
        val FallbackInterval: Duration = Duration.ofHours(12)
    }
}
