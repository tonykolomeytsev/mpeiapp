package kekmech.ru.feature_bars_impl.curriculum

import io.github.tonykolomeytsev.mpeix.sdk.Account
import io.github.tonykolomeytsev.mpeix.sdk.Completeness
import io.github.tonykolomeytsev.mpeix.sdk.MpeixSdk
import io.github.tonykolomeytsev.mpeix.sdk.ProfileId
import kekmech.ru.feature_bars_impl.data.model.CurriculumReportDto
import kekmech.ru.feature_bars_impl.data.network.StudyService
import kekmech.ru.feature_bars_impl.data.repository.BarsProfileIdRepository
import kekmech.ru.feature_bars_impl.data.repository.CurriculumUploadHistory
import kotlinx.coroutines.flow.first
import retrofit2.HttpException
import java.io.IOException

/**
 * Uploads the skeleton of the current semester of every signed in account ([curriculumReportOf]) to the backend,
 * so it can show the disciplines to students of the group who aren't signed in, and predict them for new groups.
 *
 * Only the cache is read, BARS gets no requests: an account is read as the profile it opens with
 * ([BarsProfileIdRepository.profileIdToOpen]), which the background refresh and the BARS tab keep loaded. Reading
 * a profile or a semester that was never loaded would load it from BARS, so past semesters aren't uploaded.
 *
 * A report that is the same as the last uploaded one isn't uploaded again, see [CurriculumUploadHistory].
 */
internal class UploadCurriculumUseCase(
    private val sdk: MpeixSdk,
    private val barsProfileIdRepository: BarsProfileIdRepository,
    private val studyService: StudyService,
    private val uploadHistory: CurriculumUploadHistory,
) {

    /**
     * @return false if some upload failed for a reason that may pass soon: no connection, a timeout, a server error
     * @throws HttpException if the backend rejected a report: retrying it won't help
     */
    suspend operator fun invoke(): Boolean {
        val reports = sdk.bars.auth.accounts.first()
            .mapNotNull { account -> barsProfileIdRepository.profileIdToOpen(account)?.let { reportOf(account, it) } }
            // Two accounts of one group
            .distinct()
            .filterNot(uploadHistory::isUploaded)
        // One at a time, there is no hurry in the background. Every one is tried even if one fails
        return reports.map { upload(it) }.all { it }
    }

    private suspend fun reportOf(account: Account, id: ProfileId): CurriculumReportDto? {
        val grades = sdk.bars.study.academicPerformance(id).first()
        // Some disciplines may be missing: the backend would take the rest for the whole semester
        if (grades.completeness != Completeness.Complete) return null
        val semester = grades.value?.current ?: return null
        // The profile comes from the same page as the semester
        val group = sdk.bars.profile.profile(id).first().value?.group
            ?: account.subaccounts.firstOrNull { it.id == id.subaccountId }?.group
            ?: return null
        return curriculumReportOf(group, semester)
    }

    private suspend fun upload(report: CurriculumReportDto): Boolean =
        try {
            studyService.uploadCurriculum(report)
            uploadHistory.markUploaded(report)
            true
        } catch (_: IOException) {
            false
        } catch (e: HttpException) {
            if (e.mayPass()) false else throw e
        }

    private fun HttpException.mayPass(): Boolean =
        code() >= HttpServerError || code() == HttpRequestTimeout || code() == HttpTooManyRequests

    private companion object {

        const val HttpRequestTimeout = 408
        const val HttpTooManyRequests = 429
        const val HttpServerError = 500
    }
}
