package kekmech.ru.feature_bars_auth_api.data.repository

import kekmech.ru.feature_bars_auth_api.domain.model.BarsProfile
import kekmech.ru.feature_bars_auth_api.domain.model.BarsProfileId
import kekmech.ru.feature_bars_error_api.domain.model.BarsError
import kekmech.ru.lib_cached_data.CachedData
import kekmech.ru.lib_cached_data.RefreshResult
import kotlinx.coroutines.flow.Flow

public interface BarsProfileRepository {

    public fun observeProfile(profileId: BarsProfileId): Flow<CachedData<BarsProfile, BarsError>>

    public suspend fun refreshProfile(profileId: BarsProfileId): RefreshResult<BarsError>
}
