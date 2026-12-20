package kekmech.ru.feature_bars_impl.sync

import io.github.tonykolomeytsev.mpeix.sdk.MpeixSdk
import io.github.tonykolomeytsev.mpeix.sdk.RefreshResult as SdkRefreshResult
import io.github.tonykolomeytsev.mpeix.sdk.SdkError
import kekmech.ru.feature_bars_auth_api.data.repository.BarsAuthRepository
import kekmech.ru.feature_bars_auth_api.domain.model.BarsProfileId
import kekmech.ru.feature_bars_auth_api.domain.usecase.ResolveProfileToOpenUseCase
import kekmech.ru.feature_bars_impl.data.sdk.toSdkProfileId
import kekmech.ru.feature_bars_impl.data.sdk.toSdkSemesterId
import kekmech.ru.feature_bars_study_api.data.repository.BarsStudyRepository
import kekmech.ru.lib_cached_data.RefreshResult
import kekmech.ru.lib_cached_data.updatedAtOrNull
import kekmech.ru.lib_cached_data.valueOrNull
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.Instant

/**
 * Refreshes what the BARS tab shows (the grades page and the attendance total) of every signed in account,
 * like pull-to-refresh does. Each site request renews the session cookie of the account (7 days since the
 * last request), so the session of a user who doesn't open the app for days doesn't expire, and the cache
 * stays current if it does expire later.
 *
 * An account is refreshed as the profile it opens with, see [ResolveProfileToOpenUseCase].
 * Expired and signed out accounts are skipped: there is no session to send.
 */
internal class SyncBarsUseCase(
    private val sdk: MpeixSdk,
    private val authRepository: BarsAuthRepository,
    private val studyRepository: BarsStudyRepository,
    private val resolveProfileToOpen: ResolveProfileToOpenUseCase,
    private val now: () -> Instant = { Instant.now() },
) {

    /**
     * @return false if some refresh failed for a reason that may pass soon: no connection, a timeout, the site is down
     */
    suspend operator fun invoke(): Boolean {
        val profiles = authRepository.observeAccounts().first().mapNotNull(resolveProfileToOpen::invoke)
        // One account at a time, there is no hurry in the background. Every one is tried even if one fails
        return profiles.map { refresh(it) }.all { it }
    }

    private suspend fun refresh(id: BarsProfileId): Boolean {
        // The user refreshed it lately: the session was renewed by that request
        val updatedAt = studyRepository.observeAcademicPerformance(id).first().updatedAtOrNull
        if (updatedAt != null && Duration.between(updatedAt, now()) < FreshFor) return true

        // The profile comes from the same page
        val grades = studyRepository.refresh(id)
        if (grades is RefreshResult.Failed) return !grades.error.isTransient

        // After the refresh: the grades may have brought a new semester
        val semesterId = studyRepository.observeAcademicPerformance(id).first().valueOrNull?.current?.info?.id
            ?: return true
        val attendance = sdk.bars.attendance.refreshSummary(id.toSdkProfileId(), semesterId.toSdkSemesterId())
        return attendance !is SdkRefreshResult.Failed || !attendance.error.mayPass()
    }

    /** The session is over, the site changed, or mandatory questionnaires block access: retrying now won't help */
    private fun SdkError.mayPass(): Boolean =
        when (this) {
            is SdkError.NoConnection,
            is SdkError.Timeout,
            is SdkError.SiteUnavailable -> true

            else -> false
        }

    private companion object {

        val FreshFor: Duration = Duration.ofHours(4)
    }
}
