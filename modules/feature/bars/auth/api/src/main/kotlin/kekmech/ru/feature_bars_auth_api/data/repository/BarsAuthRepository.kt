package kekmech.ru.feature_bars_auth_api.data.repository

import kekmech.ru.feature_bars_auth_api.domain.model.BarsAccount
import kekmech.ru.feature_bars_auth_api.domain.model.BarsAccountId
import kekmech.ru.feature_bars_auth_api.domain.model.BarsProfileId
import kekmech.ru.feature_bars_auth_api.domain.session.BarsLoginSession
import kotlinx.coroutines.flow.Flow

public interface BarsAuthRepository {

    /** All known accounts, unfinished ones included, most recently used first. */
    public fun observeAccounts(): Flow<List<BarsAccount>>

    /** Emits null if the account was removed. */
    public fun observeAccount(id: BarsAccountId): Flow<BarsAccount?>

    /** Currently selected active student profile, or null if not logged in. */
    public fun observeCurrentProfileId(): Flow<BarsProfileId?>

    public fun getCurrentProfileId(): BarsProfileId?

    public fun selectProfile(profileId: BarsProfileId)

    /** Forgets the active profile without touching stored sessions or caches. */
    public fun clearCurrentProfile()

    public fun startLogin(): BarsLoginSession

    public fun resumeLogin(accountId: BarsAccountId): BarsLoginSession

    /** Permanently removes the account together with its session and all cached data. */
    public suspend fun removeAccount(accountId: BarsAccountId)
}
