package kekmech.ru.feature_bars_auth_impl.domain.usecase

import kekmech.ru.feature_bars_auth_api.data.repository.BarsAuthRepository
import kekmech.ru.feature_bars_auth_api.data.repository.BarsProfileRepository
import kekmech.ru.feature_bars_auth_api.domain.model.BarsProfile
import kekmech.ru.feature_bars_auth_api.domain.usecase.ObserveCurrentProfileUseCase
import kekmech.ru.feature_bars_error_api.domain.model.BarsError
import kekmech.ru.lib_cached_data.CachedData
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

internal class ObserveCurrentProfileUseCaseImpl(
    private val authRepository: BarsAuthRepository,
    private val profileRepository: BarsProfileRepository,
) : ObserveCurrentProfileUseCase {

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun invoke(): Flow<CachedData<BarsProfile, BarsError>?> =
        authRepository
            .observeCurrentProfileId()
            .flatMapLatest { profileId ->
                if (profileId != null) {
                    profileRepository.observeProfile(profileId)
                } else {
                    flowOf(null)
                }
            }
}
