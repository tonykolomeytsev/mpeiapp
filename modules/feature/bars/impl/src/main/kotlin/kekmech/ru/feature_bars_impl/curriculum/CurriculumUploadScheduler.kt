package kekmech.ru.feature_bars_impl.curriculum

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
 * The nightly upload is a periodic work whose every run is moved to a random moment of [CurriculumUploadWindow],
 * like the daily BARS refresh. If moving a run fails, WorkManager runs the work 24 hours after the previous one.
 */
internal class CurriculumUploadScheduler(
    private val context: Context,
) {

    private val workManager: WorkManager get() = WorkManager.getInstance(context)

    /** Schedules the upload unless it's scheduled already: an app start must not move the planned moment. */
    fun ensureScheduled() {
        workManager.enqueueUniquePeriodicWork(NightlyWorkName, ExistingPeriodicWorkPolicy.KEEP, nightlyRequest().build())
    }

    fun cancel() {
        workManager.cancelUniqueWork(NightlyWorkName)
    }

    /**
     * Picks a new moment for the next run of the running [workId]. Called from the run itself, the run isn't
     * interrupted. A cancelled work stays cancelled.
     */
    suspend fun moveNextRun(workId: UUID) {
        val request = nightlyRequest().setId(workId).build()
        withContext(Dispatchers.IO) { workManager.updateWork(request).get() }
    }

    private fun nightlyRequest(): PeriodicWorkRequest.Builder =
        PeriodicWorkRequestBuilder<CurriculumUploadWorker>(Duration.ofDays(1))
            .setNextScheduleTimeOverride(CurriculumUploadWindow.nextRun(ZonedDateTime.now()).toEpochMilli())
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .setRequiresBatteryNotLow(true)
                    .build()
            )
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, Duration.ofMinutes(15))

    private companion object {

        const val NightlyWorkName = "bars_curriculum_upload_nightly"
    }
}
