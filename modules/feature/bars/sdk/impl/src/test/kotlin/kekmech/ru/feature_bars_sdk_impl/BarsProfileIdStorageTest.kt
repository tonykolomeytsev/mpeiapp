package kekmech.ru.feature_bars_sdk_impl

import io.github.tonykolomeytsev.mpeix.sdk.AccountId
import io.github.tonykolomeytsev.mpeix.sdk.ProfileId
import io.github.tonykolomeytsev.mpeix.sdk.SubaccountId
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kekmech.ru.feature_bars_auth_api.domain.model.BarsAccountId
import kekmech.ru.feature_bars_auth_api.domain.model.BarsProfileId
import kekmech.ru.feature_bars_auth_api.domain.model.BarsSubaccountId
import kekmech.ru.feature_bars_sdk_impl.data.storage.BarsProfileIdStorage

internal class BarsProfileIdStorageTest : StringSpec({

    "Wire format matches legacy SDK ProfileId.encode() byte-for-byte for upgrade safety" {
        val domainId = BarsProfileId(BarsAccountId("acc-123"), BarsSubaccountId("sub-456"))
        val sdkEncoded = ProfileId(AccountId("acc-123"), SubaccountId("sub-456")).encode()

        BarsProfileIdStorage.encode(domainId) shouldBe sdkEncoded
        BarsProfileIdStorage.decode(sdkEncoded) shouldBe domainId
    }

    "Malformed or unknown format strings decode safely to null" {
        BarsProfileIdStorage.decode("").shouldBeNull()
        BarsProfileIdStorage.decode("v2:a:b").shouldBeNull()
        BarsProfileIdStorage.decode("v1::b").shouldBeNull()
        BarsProfileIdStorage.decode("v1:a:").shouldBeNull()
        BarsProfileIdStorage.decode("v1:a").shouldBeNull()
    }
})
