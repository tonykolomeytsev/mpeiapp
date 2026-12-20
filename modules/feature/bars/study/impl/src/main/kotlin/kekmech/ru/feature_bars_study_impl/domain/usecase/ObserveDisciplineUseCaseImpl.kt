package kekmech.ru.feature_bars_study_impl.domain.usecase

import kekmech.ru.feature_bars_auth_api.data.repository.BarsAuthRepository
import kekmech.ru.feature_bars_semester_api.domain.model.SemesterId
import kekmech.ru.feature_bars_study_api.data.repository.BarsStudyRepository
import kekmech.ru.feature_bars_study_api.domain.model.Discipline
import kekmech.ru.feature_bars_study_api.domain.model.DisciplineId
import kekmech.ru.feature_bars_study_api.domain.usecase.ObserveDisciplineUseCase
import kekmech.ru.lib_cached_data.valueOrNull
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

internal class ObserveDisciplineUseCaseImpl(
    private val authRepository: BarsAuthRepository,
    private val studyRepository: BarsStudyRepository,
) : ObserveDisciplineUseCase {

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun invoke(
        disciplineId: DisciplineId,
        semesterId: SemesterId?,
    ): Flow<Discipline?> =
        authRepository
            .observeCurrentProfileId()
            .flatMapLatest { profileId ->
                if (profileId != null) {
                    studyRepository
                        .observeSemester(profileId, semesterId)
                        .map { data ->
                            data.valueOrNull?.disciplines?.firstOrNull { it.id == disciplineId }
                        }
                } else {
                    flowOf(null)
                }
            }
}
