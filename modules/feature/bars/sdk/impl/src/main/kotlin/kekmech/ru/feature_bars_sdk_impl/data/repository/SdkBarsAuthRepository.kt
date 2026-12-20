package kekmech.ru.feature_bars_sdk_impl.data.repository

import io.github.tonykolomeytsev.mpeix.sdk.Account
import io.github.tonykolomeytsev.mpeix.sdk.MpeixSdk
import kekmech.ru.feature_bars_auth_api.data.repository.BarsAuthRepository
import kekmech.ru.feature_bars_auth_api.domain.model.BarsAccount
import kekmech.ru.feature_bars_auth_api.domain.model.BarsAccountId
import kekmech.ru.feature_bars_auth_api.domain.model.BarsProfileId
import kekmech.ru.feature_bars_auth_api.domain.session.BarsLoginSession
import kekmech.ru.feature_bars_sdk_impl.data.mapper.toDomain
import kekmech.ru.feature_bars_sdk_impl.data.mapper.toSdk
import kekmech.ru.feature_bars_sdk_impl.data.storage.BarsProfileIdStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * [BarsAuthRepository] backed by [MpeixSdk] and [BarsProfileIdStorage].
 *
 * @param sdk lazy so instantiating this repository never initializes [MpeixSdk] on the main thread.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class SdkBarsAuthRepository(
    private val sdk: Lazy<MpeixSdk>,
    private val storage: BarsProfileIdStorage,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) : BarsAuthRepository {

    private val currentProfileId: MutableStateFlow<BarsProfileId?> = MutableStateFlow(storage.load())

    init {
        // The saved id may point to an account the SDK does not know: written by another runtime (stub builds keep
        // their own storage), or the SDK files were wiped. Every read of it would wait forever, so it is dropped.
        scope.launch {
            currentProfileId
                .filterNotNull()
                .flatMapLatest { id ->
                    sdk.value.bars.auth.account(id.accountId.toSdk()).map { account -> id to account }
                }
                .collect { (id, account) ->
                    if (account == null && currentProfileId.value == id) clearCurrentProfile()
                }
        }
    }

    override fun observeAccounts(): Flow<List<BarsAccount>> = flow {
        emitAll(sdk.value.bars.auth.accounts.map { accounts -> accounts.map(Account::toDomain) })
    }

    override fun observeAccount(id: BarsAccountId): Flow<BarsAccount?> = flow {
        emitAll(sdk.value.bars.auth.account(id.toSdk()).map { it?.toDomain() })
    }

    override fun observeCurrentProfileId(): StateFlow<BarsProfileId?> = currentProfileId

    override fun getCurrentProfileId(): BarsProfileId? = currentProfileId.value

    override fun selectProfile(profileId: BarsProfileId) {
        storage.save(profileId)
        currentProfileId.value = profileId
    }

    override fun clearCurrentProfile() {
        storage.clear()
        currentProfileId.value = null
    }

    override fun startLogin(): BarsLoginSession =
        SdkBarsLoginSession(sdk.value.bars.auth.startLogin())

    override fun resumeLogin(accountId: BarsAccountId): BarsLoginSession =
        SdkBarsLoginSession(sdk.value.bars.auth.resumeLogin(accountId.toSdk()))

    override suspend fun removeAccount(accountId: BarsAccountId) {
        sdk.value.bars.auth.removeAccount(accountId.toSdk())
    }
}
