package kekmech.ru.feature_bars_impl.sync

import android.content.Context
import com.google.firebase.crashlytics.FirebaseCrashlytics
import kekmech.ru.feature_bars_auth_api.data.repository.BarsAuthRepository
import kekmech.ru.feature_bars_auth_api.domain.model.BarsAccountStatus
import kekmech.ru.feature_bars_impl.curriculum.CurriculumUploadScheduler
import kekmech.ru.lib_app_lifecycle.AppLifecycleObserver
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Keeps the twice-daily BARS refresh and the nightly curriculum upload scheduled while some account is signed in,
 * and cancels them when none is: users who never sign in get no background work at all.
 *
 * @param authRepository lazy: underlying SDK storage is initialized off the main thread, not in `Application.onCreate`
 */
internal class BarsSyncInitializer(
    private val authRepository: Lazy<BarsAuthRepository>,
    private val barsSyncScheduler: BarsSyncScheduler,
    private val curriculumUploadScheduler: CurriculumUploadScheduler,
) : AppLifecycleObserver {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Suppress("TooGenericExceptionCaught")
    override fun onCreate(context: Context) {
        scope.launch {
            try {
                // Re-checks session cookies for every new collector, so a session that expired
                // while the app wasn't running is seen here at the next start
                authRepository.value.observeAccounts()
                    .map { accounts -> accounts.any { it.status == BarsAccountStatus.SignedIn } }
                    .distinctUntilChanged()
                    .collect { hasSession ->
                        if (hasSession) {
                            barsSyncScheduler.ensureScheduled()
                            curriculumUploadScheduler.ensureScheduled()
                        } else {
                            barsSyncScheduler.cancel()
                            curriculumUploadScheduler.cancel()
                        }
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                FirebaseCrashlytics.getInstance().recordException(e)
            }
        }
    }
}
