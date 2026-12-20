package kekmech.ru.feature_bars_auth_impl

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kekmech.ru.feature_bars_auth_api.data.repository.BarsAuthRepository
import kekmech.ru.feature_bars_auth_api.data.repository.BarsProfileRepository
import kekmech.ru.feature_bars_auth_api.domain.model.BarsAccount
import kekmech.ru.feature_bars_auth_api.domain.model.BarsAccountId
import kekmech.ru.feature_bars_auth_api.domain.model.BarsProfile
import kekmech.ru.feature_bars_auth_api.domain.model.BarsProfileId
import kekmech.ru.feature_bars_auth_api.domain.model.BarsSubaccountId
import kekmech.ru.feature_bars_auth_api.domain.session.BarsLoginSession
import kekmech.ru.feature_bars_auth_impl.domain.usecase.ObserveCurrentProfileUseCaseImpl
import kekmech.ru.feature_bars_error_api.domain.model.BarsError
import kekmech.ru.lib_cached_data.CachedData
import kekmech.ru.lib_cached_data.RefreshResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf

internal class ObserveCurrentProfileUseCaseImplTest : StringSpec({

    "Emits null when logged out and profile snapshot when a profile is active" {
        val currentProfile = MutableStateFlow<BarsProfileId?>(null)
        val profileId = BarsProfileId(BarsAccountId("a"), BarsSubaccountId("a1"))
        val expected = CachedData.Loaded<BarsProfile, BarsError>(
            value = BarsProfile(profileId, "Иванов Иван", "Иванов", "Иван", null, "С-12-16", null),
        )
        val useCase = ObserveCurrentProfileUseCaseImpl(
            authRepository = FakeAuthRepo(currentProfile),
            profileRepository = FakeProfileRepo(mapOf(profileId to expected)),
        )

        useCase().first().shouldBeNull()

        currentProfile.value = profileId
        useCase().first() shouldBe expected
    }
})

private class FakeAuthRepo(
    private val currentProfile: MutableStateFlow<BarsProfileId?>,
) : BarsAuthRepository {
    override fun observeAccounts(): Flow<List<BarsAccount>> = emptyFlow()
    override fun observeAccount(id: BarsAccountId): Flow<BarsAccount?> = emptyFlow()
    override fun observeCurrentProfileId(): Flow<BarsProfileId?> = currentProfile
    override fun getCurrentProfileId(): BarsProfileId? = currentProfile.value
    override fun selectProfile(profileId: BarsProfileId) { currentProfile.value = profileId }
    override fun clearCurrentProfile() { currentProfile.value = null }
    override fun startLogin(): BarsLoginSession = error("not used")
    override fun resumeLogin(accountId: BarsAccountId): BarsLoginSession = error("not used")
    override suspend fun removeAccount(accountId: BarsAccountId) = Unit
}

private class FakeProfileRepo(
    private val profiles: Map<BarsProfileId, CachedData<BarsProfile, BarsError>>,
) : BarsProfileRepository {
    override fun observeProfile(profileId: BarsProfileId): Flow<CachedData<BarsProfile, BarsError>> =
        flowOf(profiles[profileId] ?: CachedData.Loading)

    override suspend fun refreshProfile(profileId: BarsProfileId): RefreshResult<BarsError> =
        RefreshResult.Updated
}
