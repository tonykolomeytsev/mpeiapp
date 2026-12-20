package kekmech.ru.feature_bars_study_impl.domain.usecase

import kekmech.ru.feature_bars_auth_api.data.repository.BarsAuthRepository
import kekmech.ru.feature_bars_error_api.domain.model.BarsError
import kekmech.ru.feature_bars_semester_api.domain.model.SemesterId
import kekmech.ru.feature_bars_study_api.data.repository.BarsStudyRepository
import kekmech.ru.feature_bars_study_api.domain.usecase.RefreshCurrentCurriculumUseCase
import kekmech.ru.lib_cached_data.RefreshResult

internal class RefreshCurrentCurriculumUseCaseImpl(
    private val authRepository: BarsAuthRepository,
    private val studyRepository: BarsStudyRepository,
) : RefreshCurrentCurriculumUseCase {

    override suspend fun invoke(semesterId: SemesterId?): RefreshResult<BarsError>? {
        val profileId = authRepository.getCurrentProfileId() ?: return null
        return studyRepository.refresh(profileId, semesterId)
    }
}
