package kekmech.ru.feature_bars_impl.data.sdk

import io.github.tonykolomeytsev.mpeix.sdk.AccountId
import io.github.tonykolomeytsev.mpeix.sdk.ProfileId
import io.github.tonykolomeytsev.mpeix.sdk.SemesterId as SdkSemesterId
import io.github.tonykolomeytsev.mpeix.sdk.SubaccountId
import kekmech.ru.feature_bars_auth_api.domain.model.BarsProfileId
import kekmech.ru.feature_bars_semester_api.domain.model.SemesterId

/**
 * Temporary bridge for Attendance SDK calls still inside `:feature_bars_impl`.
 * Removed once Steps 4-5 migrate Attendance out to its own `*_api` / `*_impl` modules.
 */
internal fun BarsProfileId.toSdkProfileId(): ProfileId =
    ProfileId(AccountId(accountId.value), SubaccountId(subaccountId.value))

internal fun SemesterId.toSdkSemesterId(): SdkSemesterId = SdkSemesterId(value)
