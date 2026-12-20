package kekmech.ru.feature_bars_impl.sync

import io.github.tonykolomeytsev.mpeix.sdk.MpeixSdk
import io.github.tonykolomeytsev.mpeix.sdk.RefreshResult
import io.github.tonykolomeytsev.mpeix.sdk.SdkError
import kekmech.ru.feature_bars_auth_api.data.repository.BarsAuthRepository
import kekmech.ru.feature_bars_auth_api.domain.model.BarsProfileId
import kekmech.ru.feature_bars_auth_api.domain.usecase.ResolveProfileToOpenUseCase
import kekmech.ru.feature_bars_impl.data.sdk.toSdkProfileId
import kotlinx.coroutines.flow.first
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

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
    private val resolveProfileToOpen: ResolveProfileToOpenUseCase,
    private val now: () -> Instant = { Clock.System.now() },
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
        val sdkId = id.toSdkProfileId()
        // The user refreshed it lately: the session was renewed by that request
        val updatedAt = sdk.bars.study.academicPerformance(sdkId).first().updatedAt
        if (updatedAt != null && now() - updatedAt < FreshFor) return true

        // The profile comes from the same page
        val grades = sdk.bars.study.refresh(sdkId)
        if (grades is RefreshResult.Failed) return !grades.error.mayPass()

        // After the refresh: the grades may have brought a new semester
        val semesterId = sdk.bars.study.academicPerformance(sdkId).first().value?.current?.info?.id ?: return true
        val attendance = sdk.bars.attendance.refreshSummary(sdkId, semesterId)
        return attendance !is RefreshResult.Failed || !attendance.error.mayPass()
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

        val FreshFor = 4.hours
    }
}
