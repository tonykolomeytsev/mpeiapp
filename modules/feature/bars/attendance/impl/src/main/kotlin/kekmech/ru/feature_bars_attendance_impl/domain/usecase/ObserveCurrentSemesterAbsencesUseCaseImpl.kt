package kekmech.ru.feature_bars_attendance_impl.domain.usecase

import kekmech.ru.feature_bars_attendance_api.data.repository.BarsAttendanceRepository
import kekmech.ru.feature_bars_attendance_api.domain.model.Absence
import kekmech.ru.feature_bars_attendance_api.domain.usecase.ObserveCurrentSemesterAbsencesUseCase
import kekmech.ru.feature_bars_auth_api.data.repository.BarsAuthRepository
import kekmech.ru.feature_bars_error_api.domain.model.BarsError
import kekmech.ru.feature_bars_semester_api.domain.model.SemesterId
import kekmech.ru.lib_cached_data.CachedData
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

internal class ObserveCurrentSemesterAbsencesUseCaseImpl(
    private val authRepository: BarsAuthRepository,
    private val attendanceRepository: BarsAttendanceRepository,
) : ObserveCurrentSemesterAbsencesUseCase {

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun invoke(
        semesterId: SemesterId?,
    ): Flow<CachedData<List<Absence>, BarsError>?> =
        authRepository
            .observeCurrentProfileId()
            .flatMapLatest { profileId ->
                if (profileId != null) {
                    attendanceRepository.observeAbsences(profileId, semesterId)
                } else {
                    flowOf(null)
                }
            }
}
