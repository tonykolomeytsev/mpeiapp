package kekmech.ru.feature_bars_impl.curriculum

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.google.firebase.crashlytics.FirebaseCrashlytics
import kotlinx.coroutines.CancellationException
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Nightly upload of the curriculum skeleton, see [UploadCurriculumUseCase] and [CurriculumUploadScheduler].
 */
internal class CurriculumUploadWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params), KoinComponent {

    private val uploadCurriculum: UploadCurriculumUseCase by inject()
    private val curriculumUploadScheduler: CurriculumUploadScheduler by inject()
    private val featureToggle: UploadCurriculumFeatureToggle by inject()

    override suspend fun doWork(): Result {
        val finished = !featureToggle.value || upload()
        if (!finished && runAttemptCount + 1 < MaxAttempts) return Result.retry()
        // Only now: a moved run would also delay the retry until the next night
        moveNextRun()
        // give up until the next night
        return if (finished) Result.success() else Result.failure()
    }

    /** @return false if another try tonight may succeed */
    @Suppress("TooGenericExceptionCaught")
    private suspend fun upload(): Boolean =
        try {
            uploadCurriculum()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // The backend rejected a report, or a bug: another try won't help
            FirebaseCrashlytics.getInstance().recordException(e)
            true
        }

    @Suppress("TooGenericExceptionCaught")
    private suspend fun moveNextRun() {
        try {
            curriculumUploadScheduler.moveNextRun(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // the next run comes 24 hours after this one instead, still at night
            FirebaseCrashlytics.getInstance().recordException(e)
        }
    }

    private companion object {

        const val MaxAttempts = 3
    }
}
