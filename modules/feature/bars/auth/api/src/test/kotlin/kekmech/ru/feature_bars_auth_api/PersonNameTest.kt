package kekmech.ru.feature_bars_auth_api

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import kekmech.ru.feature_bars_auth_api.domain.model.BarsAccount
import kekmech.ru.feature_bars_auth_api.domain.model.BarsAccountId
import kekmech.ru.feature_bars_auth_api.domain.model.BarsAccountStatus
import kekmech.ru.feature_bars_auth_api.domain.model.BarsProfile
import kekmech.ru.feature_bars_auth_api.domain.model.BarsProfileId
import kekmech.ru.feature_bars_auth_api.domain.model.BarsSubaccountId
import kekmech.ru.feature_bars_auth_api.domain.model.formatFirstLastName

internal class PersonNameTest : StringSpec({

    "formatFirstLastName converts Last First Middle into First Last" {
        formatFirstLastName("Иванов Иван Иванович") shouldBe "Иван Иванов"
        formatFirstLastName("  Петров   Пётр  ") shouldBe "Пётр Петров"
        formatFirstLastName("SingleWord") shouldBe "SingleWord"
    }

    "BarsAccount.shortName prefers formatted displayName and falls back to username" {
        val named = BarsAccount(
            id = BarsAccountId("1"),
            username = "IvanovII",
            displayName = "Иванов Иван Иванович",
            status = BarsAccountStatus.SignedIn,
            subaccounts = emptyList(),
            lastSignedInAt = null,
        )
        val unnamed = named.copy(displayName = "   ")

        named.shortName shouldBe "Иван Иванов"
        unnamed.shortName shouldBe "IvanovII"
    }

    "BarsProfile.shortName prefers firstName + lastName and falls back to fullName" {
        val profile = BarsProfile(
            id = BarsProfileId(BarsAccountId("1"), BarsSubaccountId("2")),
            fullName = "Коломейцев Антон Сергеевич",
            lastName = "Коломейцев",
            firstName = "Антон",
            middleName = "Сергеевич",
            group = "С-12-16",
            educationLevel = null,
        )

        profile.shortName shouldBe "Антон Коломейцев"
        profile.copy(firstName = null, lastName = null).shortName shouldBe "Антон Коломейцев"
    }
})
