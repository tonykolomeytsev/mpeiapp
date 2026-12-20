package kekmech.ru.feature_bars_impl.data.sdk

import io.github.tonykolomeytsev.mpeix.sdk.AccountId
import io.github.tonykolomeytsev.mpeix.sdk.ProfileId
import io.github.tonykolomeytsev.mpeix.sdk.SubaccountId
import kekmech.ru.feature_bars_auth_api.domain.model.BarsProfileId

/**
 * Temporary bridge for Study and Attendance SDK calls still inside `:feature_bars_impl`.
 * Removed once Steps 3–5 migrate Study and Attendance out to their own `*_api` / `*_impl` modules.
 */
internal fun BarsProfileId.toSdkProfileId(): ProfileId =
    ProfileId(AccountId(accountId.value), SubaccountId(subaccountId.value))
