package kekmech.ru.feature_bars_auth_impl

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kekmech.ru.feature_bars_auth_api.data.repository.BarsAuthRepository
import kekmech.ru.feature_bars_auth_api.domain.model.BarsAccount
import kekmech.ru.feature_bars_auth_api.domain.model.BarsAccountId
import kekmech.ru.feature_bars_auth_api.domain.model.BarsAccountStatus
import kekmech.ru.feature_bars_auth_api.domain.model.BarsProfileId
import kekmech.ru.feature_bars_auth_api.domain.model.BarsSubaccount
import kekmech.ru.feature_bars_auth_api.domain.model.BarsSubaccountId
import kekmech.ru.feature_bars_auth_api.domain.session.BarsLoginSession
import kekmech.ru.feature_bars_auth_impl.domain.usecase.ResolveProfileToOpenUseCaseImpl
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

internal class ResolveProfileToOpenUseCaseImplTest : StringSpec({

    "Signed in account without matching current profile opens with its last subaccount" {
        val useCase = ResolveProfileToOpenUseCaseImpl(StubAuthRepository(current = null))
        val account = account("a", BarsAccountStatus.SignedIn, "a1", "a2")

        useCase(account) shouldBe BarsProfileId(BarsAccountId("a"), BarsSubaccountId("a2"))
    }

    "Signed in account keeps the currently active subaccount when it belongs to that account" {
        val current = BarsProfileId(BarsAccountId("a"), BarsSubaccountId("a1"))
        val useCase = ResolveProfileToOpenUseCaseImpl(StubAuthRepository(current = current))
        val account = account("a", BarsAccountStatus.SignedIn, "a1", "a2")

        useCase(account) shouldBe current
    }

    "Signed in account falls back to last subaccount when current profile belongs to another account" {
        val current = BarsProfileId(BarsAccountId("other"), BarsSubaccountId("a1"))
        val useCase = ResolveProfileToOpenUseCaseImpl(StubAuthRepository(current = current))
        val account = account("a", BarsAccountStatus.SignedIn, "a1", "a2")

        useCase(account) shouldBe BarsProfileId(BarsAccountId("a"), BarsSubaccountId("a2"))
    }

    "Non-signed-in accounts and accounts without subaccounts return null" {
        val useCase = ResolveProfileToOpenUseCaseImpl(StubAuthRepository(current = null))

        useCase(account("a", BarsAccountStatus.SessionExpired, "a1")).shouldBeNull()
        useCase(account("b", BarsAccountStatus.SignedOut, "b1")).shouldBeNull()
        useCase(account("c", BarsAccountStatus.Unfinished)).shouldBeNull()
        useCase(account("d", BarsAccountStatus.SignedIn)).shouldBeNull()
    }
}) {

    private companion object {
        fun account(id: String, status: BarsAccountStatus, vararg subaccounts: String) = BarsAccount(
            id = BarsAccountId(id),
            username = id,
            displayName = null,
            status = status,
            subaccounts = subaccounts.map {
                BarsSubaccount(BarsSubaccountId(it), title = it, group = null, educationLevel = null)
            },
            lastSignedInAt = null,
        )
    }
}

private class StubAuthRepository(private val current: BarsProfileId?) : BarsAuthRepository {
    override fun observeAccounts(): Flow<List<BarsAccount>> = emptyFlow()
    override fun observeAccount(id: BarsAccountId): Flow<BarsAccount?> = emptyFlow()
    override fun observeCurrentProfileId(): Flow<BarsProfileId?> = emptyFlow()
    override fun getCurrentProfileId(): BarsProfileId? = current
    override fun selectProfile(profileId: BarsProfileId) = Unit
    override fun clearCurrentProfile() = Unit
    override fun startLogin(): BarsLoginSession = error("not used")
    override fun resumeLogin(accountId: BarsAccountId): BarsLoginSession = error("not used")
    override suspend fun removeAccount(accountId: BarsAccountId) = Unit
}
