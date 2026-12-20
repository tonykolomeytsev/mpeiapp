package kekmech.ru.feature_bars_auth_api.domain.usecase

import kekmech.ru.feature_bars_auth_api.domain.model.BarsProfile
import kekmech.ru.feature_bars_error_api.domain.model.BarsError
import kekmech.ru.lib_cached_data.CachedData
import kotlinx.coroutines.flow.Flow

/**
 * Cache-first subscription to the active student's BARS profile.
 * Emits `null` when no BARS profile is active and switches automatically when the user switches accounts.
 */
public interface ObserveCurrentProfileUseCase {

    public operator fun invoke(): Flow<CachedData<BarsProfile, BarsError>?>
}
