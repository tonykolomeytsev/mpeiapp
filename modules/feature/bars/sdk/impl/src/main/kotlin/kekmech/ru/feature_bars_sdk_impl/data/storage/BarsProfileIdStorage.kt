package kekmech.ru.feature_bars_sdk_impl.data.storage

import android.content.SharedPreferences
import kekmech.ru.feature_bars_auth_api.domain.model.BarsAccountId
import kekmech.ru.feature_bars_auth_api.domain.model.BarsProfileId
import kekmech.ru.feature_bars_auth_api.domain.model.BarsSubaccountId

/**
 * Persists the active [BarsProfileId] in [SharedPreferences] using the stable v1 wire format
 * (`v1:<accountId>:<subaccountId>`) so existing signed-in installs keep their active profile across upgrades.
 */
internal class BarsProfileIdStorage(
    private val preferences: SharedPreferences,
) {

    fun load(): BarsProfileId? =
        preferences.getString(CURRENT_PROFILE_ID_KEY, null)?.let(::decode)

    fun save(profileId: BarsProfileId) {
        preferences.edit().putString(CURRENT_PROFILE_ID_KEY, encode(profileId)).apply()
    }

    fun clear() {
        preferences.edit().remove(CURRENT_PROFILE_ID_KEY).apply()
    }

    internal companion object {
        const val CURRENT_PROFILE_ID_KEY = "bars_current_profile_id"
        private const val FORMAT_V1 = "v1"

        fun encode(profileId: BarsProfileId): String =
            "$FORMAT_V1:${profileId.accountId.value}:${profileId.subaccountId.value}"

        fun decode(encoded: String): BarsProfileId? {
            val parts = encoded.split(':')
            if (parts.size != 3 || parts[0] != FORMAT_V1) return null
            val (_, accountId, subaccountId) = parts
            if (accountId.isEmpty() || subaccountId.isEmpty()) return null
            return BarsProfileId(BarsAccountId(accountId), BarsSubaccountId(subaccountId))
        }
    }
}
