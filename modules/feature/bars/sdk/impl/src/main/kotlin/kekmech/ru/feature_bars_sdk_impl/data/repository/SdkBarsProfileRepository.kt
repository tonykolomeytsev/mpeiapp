package kekmech.ru.feature_bars_sdk_impl.data.repository

import io.github.tonykolomeytsev.mpeix.sdk.MpeixSdk
import io.github.tonykolomeytsev.mpeix.sdk.Profile
import kekmech.ru.feature_bars_auth_api.data.repository.BarsProfileRepository
import kekmech.ru.feature_bars_auth_api.domain.model.BarsProfile
import kekmech.ru.feature_bars_auth_api.domain.model.BarsProfileId
import kekmech.ru.feature_bars_error_api.domain.model.BarsError
import kekmech.ru.feature_bars_sdk_impl.data.mapper.toCachedData
import kekmech.ru.feature_bars_sdk_impl.data.mapper.toDomain
import kekmech.ru.feature_bars_sdk_impl.data.mapper.toSdk
import kekmech.ru.lib_cached_data.CachedData
import kekmech.ru.lib_cached_data.RefreshResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

internal class SdkBarsProfileRepository(
    private val sdk: Lazy<MpeixSdk>,
) : BarsProfileRepository {

    override fun observeProfile(profileId: BarsProfileId): Flow<CachedData<BarsProfile, BarsError>> = flow {
        emitAll(
            sdk.value.bars.profile.profile(profileId.toSdk())
                .map { resource -> resource.toCachedData(Profile::toDomain) }
        )
    }

    override suspend fun refreshProfile(profileId: BarsProfileId): RefreshResult<BarsError> =
        sdk.value.bars.profile.refresh(profileId.toSdk()).toDomain()
}
