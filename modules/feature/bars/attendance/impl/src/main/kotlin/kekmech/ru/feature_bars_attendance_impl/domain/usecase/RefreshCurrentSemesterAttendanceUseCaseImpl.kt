package kekmech.ru.feature_bars_attendance_impl.domain.usecase

import kekmech.ru.feature_bars_attendance_api.data.repository.BarsAttendanceRepository
import kekmech.ru.feature_bars_attendance_api.domain.usecase.RefreshCurrentSemesterAttendanceUseCase
import kekmech.ru.feature_bars_auth_api.data.repository.BarsAuthRepository
import kekmech.ru.feature_bars_error_api.domain.model.BarsError
import kekmech.ru.feature_bars_semester_api.domain.model.SemesterId
import kekmech.ru.lib_cached_data.RefreshResult

internal class RefreshCurrentSemesterAttendanceUseCaseImpl(
    private val authRepository: BarsAuthRepository,
    private val attendanceRepository: BarsAttendanceRepository,
) : RefreshCurrentSemesterAttendanceUseCase {

    override suspend fun invoke(semesterId: SemesterId?): RefreshResult<BarsError>? {
        val profileId = authRepository.getCurrentProfileId() ?: return null
        return attendanceRepository.refreshSummary(profileId, semesterId)
    }
}
