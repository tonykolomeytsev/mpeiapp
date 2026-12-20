package kekmech.ru.feature_bars_study_impl.domain.usecase

import kekmech.ru.feature_bars_auth_api.data.repository.BarsAuthRepository
import kekmech.ru.feature_bars_error_api.domain.model.BarsError
import kekmech.ru.feature_bars_study_api.data.repository.BarsStudyRepository
import kekmech.ru.feature_bars_study_api.domain.model.AcademicPerformance
import kekmech.ru.feature_bars_study_api.domain.usecase.ObserveCurrentCurriculumUseCase
import kekmech.ru.lib_cached_data.CachedData
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

internal class ObserveCurrentCurriculumUseCaseImpl(
    private val authRepository: BarsAuthRepository,
    private val studyRepository: BarsStudyRepository,
) : ObserveCurrentCurriculumUseCase {

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun invoke(): Flow<CachedData<AcademicPerformance, BarsError>?> =
        authRepository
            .observeCurrentProfileId()
            .flatMapLatest { profileId ->
                if (profileId != null) {
                    studyRepository.observeAcademicPerformance(profileId)
                } else {
                    flowOf(null)
                }
            }
}
